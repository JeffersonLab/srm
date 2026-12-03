package org.jlab.srm.presentation.controller.setup.ajax;

import jakarta.ejb.EJB;
import jakarta.ejb.EJBAccessException;
import jakarta.json.Json;
import jakarta.json.stream.JsonGenerator;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigInteger;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.jlab.smoothness.business.exception.UserFriendlyException;
import org.jlab.smoothness.presentation.util.ParamConverter;
import org.jlab.srm.business.session.GroupSignoffFacade;
import org.jlab.srm.persistence.entity.Status;

/**
 * @author ryans
 */
@WebServlet(
    name = "AddBulkSignoff",
    urlPatterns = {"/setup/ajax/bulk-signoff"})
public class AddBulkSignoff extends HttpServlet {

  private static final Logger LOGGER = Logger.getLogger(AddBulkSignoff.class.getName());
  @EJB GroupSignoffFacade signoffFacade;

  /**
   * Handles the HTTP <code>POST</code> method.
   *
   * @param request servlet request
   * @param response servlet response
   * @throws ServletException if a servlet-specific error occurs
   * @throws IOException if an I/O error occurs
   */
  @Override
  protected void doPost(HttpServletRequest request, HttpServletResponse response)
      throws ServletException, IOException {
    String errorReason = null;
    int count = 0;

    try {
      BigInteger systemId = ParamConverter.convertBigInteger(request, "systemId");
      BigInteger groupId = ParamConverter.convertBigInteger(request, "groupId");
      BigInteger[] regionIdArray = ParamConverter.convertBigIntegerArray(request, "regionId[]");
      BigInteger[] excludeRegionIdArray =
          ParamConverter.convertBigIntegerArray(request, "excludeRegionId[]");
      BigInteger[] currentStatusIdArray =
          ParamConverter.convertBigIntegerArray(request, "currentStatusId[]");
      BigInteger statusId = ParamConverter.convertBigInteger(request, "statusId");
      String comment = request.getParameter("comment");

      if (systemId == null) {
        throw new UserFriendlyException("Please select a system");
      }

      if (statusId == null) {
        throw new UserFriendlyException("Please select status");
      }

      count =
          signoffFacade.bulkSignoff(
              systemId,
              groupId,
              regionIdArray,
              excludeRegionIdArray,
              currentStatusIdArray,
              Status.FROM_ID(statusId),
              comment);
    } catch (EJBAccessException e) {
      LOGGER.log(Level.WARNING, "Auth Exception", e);
      errorReason = e.getMessage();
    } catch (UserFriendlyException e) {
      LOGGER.log(Level.WARNING, "Application Exception", e);
      errorReason = e.getMessage();
    } catch (Exception e) {
      LOGGER.log(Level.SEVERE, "Unable to perform batch signoff", e);
      errorReason = e.getClass().getSimpleName() + ": " + e.getMessage();
    }

    String stat = "ok";

    if (errorReason != null) {
      stat = "fail";
    }

    response.setContentType("application/json");

    OutputStream out = response.getOutputStream();

    try (JsonGenerator gen = Json.createGenerator(out)) {
      gen.writeStartObject().write("stat", stat); // This is unnecessary - if 200 OK then it worked
      if (errorReason != null) {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        gen.write("error", errorReason);
      } else {
        gen.write("count", count);
      }
      gen.writeEnd();
    }
  }
}
