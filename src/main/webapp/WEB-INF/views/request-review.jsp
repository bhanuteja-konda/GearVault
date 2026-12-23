<%@ page language="java" contentType="text/html; charset=UTF-8"
	pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<c:set var="pageTitle" value="Club Requisitions" />
<c:set var="navActive" value="requests" />
<%@ include file="/WEB-INF/views/fragments/shell-start.jspf"%>

				<section class="dash-header glass-panel">
					<div>
						<p class="eyebrow-tag">Approval &amp; conflict detection</p>
						<h1 class="welcome-heading">Club Requisitions</h1>
						<p class="page-note">Approving checks the asset for overlapping
							approved bookings inside a locked database transaction.</p>
					</div>
				</section>

				<section class="queue-card glass-panel">
					<div class="panel-head-row">
						<div>
							<h2 class="panel-title">Requests</h2>
							<p class="panel-subtitle"><c:out value="${fn:length(requests)}" /> shown &mdash; open work first, soonest event first</p>
						</div>
						<div class="filter-pills" role="group" aria-label="Filter by status">
							<c:forEach var="f" items="${fn:split('ALL,PENDING,APPROVED,ISSUED,RETURNED,REJECTED,CANCELLED', ',')}">
								<a class="filter-chip ${statusFilter eq f ? 'active' : ''}"
									href="${ctx}/admin/requests${f eq 'ALL' ? '' : '?status='}${f eq 'ALL' ? '' : f}"
									data-loading-message="Filtering requests..."><c:out value="${fn:substring(f, 0, 1)}${fn:toLowerCase(fn:substring(f, 1, fn:length(f)))}" /></a>
							</c:forEach>
						</div>
					</div>

					<c:choose>
						<c:when test="${empty requests}">
							<div class="empty-state">
								<strong>Nothing here</strong> No requests match this filter.
							</div>
						</c:when>
						<c:otherwise>
							<div class="table-wrap">
								<table class="vault-table">
									<thead>
										<tr>
											<th>#</th>
											<th>Asset</th>
											<th>Event &amp; Club</th>
											<th>Time Slot</th>
											<th>Status</th>
											<th>Actions</th>
										</tr>
									</thead>
									<tbody>
										<c:forEach var="r" items="${requests}">
											<tr data-search-item class="${r.overdue ? 'row-alert' : ''}">
												<td class="cell-strong"><c:out value="${r.id}" /></td>
												<td class="hw-code"><c:out value="${r.assetCode}" /> <span
													class="cell-sub"><c:out value="${r.equipmentName}" /></span></td>
												<td style="min-width: 240px;"><span class="cell-strong"><c:out value="${r.eventName}" /></span>
													<span class="cell-sub"><c:out value="${r.clubName}" /> &bull; <c:out value="${r.organizerName}" /></span>

													<c:if test="${r.pending and not empty r.conflicts}">
														<div class="conflict-box" style="margin-top: 8px;">
															<strong>Overlap detected.</strong> <c:out value="${r.assetCode}" /> already has an approved booking:
															<c:forEach var="o" items="${r.conflicts}">
																<br>#<c:out value="${o.id}" /> <c:out value="${o.clubName}" /> &middot; <c:out value="${o.windowDisplay}" /> (<c:out value="${o.statusLabel}" />)
															</c:forEach>
															<c:choose>
																<c:when test="${not empty r.alternatives}">
																	<br>Free in this slot:
																	<div class="alt-chips">
																		<c:forEach var="a" items="${r.alternatives}">
																			<span class="alt-chip" title="${fn:escapeXml(a.name)}"><c:out value="${a.assetCode}" /></span>
																		</c:forEach>
																	</div>
																</c:when>
																<c:otherwise><br>No other asset is free in this slot.</c:otherwise>
															</c:choose>
														</div>
													</c:if>
													<c:if test="${r.pending and empty r.conflicts and (not r.equipmentActive or r.equipmentStatus eq 'MAINTENANCE')}">
														<div class="conflict-box" style="margin-top: 8px;"><strong>Unavailable.</strong> <c:out value="${r.assetCode}" /> is in maintenance or retired.</div>
													</c:if>
													<c:if test="${r.pending and r.conflictFlag}">
														<div class="conflict-box info" style="margin-top: 8px;"><strong>Waiting for the organizer</strong> to request another asset.<c:if test="${not empty r.coordinatorNote}"><br><c:out value="${r.coordinatorNote}" /></c:if></div>
													</c:if>
													<c:if test="${not r.pending and not empty r.coordinatorNote}">
														<span class="cell-sub">Note: <c:out value="${r.coordinatorNote}" /></span>
													</c:if>
												</td>
												<td><c:out value="${r.dateDisplay}" /> <span class="cell-sub"><c:out value="${r.timeDisplay}" /></span></td>
												<td><span class="${r.statusBadge}"><c:out value="${r.statusLabel}" /></span></td>
												<td><div class="action-cell">
														<c:choose>
															<c:when test="${r.pending}">
																<form method="post" action="${ctx}/admin/requests" class="inline-form"
																	data-loading-message="Checking availability and approving…">
																	<input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
																	<input type="hidden" name="action" value="approve">
																	<input type="hidden" name="id" value="${r.id}">
																	<input type="hidden" name="status" value="${statusFilter}">
																	<button type="submit" class="btn-approve">Approve</button>
																</form>
																<c:if test="${not r.conflictFlag}">
																	<button type="button" class="btn-maint"
																		data-confirm="Ask ${fn:escapeXml(r.organizerName)} to choose another asset instead of ${fn:escapeXml(r.assetCode)}?"
																		data-confirm-title="Request an alternative"
																		data-confirm-label="Ask organizer" data-confirm-tone="warn"
																		data-confirm-note="optional"
																		data-confirm-note-label="Message to the organizer"
																		data-confirm-note-placeholder="e.g. MIC-01 is booked 4-6 pm, please pick MIC-02"
																		data-post-url="${ctx}/admin/requests"
																		data-post-action="alternative" data-post-id="${r.id}"
																		data-post-status="${statusFilter}">Ask alternative</button>
																</c:if>
																<button type="button" class="btn-reject"
																	data-confirm="Reject request #${r.id} for ${fn:escapeXml(r.assetCode)} from ${fn:escapeXml(r.clubName)}?"
																	data-confirm-title="Reject request"
																	data-confirm-label="Reject request" data-confirm-tone="danger"
																	data-confirm-note="required"
																	data-confirm-note-label="Reason shown to the organizer"
																	data-post-url="${ctx}/admin/requests"
																	data-post-action="reject" data-post-id="${r.id}"
																	data-post-status="${statusFilter}">Reject</button>
															</c:when>
															<c:when test="${r.approved}">
																<form method="post" action="${ctx}/admin/requests/issue" class="inline-form"
																	data-loading-message="Recording the handover…">
																	<input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
																	<input type="hidden" name="id" value="${r.id}">
																	<input type="hidden" name="back" value="requests">
																	<button type="submit" class="btn-issue">Issue Gear</button>
																</form>
																<button type="button" class="btn-reject"
																	data-confirm="Withdraw the approval of request #${r.id}? The asset is released."
																	data-confirm-title="Withdraw approval"
																	data-confirm-label="Withdraw" data-confirm-tone="danger"
																	data-confirm-note="required"
																	data-confirm-note-label="Reason shown to the organizer"
																	data-post-url="${ctx}/admin/requests"
																	data-post-action="reject" data-post-id="${r.id}"
																	data-post-status="${statusFilter}">Withdraw</button>
															</c:when>
															<c:when test="${r.issuedNow}">
																<a class="btn-ghost btn-sm" href="${ctx}/admin/returns"
																	data-loading-message="Opening issue and return desk...">Return desk</a>
															</c:when>
															<c:otherwise><span class="cell-sub">&mdash;</span></c:otherwise>
														</c:choose>
													</div></td>
											</tr>
										</c:forEach>
									</tbody>
								</table>
							</div>
						</c:otherwise>
					</c:choose>
				</section>
<%@ include file="/WEB-INF/views/fragments/shell-end.jspf"%>
