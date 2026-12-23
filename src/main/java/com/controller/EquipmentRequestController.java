package com.controller;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import com.dao.EquipmentDAO;
import com.dao.EquipmentRequestDAO;
import com.model.EquipmentRequest;
import com.model.User;
import com.utility.Result;
import com.utility.WebUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * /organizer/requests
 *   GET                      my-requests.jsp (the club's own requests only)
 *   GET ?action=new          request-form.jsp
 *   GET ?action=switch&id=   request-form.jsp in "request an alternative asset" mode
 *   POST create | switch | cancel
 * The club always comes from the session, never from the form.
 */
@WebServlet("/organizer/requests")
public class EquipmentRequestController extends BaseServlet {
	private static final long serialVersionUID = 1L;

	private final EquipmentRequestDAO requestDao = new EquipmentRequestDAO();
	private final EquipmentDAO equipmentDao = new EquipmentDAO();

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		User user = requireRole(request, response, User.ORGANIZER);
		if (user == null) {
			return;
		}

		String action = WebUtil.field(request, "action");

		if ("new".equals(action)) {
			Map<String, String> form = new LinkedHashMap<>();
			form.put("eventName", "");
			form.put("details", "");
			form.put("venue", "");
			form.put("equipmentId", WebUtil.field(request, "equipmentId"));
			LocalDateTime start = WebUtil.dateTime(request.getParameter("start"));
			LocalDateTime end = WebUtil.dateTime(request.getParameter("end"));
			form.put("start", start == null ? "" : WebUtil.INPUT_FORMAT.format(start));
			form.put("end", end == null ? "" : WebUtil.INPUT_FORMAT.format(end));
			showNewForm(request, response, form);
			return;
		}

		if ("switch".equals(action)) {
			Long id = WebUtil.id(request, "id");
			EquipmentRequest target = id == null ? null : requestDao.findByIdForClub(id, user.getClubId());
			if (target == null || !target.isPending()) {
				flash(request, "warn", "Only your own pending requests can be changed.");
				redirect(request, response, "/organizer/requests");
				return;
			}
			request.setAttribute("target", target);
			request.setAttribute("alternatives", requestDao.findAlternativesFor(target));
			view(request, response, "request-form");
			return;
		}

		request.setAttribute("requests", requestDao.findByClub(user.getClubId()));
		view(request, response, "my-requests");
	}

	private void showNewForm(HttpServletRequest request, HttpServletResponse response, Map<String, String> form)
			throws ServletException, IOException {
		request.setAttribute("form", form);
		request.setAttribute("bookable", equipmentDao.findBookable());
		view(request, response, "request-form");
	}

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		User user = requireRole(request, response, User.ORGANIZER);
		if (user == null) {
			return;
		}

		String action = WebUtil.field(request, "action");
		long clubId = user.getClubId();

		switch (action) {
		case "create" -> {
			Map<String, String> form = new LinkedHashMap<>();
			form.put("eventName", WebUtil.field(request, "eventName"));
			form.put("details", WebUtil.field(request, "details"));
			form.put("venue", WebUtil.field(request, "venue"));
			form.put("equipmentId", WebUtil.field(request, "equipmentId"));
			form.put("start", WebUtil.field(request, "start"));
			form.put("end", WebUtil.field(request, "end"));

			Long equipmentId = WebUtil.id(request, "equipmentId");
			LocalDateTime start = WebUtil.dateTime(form.get("start"));
			LocalDateTime end = WebUtil.dateTime(form.get("end"));
			LocalDateTime now = LocalDateTime.now();

			String error = null;
			if (form.get("eventName").isEmpty() || form.get("eventName").length() > 150) {
				error = "Enter the event name (up to 150 characters).";
			} else if (form.get("details").length() > 500) {
				error = "Event details may have at most 500 characters.";
			} else if (form.get("venue").length() > 120) {
				error = "Venue may have at most 120 characters.";
			} else if (equipmentId == null) {
				error = "Select the equipment you need.";
			} else if (start == null || end == null) {
				error = "Choose both a start and an end date and time.";
			} else if (!end.isAfter(start)) {
				error = "The end time must be after the start time.";
			} else if (start.isBefore(now.minusMinutes(5))) {
				error = "The start time is in the past. Choose a future slot.";
			} else if (Duration.between(start, end).toDays() > 7) {
				error = "A single request can cover at most 7 days. Split longer events into several requests.";
			} else if (start.isAfter(now.plusYears(1))) {
				error = "Requests can be made up to one year ahead.";
			}

			if (error != null) {
				request.setAttribute("formError", error);
				showNewForm(request, response, form);
				return;
			}

			Result result = requestDao.create(clubId, user.getId(), equipmentId, form.get("eventName"),
					form.get("details"), form.get("venue"), start, end);
			if (!result.isOk()) {
				request.setAttribute("formError", result.getMessage());
				showNewForm(request, response, form);
				return;
			}
			flash(request, result);
		}
		case "switch" -> {
			Long id = WebUtil.id(request, "id");
			Long equipmentId = WebUtil.id(request, "equipmentId");
			if (id == null || equipmentId == null) {
				flash(request, "error", "Select the alternative asset you want.");
				redirect(request, response, id == null ? "/organizer/requests"
						: "/organizer/requests?action=switch&id=" + id);
				return;
			}
			Result result = requestDao.switchAsset(id, clubId, equipmentId);
			flash(request, result);
		}
		case "cancel" -> {
			Long id = WebUtil.id(request, "id");
			if (id == null) {
				response.sendError(HttpServletResponse.SC_BAD_REQUEST);
				return;
			}
			flash(request, requestDao.cancel(id, clubId));
		}
		default -> {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST);
			return;
		}
		}

		redirect(request, response, "/organizer/requests");
	}
}
