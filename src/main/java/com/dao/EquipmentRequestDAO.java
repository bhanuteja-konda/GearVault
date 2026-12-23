package com.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.model.Equipment;
import com.model.EquipmentRequest;
import com.utility.DBConnection;
import com.utility.Result;

/**
 * Booking requests and their life cycle:
 * PENDING -> APPROVED -> ISSUED -> RETURNED (or REJECTED / CANCELLED).
 *
 * Approval, issue and return run in a JDBC transaction that first takes a
 * row-level lock on the equipment record (SELECT ... FOR UPDATE). Two
 * coordinators approving two overlapping requests for the same asset are
 * therefore serialised, and the second one sees the first one's booking.
 */
public class EquipmentRequestDAO {

	private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a", Locale.ENGLISH);

	private static final String BASE = """
			SELECT r.id, r.club_id, c.name AS club_name,
			       r.requested_by, u.full_name AS organizer_name,
			       r.equipment_id, e.asset_code, e.name AS equipment_name,
			       e.category AS equipment_category,
			       e.status AS equipment_status, e.active AS equipment_active,
			       r.event_name, r.event_details, r.venue, r.start_time, r.end_time,
			       r.status, r.conflict_flag, r.coordinator_note, r.reviewed_at,
			       r.issued_at, r.returned_at, r.return_condition, r.return_notes, r.created_at
			FROM equipment_requests r
			JOIN clubs c ON c.id = r.club_id
			JOIN users u ON u.id = r.requested_by
			JOIN equipment e ON e.id = r.equipment_id
			""";

	private static EquipmentRequest map(ResultSet rs) throws SQLException {
		EquipmentRequest r = new EquipmentRequest();
		r.setId(rs.getLong("id"));
		r.setClubId(rs.getLong("club_id"));
		r.setClubName(rs.getString("club_name"));
		r.setRequestedBy(rs.getLong("requested_by"));
		r.setOrganizerName(rs.getString("organizer_name"));
		r.setEquipmentId(rs.getLong("equipment_id"));
		r.setAssetCode(rs.getString("asset_code"));
		r.setEquipmentName(rs.getString("equipment_name"));
		r.setEquipmentCategory(rs.getString("equipment_category"));
		r.setEquipmentStatus(rs.getString("equipment_status"));
		r.setEquipmentActive(rs.getBoolean("equipment_active"));
		r.setEventName(rs.getString("event_name"));
		r.setEventDetails(rs.getString("event_details"));
		r.setVenue(rs.getString("venue"));
		r.setStart(rs.getObject("start_time", LocalDateTime.class));
		r.setEnd(rs.getObject("end_time", LocalDateTime.class));
		r.setStatus(rs.getString("status"));
		r.setConflictFlag(rs.getBoolean("conflict_flag"));
		r.setCoordinatorNote(rs.getString("coordinator_note"));
		r.setReviewedAt(rs.getObject("reviewed_at", LocalDateTime.class));
		r.setIssuedAt(rs.getObject("issued_at", LocalDateTime.class));
		r.setReturnedAt(rs.getObject("returned_at", LocalDateTime.class));
		r.setReturnCondition(rs.getString("return_condition"));
		r.setReturnNotes(rs.getString("return_notes"));
		r.setCreatedAt(rs.getObject("created_at", LocalDateTime.class));
		return r;
	}

	private List<EquipmentRequest> query(String where, String order, Object... params) {
		List<EquipmentRequest> list = new ArrayList<>();
		String sql = BASE + (where == null ? "" : " WHERE " + where) + " " + order;
		try (Connection con = new DBConnection().getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
			for (int i = 0; i < params.length; i++) {
				ps.setObject(i + 1, params[i]);
			}
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					list.add(map(rs));
				}
			}
			return list;
		} catch (SQLException e) {
			throw new IllegalStateException("Could not load the requests.", e);
		}
	}

	/* ------------------------------------------------------------------ */
	/* Reading                                                             */
	/* ------------------------------------------------------------------ */

	public List<EquipmentRequest> findByClub(long clubId) {
		return query("r.club_id = ?", "ORDER BY r.created_at DESC, r.id DESC", clubId);
	}

	/** Request that belongs to this club, or null (server-side club scoping). */
	public EquipmentRequest findByIdForClub(long id, long clubId) {
		List<EquipmentRequest> list = query("r.id = ? AND r.club_id = ?", "", id, clubId);
		return list.isEmpty() ? null : list.get(0);
	}

	public EquipmentRequest findById(long id) {
		List<EquipmentRequest> list = query("r.id = ?", "", id);
		return list.isEmpty() ? null : list.get(0);
	}

	/**
	 * Coordinator queue. Open work (pending / approved / issued) comes first,
	 * soonest event first; finished requests follow, newest first.
	 *
	 * @param status ALL or one request status
	 */
	public List<EquipmentRequest> findForAdmin(String status) {
		return findForAdmin(status, 0);
	}

	/** Same as {@link #findForAdmin(String)} but keeps only the first {@code limit} rows (0 = all). */
	public List<EquipmentRequest> findForAdmin(String status, int limit) {
		String order = """
				ORDER BY (r.status IN ('PENDING', 'APPROVED', 'ISSUED')) DESC,
				         CASE WHEN r.status IN ('PENDING', 'APPROVED', 'ISSUED') THEN r.start_time END ASC,
				         r.start_time DESC
				""";
		List<EquipmentRequest> list;
		if (status == null || status.equals("ALL")) {
			list = query(null, order);
		} else {
			list = query("r.status = ?", order, status);
		}
		if (limit > 0 && list.size() > limit) {
			list = new ArrayList<>(list.subList(0, limit));
		}
		attachConflictDetails(list);
		return list;
	}

	public List<EquipmentRequest> findIssued() {
		return query("r.status = 'ISSUED'", "ORDER BY r.end_time ASC");
	}

	public List<EquipmentRequest> findAwaitingIssue() {
		return query("r.status = 'APPROVED'", "ORDER BY r.start_time ASC");
	}

	public List<EquipmentRequest> findRecentReturns(int limit) {
		return query("r.status = 'RETURNED'", "ORDER BY r.returned_at DESC, r.id DESC LIMIT " + Math.max(1, limit));
	}

	/** Approved or issued bookings that overlap the slot for this asset. */
	public List<EquipmentRequest> findConflicts(long equipmentId, long excludeRequestId, LocalDateTime start,
			LocalDateTime end) {
		return query("r.equipment_id = ? AND r.id <> ? AND r.status IN ('APPROVED', 'ISSUED') "
				+ "AND r.start_time < ? AND r.end_time > ?", "ORDER BY r.start_time", equipmentId, excludeRequestId,
				end, start);
	}

	/** Adds overlap information and free alternatives to pending requests. */
	private void attachConflictDetails(List<EquipmentRequest> list) {
		EquipmentDAO equipmentDao = new EquipmentDAO();
		for (EquipmentRequest r : list) {
			if (!r.isPending()) {
				continue;
			}
			r.setConflicts(findConflicts(r.getEquipmentId(), r.getId(), r.getStart(), r.getEnd()));
			if (!r.getConflicts().isEmpty() || r.isConflictFlag() || !r.isEquipmentActive()
					|| Equipment.MAINTENANCE.equals(r.getEquipmentStatus())) {
				r.setAlternatives(sortSameCategoryFirst(
						equipmentDao.findFreeForSlot(r.getStart(), r.getEnd(), r.getEquipmentId()),
						r.getEquipmentCategory()));
			}
		}
	}

	/** Free assets for the slot of a request, same category first (organiser switch page). */
	public List<Equipment> findAlternativesFor(EquipmentRequest r) {
		return sortSameCategoryFirst(new EquipmentDAO().findFreeForSlot(r.getStart(), r.getEnd(), r.getEquipmentId()),
				r.getEquipmentCategory());
	}

	private static List<Equipment> sortSameCategoryFirst(List<Equipment> assets, String category) {
		List<Equipment> sorted = new ArrayList<>();
		for (Equipment e : assets) {
			if (e.getCategory().equalsIgnoreCase(category)) {
				sorted.add(e);
			}
		}
		for (Equipment e : assets) {
			if (!e.getCategory().equalsIgnoreCase(category)) {
				sorted.add(e);
			}
		}
		return sorted.size() > 8 ? new ArrayList<>(sorted.subList(0, 8)) : sorted;
	}

	/* ------------------------------------------------------------------ */
	/* Organiser actions                                                   */
	/* ------------------------------------------------------------------ */

	public Result create(long clubId, long userId, long equipmentId, String eventName, String details, String venue,
			LocalDateTime start, LocalDateTime end) {
		try (Connection con = new DBConnection().getConnection()) {
			String code = null;
			try (PreparedStatement ps = con
					.prepareStatement("SELECT asset_code, status, active FROM equipment WHERE id = ?")) {
				ps.setLong(1, equipmentId);
				try (ResultSet rs = ps.executeQuery()) {
					if (!rs.next()) {
						return Result.error("That equipment does not exist.");
					}
					code = rs.getString("asset_code");
					if (!rs.getBoolean("active") || !"AVAILABLE".equals(rs.getString("status"))) {
						return Result.error(code + " is not available for booking (maintenance or retired).");
					}
				}
			}

			String sql = """
					INSERT INTO equipment_requests
					    (club_id, requested_by, equipment_id, event_name, event_details, venue,
					     start_time, end_time, status)
					SELECT ?, ?, ?, ?, ?, ?, ?, ?, 'PENDING'
					FROM clubs WHERE id = ? AND active = 1
					""";
			try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
				ps.setLong(1, clubId);
				ps.setLong(2, userId);
				ps.setLong(3, equipmentId);
				ps.setString(4, eventName);
				ps.setString(5, details.isEmpty() ? null : details);
				ps.setString(6, venue.isEmpty() ? null : venue);
				ps.setObject(7, start);
				ps.setObject(8, end);
				ps.setLong(9, clubId);
				if (ps.executeUpdate() != 1) {
					return Result.error("Your club is inactive, so requests cannot be submitted.");
				}
				long id = 0;
				try (ResultSet keys = ps.getGeneratedKeys()) {
					if (keys.next()) {
						id = keys.getLong(1);
					}
				}
				return Result.ok("Request #" + id + " for " + code + " submitted. The coordinator will review it.");
			}
		} catch (SQLException e) {
			throw new IllegalStateException("Could not submit the request.", e);
		}
	}

	/** Organiser picks another asset for a pending request (for example after a conflict). */
	public Result switchAsset(long requestId, long clubId, long newEquipmentId) {
		try (Connection con = new DBConnection().getConnection()) {
			String code;
			try (PreparedStatement ps = con
					.prepareStatement("SELECT asset_code, status, active FROM equipment WHERE id = ?")) {
				ps.setLong(1, newEquipmentId);
				try (ResultSet rs = ps.executeQuery()) {
					if (!rs.next()) {
						return Result.error("That equipment does not exist.");
					}
					code = rs.getString("asset_code");
					if (!rs.getBoolean("active") || !"AVAILABLE".equals(rs.getString("status"))) {
						return Result.error(code + " is not available for booking.");
					}
				}
			}

			String sql = """
					UPDATE equipment_requests
					SET equipment_id = ?, conflict_flag = 0, coordinator_note = NULL
					WHERE id = ? AND club_id = ? AND status = 'PENDING'
					""";
			try (PreparedStatement ps = con.prepareStatement(sql)) {
				ps.setLong(1, newEquipmentId);
				ps.setLong(2, requestId);
				ps.setLong(3, clubId);
				return ps.executeUpdate() == 1
						? Result.ok("Request #" + requestId + " now asks for " + code
								+ ". The coordinator will review the revised request.")
						: Result.warn("Only your own pending requests can be changed.");
			}
		} catch (SQLException e) {
			throw new IllegalStateException("Could not change the asset.", e);
		}
	}

	public Result cancel(long requestId, long clubId) {
		String sql = """
				UPDATE equipment_requests SET status = 'CANCELLED', conflict_flag = 0
				WHERE id = ? AND club_id = ? AND status IN ('PENDING', 'APPROVED')
				""";
		try (Connection con = new DBConnection().getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setLong(1, requestId);
			ps.setLong(2, clubId);
			return ps.executeUpdate() == 1 ? Result.ok("Request #" + requestId + " cancelled.")
					: Result.warn("Only pending or approved requests of your club can be cancelled.");
		} catch (SQLException e) {
			throw new IllegalStateException("Could not cancel the request.", e);
		}
	}

	/* ------------------------------------------------------------------ */
	/* Coordinator actions                                                 */
	/* ------------------------------------------------------------------ */

	/** Row from equipment read while holding its lock. */
	private record Asset(String code, String status, boolean active) {
		boolean bookable() {
			return active && "AVAILABLE".equals(status);
		}
	}

	private Asset lockAsset(Connection con, long equipmentId) throws SQLException {
		try (PreparedStatement ps = con
				.prepareStatement("SELECT asset_code, status, active FROM equipment WHERE id = ? FOR UPDATE")) {
			ps.setLong(1, equipmentId);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next() ? new Asset(rs.getString(1), rs.getString(2), rs.getBoolean(3)) : null;
			}
		}
	}

	private Long equipmentIdOf(Connection con, long requestId) throws SQLException {
		try (PreparedStatement ps = con.prepareStatement("SELECT equipment_id FROM equipment_requests WHERE id = ?")) {
			ps.setLong(1, requestId);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next() ? rs.getLong(1) : null;
			}
		}
	}

	/** Locks the request row and returns {equipmentId, status, start, end}; null when missing. */
	private Object[] lockRequest(Connection con, long requestId) throws SQLException {
		try (PreparedStatement ps = con.prepareStatement(
				"SELECT equipment_id, status, start_time, end_time, club_id FROM equipment_requests WHERE id = ? FOR UPDATE")) {
			ps.setLong(1, requestId);
			try (ResultSet rs = ps.executeQuery()) {
				if (!rs.next()) {
					return null;
				}
				return new Object[] { rs.getLong(1), rs.getString(2), rs.getObject(3, LocalDateTime.class),
						rs.getObject(4, LocalDateTime.class), rs.getLong(5) };
			}
		}
	}

	private static void rollbackQuietly(Connection con, SQLException cause) {
		try {
			con.rollback();
		} catch (SQLException rollbackError) {
			cause.addSuppressed(rollbackError);
		}
	}

	/**
	 * Approves a pending request unless the same asset already has an
	 * overlapping APPROVED / ISSUED booking.
	 *
	 * Transaction: lock the equipment row, lock the request row, check the
	 * overlap, then update. READ COMMITTED guarantees that the overlap check
	 * sees bookings committed while this transaction waited for the lock.
	 */
	public Result approve(long requestId, long reviewerId) {
		try (Connection con = new DBConnection().getConnection()) {
			con.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
			con.setAutoCommit(false);
			try {
				Long equipmentId = equipmentIdOf(con, requestId);
				if (equipmentId == null) {
					con.rollback();
					return Result.error("Request not found.");
				}

				Asset asset = lockAsset(con, equipmentId);
				Object[] req = lockRequest(con, requestId);
				if (asset == null || req == null) {
					con.rollback();
					return Result.error("Request or equipment not found.");
				}
				if (((Long) req[0]).longValue() != equipmentId.longValue()) {
					con.rollback();
					return Result.warn("The organizer changed the asset while you were reviewing. Review it again.");
				}
				if (!EquipmentRequest.PENDING.equals(req[1])) {
					con.rollback();
					return Result.warn("Request #" + requestId + " is no longer pending.");
				}
				LocalDateTime start = (LocalDateTime) req[2];
				LocalDateTime end = (LocalDateTime) req[3];

				if (!asset.bookable()) {
					flagForAlternative(con, requestId,
							asset.code() + " is unavailable (maintenance or retired). Please choose another asset.");
					con.commit();
					return Result.warn(asset.code()
							+ " is unavailable (maintenance or retired). The organizer was asked to choose another asset.");
				}

				String overlapSql = """
						SELECT r.id, c.name, r.start_time, r.end_time
						FROM equipment_requests r JOIN clubs c ON c.id = r.club_id
						WHERE r.equipment_id = ? AND r.id <> ?
						  AND r.status IN ('APPROVED', 'ISSUED')
						  AND r.start_time < ? AND r.end_time > ?
						ORDER BY r.start_time LIMIT 1
						""";
				try (PreparedStatement ps = con.prepareStatement(overlapSql)) {
					ps.setLong(1, equipmentId);
					ps.setLong(2, requestId);
					ps.setObject(3, end);
					ps.setObject(4, start);
					try (ResultSet rs = ps.executeQuery()) {
						if (rs.next()) {
							String detail = asset.code() + " overlaps booking #" + rs.getLong(1) + " of "
									+ rs.getString(2) + " (" + STAMP.format(rs.getObject(3, LocalDateTime.class))
									+ " to " + STAMP.format(rs.getObject(4, LocalDateTime.class)) + ").";
							flagForAlternative(con, requestId, detail + " Please request an alternative asset.");
							con.commit();
							return Result.warn("Cannot approve: " + detail
									+ " The organizer was asked to request an alternative asset.");
						}
					}
				}

				String approveSql = """
						UPDATE equipment_requests
						SET status = 'APPROVED', conflict_flag = 0, coordinator_note = NULL,
						    reviewed_by = ?, reviewed_at = ?
						WHERE id = ? AND status = 'PENDING'
						""";
				try (PreparedStatement ps = con.prepareStatement(approveSql)) {
					ps.setLong(1, reviewerId);
					ps.setObject(2, LocalDateTime.now());
					ps.setLong(3, requestId);
					ps.executeUpdate();
				}
				con.commit();
				return Result.ok("Request #" + requestId + " approved. " + asset.code() + " is reserved.");
			} catch (SQLException e) {
				rollbackQuietly(con, e);
				throw e;
			}
		} catch (SQLException e) {
			throw new IllegalStateException("Could not approve the request.", e);
		}
	}

	private void flagForAlternative(Connection con, long requestId, String note) throws SQLException {
		try (PreparedStatement ps = con.prepareStatement(
				"UPDATE equipment_requests SET conflict_flag = 1, coordinator_note = ? WHERE id = ? AND status = 'PENDING'")) {
			ps.setString(1, truncate(note, 500));
			ps.setLong(2, requestId);
			ps.executeUpdate();
		}
	}

	/** Coordinator asks the organiser to choose another asset (request stays pending). */
	public Result requestAlternative(long requestId, long reviewerId, String note) {
		String sql = """
				UPDATE equipment_requests
				SET conflict_flag = 1, coordinator_note = ?, reviewed_by = ?, reviewed_at = ?
				WHERE id = ? AND status = 'PENDING'
				""";
		try (Connection con = new DBConnection().getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setString(1, truncate(note.isEmpty() ? "Please request an alternative asset." : note, 500));
			ps.setLong(2, reviewerId);
			ps.setObject(3, LocalDateTime.now());
			ps.setLong(4, requestId);
			return ps.executeUpdate() == 1
					? Result.ok("The organizer was asked to request an alternative asset for #" + requestId + ".")
					: Result.warn("Request #" + requestId + " is no longer pending.");
		} catch (SQLException e) {
			throw new IllegalStateException("Could not flag the request.", e);
		}
	}

	/** Rejects a pending request or withdraws an approval that has not been issued yet. */
	public Result reject(long requestId, long reviewerId, String note) {
		String sql = """
				UPDATE equipment_requests
				SET status = 'REJECTED', conflict_flag = 0, coordinator_note = ?, reviewed_by = ?, reviewed_at = ?
				WHERE id = ? AND status IN ('PENDING', 'APPROVED')
				""";
		try (Connection con = new DBConnection().getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setString(1, truncate(note, 500));
			ps.setLong(2, reviewerId);
			ps.setObject(3, LocalDateTime.now());
			ps.setLong(4, requestId);
			return ps.executeUpdate() == 1 ? Result.ok("Request #" + requestId + " rejected.")
					: Result.warn("Request #" + requestId + " can no longer be rejected.");
		} catch (SQLException e) {
			throw new IllegalStateException("Could not reject the request.", e);
		}
	}

	/** Hands the approved asset over to the club (APPROVED -> ISSUED). */
	public Result markIssued(long requestId, long coordinatorId, String notes) {
		try (Connection con = new DBConnection().getConnection()) {
			con.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
			con.setAutoCommit(false);
			try {
				Long equipmentId = equipmentIdOf(con, requestId);
				if (equipmentId == null) {
					con.rollback();
					return Result.error("Request not found.");
				}
				Asset asset = lockAsset(con, equipmentId);
				Object[] req = lockRequest(con, requestId);
				if (asset == null || req == null) {
					con.rollback();
					return Result.error("Request or equipment not found.");
				}
				if (!equipmentId.equals(req[0])) {
					con.rollback();
					return Result.warn("Equipment changed. Refresh the request before issuing.");
				}
				// Serialize issue and deactivation on the same club row.
				try (PreparedStatement club = con.prepareStatement("SELECT active FROM clubs WHERE id = ? FOR UPDATE")) {
					club.setLong(1, (Long) req[4]);
					try (ResultSet rs = club.executeQuery()) {
						if (!rs.next() || !rs.getBoolean(1)) {
							con.rollback();
							return Result.warn("Cannot issue equipment to an inactive club.");
						}
					}
				}
				if (!EquipmentRequest.APPROVED.equals(req[1])) {
					con.rollback();
					return Result.warn("Only approved requests can be issued.");
				}
				if (!asset.bookable()) {
					con.rollback();
					return Result.error(asset.code() + " is in maintenance or retired and cannot be issued.");
				}
				try (PreparedStatement ps = con.prepareStatement(
						"SELECT COUNT(*) FROM equipment_requests WHERE equipment_id = ? AND status = 'ISSUED' AND id <> ?")) {
					ps.setLong(1, equipmentId);
					ps.setLong(2, requestId);
					try (ResultSet rs = ps.executeQuery()) {
						if (rs.next() && rs.getInt(1) > 0) {
							con.rollback();
							return Result.warn(asset.code() + " is still out with another club. Record its return first.");
						}
					}
				}
				try (PreparedStatement ps = con.prepareStatement("""
						UPDATE equipment_requests
						SET status = 'ISSUED', issued_by = ?, issued_at = ?, issue_notes = ?
						WHERE id = ? AND status = 'APPROVED'
						""")) {
					ps.setLong(1, coordinatorId);
					ps.setObject(2, LocalDateTime.now());
					ps.setString(3, notes.isEmpty() ? null : truncate(notes, 500));
					ps.setLong(4, requestId);
					ps.executeUpdate();
				}
				con.commit();
				return Result.ok(asset.code() + " issued for request #" + requestId + ".");
			} catch (SQLException e) {
				rollbackQuietly(con, e);
				throw e;
			}
		} catch (SQLException e) {
			throw new IllegalStateException("Could not issue the equipment.", e);
		}
	}

	/**
	 * Records the return (ISSUED -> RETURNED). Damaged or lost assets are taken
	 * out of circulation so that they cannot be booked again by mistake.
	 */
	public Result recordReturn(long requestId, long coordinatorId, String condition, String notes) {
		if (!"GOOD".equals(condition) && !"DAMAGED".equals(condition) && !"LOST".equals(condition)) {
			return Result.error("Choose the condition of the returned equipment.");
		}
		try (Connection con = new DBConnection().getConnection()) {
			con.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
			con.setAutoCommit(false);
			try {
				Long equipmentId = equipmentIdOf(con, requestId);
				if (equipmentId == null) {
					con.rollback();
					return Result.error("Request not found.");
				}
				Asset asset = lockAsset(con, equipmentId);
				Object[] req = lockRequest(con, requestId);
				if (asset == null || req == null) {
					con.rollback();
					return Result.error("Request or equipment not found.");
				}
				if (!EquipmentRequest.ISSUED.equals(req[1])) {
					con.rollback();
					return Result.warn("Only issued equipment can be returned.");
				}
				try (PreparedStatement ps = con.prepareStatement("""
						UPDATE equipment_requests
						SET status = 'RETURNED', returned_by = ?, returned_at = ?,
						    return_condition = ?, return_notes = ?
						WHERE id = ? AND status = 'ISSUED'
						""")) {
					ps.setLong(1, coordinatorId);
					ps.setObject(2, LocalDateTime.now());
					ps.setString(3, condition);
					ps.setString(4, notes.isEmpty() ? null : truncate(notes, 500));
					ps.setLong(5, requestId);
					ps.executeUpdate();
				}
				if (!"GOOD".equals(condition)) {
					try (PreparedStatement ps = con
							.prepareStatement("UPDATE equipment SET status = 'MAINTENANCE', active = ? WHERE id = ?")) {
						ps.setInt(1, "LOST".equals(condition) ? 0 : 1);
						ps.setLong(2, equipmentId);
						ps.executeUpdate();
					}
				}
				con.commit();
				return switch (condition) {
				case "DAMAGED" -> Result.warn(asset.code() + " returned damaged and moved to maintenance.");
				case "LOST" -> Result.warn(asset.code() + " recorded as lost and retired from the vault.");
				default -> Result.ok(asset.code() + " returned in good condition and is back in the vault.");
				};
			} catch (SQLException e) {
				rollbackQuietly(con, e);
				throw e;
			}
		} catch (SQLException e) {
			throw new IllegalStateException("Could not record the return.", e);
		}
	}

	private static String truncate(String text, int max) {
		if (text == null) {
			return null;
		}
		return text.length() <= max ? text : text.substring(0, max);
	}
}
