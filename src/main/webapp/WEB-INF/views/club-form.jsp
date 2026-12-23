<%@ page language="java" contentType="text/html; charset=UTF-8"
	pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<c:set var="editing" value="${club.id > 0}" />
<c:set var="pageTitle" value="${editing ? 'Edit Club' : 'New Club'}" />
<c:set var="navActive" value="clubs" />
<%@ include file="/WEB-INF/views/fragments/shell-start.jspf"%>

				<section class="dash-header glass-panel">
					<div>
						<p class="eyebrow-tag">Clubs</p>
						<h1 class="welcome-heading">${editing ? 'Edit club' : 'Add a club'}</h1>
						<p class="page-note">To create a club together with its organizer
							login in one step, use <a class="link-inline"
								href="${ctx}/admin/organizers?action=new">Club &amp; Organizer</a>.</p>
					</div>
				</section>

				<section class="gv-form-card glass-panel">
					<c:if test="${not empty formError}">
						<p class="form-error" role="alert"><c:out value="${formError}" /></p>
					</c:if>
					<form method="post" action="${ctx}/admin/clubs"
						data-loading-message="Saving club…">
						<input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
						<input type="hidden" name="action" value="${editing ? 'update' : 'add'}">
						<c:if test="${editing}">
							<input type="hidden" name="id" value="${club.id}">
						</c:if>

						<div class="gv-form-grid">
							<div class="gv-field">
								<label class="glass-label" for="name">Club name</label> <input
									class="glass-input" id="name" name="name" maxlength="100" required
									value="<c:out value='${club.name}'/>" placeholder="e.g. Dhwani">
							</div>
							<div class="gv-field">
								<label class="glass-label" for="category">Category</label> <input
									class="glass-input" id="category" name="category" maxlength="60"
									list="clubCategoryList"
									value="<c:out value='${club.category}'/>" placeholder="e.g. Music">
								<datalist id="clubCategoryList">
									<c:forEach var="cat" items="${clubCategories}">
										<option value="<c:out value='${cat}'/>">
									</c:forEach>
								</datalist>
							</div>
						</div>

						<div class="form-actions">
							<a href="${ctx}/admin/clubs" class="btn-ghost"
								data-loading-message="Back to clubs...">Cancel</a>
							<button type="submit" class="btn-yellow-primary">${editing ? 'Save changes' : 'Create club'}</button>
						</div>
					</form>
				</section>
<%@ include file="/WEB-INF/views/fragments/shell-end.jspf"%>
