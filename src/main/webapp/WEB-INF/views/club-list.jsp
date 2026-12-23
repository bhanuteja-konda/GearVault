<%@ page language="java" contentType="text/html; charset=UTF-8"
	pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<c:set var="pageTitle" value="Clubs" />
<c:set var="navActive" value="clubs" />
<%@ include file="/WEB-INF/views/fragments/shell-start.jspf"%>

				<section class="dash-header glass-panel">
					<div>
						<p class="eyebrow-tag">Campus clubs</p>
						<h1 class="welcome-heading">Clubs</h1>
						<p class="page-note">Clubs own organizer accounts and booking
							history. Deactivating a club blocks its organizers from signing in.</p>
					</div>
					<div class="header-actions">
						<a href="${ctx}/admin/organizers?action=new" class="btn-blue-primary"
							data-loading-message="Opening organizer form...">+ Club &amp; Organizer</a> <a
							href="${ctx}/admin/clubs?action=new" class="btn-yellow-primary"
							data-loading-message="Opening club form...">+ Club only</a>
					</div>
				</section>

				<section class="queue-card glass-panel" data-queue="0" data-queue-noun="clubs">
					<div class="panel-head-row">
						<div>
							<h2 class="panel-title">All clubs</h2>
							<p class="panel-subtitle"><c:out value="${fn:length(clubs)}" /> registered</p>
						</div>
						<div class="filter-pills" role="group" aria-label="Filter clubs">
							<button type="button" class="filter-chip active" data-filter="ALL" aria-pressed="true">All</button>
							<button type="button" class="filter-chip" data-filter="ACTIVE" aria-pressed="false">Active</button>
							<button type="button" class="filter-chip" data-filter="INACTIVE" aria-pressed="false">Inactive</button>
						</div>
					</div>

					<c:choose>
						<c:when test="${empty clubs}">
							<div class="empty-state">
								<strong>No clubs yet</strong> Create a club together with its
								organizer account.
							</div>
						</c:when>
						<c:otherwise>
							<div class="table-wrap">
								<table class="vault-table">
									<thead>
										<tr>
											<th>Club</th>
											<th>Category</th>
											<th>Organizers</th>
											<th>Requests</th>
											<th>Status</th>
											<th>Actions</th>
										</tr>
									</thead>
									<tbody>
										<c:forEach var="club" items="${clubs}">
											<tr data-status="${club.active ? 'ACTIVE' : 'INACTIVE'}" data-search-item>
												<td class="cell-strong"><c:out value="${club.name}" /></td>
												<td><c:out value="${club.category}" /></td>
												<td><c:out value="${club.organizerCount}" /> <c:if
														test="${club.organizerCount == 0}">
														<c:url var="addOrgUrl" value="/admin/organizers">
															<c:param name="action" value="new" />
															<c:param name="club" value="${club.name}" />
														</c:url>
														<a class="link-inline" href="${addOrgUrl}">Add one</a>
													</c:if></td>
												<td><c:out value="${club.requestCount}" /></td>
												<td><span class="${club.active ? 'badge-good' : 'badge-neutral'}">${club.active ? 'Active' : 'Inactive'}</span></td>
												<td><div class="action-cell">
														<a class="btn-ghost btn-sm"
															href="${ctx}/admin/clubs?action=edit&amp;id=${club.id}"
															data-loading-message="Opening club form...">Edit</a>
														<c:choose>
															<c:when test="${club.active}">
																<button type="button" class="btn-maint"
																	data-confirm="Deactivate ${fn:escapeXml(club.name)}? Its organizers will no longer be able to sign in. Booking history is kept."
																	data-confirm-title="Deactivate club"
																	data-confirm-label="Deactivate" data-confirm-tone="warn"
																	data-post-url="${ctx}/admin/clubs"
																	data-post-action="deactivate" data-post-id="${club.id}">Deactivate</button>
															</c:when>
															<c:otherwise>
																<button type="button" class="btn-approve"
																	data-confirm="Activate ${fn:escapeXml(club.name)} again?"
																	data-confirm-title="Activate club" data-confirm-label="Activate"
																	data-post-url="${ctx}/admin/clubs"
																	data-post-action="activate" data-post-id="${club.id}">Activate</button>
															</c:otherwise>
														</c:choose>
													</div></td>
											</tr>
										</c:forEach>
									</tbody>
								</table>
							</div>
							<div class="empty-state" data-queue-empty hidden>No clubs match this filter.</div>
							<div class="queue-footer-bar" data-queue-footer>
								<span class="queue-count-label" data-queue-label></span>
							</div>
						</c:otherwise>
					</c:choose>
				</section>
<%@ include file="/WEB-INF/views/fragments/shell-end.jspf"%>
