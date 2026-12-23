package com.controller;

import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.util.List;

import com.dao.EquipmentDAO;
import com.model.Equipment;
import com.model.User;
import com.utility.Categories;
import com.utility.Result;
import com.utility.WebUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * /admin/equipment      - Coordinator inventory (add, update, maintenance, retire)
 * /organizer/equipment  - Organiser read-only browse with availability for a time slot
 */
@WebServlet({ "/admin/equipment", "/organizer/equipment" })
public class EquipmentController extends BaseServlet {
	private static final long serialVersionUID = 1L;

	private static final java.util.regex.Pattern ASSET_CODE = java.util.regex.Pattern
			.compile("[A-Z0-9]+(-[A-Z0-9]+)*");

	private final EquipmentDAO dao = new EquipmentDAO();

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		if (request.getServletPath().startsWith("/organizer")) {
			browse(request, response);
			return;
		}

		if (requireRole(request, response, User.COORDINATOR) == null) {
			return;
		}

		String action = WebUtil.field(request, "action");
		if ("new".equals(action)) {
			request.setAttribute("equipment", new Equipment());
			showForm(request, response);
			return;
		}
		if ("edit".equals(action)) {
			Long id = WebUtil.id(request, "id");
			Equipment equipment = id == null ? null : dao.findById(id);
			if (equipment == null) {
				flash(request, "error", "That equipment could not be found.");
				redirect(request, response, "/admin/equipment");
				return;
			}
			request.setAttribute("equipment", equipment);
			showForm(request, response);
			return;
		}

		List<Equipment> items = dao.findAll();
		int ready = 0;
		int maintenance = 0;
		int retired = 0;
		for (Equipment e : items) {
			if (!e.isActive()) {
				retired++;
			} else if (e.isInMaintenance()) {
				maintenance++;
			} else if (!e.isIssued()) {
				ready++;
			}
		}
		request.setAttribute("items", items);
		request.setAttribute("readyCount", ready);
		request.setAttribute("maintenanceCount", maintenance);
		request.setAttribute("retiredCount", retired);
		view(request, response, "equipment-list");
	}

	private void showForm(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		request.setAttribute("equipmentCategories", Categories.EQUIPMENT);
		view(request, response, "equipment-form");
	}

	/** Organiser view: every active asset with FREE / BOOKED / MAINTENANCE for the chosen slot. */
	private void browse(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		if (requireRole(request, response, User.ORGANIZER) == null) {
			return;
		}

		LocalDateTime start = WebUtil.dateTime(request.getParameter("start"));
		LocalDateTime end = WebUtil.dateTime(request.getParameter("end"));
		boolean slot = start != null && end != null && end.isAfter(start);
		if (!slot) {
			start = LocalDateTime.now();
			end = start.plusMinutes(1);
		}

		List<Equipment> items = dao.findAvailability(start, end);

		if ("json".equals(request.getParameter("format"))) {
			response.setContentType("application/json");
			response.setCharacterEncoding("UTF-8");
			PrintWriter out = response.getWriter();
			out.print("[");
			for (int i = 0; i < items.size(); i++) {
				Equipment e = items.get(i);
				out.print((i > 0 ? "," : "") + "{\"id\":" + e.getId() + ",\"code\":\""
						+ WebUtil.jsonEscape(e.getAssetCode()) + "\",\"state\":\"" + e.getSlotState() + "\"}");
			}
			out.print("]");
			return;
		}

		request.setAttribute("items", items);
		request.setAttribute("slotSelected", slot);
		request.setAttribute("slotStart", slot ? WebUtil.INPUT_FORMAT.format(start) : "");
		request.setAttribute("slotEnd", slot ? WebUtil.INPUT_FORMAT.format(end) : "");
		request.setAttribute("slotInvalid",
				!slot && (!WebUtil.field(request, "start").isEmpty() || !WebUtil.field(request, "end").isEmpty()));
		request.setAttribute("equipmentCategories", Categories.EQUIPMENT);
		view(request, response, "equipment-list");
	}

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		if (requireRole(request, response, User.COORDINATOR) == null) {
			return;
		}
		if (!request.getServletPath().startsWith("/admin")) {
			response.sendError(HttpServletResponse.SC_FORBIDDEN);
			return;
		}

		String action = WebUtil.field(request, "action");
		Result result;

		switch (action) {
		case "add", "update" -> {
			Long id = WebUtil.id(request, "id");
			String code = WebUtil.field(request, "assetCode").toUpperCase(java.util.Locale.ROOT);
			String name = WebUtil.field(request, "name");
			String category = WebUtil.field(request, "category");
			String description = WebUtil.field(request, "description");

			Equipment echo = new Equipment();
			echo.setId(id == null ? 0 : id);
			echo.setAssetCode(code);
			echo.setName(name);
			echo.setCategory(category);
			echo.setDescription(description);
			echo.setActive(true);
			echo.setStatus(Equipment.AVAILABLE);

			String error = null;
			if (code.length() < 2 || code.length() > 30 || !ASSET_CODE.matcher(code).matches()) {
				error = "Asset code must use capital letters, digits and hyphens, for example MIC-01.";
			} else if (name.isEmpty() || name.length() > 120) {
				error = "Enter an equipment name of up to 120 characters.";
			} else if (category.isEmpty() || category.length() > 60) {
				error = "Choose or type a category of up to 60 characters.";
			} else if (description.length() > 500) {
				error = "The description may have at most 500 characters.";
			} else if ("update".equals(action) && id == null) {
				response.sendError(HttpServletResponse.SC_BAD_REQUEST);
				return;
			}

			result = null;
			if (error == null) {
				result = "add".equals(action) ? dao.create(code, name, category, description)
						: dao.update(id, code, name, category, description);
				if (Result.ERROR.equals(result.getLevel())) {
					error = result.getMessage();
				}
			}
			if (error != null) {
				request.setAttribute("formError", error);
				request.setAttribute("equipment", echo);
				showForm(request, response);
				return;
			}
		}
		case "maintenance", "service" -> {
			Long id = WebUtil.id(request, "id");
			if (id == null) {
				response.sendError(HttpServletResponse.SC_BAD_REQUEST);
				return;
			}
			result = dao.setMaintenance(id, "maintenance".equals(action));
		}
		case "retire", "restore" -> {
			Long id = WebUtil.id(request, "id");
			if (id == null) {
				response.sendError(HttpServletResponse.SC_BAD_REQUEST);
				return;
			}
			result = dao.setActive(id, "restore".equals(action));
		}
		default -> {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST);
			return;
		}
		}

		flash(request, result);
		redirect(request, response, "/admin/equipment");
	}
}
