package com.controller;

import java.io.IOException;

import com.dao.ClubDAO;
import com.model.Club;
import com.model.User;
import com.utility.Categories;
import com.utility.Result;
import com.utility.WebUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** /admin/clubs - club-list.jsp and club-form.jsp. */
@WebServlet("/admin/clubs")
public class ClubController extends BaseServlet {
	private static final long serialVersionUID = 1L;

	private final ClubDAO dao = new ClubDAO();

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		if (requireRole(request, response, User.COORDINATOR) == null) {
			return;
		}

		String action = WebUtil.field(request, "action");
		if ("new".equals(action)) {
			request.setAttribute("club", new Club());
			request.setAttribute("clubCategories", Categories.CLUB);
			view(request, response, "club-form");
			return;
		}
		if ("edit".equals(action)) {
			Long id = WebUtil.id(request, "id");
			Club club = id == null ? null : dao.findById(id);
			if (club == null) {
				flash(request, "error", "That club could not be found.");
				redirect(request, response, "/admin/clubs");
				return;
			}
			request.setAttribute("club", club);
			request.setAttribute("clubCategories", Categories.CLUB);
			view(request, response, "club-form");
			return;
		}

		request.setAttribute("clubs", dao.findAll());
		view(request, response, "club-list");
	}

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		if (requireRole(request, response, User.COORDINATOR) == null) {
			return;
		}

		String action = WebUtil.field(request, "action");
		Result result;

		switch (action) {
		case "add", "update" -> {
			String name = WebUtil.field(request, "name");
			String category = WebUtil.field(request, "category");
			if (category.isEmpty()) {
				category = "General";
			}
			Long id = WebUtil.id(request, "id");

			Club echo = new Club();
			echo.setId(id == null ? 0 : id);
			echo.setName(name);
			echo.setCategory(category);

			String error = null;
			if (name.isEmpty() || name.length() > 100) {
				error = "Enter a club name of up to 100 characters.";
			} else if (category.length() > 60) {
				error = "The category may have at most 60 characters.";
			} else if ("update".equals(action) && id == null) {
				response.sendError(HttpServletResponse.SC_BAD_REQUEST);
				return;
			}
			if (error != null) {
				request.setAttribute("formError", error);
				request.setAttribute("club", echo);
				request.setAttribute("clubCategories", Categories.CLUB);
				view(request, response, "club-form");
				return;
			}

			result = "add".equals(action) ? dao.create(name, category) : dao.update(id, name, category);
			if (!result.isOk() && Result.ERROR.equals(result.getLevel())) {
				request.setAttribute("formError", result.getMessage());
				request.setAttribute("club", echo);
				request.setAttribute("clubCategories", Categories.CLUB);
				view(request, response, "club-form");
				return;
			}
		}
		case "deactivate", "activate" -> {
			Long id = WebUtil.id(request, "id");
			if (id == null) {
				response.sendError(HttpServletResponse.SC_BAD_REQUEST);
				return;
			}
			result = dao.setActive(id, "activate".equals(action));
		}
		default -> {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST);
			return;
		}
		}

		flash(request, result);
		redirect(request, response, "/admin/clubs");
	}
}
