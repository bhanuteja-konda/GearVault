package com.controller;

import java.io.IOException;

import com.dao.EquipmentRequestDAO;
import com.model.User;
import com.utility.WebUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** /admin/returns - return-form.jsp: the issue and return desk. */
@WebServlet("/admin/returns")
public class ReturnController extends BaseServlet {
	private static final long serialVersionUID = 1L;

	private final EquipmentRequestDAO dao = new EquipmentRequestDAO();

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		if (requireRole(request, response, User.COORDINATOR) == null) {
			return;
		}

		request.setAttribute("awaitingIssue", dao.findAwaitingIssue());
		request.setAttribute("issued", dao.findIssued());
		request.setAttribute("recentReturns", dao.findRecentReturns(8));
		view(request, response, "return-form");
	}

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		User user = requireRole(request, response, User.COORDINATOR);
		if (user == null) {
			return;
		}

		Long id = WebUtil.id(request, "id");
		if (id == null || !"return".equals(WebUtil.field(request, "action"))) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST);
			return;
		}

		flash(request, dao.recordReturn(id, user.getId(), WebUtil.field(request, "condition"),
				WebUtil.field(request, "notes")));
		redirect(request, response, "/admin/returns");
	}
}
