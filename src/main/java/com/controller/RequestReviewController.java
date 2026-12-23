package com.controller;

import java.io.IOException;
import java.util.List;
import java.util.Set;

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
 * /admin/requests - request-review.jsp
 * Approve (with overlap detection), reject, or ask the organiser for an alternative asset.
 */
@WebServlet("/admin/requests")
public class RequestReviewController extends BaseServlet {
	private static final long serialVersionUID = 1L;

	private static final Set<String> FILTERS = Set.of("ALL", "PENDING", "APPROVED", "ISSUED", "RETURNED", "REJECTED",
			"CANCELLED");

	private final EquipmentRequestDAO dao = new EquipmentRequestDAO();

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		if (requireRole(request, response, User.COORDINATOR) == null) {
			return;
		}

		String status = WebUtil.field(request, "status").toUpperCase();
		if (!FILTERS.contains(status)) {
			status = "ALL";
		}

		List<EquipmentRequest> requests = dao.findForAdmin(status);
		request.setAttribute("requests", requests);
		request.setAttribute("statusFilter", status);
		view(request, response, "request-review");
	}

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		User user = requireRole(request, response, User.COORDINATOR);
		if (user == null) {
			return;
		}

		Long id = WebUtil.id(request, "id");
		if (id == null) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST);
			return;
		}

		String note = WebUtil.field(request, "note");
		if (note.length() > 500) {
			note = note.substring(0, 500);
		}

		Result result;
		switch (WebUtil.field(request, "action")) {
		case "approve" -> result = dao.approve(id, user.getId());
		case "reject" -> result = note.isEmpty()
				? Result.error("Add a short reason so the organizer knows why the request was rejected.")
				: dao.reject(id, user.getId(), note);
		case "alternative" -> result = dao.requestAlternative(id, user.getId(), note);
		default -> {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST);
			return;
		}
		}

		flash(request, result);

		if ("dashboard".equals(WebUtil.field(request, "back"))) {
			redirect(request, response, "/admin/dashboard");
			return;
		}

		String back = WebUtil.field(request, "status").toUpperCase();
		redirect(request, response,
				"/admin/requests" + (FILTERS.contains(back) && !back.equals("ALL") ? "?status=" + back : ""));
	}
}
