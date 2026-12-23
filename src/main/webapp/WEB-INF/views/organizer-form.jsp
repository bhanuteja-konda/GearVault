<%@ page language="java" contentType="text/html; charset=UTF-8"
	pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<c:set var="pageTitle" value="New Club Organizer" />
<c:set var="navActive" value="organizers" />
<%@ include file="/WEB-INF/views/fragments/shell-start.jspf"%>

				<section class="dash-header glass-panel">
					<div>
						<p class="eyebrow-tag">Access management</p>
						<h1 class="welcome-heading">Add a Club Organizer</h1>
						<p class="page-note">One form creates the club (if it is new) and
							its organizer login. Type an existing club name to add another
							organizer to it.</p>
					</div>
				</section>

				<section class="gv-form-card glass-panel">
					<c:if test="${not empty formError}">
						<p class="form-error" role="alert"><c:out value="${formError}" /></p>
					</c:if>
					<form method="post" action="${ctx}/admin/organizers"
						data-loading-message="Creating the organizer account…">
						<input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
						<input type="hidden" name="action" value="add">

						<div class="gv-form-grid">
							<div class="gv-field">
								<label class="glass-label" for="clubName">Club name</label> <input
									class="glass-input" id="clubName" name="clubName" maxlength="100"
									list="clubNameList" required placeholder="e.g. LEO"
									value="<c:out value='${form.clubName}'/>">
								<datalist id="clubNameList">
									<c:forEach var="club" items="${clubs}">
										<option value="<c:out value='${club.name}'/>">
									</c:forEach>
								</datalist>
							</div>
							<div class="gv-field">
								<label class="glass-label" for="organizerName">Organizer name</label>
								<input class="glass-input" id="organizerName" name="organizerName"
									maxlength="100" required placeholder="Full name"
									value="<c:out value='${form.organizerName}'/>">
							</div>
							<div class="gv-field">
								<label class="glass-label" for="email">Email</label> <input
									class="glass-input" type="email" id="email" name="email"
									maxlength="254" required placeholder="organizer@university.edu"
									autocomplete="off" value="<c:out value='${form.email}'/>">
							</div>
							<div class="gv-field">
								<label class="glass-label" for="password">Temporary password</label>
								<div class="password-wrap">
									<input class="glass-input" type="password" id="password"
										name="password" minlength="12" maxlength="72" required
										autocomplete="new-password" placeholder="At least 12 characters">
									<button type="button" class="password-toggle"
										data-toggle-password="password" hidden>Show</button>
								</div>
								<span class="field-hint">Share it with the organizer securely.
									They must replace it at the first sign-in.</span>
							</div>
						</div>

						<div class="form-actions">
							<a href="${ctx}/admin/organizers" class="btn-ghost"
								data-loading-message="Back to organizers...">Cancel</a>
							<button type="submit" class="btn-yellow-primary">Create organizer</button>
						</div>
					</form>
				</section>
<%@ include file="/WEB-INF/views/fragments/shell-end.jspf"%>
