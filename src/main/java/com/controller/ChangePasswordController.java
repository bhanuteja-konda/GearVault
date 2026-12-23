package com.controller;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import com.dao.UserDAO;
import com.model.User;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** GET/POST /change-password - temporary-password flow and voluntary changes. */
@WebServlet("/change-password")
public class ChangePasswordController extends BaseServlet {
	private static final long serialVersionUID = 1L;

	private final UserDAO userDao = new UserDAO();

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		view(request, response, "change-password");
	}

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		User user = currentUser(request);
		if (user == null) {
			response.sendError(HttpServletResponse.SC_FORBIDDEN);
			return;
		}

		String current = request.getParameter("currentPassword");
		String next = request.getParameter("newPassword");
		String confirm = request.getParameter("confirmPassword");

		String error = null;
		if (current == null || current.isEmpty()) {
			error = "Enter your current password.";
		} else if (next == null || next.length() < 12) {
			error = "The new password must have at least 12 characters.";
		} else if (next.getBytes(StandardCharsets.UTF_8).length > 72) {
			error = "The new password may use at most 72 bytes (about 72 letters).";
		} else if (!next.equals(confirm)) {
			error = "The new password and its confirmation do not match.";
		} else if (next.equals(current)) {
			error = "Choose a password that is different from the current one.";
		} else if (!userDao.verifyPassword(user.getId(), current)) {
			error = "The current password is incorrect.";
		}

		if (error != null) {
			request.setAttribute("formError", error);
			view(request, response, "change-password");
			return;
		}

		userDao.updatePassword(user.getId(), next);
		user.setMustChangePassword(false);
		request.getSession().setAttribute("authUser", user);
		flash(request, "ok", "Password updated. Use the new password next time you sign in.");
		redirect(request, response, user.isCoordinator() ? "/admin/dashboard" : "/organizer/dashboard");
	}
}
