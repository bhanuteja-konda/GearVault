package com.filter;

import java.io.IOException;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;

import com.dao.DashboardDAO;
import com.dao.UserDAO;
import com.model.User;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Server-side gatekeeper for every protected route.
 *
 *  - no session / inactive account  -> back to the login page
 *  - /admin/**     only for COORDINATOR, /organizer/** only for ORGANIZER (otherwise 403)
 *  - temporary password still active -> forced to /change-password
 *  - every POST must carry the session's CSRF token
 *  - protected pages are never cached (back button after logout shows nothing)
 */
@WebFilter(filterName = "AuthFilter", urlPatterns = { "/admin", "/admin/*", "/organizer", "/organizer/*",
		"/change-password" })
public class AuthFilter implements Filter {

	@Override
	public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
			throws IOException, ServletException {

		HttpServletRequest request = (HttpServletRequest) req;
		HttpServletResponse response = (HttpServletResponse) res;

		response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
		response.setHeader("Pragma", "no-cache");
		response.setDateHeader("Expires", 0);

		String context = request.getContextPath();
		String path = request.getRequestURI().substring(context.length());

		HttpSession session = request.getSession(false);
		User user = session == null ? null : (User) session.getAttribute("authUser");
		if (user == null) {
			response.sendRedirect(context + "/index.jsp?reason=signin");
			return;
		}

		try {
			if (!new UserDAO().isActive(user.getId())) {
				session.invalidate();
				response.sendRedirect(context + "/index.jsp?reason=inactive");
				return;
			}
		} catch (IllegalStateException e) {
			response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
			return;
		}

		boolean adminArea = path.equals("/admin") || path.startsWith("/admin/");
		boolean organizerArea = path.equals("/organizer") || path.startsWith("/organizer/");
		if ((adminArea && !user.isCoordinator()) || (organizerArea && !user.isOrganizer())) {
			response.sendError(HttpServletResponse.SC_FORBIDDEN);
			return;
		}

		if (user.isMustChangePassword() && !path.equals("/change-password")) {
			response.sendRedirect(context + "/change-password");
			return;
		}

		if ("POST".equalsIgnoreCase(request.getMethod())) {
			request.setCharacterEncoding("UTF-8");
			Object expected = session.getAttribute("csrfToken");
			String actual = request.getParameter("csrfToken");
			if (expected == null || actual == null || !MessageDigest.isEqual(
					expected.toString().getBytes(StandardCharsets.UTF_8), actual.getBytes(StandardCharsets.UTF_8))) {
				response.sendError(HttpServletResponse.SC_FORBIDDEN);
				return;
			}
		} else if ("GET".equalsIgnoreCase(request.getMethod()) && !user.isMustChangePassword()) {
			try {
				DashboardDAO dao = new DashboardDAO();
				if (user.isCoordinator()) {
					request.setAttribute("nav", dao.adminNavCounts());
				} else if (user.getClubId() != null) {
					request.setAttribute("navAction", dao.organizerActionCount(user.getClubId()));
				}
			} catch (IllegalStateException e) {
				// The page itself reports database problems; the menu just shows no badges.
			}
		}

		chain.doFilter(request, response);
	}
}
