package org.jlab.srm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.json.JsonArray;
import jakarta.json.JsonObject;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Bulk signoffs from Setup › Bulk Signoff, on a system each test adds, with groups 1 (Magnet
 * Measurement) and 4 (Alignment) responsible for it, and components in region 1 (Injector) and 2
 * (North Linac).
 */
class BulkSignoffIT {

  /** The category the system is added to: Other, in the test data */
  private static final String OTHER = "3";

  private static final String MAGNET = "1";
  private static final String MAGNET_NAME = "Magnet Measurement";
  private static final String ALIGNMENT = "4";
  private static final String ALIGNMENT_NAME = "Alignment";

  /** A group not responsible for the system */
  private static final String IC = "10";

  private static final String INJECTOR = "1";
  private static final String NORTH_LINAC = "2";

  private static final String READY = "1";
  private static final String CHECKED = "50";
  private static final String NOT_READY = "100";

  private static String admin;

  private final List<String> componentIds = new ArrayList<>();
  private String systemId;
  private String injectorComponent;
  private String linacComponent1;
  private String linacComponent2;

  @BeforeAll
  static void awaitReady() throws Exception {
    Srm.awaitReady();
    admin = Srm.token(Srm.ADMIN);
  }

  @BeforeEach
  void addSystem() throws Exception {
    String name = "IT Bulk " + UUID.randomUUID().toString().substring(0, 8);

    HttpResponse<String> added =
        Srm.post(
            "/setup/ajax/add-system",
            admin,
            List.of(
                Map.entry("parentId", OTHER),
                Map.entry("name", name),
                Map.entry("description", ""),
                Map.entry("weight", "")));

    assertTrue(added.body().contains("<span class=\"status\">Success</span>"), added.body());

    systemId = bulkSignoffPageSystemId(name);

    addResponsibility(MAGNET, "1");
    addResponsibility(ALIGNMENT, "2");

    injectorComponent = addComponent(INJECTOR);
    linacComponent1 = addComponent(NORTH_LINAC);
    linacComponent2 = addComponent(NORTH_LINAC);
  }

  @AfterEach
  void removeSystem() throws Exception {
    for (String componentId : componentIds) {
      JsonObject deleted =
          Srm.json(
              Srm.post(
                  "/setup/ajax/delete-component",
                  admin,
                  List.of(Map.entry("component-id", componentId))));

      assertEquals("ok", deleted.getString("stat"), deleted.toString());
    }

    if (systemId != null) {
      HttpResponse<String> removed =
          Srm.post("/setup/ajax/remove-system", admin, List.of(Map.entry("systemId", systemId)));

      assertTrue(removed.body().contains("<span class=\"status\">Success</span>"), removed.body());
    }
  }

  /** With no filters, every responsible group's signoff of every component is set. */
  @Test
  void noFiltersSetsEverySignoff() throws Exception {
    assertEquals(6, bulkSignoff(null, List.of(), List.of(), List.of(), CHECKED));

    for (String componentId : componentIds) {
      assertEquals("Checked", currentStatus(componentId, MAGNET_NAME));
      assertEquals("Checked", currentStatus(componentId, ALIGNMENT_NAME));
    }
  }

  /**
   * A group's Ready and Checked signoffs outside a region go to Not Ready; nothing else changes.
   */
  @Test
  void downgradesOneGroupOutsideARegionByCurrentStatus() throws Exception {
    assertEquals(6, bulkSignoff(null, List.of(), List.of(), List.of(), CHECKED));
    assertEquals(2, bulkSignoff(ALIGNMENT, List.of(NORTH_LINAC), List.of(), List.of(), READY));

    assertEquals(
        2,
        bulkSignoff(ALIGNMENT, List.of(), List.of(INJECTOR), List.of(READY, CHECKED), NOT_READY));

    assertEquals("Checked", currentStatus(injectorComponent, ALIGNMENT_NAME));
    assertEquals("Not Ready", currentStatus(linacComponent1, ALIGNMENT_NAME));
    assertEquals("Not Ready", currentStatus(linacComponent2, ALIGNMENT_NAME));

    for (String componentId : componentIds) {
      assertEquals("Checked", currentStatus(componentId, MAGNET_NAME));
    }

    // They are Not Ready now, so a second run matches none
    assertEquals(
        0,
        bulkSignoff(ALIGNMENT, List.of(), List.of(INJECTOR), List.of(READY, CHECKED), NOT_READY));
  }

  @Test
  void onlySelectedRegionsAreSet() throws Exception {
    assertEquals(1, bulkSignoff(MAGNET, List.of(INJECTOR), List.of(), List.of(), CHECKED));

    assertEquals("Checked", currentStatus(injectorComponent, MAGNET_NAME));
    assertEquals("Not Ready", currentStatus(linacComponent1, MAGNET_NAME));
    assertEquals("Not Ready", currentStatus(injectorComponent, ALIGNMENT_NAME));
  }

  @Test
  void groupNotResponsibleSetsNothing() throws Exception {
    assertEquals(0, bulkSignoff(IC, List.of(), List.of(), List.of(), CHECKED));

    assertEquals("Not Ready", currentStatus(injectorComponent, MAGNET_NAME));
  }

  /** Choosing a group on the page lists only the systems it is responsible for. */
  @Test
  void systemListIsFilteredByGroup() throws Exception {
    assertTrue(systemListed(ALIGNMENT));
    assertTrue(systemListed(""));
    assertFalse(systemListed(IC));
  }

  private boolean systemListed(String groupId) throws Exception {
    JsonObject list =
        Srm.json(
            Srm.get(
                "/ajax/filter-system-list-by-category?categoryId=&applicationId=&groupId="
                    + groupId,
                admin));

    assertEquals("success", list.getString("status"), list.toString());

    return list.getJsonArray("optionList").stream()
        .map(option -> option.asJsonObject().getJsonNumber("value").toString())
        .anyMatch(systemId::equals);
  }

  private int bulkSignoff(
      String groupId,
      List<String> regionIds,
      List<String> excludeRegionIds,
      List<String> currentStatusIds,
      String statusId)
      throws Exception {
    HttpResponse<String> response =
        post(groupId, regionIds, excludeRegionIds, currentStatusIds, statusId);

    assertEquals(200, response.statusCode(), response.body());

    return Srm.json(response).getInt("count");
  }

  private HttpResponse<String> post(
      String groupId,
      List<String> regionIds,
      List<String> excludeRegionIds,
      List<String> currentStatusIds,
      String statusId)
      throws Exception {
    List<Map.Entry<String, String>> form = new ArrayList<>();

    form.add(Map.entry("systemId", systemId));
    form.add(Map.entry("groupId", groupId == null ? "" : groupId));

    for (String regionId : regionIds) {
      form.add(Map.entry("regionId[]", regionId));
    }

    for (String regionId : excludeRegionIds) {
      form.add(Map.entry("excludeRegionId[]", regionId));
    }

    for (String currentStatusId : currentStatusIds) {
      form.add(Map.entry("currentStatusId[]", currentStatusId));
    }

    form.add(Map.entry("statusId", statusId));
    form.add(Map.entry("comment", "BulkSignoffIT"));

    return Srm.post("/setup/ajax/bulk-signoff", admin, form);
  }

  /** The system's ID, from the Bulk Signoff page's system list. */
  private static String bulkSignoffPageSystemId(String name) throws Exception {
    HttpResponse<String> response = Srm.getPage("/setup/bulk-signoff", admin);

    assertEquals(200, response.statusCode(), response.body());

    Document page = Jsoup.parse(response.body());

    for (Element option : page.select("#system-select option")) {
      if (option.text().equals(name)) {
        return option.attr("value");
      }
    }

    throw new AssertionError("No system " + name + ": " + response.body());
  }

  private void addResponsibility(String groupId, String order) throws Exception {
    JsonObject created =
        Srm.json(
            Srm.post(
                "/setup/ajax/create-group-responsibility",
                admin,
                List.of(
                    Map.entry("systemId", systemId),
                    Map.entry("groupId", groupId),
                    Map.entry("checklistRequired", "N"),
                    Map.entry("order", order))));

    assertEquals("ok", created.getString("stat"), created.toString());
  }

  private String addComponent(String regionId) throws Exception {
    String name = "it-" + UUID.randomUUID().toString().substring(0, 8);
    JsonObject added =
        Srm.json(
            Srm.post(
                "/setup/ajax/add-component",
                admin,
                List.of(
                    Map.entry("name", name),
                    Map.entry("system-id", systemId),
                    Map.entry("region-id", regionId),
                    Map.entry("masked", "N"))));

    assertEquals("ok", added.getString("stat"), added.toString());

    JsonArray found = Srm.json(Srm.get("/data/components?q=" + name, null)).getJsonArray("data");
    assertEquals(1, found.size(), found.toString());
    String id = found.getJsonObject(0).getJsonNumber("id").toString();

    componentIds.add(id);

    return id;
  }

  /** The group's status icon title on the component's detail page. */
  private static String currentStatus(String componentId, String groupName) throws Exception {
    HttpResponse<String> response =
        Srm.get("/reports/component/detail?componentId=" + componentId, null);

    assertEquals(200, response.statusCode(), response.body());

    Document page = Jsoup.parse(response.body());

    for (Element div : page.select("table.data-table td > div")) {
      if (div.text().equals(groupName)) {
        return div.select("span.small-icon").attr("title");
      }
    }

    throw new AssertionError("No " + groupName + " row: " + response.body());
  }
}
