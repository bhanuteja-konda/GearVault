package com.controller;

import java.io.IOException;

import com.dao.EquipmentRequestDAO;
import com.model.User;
import com.utility.WebUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** POST /admin/requests/issue - hands approved equipment over to the club. */
@WebServlet("/admin/requests/issue")
public class IssueController extends BaseServlet {
	private static final long serialVersionUID = 1L;

	private final EquipmentRequestDAO dao = new EquipmentRequestDAO();

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
		redirect(request, response, "/admin/returns");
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

		flash(request, dao.markIssued(id, user.getId(), WebUtil.field(request, "notes")));

		// Return to the page the button was on.
		String back = WebUtil.field(request, "back");
		redirect(request, response, "requests".equals(back) ? "/admin/requests"
				: "dashboard".equals(back) ? "/admin/dashboard" : "/admin/returns");
	}
}
