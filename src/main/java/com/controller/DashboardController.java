package com.controller;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.dao.DashboardDAO;
import com.dao.EquipmentDAO;
import com.dao.EquipmentRequestDAO;
import com.model.EquipmentRequest;
import com.model.User;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Role filter -> DashboardController: one servlet, one dashboard per role. */
@WebServlet({ "/admin", "/admin/", "/admin/dashboard", "/organizer", "/organizer/", "/organizer/dashboard" })
public class DashboardController extends BaseServlet {
	private static final long serialVersionUID = 1L;

	private final DashboardDAO dashboardDao = new DashboardDAO();
	private final EquipmentRequestDAO requestDao = new EquipmentRequestDAO();

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		User user = currentUser(request);
		if (user == null) {
			response.sendError(HttpServletResponse.SC_FORBIDDEN);
			return;
		}

		String path = request.getServletPath();
		boolean adminPath = path.startsWith("/admin");

		if (!path.endsWith("/dashboard")) {
			redirect(request, response, adminPath ? "/admin/dashboard" : "/organizer/dashboard");
			return;
		}

		if (adminPath) {
			if (requireRole(request, response, User.COORDINATOR) == null) {
				return;
			}
			request.setAttribute("stats", dashboardDao.adminStats());
			request.setAttribute("categories", dashboardDao.categoryStock());
			request.setAttribute("queue", requestDao.findForAdmin("ALL", 12));
			request.setAttribute("returns", requestDao.findIssued());
			view(request, response, "admin-dashboard");
			return;
		}

		if (requireRole(request, response, User.ORGANIZER) == null) {
			return;
		}
		long clubId = user.getClubId();
		List<EquipmentRequest> all = requestDao.findByClub(clubId);
		List<EquipmentRequest> upcoming = new ArrayList<>();
		LocalDateTime now = LocalDateTime.now();
		for (EquipmentRequest r : all) {
			if ((r.isApproved() || r.isIssuedNow()) && r.getEnd().isAfter(now)) {
				upcoming.add(r);
			}
		}
		upcoming.sort((a, b) -> a.getStart().compareTo(b.getStart()));

		List<EquipmentRequest> needsAction = new ArrayList<>();
		for (EquipmentRequest r : all) {
			if (r.isPending() && r.isConflictFlag()) {
				needsAction.add(r);
			}
		}

		request.setAttribute("stats", dashboardDao.clubStats(clubId));
		request.setAttribute("recent", all.size() > 6 ? all.subList(0, 6) : all);
		request.setAttribute("upcoming", upcoming.size() > 4 ? upcoming.subList(0, 4) : upcoming);
		request.setAttribute("needsAction", needsAction);
		request.setAttribute("freeCount", new EquipmentDAO().findBookable().size());
		view(request, response, "organizer-dashboard");
	}
}
