<%@ page language="java" contentType="text/html; charset=UTF-8"
	pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<c:set var="switching" value="${not empty target}" />
<c:set var="pageTitle" value="${switching ? 'Request Alternative Asset' : 'New Equipment Request'}" />
<c:set var="navActive" value="${switching ? 'mine' : 'new'}" />
<%@ include file="/WEB-INF/views/fragments/shell-start.jspf"%>

<c:choose>
<c:when test="${switching}">
				<section class="dash-header glass-panel">
					<div>
						<p class="eyebrow-tag">Request #<c:out value="${target.id}" /></p>
						<h1 class="welcome-heading">Request an alternative asset</h1>
						<p class="page-note">Pick a free asset for the same time slot. The
							coordinator will review the revised request.</p>
					</div>
				</section>

				<section class="gv-form-card glass-panel">
					<c:if test="${target.conflictFlag and not empty target.coordinatorNote}">
						<div class="conflict-box"><strong>Coordinator note:</strong>
							<c:out value="${target.coordinatorNote}" /></div>
					</c:if>

					<div class="detail-grid" style="margin-bottom: 20px;">
						<div class="detail-item"><span class="k">Event</span><span class="v"><c:out value="${target.eventName}" /></span></div>
						<div class="detail-item"><span class="k">Current asset</span><span class="v"><c:out value="${target.assetCode}" /> &middot; <c:out value="${target.equipmentName}" /></span></div>
						<div class="detail-item"><span class="k">Time slot</span><span class="v"><c:out value="${target.windowDisplay}" /></span></div>
					</div>

					<c:choose>
						<c:when test="${empty alternatives}">
							<div class="empty-state">
								<strong>No free asset in this slot</strong> Nothing else is
								available at that time. Cancel the request or pick a different
								time with a new request.
							</div>
							<div class="form-actions">
								<a href="${ctx}/organizer/requests" class="btn-ghost"
									data-loading-message="Back to your requests...">Back</a>
							</div>
						</c:when>
						<c:otherwise>
							<form method="post" action="${ctx}/organizer/requests"
								data-loading-message="Updating your request…">
								<input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
								<input type="hidden" name="action" value="switch">
								<input type="hidden" name="id" value="${target.id}">
								<div class="gv-field">
									<label class="glass-label" for="equipmentId">Free assets in this slot</label>
									<select class="glass-input" id="equipmentId" name="equipmentId" required>
										<option value="">Choose an asset…</option>
										<c:forEach var="e" items="${alternatives}">
											<option value="${e.id}"><c:out value="${e.assetCode}" /> &middot; <c:out value="${e.name}" /> (<c:out value="${e.category}" />)</option>
										</c:forEach>
									</select>
									<span class="field-hint">Same-category assets are listed first.</span>
								</div>
								<div class="form-actions">
									<a href="${ctx}/organizer/requests" class="btn-ghost"
										data-loading-message="Back to your requests...">Cancel</a>
									<button type="submit" class="btn-yellow-primary">Switch asset</button>
								</div>
							</form>
						</c:otherwise>
					</c:choose>
				</section>
</c:when>

<c:otherwise>
				<section class="dash-header glass-panel">
					<div>
						<p class="eyebrow-tag"><c:out value="${sessionScope.clubName}" /></p>
						<h1 class="welcome-heading">New equipment request</h1>
						<p class="page-note">Describe the event, pick the asset and the
							time slot. The coordinator approves requests and checks for
							overlapping bookings.</p>
					</div>
				</section>

				<section class="gv-form-card glass-panel">
					<c:if test="${not empty formError}">
						<p class="form-error" role="alert"><c:out value="${formError}" /></p>
					</c:if>

					<c:choose>
						<c:when test="${empty bookable}">
							<div class="empty-state">
								<strong>No equipment can be booked right now</strong> Every
								asset is in maintenance or retired. Please check again later.
							</div>
						</c:when>
						<c:otherwise>
							<form method="post" action="${ctx}/organizer/requests"
								data-request-form data-availability-url="${ctx}/organizer/equipment"
								data-loading-message="Submitting your request…">
								<input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
								<input type="hidden" name="action" value="create">

								<div class="gv-form-grid">
									<div class="gv-field">
										<label class="glass-label" for="eventName">Event name</label> <input
											class="glass-input" id="eventName" name="eventName" maxlength="150"
											required placeholder="e.g. Open Mic Night"
											value="<c:out value='${form.eventName}'/>">
									</div>
									<div class="gv-field">
										<label class="glass-label" for="venue">Venue</label> <input
											class="glass-input" id="venue" name="venue" maxlength="120"
											placeholder="e.g. Main Auditorium"
											value="<c:out value='${form.venue}'/>">
									</div>

									<div class="gv-field full">
										<label class="glass-label" for="equipmentId">Equipment</label>
										<select class="glass-input" id="equipmentId" name="equipmentId" required>
											<option value="">Choose an asset…</option>
											<c:forEach var="e" items="${bookable}">
												<option value="${e.id}" ${form.equipmentId eq e.id ? 'selected' : ''}><c:out value="${e.assetCode}" /> &middot; <c:out value="${e.name}" /> (<c:out value="${e.category}" />)</option>
											</c:forEach>
										</select>
										<div class="availability-hint" id="availabilityHint" hidden></div>
									</div>

									<div class="gv-field">
										<label class="glass-label" for="start">Start</label> <input
											class="glass-input" type="datetime-local" id="start" name="start"
											required value="<c:out value='${form.start}'/>">
									</div>
									<div class="gv-field">
										<label class="glass-label" for="end">End</label> <input
											class="glass-input" type="datetime-local" id="end" name="end"
											required value="<c:out value='${form.end}'/>">
									</div>

									<div class="gv-field full">
										<label class="glass-label" for="details">Event details (optional)</label>
										<textarea class="glass-input" id="details" name="details"
											maxlength="500" rows="3" data-counter="detailsCount"
											placeholder="Audience size, set-up needs, pick-up person…"><c:out value="${form.details}" /></textarea>
										<div class="field-counter" id="detailsCount"></div>
									</div>
								</div>

								<div class="form-actions">
									<a href="${ctx}/organizer/requests" class="btn-ghost"
										data-loading-message="Back to your requests...">Cancel</a>
									<button type="submit" class="btn-yellow-primary">Submit request</button>
								</div>
							</form>
						</c:otherwise>
					</c:choose>
				</section>
</c:otherwise>
</c:choose>
<%@ include file="/WEB-INF/views/fragments/shell-end.jspf"%>
