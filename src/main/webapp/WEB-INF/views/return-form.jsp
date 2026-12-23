<%@ page language="java" contentType="text/html; charset=UTF-8"
	pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="fn" uri="jakarta.tags.functions"%>
<c:set var="pageTitle" value="Issue & Return Desk" />
<c:set var="navActive" value="desk" />
<%@ include file="/WEB-INF/views/fragments/shell-start.jspf"%>

				<section class="dash-header glass-panel">
					<div>
						<p class="eyebrow-tag">Equipment desk</p>
						<h1 class="welcome-heading">Issue &amp; Return Desk</h1>
						<div class="summary-strip" style="margin-top: 10px;">
							<span class="summary-pill"><b><c:out value="${fn:length(awaitingIssue)}" /></b>ready to issue</span>
							<span class="summary-pill"><b><c:out value="${fn:length(issued)}" /></b>currently out</span>
						</div>
					</div>
				</section>

				<section class="queue-card glass-panel">
					<div class="panel-head-row">
						<div>
							<h2 class="panel-title">Ready to issue</h2>
							<p class="panel-subtitle">Approved requests waiting for the handover</p>
						</div>
					</div>
					<c:choose>
						<c:when test="${empty awaitingIssue}">
							<div class="empty-state"><strong>Nothing to hand over</strong> Approved requests appear here.</div>
						</c:when>
						<c:otherwise>
							<div class="table-wrap">
								<table class="vault-table">
									<thead><tr><th>Asset</th><th>Event &amp; Club</th><th>Time Slot</th><th>Action</th></tr></thead>
									<tbody>
										<c:forEach var="r" items="${awaitingIssue}">
											<tr data-search-item>
												<td class="hw-code"><c:out value="${r.assetCode}" /> <span class="cell-sub"><c:out value="${r.equipmentName}" /></span></td>
												<td><span class="cell-strong"><c:out value="${r.eventName}" /></span> <span class="cell-sub"><c:out value="${r.clubName}" /> &bull; <c:out value="${r.organizerName}" /></span></td>
												<td><c:out value="${r.dateDisplay}" /> <span class="cell-sub"><c:out value="${r.timeDisplay}" /></span></td>
												<td><div class="action-cell">
														<form method="post" action="${ctx}/admin/requests/issue" class="inline-form"
															data-loading-message="Recording the handover…">
															<input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
															<input type="hidden" name="id" value="${r.id}">
															<input type="hidden" name="back" value="returns">
															<button type="submit" class="btn-issue">Issue Gear</button>
														</form>
													</div></td>
											</tr>
										</c:forEach>
									</tbody>
								</table>
							</div>
						</c:otherwise>
					</c:choose>
				</section>

				<section class="queue-card glass-panel">
					<div class="panel-head-row">
						<div>
							<h2 class="panel-title">Currently issued</h2>
							<p class="panel-subtitle">Soonest due first &mdash; overdue items are highlighted</p>
						</div>
					</div>
					<c:choose>
						<c:when test="${empty issued}">
							<div class="empty-state"><strong>Everything is back</strong> No equipment is out right now.</div>
						</c:when>
						<c:otherwise>
							<div class="table-wrap">
								<table class="vault-table">
									<thead><tr><th>Asset</th><th>Event &amp; Club</th><th>Issued</th><th>Due back</th><th>Action</th></tr></thead>
									<tbody>
										<c:forEach var="r" items="${issued}">
											<tr data-search-item class="${r.overdue ? 'row-alert' : ''}">
												<td class="hw-code"><c:out value="${r.assetCode}" /> <span class="cell-sub"><c:out value="${r.equipmentName}" /></span></td>
												<td><span class="cell-strong"><c:out value="${r.eventName}" /></span> <span class="cell-sub"><c:out value="${r.clubName}" /> &bull; <c:out value="${r.organizerName}" /></span></td>
												<td><c:out value="${r.issuedDisplay}" /></td>
												<td><span class="${r.overdue ? 'badge-danger' : 'badge-ok'}"><c:if test="${r.overdue}">Overdue &middot; </c:if><c:out value="${r.dueDisplay}" /></span>
													<span class="cell-sub"><c:out value="${r.endDisplay}" /></span></td>
												<td><div class="action-cell">
														<button type="button" class="btn-approve" data-return-open
															data-return-id="${r.id}"
															data-return-subject="${fn:escapeXml(r.assetCode)} &middot; ${fn:escapeXml(r.clubName)}">Record return</button>
													</div></td>
											</tr>
										</c:forEach>
									</tbody>
								</table>
							</div>
						</c:otherwise>
					</c:choose>
				</section>

				<section class="queue-card glass-panel">
					<div class="panel-head-row">
						<div>
							<h2 class="panel-title">Recently returned</h2>
							<p class="panel-subtitle">The last few returns and their condition</p>
						</div>
					</div>
					<c:choose>
						<c:when test="${empty recentReturns}">
							<div class="empty-state"><strong>No returns yet</strong> Returned equipment is listed here.</div>
						</c:when>
						<c:otherwise>
							<div class="table-wrap">
								<table class="vault-table">
									<thead><tr><th>Asset</th><th>Club</th><th>Returned</th><th>Condition</th></tr></thead>
									<tbody>
										<c:forEach var="r" items="${recentReturns}">
											<tr data-search-item>
												<td class="hw-code"><c:out value="${r.assetCode}" /> <span class="cell-sub"><c:out value="${r.equipmentName}" /></span></td>
												<td><c:out value="${r.clubName}" /> <span class="cell-sub"><c:out value="${r.eventName}" /></span></td>
												<td><c:out value="${r.returnedDisplay}" /></td>
												<td><span class="${r.returnCondition eq 'GOOD' ? 'badge-good' : 'badge-danger'}"><c:out value="${fn:toLowerCase(r.returnCondition)}" /></span>
													<c:if test="${not empty r.returnNotes}"><span class="cell-sub"><c:out value="${r.returnNotes}" /></span></c:if></td>
											</tr>
										</c:forEach>
									</tbody>
								</table>
							</div>
						</c:otherwise>
					</c:choose>
				</section>

				<dialog id="gvReturnDialog" class="co-confirm" aria-labelledby="gvReturnTitle">
					<form method="post" action="${ctx}/admin/returns">
						<input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
						<input type="hidden" name="action" value="return">
						<input type="hidden" name="id" value="">
						<h2 id="gvReturnTitle">Record return</h2>
						<p class="dialog-subject" id="gvReturnSubject"></p>
						<div class="gv-field">
							<label class="glass-label" for="returnCondition">Condition</label>
							<select class="glass-input" id="returnCondition" name="condition" required>
								<option value="GOOD">Good &mdash; back in the vault</option>
								<option value="DAMAGED">Damaged &mdash; send to maintenance</option>
								<option value="LOST">Lost &mdash; retire the asset</option>
							</select>
						</div>
						<div class="gv-field">
							<label class="glass-label" for="returnNotes">Notes (optional)</label>
							<textarea class="glass-input" id="returnNotes" name="notes" maxlength="500" rows="3"
								placeholder="Missing cable, cracked lens…"></textarea>
						</div>
						<div class="co-confirm-actions">
							<button type="button" class="co-button" data-dialog-cancel>Cancel</button>
							<button type="submit" class="co-button co-button-primary">Save return</button>
						</div>
					</form>
				</dialog>
<%@ include file="/WEB-INF/views/fragments/shell-end.jspf"%>
