package com.controller;

import java.io.IOException;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.dao.UserDAO;
import com.model.AdminModel;
import com.model.User;
import com.utility.WebUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * POST /LoginController - checks the BCrypt password for the selected role,
 * rotates the session and sends each role to its own dashboard.
 */
@WebServlet("/LoginController")
public class LoginController extends HttpServlet {
	private static final long serialVersionUID = 1L;

	private static final SecureRandom RANDOM = new SecureRandom();

	/** After this many wrong passwords the account/IP pair is paused for a while. */
	private static final int MAX_FAILURES = 8;
	private static final long LOCK_WINDOW_MS = 5 * 60 * 1000L;
	private static final Map<String, long[]> FAILURES = new ConcurrentHashMap<>();

	public LoginController() {
		super();
	}

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
		response.sendRedirect(request.getContextPath() + "/index.jsp");
	}

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		request.setCharacterEncoding("UTF-8");

		String identifier = WebUtil.field(request, "username");
		String password = request.getParameter("password");
		String role = WebUtil.field(request, "role");
		if (!User.ORGANIZER.equals(role)) {
			role = User.COORDINATOR;
		}

		AdminModel form = new AdminModel();
		form.setUsername(identifier);
		form.setPassword(password);

		request.setAttribute("selectedRole", role);
		request.setAttribute("enteredName", identifier);

		String key = (role + "|" + identifier.toLowerCase() + "|" + request.getRemoteAddr());
		if (isLocked(key)) {
			request.setAttribute("errorMessage",
					"Too many failed attempts. Please wait a few minutes before trying again.");
			request.getRequestDispatcher("/index.jsp").forward(request, response);
			return;
		}

		User user;
		try {
			user = new UserDAO().authenticate(form.getUsername(), form.getPassword(), role);
		} catch (IllegalStateException e) {
			getServletContext().log("Login failed because the database is unavailable", e);
			request.setAttribute("loginUnavailable", true);
			request.getRequestDispatcher("/index.jsp").forward(request, response);
			return;
		}

		if (user == null) {
			recordFailure(key);
			request.setAttribute("loginFailed", true);
			request.getRequestDispatcher("/index.jsp").forward(request, response);
			return;
		}

		FAILURES.remove(key);

		// New session id after login (prevents session fixation).
		HttpSession old = request.getSession(false);
		if (old != null) {
			old.invalidate();
		}
		HttpSession session = request.getSession(true);
		session.setMaxInactiveInterval(30 * 60);

		byte[] token = new byte[32];
		RANDOM.nextBytes(token);

		session.setAttribute("authUser", user);
		session.setAttribute("userId", user.getId());
		session.setAttribute("fullName", user.getFullName());
		session.setAttribute("email", user.getEmail());
		session.setAttribute("role", user.getRole());
		session.setAttribute("clubId", user.getClubId());
		session.setAttribute("clubName", user.getClubName());
		session.setAttribute("csrfToken", HexFormat.of().formatHex(token));

		String target;
		if (user.isMustChangePassword()) {
			target = "/change-password";
		} else if (user.isCoordinator()) {
			target = "/admin/dashboard";
		} else {
			target = "/organizer/dashboard";
		}
		response.sendRedirect(request.getContextPath() + target);
	}

	private static boolean isLocked(String key) {
		long[] entry = FAILURES.get(key);
		if (entry == null) {
			return false;
		}
		if (System.currentTimeMillis() - entry[1] > LOCK_WINDOW_MS) {
			FAILURES.remove(key);
			return false;
		}
		return entry[0] >= MAX_FAILURES;
	}

	private static void recordFailure(String key) {
		if (FAILURES.size() > 5000) {
			long now = System.currentTimeMillis();
			FAILURES.values().removeIf(entry -> now - entry[1] > LOCK_WINDOW_MS);
		}
		FAILURES.merge(key, new long[] { 1, System.currentTimeMillis() }, (current, added) -> {
			long now = System.currentTimeMillis();
			long count = now - current[1] > LOCK_WINDOW_MS ? 1 : current[0] + 1;
			return new long[] { count, now };
		});
	}
}
