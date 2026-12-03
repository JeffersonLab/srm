package org.jlab.srm.business.session;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigInteger;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jlab.srm.persistence.entity.Component;
import org.jlab.srm.persistence.entity.Region;
import org.jlab.srm.persistence.entity.Status;
import org.jlab.srm.persistence.model.SignoffStandIn;
import org.junit.jupiter.api.Test;

/** Which components and signoffs a bulk signoff sets. */
class GroupSignoffFacadeBulkTest {

  private static final BigInteger INJECTOR = BigInteger.ONE;
  private static final BigInteger NORTH_LINAC = BigInteger.TWO;
  private static final BigInteger GROUP = BigInteger.TEN;

  private final Component injector = component(1, INJECTOR, false);
  private final Component northLinac = component(2, NORTH_LINAC, false);
  private final Component noRegion = component(3, null, false);
  private final Component masked = component(4, NORTH_LINAC, true);
  private final List<Component> all = List.of(injector, northLinac, noRegion, masked);

  @Test
  void noRegionsSelectsEveryUnmaskedComponent() {
    assertEquals(
        List.of(injector, northLinac, noRegion),
        GroupSignoffFacade.selectBulkComponents(all, Set.of(), Set.of()));
  }

  @Test
  void includedRegionsSelectOnlyTheirComponents() {
    assertEquals(
        List.of(northLinac),
        GroupSignoffFacade.selectBulkComponents(all, Set.of(NORTH_LINAC), Set.of()));
  }

  @Test
  void excludedRegionsLeaveOutTheirComponents() {
    assertEquals(
        List.of(northLinac, noRegion),
        GroupSignoffFacade.selectBulkComponents(all, Set.of(), Set.of(INJECTOR)));
  }

  @Test
  void excludeWinsOverInclude() {
    assertEquals(
        List.of(northLinac),
        GroupSignoffFacade.selectBulkComponents(
            all, Set.of(INJECTOR, NORTH_LINAC), Set.of(INJECTOR)));
  }

  @Test
  void noCurrentStatusesSelectsEveryComponent() {
    assertEquals(
        List.of(id(1), id(2)),
        GroupSignoffFacade.selectBulkComponentIds(
            List.of(injector, northLinac), GROUP, Set.of(), Map.of()));
  }

  @Test
  void currentStatusesSelectMatchingSignoffs() {
    Component checked = component(5, NORTH_LINAC, false);
    Component ready = component(6, NORTH_LINAC, false);
    Component notReady = component(7, NORTH_LINAC, false);
    Component otherGroupReady = component(8, NORTH_LINAC, false);

    Map<String, SignoffStandIn> signoffMap =
        Map.of(
            "5;" + GROUP, signoff(5, GROUP, Status.CHECKED),
            "6;" + GROUP, signoff(6, GROUP, Status.READY),
            "7;" + GROUP, signoff(7, GROUP, Status.NOT_READY),
            "8;" + BigInteger.ONE, signoff(8, BigInteger.ONE, Status.READY));

    assertEquals(
        List.of(id(5), id(6)),
        GroupSignoffFacade.selectBulkComponentIds(
            List.of(checked, ready, notReady, otherGroupReady),
            GROUP,
            Set.of(Status.READY.getStatusId(), Status.CHECKED.getStatusId()),
            signoffMap));
  }

  @Test
  void componentWithoutSignoffIsNotReady() {
    assertEquals(
        List.of(id(1)),
        GroupSignoffFacade.selectBulkComponentIds(
            List.of(injector), GROUP, Set.of(Status.NOT_READY.getStatusId()), Map.of()));
    assertEquals(
        List.of(),
        GroupSignoffFacade.selectBulkComponentIds(
            List.of(injector), GROUP, Set.of(Status.CHECKED.getStatusId()), Map.of()));
  }

  private static BigInteger id(long id) {
    return BigInteger.valueOf(id);
  }

  private static Component component(long id, BigInteger regionId, boolean masked) {
    Component component = new Component(id(id));
    component.setRegion(regionId == null ? null : new Region(regionId));
    component.setMasked(masked);
    return component;
  }

  private static SignoffStandIn signoff(long componentId, BigInteger groupId, Status status) {
    return new SignoffStandIn(null, id(componentId), groupId, null, null, null, null, status);
  }
}
