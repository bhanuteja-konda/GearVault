<%@ page language="java" contentType="text/html; charset=UTF-8"
	pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<c:set var="pageTitle" value="${sessionScope.role eq 'COORDINATOR' ? 'Equipment Inventory' : 'Browse Equipment'}" />
<c:set var="navActive" value="${sessionScope.role eq 'COORDINATOR' ? 'equipment' : 'browse'}" />
<%@ include file="/WEB-INF/views/fragments/shell-start.jspf"%>

<c:choose>
<%-- ===================== COORDINATOR: inventory ===================== --%>
<c:when test="${isAdmin}">
				<section class="dash-header glass-panel">
					<div>
						<p class="eyebrow-tag">Vault inventory</p>
						<h1 class="welcome-heading">Equipment Inventory</h1>
						<div class="summary-strip" style="margin-top: 10px;">
							<span class="summary-pill"><b><c:out value="${readyCount}" /></b>ready</span>
							<span class="summary-pill"><b><c:out value="${maintenanceCount}" /></b>in maintenance</span>
							<span class="summary-pill"><b><c:out value="${retiredCount}" /></b>retired</span>
						</div>
					</div>
					<div class="header-actions">
						<a href="${ctx}/admin/equipment?action=new" class="btn-yellow-primary"
							data-loading-message="Opening equipment form...">+ Add Equipment</a>
					</div>
				</section>

				<section class="queue-card glass-panel" data-queue="0" data-queue-noun="assets">
					<div class="panel-head-row">
						<div>
							<h2 class="panel-title">All assets</h2>
							<p class="panel-subtitle">Every physical item has a unique asset code</p>
						</div>
						<div class="filter-pills" role="group" aria-label="Filter assets">
							<button type="button" class="filter-chip active" data-filter="ALL" aria-pressed="true">All</button>
							<button type="button" class="filter-chip" data-filter="AVAILABLE" aria-pressed="false">Available</button>
							<button type="button" class="filter-chip" data-filter="ISSUED" aria-pressed="false">Issued</button>
							<button type="button" class="filter-chip" data-filter="MAINTENANCE" aria-pressed="false">Maintenance</button>
							<button type="button" class="filter-chip" data-filter="RETIRED" aria-pressed="false">Retired</button>
						</div>
					</div>

					<c:choose>
						<c:when test="${empty items}">
							<div class="empty-state">
								<strong>The vault is empty</strong> Add the first piece of
								equipment to start taking requests.
							</div>
						</c:when>
						<c:otherwise>
							<div class="table-wrap">
								<table class="vault-table">
									<thead>
										<tr>
											<th>Asset ID</th>
											<th>Equipment</th>
											<th>Category</th>
											<th>Status</th>
											<th>Bookings</th>
											<th>Actions</th>
										</tr>
									</thead>
									<tbody>
										<c:forEach var="e" items="${items}">
											<tr data-search-item
												data-status="${!e.active ? 'RETIRED' : (e.inMaintenance ? 'MAINTENANCE' : (e.issued ? 'ISSUED' : 'AVAILABLE'))}">
												<td class="hw-code"><c:out value="${e.assetCode}" /></td>
												<td class="cell-strong"><c:out value="${e.name}" /> <c:if
														test="${not empty e.description}">
														<span class="cell-sub"><c:out value="${e.description}" /></span>
													</c:if></td>
												<td><c:out value="${e.category}" /></td>
												<td><span class="${e.stateBadge}"><c:out value="${e.stateLabel}" /></span></td>
												<td><c:out value="${e.upcomingBookings}" /> upcoming</td>
												<td><div class="action-cell">
														<a class="btn-ghost btn-sm"
															href="${ctx}/admin/equipment?action=edit&amp;id=${e.id}"
															data-loading-message="Opening equipment form...">Edit</a>
														<c:if test="${e.active}">
															<c:choose>
																<c:when test="${e.inMaintenance}">
																	<button type="button" class="btn-approve"
																		data-confirm="Put ${fn:escapeXml(e.assetCode)} back in service so clubs can book it?"
																		data-confirm-title="Return to service"
																		data-confirm-label="Return to service"
																		data-post-url="${ctx}/admin/equipment"
																		data-post-action="service" data-post-id="${e.id}">Return to service</button>
																</c:when>
																<c:otherwise>
																	<button type="button" class="btn-maint"
																		data-confirm="Mark ${fn:escapeXml(e.assetCode)} unavailable for maintenance? New requests for it are blocked."
																		data-confirm-title="Maintenance hold"
																		data-confirm-label="Mark unavailable"
																		data-confirm-tone="warn"
																		data-post-url="${ctx}/admin/equipment"
																		data-post-action="maintenance" data-post-id="${e.id}">Maintenance</button>
																</c:otherwise>
															</c:choose>
															<button type="button" class="btn-reject"
																data-confirm="Retire ${fn:escapeXml(e.assetCode)} from the vault? Past bookings stay in the history."
																data-confirm-title="Retire equipment"
																data-confirm-label="Retire" data-confirm-tone="danger"
																data-post-url="${ctx}/admin/equipment"
																data-post-action="retire" data-post-id="${e.id}">Retire</button>
														</c:if>
														<c:if test="${!e.active}">
															<button type="button" class="btn-approve"
																data-confirm="Restore ${fn:escapeXml(e.assetCode)} to the vault?"
																data-confirm-title="Restore equipment"
																data-confirm-label="Restore"
																data-post-url="${ctx}/admin/equipment"
																data-post-action="restore" data-post-id="${e.id}">Restore</button>
														</c:if>
													</div></td>
											</tr>
										</c:forEach>
									</tbody>
								</table>
							</div>
							<div class="empty-state" data-queue-empty hidden>No assets match this filter.</div>
							<div class="queue-footer-bar" data-queue-footer>
								<span class="queue-count-label" data-queue-label></span>
							</div>
						</c:otherwise>
					</c:choose>
				</section>
</c:when>

<%-- ===================== ORGANIZER: browse ===================== --%>
<c:otherwise>
				<section class="dash-header glass-panel">
					<div>
						<p class="eyebrow-tag">Vault catalogue</p>
						<h1 class="welcome-heading">Browse Equipment</h1>
						<p class="page-note">Pick your event time to see what is free.
							Showing
							<c:choose>
								<c:when test="${slotSelected}">availability for your chosen slot.</c:when>
								<c:otherwise>the status right now.</c:otherwise>
							</c:choose>
						</p>
					</div>
					<div class="header-actions">
						<a href="${ctx}/organizer/requests?action=new" class="btn-yellow-primary"
							data-loading-message="Opening request form...">+ New Request</a>
					</div>
				</section>

				<section class="gv-form-card glass-panel">
					<form method="get" action="${ctx}/organizer/equipment"
						data-loading-message="Checking availability…">
						<c:if test="${slotInvalid}">
							<p class="form-error" role="alert">Choose both a start and an
								end time, with the end after the start.</p>
						</c:if>
						<div class="gv-form-grid">
							<div class="gv-field">
								<label class="glass-label" for="start">Event start</label> <input
									class="glass-input" type="datetime-local" id="start" name="start"
									value="<c:out value='${slotStart}'/>" required>
							</div>
							<div class="gv-field">
								<label class="glass-label" for="end">Event end</label> <input
									class="glass-input" type="datetime-local" id="end" name="end"
									value="<c:out value='${slotEnd}'/>" required>
							</div>
						</div>
						<div class="form-actions">
							<c:if test="${slotSelected}">
								<a href="${ctx}/organizer/equipment" class="btn-ghost"
									data-loading-message="Clearing the slot...">Clear slot</a>
							</c:if>
							<button type="submit" class="btn-blue-primary">Check availability</button>
						</div>
					</form>
				</section>

				<section class="queue-card glass-panel" data-queue="0" data-queue-noun="assets">
					<div class="panel-head-row">
						<div>
							<h2 class="panel-title">Equipment</h2>
							<p class="panel-subtitle">Booked means an approved booking overlaps the slot</p>
						</div>
						<div class="filter-pills" role="group" aria-label="Filter assets">
							<button type="button" class="filter-chip active" data-filter="ALL" aria-pressed="true">All</button>
							<button type="button" class="filter-chip" data-filter="FREE" aria-pressed="false">Free</button>
							<button type="button" class="filter-chip" data-filter="BOOKED" aria-pressed="false">Booked</button>
							<button type="button" class="filter-chip" data-filter="MAINTENANCE" aria-pressed="false">Maintenance</button>
						</div>
					</div>

					<c:choose>
						<c:when test="${empty items}">
							<div class="empty-state">
								<strong>No equipment yet</strong> The coordinator has not added
								any assets.
							</div>
						</c:when>
						<c:otherwise>
							<div class="asset-grid">
								<c:forEach var="e" items="${items}">
									<div class="asset-card glass-panel" data-status="${e.slotState}" data-search-item>
										<div class="asset-card-top">
											<span class="hw-code"><c:out value="${e.assetCode}" /></span>
											<c:choose>
												<c:when test="${e.slotState eq 'FREE'}"><span class="badge-good">Free</span></c:when>
												<c:when test="${e.slotState eq 'BOOKED'}"><span class="badge-warn">${slotSelected ? 'Booked' : 'In use'}</span></c:when>
												<c:otherwise><span class="badge-neutral">Maintenance</span></c:otherwise>
											</c:choose>
										</div>
										<div class="asset-name"><c:out value="${e.name}" /></div>
										<div class="asset-meta"><c:out value="${e.category}" /></div>
										<div class="asset-desc"><c:out value="${e.description}" /></div>
										<c:if test="${e.slotState ne 'MAINTENANCE'}">
											<c:url var="reqUrl" value="/organizer/requests">
												<c:param name="action" value="new" />
												<c:param name="equipmentId" value="${e.id}" />
												<c:if test="${slotSelected}">
													<c:param name="start" value="${slotStart}" />
													<c:param name="end" value="${slotEnd}" />
												</c:if>
											</c:url>
											<a class="btn-ghost btn-sm" href="${reqUrl}"
												data-loading-message="Opening request form...">Request this</a>
										</c:if>
									</div>
								</c:forEach>
							</div>
							<div class="empty-state" data-queue-empty hidden>No assets match this filter.</div>
							<div class="queue-footer-bar" data-queue-footer>
								<span class="queue-count-label" data-queue-label></span>
							</div>
						</c:otherwise>
					</c:choose>
				</section>
</c:otherwise>
</c:choose>
<%@ include file="/WEB-INF/views/fragments/shell-end.jspf"%>
