<%@ page language="java" contentType="text/html; charset=UTF-8"
	pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<c:set var="editing" value="${equipment.id > 0}" />
<c:set var="pageTitle" value="${editing ? 'Edit Equipment' : 'Add Equipment'}" />
<c:set var="navActive" value="equipment" />
<%@ include file="/WEB-INF/views/fragments/shell-start.jspf"%>

				<section class="dash-header glass-panel">
					<div>
						<p class="eyebrow-tag">Vault inventory</p>
						<h1 class="welcome-heading">${editing ? 'Edit equipment' : 'Add equipment'}</h1>
						<p class="page-note">Every physical item needs its own unique
							asset code such as MIC-01, MIC-02 or PRJ-01.</p>
					</div>
				</section>

				<section class="gv-form-card glass-panel">
					<c:if test="${not empty formError}">
						<p class="form-error" role="alert"><c:out value="${formError}" /></p>
					</c:if>
					<form method="post" action="${ctx}/admin/equipment"
						data-loading-message="Saving equipment…">
						<input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
						<input type="hidden" name="action" value="${editing ? 'update' : 'add'}">
						<c:if test="${editing}">
							<input type="hidden" name="id" value="${equipment.id}">
						</c:if>

						<div class="gv-form-grid">
							<div class="gv-field">
								<label class="glass-label" for="assetCode">Asset code</label> <input
									class="glass-input" id="assetCode" name="assetCode" maxlength="30"
									required pattern="[A-Za-z0-9]+(-[A-Za-z0-9]+)*"
									style="text-transform: uppercase;" placeholder="MIC-01"
									value="<c:out value='${equipment.assetCode}'/>">
								<span class="field-hint">Letters, digits and hyphens. Must be unique.</span>
							</div>
							<div class="gv-field">
								<label class="glass-label" for="name">Equipment name</label> <input
									class="glass-input" id="name" name="name" maxlength="120" required
									placeholder="Shure SM58 Wireless Microphone"
									value="<c:out value='${equipment.name}'/>">
							</div>
							<div class="gv-field">
								<label class="glass-label" for="category">Category</label> <input
									class="glass-input" id="category" name="category" maxlength="60"
									list="equipmentCategoryList" required placeholder="Microphones"
									value="<c:out value='${equipment.category}'/>">
								<datalist id="equipmentCategoryList">
									<c:forEach var="cat" items="${equipmentCategories}">
										<option value="<c:out value='${cat}'/>">
									</c:forEach>
								</datalist>
							</div>
							<div class="gv-field full">
								<label class="glass-label" for="description">Description (optional)</label>
								<textarea class="glass-input" id="description" name="description"
									maxlength="500" rows="3" data-counter="descCount"
									placeholder="Accessories, serial number, condition notes…"><c:out value="${equipment.description}" /></textarea>
								<div class="field-counter" id="descCount"></div>
							</div>
						</div>

						<div class="form-actions">
							<a href="${ctx}/admin/equipment" class="btn-ghost"
								data-loading-message="Back to inventory...">Cancel</a>
							<button type="submit" class="btn-yellow-primary">${editing ? 'Save changes' : 'Add to vault'}</button>
						</div>
					</form>
				</section>
<%@ include file="/WEB-INF/views/fragments/shell-end.jspf"%>
