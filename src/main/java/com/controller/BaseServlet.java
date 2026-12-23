package com.controller;

import java.io.IOException;

import com.model.User;
import com.utility.Result;
import com.utility.WebUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/** Helpers shared by all protected controllers. */
public abstract class BaseServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;

	/** Signed-in user stored by LoginController, or null. */
	protected User currentUser(HttpServletRequest request) {
		HttpSession session = request.getSession(false);
		return session == null ? null : (User) session.getAttribute("authUser");
	}

	/** Forwards to /WEB-INF/views/{name}.jsp (views are not reachable directly). */
	protected void view(HttpServletRequest request, HttpServletResponse response, String name)
			throws ServletException, IOException {
		request.getRequestDispatcher("/WEB-INF/views/" + name + ".jsp").forward(request, response);
	}

	protected void redirect(HttpServletRequest request, HttpServletResponse response, String path)
			throws IOException {
		response.sendRedirect(request.getContextPath() + path);
	}

	protected void flash(HttpServletRequest request, Result result) {
		WebUtil.flash(request.getSession(), result);
	}

	protected void flash(HttpServletRequest request, String level, String message) {
		WebUtil.flash(request.getSession(), level, message);
	}

	/** The filter guarantees a user; this is a second line of defence. */
	protected User requireRole(HttpServletRequest request, HttpServletResponse response, String role)
			throws IOException {
		User user = currentUser(request);
		if (user == null || !role.equals(user.getRole())) {
			response.sendError(HttpServletResponse.SC_FORBIDDEN);
			return null;
		}
		return user;
	}
}
