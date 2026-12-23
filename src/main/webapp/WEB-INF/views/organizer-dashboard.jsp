<%@ page language="java" contentType="text/html; charset=UTF-8"
	pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<c:set var="pageTitle" value="Club Dashboard" />
<c:set var="navActive" value="dashboard" />
<%@ include file="/WEB-INF/views/fragments/shell-start.jspf"%>

				<section class="dash-header glass-panel">
					<div>
						<p class="eyebrow-tag"><c:out value="${sessionScope.clubName}" /> &bull; Club Workspace</p>
						<h1 class="welcome-heading">Welcome, <c:out value="${sessionScope.fullName}" /></h1>
						<p class="page-note"><c:out value="${freeCount}" /> asset(s) can be booked right now.</p>
					</div>
					<div class="header-actions">
						<a href="${ctx}/organizer/equipment" class="btn-blue-primary"
							data-loading-message="Opening equipment...">Browse Equipment</a> <a
							href="${ctx}/organizer/requests?action=new" class="btn-yellow-primary"
							data-loading-message="Opening request form...">+ New Request</a>
					</div>
				</section>

				<section class="kpi-grid">
					<div class="kpi-card glass-panel">
						<div class="kpi-top"><span class="kpi-label">Pending Review</span></div>
						<div class="kpi-value" data-count="${stats.pending}"><c:out value="${stats.pending}" /></div>
						<span class="badge-warn">Waiting for the coordinator</span>
					</div>
					<div class="kpi-card glass-panel">
						<div class="kpi-top"><span class="kpi-label">Approved</span></div>
						<div class="kpi-value" data-count="${stats.approved}"><c:out value="${stats.approved}" /></div>
						<span class="badge-ok">Collect from the desk</span>
					</div>
					<div class="kpi-card glass-panel">
						<div class="kpi-top"><span class="kpi-label">With Your Club</span></div>
						<div class="kpi-value" data-count="${stats.issued}"><c:out value="${stats.issued}" /></div>
						<span class="badge-info">Return on time</span>
					</div>
					<div class="kpi-card glass-panel">
						<div class="kpi-top">
							<span class="kpi-label">Needs Your Action</span>
							<span class="kpi-trend ${stats.action > 0 ? 'warn' : ''}"><c:choose><c:when test="${stats.action > 0}">Switch asset</c:when><c:otherwise>All clear</c:otherwise></c:choose></span>
						</div>
						<div class="kpi-value" data-count="${stats.action}"><c:out value="${stats.action}" /></div>
						<span class="${stats.action > 0 ? 'badge-danger' : 'badge-good'}">Conflicts to resolve</span>
					</div>
				</section>

				<c:if test="${not empty needsAction}">
					<section class="glass-panel side-card">
						<div class="panel-head-row">
							<div>
								<h2 class="panel-title">Action needed: choose another asset</h2>
								<p class="panel-subtitle">The coordinator could not approve these as requested</p>
							</div>
						</div>
						<c:forEach var="r" items="${needsAction}">
							<div class="conflict-box">
								<strong>#<c:out value="${r.id}" /> <c:out value="${r.eventName}" /></strong>
								&mdash; <c:out value="${r.assetCode}" />, <c:out value="${r.windowDisplay}" /><br>
								<c:out value="${r.coordinatorNote}" /><br>
								<a class="link-inline" href="${ctx}/organizer/requests?action=switch&amp;id=${r.id}"
									data-loading-message="Finding free assets...">Request an alternative asset &rarr;</a>
							</div>
						</c:forEach>
					</section>
				</c:if>

				<section class="workspace-split-grid">
					<div class="queue-card glass-panel">
						<div class="panel-head-row">
							<div>
								<h2 class="panel-title">Recent Requests</h2>
								<p class="panel-subtitle">Your club's latest activity</p>
							</div>
							<a class="link-inline" href="${ctx}/organizer/requests"
								data-loading-message="Opening your requests...">View all &rarr;</a>
						</div>
						<c:choose>
							<c:when test="${empty recent}">
								<div class="empty-state">
									<strong>No requests yet</strong> Browse the equipment and
									request what you need for your next event.
								</div>
							</c:when>
							<c:otherwise>
								<div class="table-wrap">
									<table class="vault-table">
										<thead>
											<tr><th>Asset</th><th>Event</th><th>When</th><th>Status</th></tr>
										</thead>
										<tbody>
											<c:forEach var="r" items="${recent}">
												<tr data-search-item>
													<td class="hw-code"><c:out value="${r.assetCode}" /> <span class="cell-sub"><c:out value="${r.equipmentName}" /></span></td>
													<td><c:out value="${r.eventName}" /></td>
													<td><c:out value="${r.dateDisplay}" /> <span class="cell-sub"><c:out value="${r.timeDisplay}" /></span></td>
													<td><span class="${r.statusBadge}"><c:out value="${r.statusLabel}" /></span>
														<c:if test="${r.pending and r.conflictFlag}"><span class="badge-danger">Action</span></c:if></td>
												</tr>
											</c:forEach>
										</tbody>
									</table>
								</div>
							</c:otherwise>
						</c:choose>
					</div>

					<div class="side-stack">
						<div class="glass-panel side-card">
							<div class="panel-head-row">
								<div>
									<h2 class="panel-title">Upcoming Bookings</h2>
									<p class="panel-subtitle">Approved or issued to your club</p>
								</div>
							</div>
							<c:choose>
								<c:when test="${empty upcoming}">
									<div class="empty-state"><strong>Nothing booked</strong> Approved requests show here.</div>
								</c:when>
								<c:otherwise>
									<div class="return-list">
										<c:forEach var="r" items="${upcoming}">
											<div class="return-item">
												<div>
													<div class="return-title"><c:out value="${r.assetCode}" /> &middot; <c:out value="${r.eventName}" /></div>
													<div class="return-sub"><c:out value="${r.windowDisplay}" /></div>
												</div>
												<span class="${r.statusBadge}"><c:out value="${r.statusLabel}" /></span>
											</div>
										</c:forEach>
									</div>
								</c:otherwise>
							</c:choose>
						</div>
					</div>
				</section>
<%@ include file="/WEB-INF/views/fragments/shell-end.jspf"%>
