package com.controller;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

import com.dao.ClubDAO;
import com.dao.ClubOrganizerDAO;
import com.model.User;
import com.utility.Result;
import com.utility.WebUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * /admin/organizers - organizer-list.jsp and organizer-form.jsp.
 * The form creates the club and its organiser account in one step.
 */
@WebServlet("/admin/organizers")
public class OrganizerController extends BaseServlet {
	private static final long serialVersionUID = 1L;
	private static final String PAGE = "/admin/organizers";

	private final ClubOrganizerDAO dao = new ClubOrganizerDAO();

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		if (requireRole(request, response, User.COORDINATOR) == null) {
			return;
		}

		if ("new".equals(WebUtil.field(request, "action"))) {
			showForm(request, response);
			return;
		}

		request.setAttribute("rows", dao.findAll());
		view(request, response, "organizer-list");
	}

	private void showForm(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		request.setAttribute("clubs", new ClubDAO().findAll());
		if (request.getAttribute("form") == null) {
			request.setAttribute("form", java.util.Map.of("clubName", WebUtil.field(request, "club"),
					"organizerName", "", "email", ""));
		}
		view(request, response, "organizer-form");
	}

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		if (requireRole(request, response, User.COORDINATOR) == null) {
			return;
		}

		String action = WebUtil.field(request, "action");
		Result result;

		if ("add".equals(action)) {
			String clubName = WebUtil.field(request, "clubName");
			String organizerName = WebUtil.field(request, "organizerName");
			String email = WebUtil.field(request, "email").toLowerCase(Locale.ROOT);
			String password = request.getParameter("password");

			String error = null;
			if (clubName.isEmpty() || clubName.length() > 100 || organizerName.isEmpty()
					|| organizerName.length() > 100 || email.length() > 254
					|| !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
				error = "Enter a valid club name, organizer name, and email.";
			} else if (!passwordAcceptable(password)) {
				error = "Use an initial password of at least 12 characters and at most 72 UTF-8 bytes.";
			}

			if (error == null) {
				result = dao.create(clubName, organizerName, email, password);
				if (result.isOk()) {
					flash(request, result);
					redirect(request, response, PAGE);
					return;
				}
				error = result.getMessage();
			}

			request.setAttribute("formError", error);
			request.setAttribute("form",
					java.util.Map.of("clubName", clubName, "organizerName", organizerName, "email", email));
			showForm(request, response);
			return;
		}

		Long organizerId = WebUtil.id(request, "organizerId");
		if (organizerId == null) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST);
			return;
		}

		switch (action) {
		case "deactivate" -> result = dao.deactivate(organizerId);
		case "activate" -> result = dao.activate(organizerId);
		case "delete" -> result = dao.delete(organizerId);
		case "reset" -> {
			String password = request.getParameter("password");
			result = passwordAcceptable(password) ? dao.resetPassword(organizerId, password)
					: Result.error("Use a temporary password of at least 12 characters and at most 72 UTF-8 bytes.");
		}
		default -> {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST);
			return;
		}
		}

		flash(request, result);
		redirect(request, response, PAGE);
	}

	private static boolean passwordAcceptable(String password) {
		return password != null && !password.isBlank() && password.length() >= 12
				&& password.getBytes(StandardCharsets.UTF_8).length <= 72;
	}
}
