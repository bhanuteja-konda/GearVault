<%@ page language="java" contentType="text/html; charset=UTF-8"
	pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt"%>
<c:set var="pageTitle" value="Command Dashboard" />
<c:set var="navActive" value="dashboard" />
<%@ include file="/WEB-INF/views/fragments/shell-start.jspf"%>

				<section id="overview" class="dash-header glass-panel">
					<div>
						<p class="eyebrow-tag">Campus AV &amp; Stage Command Center</p>
						<h1 class="welcome-heading">Equipment Operations &amp;
							Allocation</h1>
					</div>

					<div class="header-actions">
						<a href="${ctx}/admin/requests?status=PENDING" class="btn-blue-primary"
							data-loading-message="Opening review queue...">+ Review Queue</a> <a
							href="${ctx}/admin/equipment?action=new" class="btn-yellow-primary"
							data-loading-message="Opening equipment form...">+ Add Equipment</a>
					</div>
				</section>

				<section class="kpi-grid">
					<div class="kpi-card glass-panel">
						<div class="kpi-top">
							<span class="kpi-label">Total Vault Assets</span> <span
								class="kpi-trend"><c:out value="${stats.ready}" /> ready</span>
						</div>
						<div class="kpi-value" data-count="${stats.total}"><c:out value="${stats.total}" /></div>
						<span class="badge-ok">Active assets in the vault</span>
					</div>

					<div class="kpi-card glass-panel">
						<div class="kpi-top">
							<span class="kpi-label">Currently Issued</span> <span
								class="kpi-trend ${stats.overdue > 0 ? 'warn' : ''}"><c:choose>
									<c:when test="${stats.overdue > 0}">Overdue!</c:when>
									<c:otherwise>On schedule</c:otherwise>
								</c:choose></span>
						</div>
						<div class="kpi-value" data-count="${stats.issued}"><c:out value="${stats.issued}" /></div>
						<c:choose>
							<c:when test="${stats.overdue > 0}">
								<span class="badge-danger"><c:out value="${stats.overdue}" /> overdue return(s)</span>
							</c:when>
							<c:otherwise>
								<span class="badge-ok"><c:out value="${stats.approved}" /> approved, awaiting issue</span>
							</c:otherwise>
						</c:choose>
					</div>

					<div class="kpi-card glass-panel">
						<div class="kpi-top">
							<span class="kpi-label">Pending Approvals</span> <span
								class="kpi-trend ${stats.pending > 0 ? 'warn' : ''}"><c:choose>
									<c:when test="${stats.pending > 0}">Action needed</c:when>
									<c:otherwise>All clear</c:otherwise>
								</c:choose></span>
						</div>
						<div class="kpi-value" data-count="${stats.pending}" data-pad="true"><c:if test="${stats.pending < 10}">0</c:if><c:out value="${stats.pending}" /></div>
						<span class="badge-warn"><c:out value="${stats.urgent}" /> starting within 48 h</span>
					</div>

					<div class="kpi-card glass-panel">
						<div class="kpi-top">
							<span class="kpi-label">Maintenance Hold</span> <span
								class="kpi-trend"><fmt:formatNumber
									value="${stats.total > 0 ? (stats.total - stats.maintenance) * 100 / stats.total : 100}"
									maxFractionDigits="0" />% in service</span>
						</div>
						<div class="kpi-value" data-count="${stats.maintenance}" data-pad="true"><c:if test="${stats.maintenance < 10}">0</c:if><c:out value="${stats.maintenance}" /></div>
						<span class="badge-warn">Unavailable for booking</span>
					</div>
				</section>

				<section class="workspace-split-grid">

					<div id="requests" class="queue-card glass-panel" data-queue="5"
						data-queue-noun="requests">
						<div class="panel-head-row">
							<div>
								<h2 class="panel-title">Equipment Request Queue</h2>
								<p class="panel-subtitle">Approve, issue, or reject campus
									club gear requisitions</p>
							</div>
							<div class="filter-pills" role="group"
								aria-label="Filter request status">
								<button type="button" class="filter-chip active"
									data-filter="ALL" aria-pressed="true">All</button>
								<button type="button" class="filter-chip" data-filter="PENDING"
									aria-pressed="false">Pending</button>
								<button type="button" class="filter-chip" data-filter="APPROVED"
									aria-pressed="false">Approved</button>
							</div>
						</div>

						<c:choose>
							<c:when test="${empty queue}">
								<div class="empty-state">
									<strong>No requests yet</strong> Club requests will appear here
									as soon as organizers submit them.
								</div>
							</c:when>
							<c:otherwise>
								<div class="table-wrap">
									<table class="vault-table">
										<thead>
											<tr>
												<th>Asset ID</th>
												<th>Equipment</th>
												<th>Club / Organizer</th>
												<th>Event Window</th>
												<th>Status</th>
												<th>Actions</th>
											</tr>
										</thead>
										<tbody>
											<c:forEach var="r" items="${queue}">
												<tr data-status="${r.status}" data-search-item
													class="${r.overdue ? 'row-alert' : ''}">
													<td class="hw-code"><c:out value="${r.assetCode}" /></td>
													<td><c:out value="${r.equipmentName}" /> <span
														class="cell-sub"><c:out value="${r.eventName}" /></span></td>
													<td><c:out value="${r.clubName}" /> <span
														class="cell-sub"><c:out value="${r.organizerName}" /></span></td>
													<td><c:out value="${r.dateDisplay}" /> <span
														class="cell-sub"><c:out value="${r.timeDisplay}" /></span></td>
													<td><span class="${r.statusBadge}"><c:out
																value="${r.statusLabel}" /></span> <c:if
															test="${r.pending and not empty r.conflicts}">
															<span class="badge-danger" title="Overlaps an approved booking">Overlap</span>
														</c:if></td>
													<td><div class="action-cell">
															<c:choose>
																<c:when test="${r.pending}">
																	<form method="post" action="${ctx}/admin/requests"
																		class="inline-form"
																		data-loading-message="Checking availability and approving…">
																		<input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
																		<input type="hidden" name="action" value="approve">
																		<input type="hidden" name="id" value="${r.id}">
																		<input type="hidden" name="back" value="dashboard">
																		<button type="submit" class="btn-approve">Approve</button>
																	</form>
																	<button type="button" class="btn-reject"
																		data-confirm="Reject request #${r.id} for ${fn:escapeXml(r.assetCode)} from ${fn:escapeXml(r.clubName)}?"
																		data-confirm-title="Reject request"
																		data-confirm-label="Reject request"
																		data-confirm-tone="danger" data-confirm-note="required"
																		data-confirm-note-label="Reason shown to the organizer"
																		data-post-url="${ctx}/admin/requests"
																		data-post-action="reject" data-post-id="${r.id}"
																		data-post-back="dashboard">Reject</button>
																</c:when>
																<c:when test="${r.approved}">
																	<form method="post" action="${ctx}/admin/requests/issue"
																		class="inline-form"
																		data-loading-message="Recording the handover…">
																		<input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
																		<input type="hidden" name="id" value="${r.id}">
																		<input type="hidden" name="back" value="dashboard">
																		<button type="submit" class="btn-issue">Issue Gear</button>
																	</form>
																</c:when>
																<c:when test="${r.issuedNow}">
																	<a href="${ctx}/admin/returns" class="btn-ghost btn-sm"
																		data-loading-message="Opening issue and return desk...">Return desk</a>
																</c:when>
																<c:otherwise>
																	<span class="cell-sub">&mdash;</span>
																</c:otherwise>
															</c:choose>
														</div></td>
												</tr>
											</c:forEach>
										</tbody>
									</table>
								</div>
								<div class="empty-state" data-queue-empty hidden>No requests match this filter.</div>

								<div class="queue-footer-bar" data-queue-footer>
									<span class="queue-count-label" data-queue-label></span>
									<button type="button" class="queue-expand-btn"
										data-queue-toggle aria-expanded="false" hidden>
										<span data-queue-toggle-text>Show More</span> <span
											class="queue-chevron" aria-hidden="true">&#9662;</span>
									</button>
									<a href="${ctx}/admin/requests" class="link-inline"
										data-loading-message="Opening all requisitions...">Open full queue &rarr;</a>
								</div>
							</c:otherwise>
						</c:choose>
					</div>

					<div class="side-stack">
						<div id="inventory" class="glass-panel side-card">
							<div class="panel-head-row">
								<div>
									<h2 class="panel-title">Vault Stock Availability</h2>
									<p class="panel-subtitle">Ready-to-issue hardware by
										category</p>
								</div>
								<span class="hw-code"><c:out value="${stats.ready}" /> / <c:out
										value="${stats.total}" /> Free</span>
							</div>

							<c:choose>
								<c:when test="${empty categories}">
									<div class="empty-state">
										<strong>The vault is empty</strong> <a class="link-inline"
											href="${ctx}/admin/equipment?action=new">Add your first asset</a>
									</div>
								</c:when>
								<c:otherwise>
									<div class="capacity-list">
										<c:forEach var="cat" items="${categories}">
											<div class="capacity-item">
												<div class="capacity-meta">
													<span><c:out value="${cat.category}" /></span> <span><c:out
															value="${cat.ready}" /> / <c:out value="${cat.total}" /> Ready</span>
												</div>
												<div class="capacity-bar ${cat.low ? 'yellow' : ''}">
													<span style="width: ${cat.percent}%;"></span>
												</div>
											</div>
										</c:forEach>
									</div>
								</c:otherwise>
							</c:choose>
						</div>

						<div id="bookings" class="glass-panel side-card">
							<div class="panel-head-row">
								<div>
									<h2 class="panel-title">Scheduled Returns</h2>
									<p class="panel-subtitle">Issued gear, soonest due first</p>
								</div>
								<c:choose>
									<c:when test="${stats.overdue > 0}">
										<span class="badge-danger"><c:out value="${stats.overdue}" /> Overdue</span>
									</c:when>
									<c:otherwise>
										<span class="badge-ok"><c:out value="${stats.issued}" /> Out</span>
									</c:otherwise>
								</c:choose>
							</div>

							<c:choose>
								<c:when test="${empty returns}">
									<div class="empty-state">
										<strong>Nothing is out</strong> All issued equipment has been
										returned.
									</div>
								</c:when>
								<c:otherwise>
									<div class="return-list">
										<c:forEach var="r" items="${returns}" end="4">
											<div class="return-item">
												<div>
													<div class="return-title">
														<c:out value="${r.assetCode}" /> &middot;
														<c:out value="${r.equipmentName}" />
													</div>
													<div class="return-sub">
														<c:out value="${r.clubName}" /> &bull;
														<c:out value="${r.eventName}" />
													</div>
												</div>
												<span class="${r.overdue ? 'badge-danger' : 'badge-ok'}"><c:if
														test="${r.overdue}">Overdue &middot; </c:if>
												<c:out value="${r.dueDisplay}" /></span>
											</div>
										</c:forEach>
									</div>
									<p class="page-note">
										<a class="link-inline" href="${ctx}/admin/returns"
											data-loading-message="Opening issue and return desk...">Open the return desk &rarr;</a>
									</p>
								</c:otherwise>
							</c:choose>
						</div>
					</div>
				</section>
<%@ include file="/WEB-INF/views/fragments/shell-end.jspf"%>
