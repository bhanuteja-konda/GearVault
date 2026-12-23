<%@ page language="java" contentType="text/html; charset=UTF-8"
	pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<c:set var="pageTitle" value="My Requests" />
<c:set var="navActive" value="mine" />
<%@ include file="/WEB-INF/views/fragments/shell-start.jspf"%>

				<section class="dash-header glass-panel">
					<div>
						<p class="eyebrow-tag"><c:out value="${sessionScope.clubName}" /></p>
						<h1 class="welcome-heading">My Requests</h1>
						<p class="page-note">Every equipment request made by your club and
							what happened to it.</p>
					</div>
					<div class="header-actions">
						<a href="${ctx}/organizer/requests?action=new" class="btn-yellow-primary"
							data-loading-message="Opening request form...">+ New Request</a>
					</div>
				</section>

				<section class="stack" data-queue="0" data-queue-noun="requests">
					<div class="filter-pills" role="group" aria-label="Filter requests">
						<button type="button" class="filter-chip active" data-filter="ALL" aria-pressed="true">All</button>
						<button type="button" class="filter-chip" data-filter="PENDING" aria-pressed="false">Pending</button>
						<button type="button" class="filter-chip" data-filter="APPROVED" aria-pressed="false">Approved</button>
						<button type="button" class="filter-chip" data-filter="ISSUED" aria-pressed="false">Issued</button>
						<button type="button" class="filter-chip" data-filter="RETURNED" aria-pressed="false">Returned</button>
						<button type="button" class="filter-chip" data-filter="REJECTED" aria-pressed="false">Rejected</button>
						<button type="button" class="filter-chip" data-filter="CANCELLED" aria-pressed="false">Cancelled</button>
					</div>

					<c:choose>
						<c:when test="${empty requests}">
							<div class="glass-panel empty-state">
								<strong>No requests yet</strong> Your club has not asked for any
								equipment. <a class="link-inline" href="${ctx}/organizer/requests?action=new">Create the first request</a>.
							</div>
						</c:when>
						<c:otherwise>
							<div class="req-list">
								<c:forEach var="r" items="${requests}">
									<article class="req-card glass-panel ${r.pending and r.conflictFlag ? 'needs-action' : ''}"
										data-status="${r.status}" data-search-item>
										<div class="req-head">
											<div>
												<div class="req-title"><c:out value="${r.eventName}" /></div>
												<div class="req-sub">Request #<c:out value="${r.id}" /> &bull; submitted <c:out value="${r.createdDisplay}" /></div>
											</div>
											<div class="req-badges">
												<c:if test="${r.pending and r.conflictFlag}"><span class="badge-danger">Action needed</span></c:if>
												<span class="${r.statusBadge}"><c:out value="${r.statusLabel}" /></span>
											</div>
										</div>

										<div class="detail-grid">
											<div class="detail-item"><span class="k">Asset</span><span class="v"><c:out value="${r.assetCode}" /> &middot; <c:out value="${r.equipmentName}" /></span></div>
											<div class="detail-item"><span class="k">Time slot</span><span class="v"><c:out value="${r.windowDisplay}" /></span></div>
											<c:if test="${not empty r.venue}">
												<div class="detail-item"><span class="k">Venue</span><span class="v"><c:out value="${r.venue}" /></span></div>
											</c:if>
											<c:if test="${r.issuedAt != null}">
												<div class="detail-item"><span class="k">Issued</span><span class="v"><c:out value="${r.issuedDisplay}" /></span></div>
											</c:if>
											<c:if test="${r.returnedAt != null}">
												<div class="detail-item"><span class="k">Returned</span><span class="v"><c:out value="${r.returnedDisplay}" /> (<c:out value="${fn:toLowerCase(r.returnCondition)}" />)</span></div>
											</c:if>
										</div>

										<c:if test="${not empty r.coordinatorNote}">
											<div class="conflict-box ${r.status eq 'REJECTED' ? '' : ''}"><strong>Coordinator:</strong> <c:out value="${r.coordinatorNote}" /></div>
										</c:if>

										<c:if test="${r.pending or r.cancellable}">
											<div class="req-actions">
												<c:if test="${r.pending}">
													<a class="${r.conflictFlag ? 'btn-issue' : 'btn-ghost'} btn-sm"
														href="${ctx}/organizer/requests?action=switch&amp;id=${r.id}"
														data-loading-message="Finding free assets...">Request alternative asset</a>
												</c:if>
												<c:if test="${r.cancellable}">
													<button type="button" class="btn-reject"
														data-confirm="Cancel request #${r.id} for ${fn:escapeXml(r.assetCode)}?"
														data-confirm-title="Cancel request"
														data-confirm-label="Cancel request" data-confirm-tone="danger"
														data-post-url="${ctx}/organizer/requests"
														data-post-action="cancel" data-post-id="${r.id}">Cancel request</button>
												</c:if>
											</div>
										</c:if>
									</article>
								</c:forEach>
							</div>
							<div class="glass-panel empty-state" data-queue-empty hidden>No requests match this filter.</div>
							<div class="queue-footer-bar" data-queue-footer>
								<span class="queue-count-label" data-queue-label></span>
							</div>
						</c:otherwise>
					</c:choose>
				</section>
<%@ include file="/WEB-INF/views/fragments/shell-end.jspf"%>
