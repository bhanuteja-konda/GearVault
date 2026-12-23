<%@ page language="java" contentType="text/html; charset=UTF-8"
	pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<c:set var="pageTitle" value="Club Organizers" />
<c:set var="navActive" value="organizers" />
<%@ include file="/WEB-INF/views/fragments/shell-start.jspf"%>

				<section class="dash-header glass-panel">
					<div>
						<p class="eyebrow-tag">Access management</p>
						<h1 class="welcome-heading">Club Organizers</h1>
						<p class="page-note">Organizers sign in with the credentials you
							create here. Deactivated or deleted accounts never lose booking
							history.</p>
					</div>
					<div class="header-actions">
						<a href="${ctx}/admin/organizers?action=new" class="btn-yellow-primary"
							data-loading-message="Opening organizer form...">+ Add Club Organizer</a>
					</div>
				</section>

				<section class="queue-card glass-panel" data-queue="0" data-queue-noun="accounts">
					<div class="panel-head-row">
						<div>
							<h2 class="panel-title">Organizer accounts</h2>
							<p class="panel-subtitle">One row per organizer, grouped by club</p>
						</div>
						<div class="filter-pills" role="group" aria-label="Filter organizers">
							<button type="button" class="filter-chip active" data-filter="ALL" aria-pressed="true">All</button>
							<button type="button" class="filter-chip" data-filter="ACTIVE" aria-pressed="false">Active</button>
							<button type="button" class="filter-chip" data-filter="INACTIVE" aria-pressed="false">Inactive</button>
						</div>
					</div>

					<c:choose>
						<c:when test="${empty rows}">
							<div class="empty-state">
								<strong>No clubs or organizers yet</strong> Use “Add Club
								Organizer” to create the first one.
							</div>
						</c:when>
						<c:otherwise>
							<div class="table-wrap">
								<table class="vault-table">
									<thead>
										<tr>
											<th>Club</th>
											<th>Organizer</th>
											<th>Email</th>
											<th>Status</th>
											<th>Actions</th>
										</tr>
									</thead>
									<tbody>
										<c:forEach var="row" items="${rows}">
											<tr data-status="${row.organizerId == null ? 'NONE' : (row.active ? 'ACTIVE' : 'INACTIVE')}"
												data-search-item>
												<td class="cell-strong"><c:out value="${row.clubName}" /></td>
												<c:choose>
													<c:when test="${row.organizerId == null}">
														<td colspan="3"><span class="cell-sub">No organizer yet.</span>
															<c:url var="addOrgUrl" value="/admin/organizers">
																<c:param name="action" value="new" />
																<c:param name="club" value="${row.clubName}" />
															</c:url>
															<a class="link-inline" href="${addOrgUrl}">Add organizer</a></td>
														<td></td>
													</c:when>
													<c:otherwise>
														<td><c:out value="${row.organizerName}" /></td>
														<td><c:out value="${row.organizerEmail}" /></td>
														<td><span class="${row.active ? 'badge-good' : 'badge-neutral'}">${row.active ? 'Active' : 'Inactive'}</span></td>
														<td><div class="action-cell">
																<button type="button" class="btn-ghost btn-sm"
																	data-confirm="Set a new temporary password for ${fn:escapeXml(row.organizerName)}. They must change it at the next sign-in."
																	data-confirm-title="Reset password"
																	data-confirm-label="Set password"
																	data-confirm-password="true"
																	data-post-url="${ctx}/admin/organizers"
																	data-post-action="reset"
																	data-post-organizer-id="${row.organizerId}">Reset password</button>
																<c:choose>
																	<c:when test="${row.active}">
																		<button type="button" class="btn-maint"
																			data-confirm="Deactivate ${fn:escapeXml(row.organizerName)}? They will not be able to sign in. Booking history is kept."
																			data-confirm-title="Deactivate organizer"
																			data-confirm-label="Deactivate" data-confirm-tone="warn"
																			data-post-url="${ctx}/admin/organizers"
																			data-post-action="deactivate"
																			data-post-organizer-id="${row.organizerId}">Deactivate</button>
																	</c:when>
																	<c:otherwise>
																		<button type="button" class="btn-approve"
																			data-confirm="Re-activate ${fn:escapeXml(row.organizerName)}?"
																			data-confirm-title="Activate organizer"
																			data-confirm-label="Activate"
																			data-post-url="${ctx}/admin/organizers"
																			data-post-action="activate"
																			data-post-organizer-id="${row.organizerId}">Activate</button>
																	</c:otherwise>
																</c:choose>
																<button type="button" class="btn-reject"
																	data-confirm="Delete ${fn:escapeXml(row.organizerName)}? Only accounts without booking history can be deleted; otherwise deactivate them."
																	data-confirm-title="Delete organizer"
																	data-confirm-label="Delete" data-confirm-tone="danger"
																	data-post-url="${ctx}/admin/organizers"
																	data-post-action="delete"
																	data-post-organizer-id="${row.organizerId}">Delete</button>
															</div></td>
													</c:otherwise>
												</c:choose>
											</tr>
										</c:forEach>
									</tbody>
								</table>
							</div>
							<div class="empty-state" data-queue-empty hidden>No accounts match this filter.</div>
							<div class="queue-footer-bar" data-queue-footer>
								<span class="queue-count-label" data-queue-label></span>
							</div>
						</c:otherwise>
					</c:choose>
				</section>
<%@ include file="/WEB-INF/views/fragments/shell-end.jspf"%>
