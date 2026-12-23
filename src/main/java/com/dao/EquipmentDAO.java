package com.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.model.Equipment;
import com.utility.DBConnection;
import com.utility.Result;

/** Equipment inventory (one row per physical asset). */
public class EquipmentDAO {

	private static final String BASE = """
			SELECT e.id, e.asset_code, e.name, e.category, e.description, e.status, e.active,
			       EXISTS (SELECT 1 FROM equipment_requests r
			                WHERE r.equipment_id = e.id AND r.status = 'ISSUED') AS issued,
			       (SELECT COUNT(*) FROM equipment_requests r
			         WHERE r.equipment_id = e.id
			           AND r.status IN ('APPROVED', 'ISSUED')
			           AND r.end_time > ?) AS upcoming
			FROM equipment e
			""";

	private static Equipment map(ResultSet rs) throws SQLException {
		Equipment e = new Equipment();
		e.setId(rs.getLong("id"));
		e.setAssetCode(rs.getString("asset_code"));
		e.setName(rs.getString("name"));
		e.setCategory(rs.getString("category"));
		e.setDescription(rs.getString("description"));
		e.setStatus(rs.getString("status"));
		e.setActive(rs.getBoolean("active"));
		e.setIssued(rs.getBoolean("issued"));
		e.setUpcomingBookings(rs.getInt("upcoming"));
		return e;
	}

	/** Whole inventory, including retired assets (Coordinator view). */
	public List<Equipment> findAll() {
		List<Equipment> list = new ArrayList<>();
		try (Connection con = new DBConnection().getConnection();
				PreparedStatement ps = con.prepareStatement(BASE + " ORDER BY e.active DESC, e.category, e.asset_code")) {
			ps.setObject(1, LocalDateTime.now());
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					list.add(map(rs));
				}
			}
			return list;
		} catch (SQLException ex) {
			throw new IllegalStateException("Could not load the equipment list.", ex);
		}
	}

	public Equipment findById(long id) {
		try (Connection con = new DBConnection().getConnection();
				PreparedStatement ps = con.prepareStatement(BASE + " WHERE e.id = ?")) {
			ps.setObject(1, LocalDateTime.now());
			ps.setLong(2, id);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next() ? map(rs) : null;
			}
		} catch (SQLException ex) {
			throw new IllegalStateException("Could not load the equipment.", ex);
		}
	}

	/** Assets an organiser may request: active and not in maintenance. */
	public List<Equipment> findBookable() {
		List<Equipment> list = new ArrayList<>();
		try (Connection con = new DBConnection().getConnection();
				PreparedStatement ps = con.prepareStatement(
						BASE + " WHERE e.active = 1 AND e.status = 'AVAILABLE' ORDER BY e.category, e.asset_code")) {
			ps.setObject(1, LocalDateTime.now());
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					list.add(map(rs));
				}
			}
			return list;
		} catch (SQLException ex) {
			throw new IllegalStateException("Could not load the bookable equipment.", ex);
		}
	}

	/**
	 * Every active asset with its state for one time slot: FREE, BOOKED (an
	 * approved or issued booking overlaps) or MAINTENANCE.
	 */
	public List<Equipment> findAvailability(LocalDateTime start, LocalDateTime end) {
		String sql = """
				SELECT e.id, e.asset_code, e.name, e.category, e.description, e.status, e.active,
				       EXISTS (SELECT 1 FROM equipment_requests r
				                WHERE r.equipment_id = e.id AND r.status = 'ISSUED') AS issued,
				       0 AS upcoming,
				       EXISTS (SELECT 1 FROM equipment_requests b
				                WHERE b.equipment_id = e.id
				                  AND b.status IN ('APPROVED', 'ISSUED')
				                  AND b.start_time < ? AND b.end_time > ?) AS booked
				FROM equipment e
				WHERE e.active = 1
				ORDER BY e.category, e.asset_code
				""";
		List<Equipment> list = new ArrayList<>();
		try (Connection con = new DBConnection().getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setObject(1, end);
			ps.setObject(2, start);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					Equipment e = map(rs);
					if (e.isInMaintenance()) {
						e.setSlotState("MAINTENANCE");
					} else {
						e.setSlotState(rs.getBoolean("booked") ? "BOOKED" : "FREE");
					}
					list.add(e);
				}
			}
			return list;
		} catch (SQLException ex) {
			throw new IllegalStateException("Could not check availability.", ex);
		}
	}

	/** Bookable assets with no approved / issued booking in the slot (used for alternatives). */
	public List<Equipment> findFreeForSlot(LocalDateTime start, LocalDateTime end, long excludeEquipmentId) {
		List<Equipment> free = new ArrayList<>();
		for (Equipment e : findAvailability(start, end)) {
			if ("FREE".equals(e.getSlotState()) && e.getId() != excludeEquipmentId) {
				free.add(e);
			}
		}
		return free;
	}

	public Result create(String assetCode, String name, String category, String description) {
		String sql = "INSERT INTO equipment (asset_code, name, category, description, status, active) "
				+ "VALUES (?, ?, ?, ?, 'AVAILABLE', 1)";
		try (Connection con = new DBConnection().getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setString(1, assetCode);
			ps.setString(2, name);
			ps.setString(3, category);
			ps.setString(4, description.isEmpty() ? null : description);
			ps.executeUpdate();
			return Result.ok("Equipment " + assetCode + " added to the vault.");
		} catch (SQLException e) {
			if (e.getErrorCode() == 1062) {
				return Result.error("Asset code " + assetCode + " already exists. Asset codes must be unique.");
			}
			throw new IllegalStateException("Could not add the equipment.", e);
		}
	}

	public Result update(long id, String assetCode, String name, String category, String description) {
		String sql = "UPDATE equipment SET asset_code = ?, name = ?, category = ?, description = ? WHERE id = ?";
		try (Connection con = new DBConnection().getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setString(1, assetCode);
			ps.setString(2, name);
			ps.setString(3, category);
			ps.setString(4, description.isEmpty() ? null : description);
			ps.setLong(5, id);
			ps.executeUpdate();
			return Result.ok("Equipment " + assetCode + " updated.");
		} catch (SQLException e) {
			if (e.getErrorCode() == 1062) {
				return Result.error("Asset code " + assetCode + " already exists. Asset codes must be unique.");
			}
			throw new IllegalStateException("Could not update the equipment.", e);
		}
	}

	/** Moves an asset into or out of maintenance (unavailable for new bookings). */
	public Result setMaintenance(long id, boolean maintenance) {
		try (Connection con = new DBConnection().getConnection()) {
			con.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
			con.setAutoCommit(false);
			try {
				try (PreparedStatement lock = con.prepareStatement("SELECT id FROM equipment WHERE id = ? FOR UPDATE")) {
					lock.setLong(1, id);
					try (ResultSet rs = lock.executeQuery()) {
						if (!rs.next()) {
							con.rollback();
							return Result.error("Equipment not found.");
						}
					}
				}
				Result result = setMaintenance(con, id, maintenance);
				con.commit();
				return result;
			} catch (SQLException | RuntimeException failure) {
				try {
					con.rollback();
				} catch (SQLException rollbackError) {
					failure.addSuppressed(rollbackError);
				}
				throw failure;
			}
		} catch (SQLException ex) {
			throw new IllegalStateException("Could not change the maintenance status.", ex);
		}
	}

	/** Retires (active = 0) or restores an asset. History is never deleted. */
	public Result setActive(long id, boolean active) {
		try (Connection con = new DBConnection().getConnection()) {
			con.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
			con.setAutoCommit(false);
			try {
				try (PreparedStatement lock = con.prepareStatement("SELECT id FROM equipment WHERE id = ? FOR UPDATE")) {
					lock.setLong(1, id);
					try (ResultSet rs = lock.executeQuery()) {
						if (!rs.next()) {
							con.rollback();
							return Result.error("Equipment not found.");
						}
					}
				}
				Result result = setActive(con, id, active);
				con.commit();
				return result;
			} catch (SQLException | RuntimeException failure) {
				try {
					con.rollback();
				} catch (SQLException rollbackError) {
					failure.addSuppressed(rollbackError);
				}
				throw failure;
			}
		} catch (SQLException ex) {
			throw new IllegalStateException("Could not change the equipment status.", ex);
		}
	}

	private Equipment loadForChange(Connection con, long id) throws SQLException {
		try (PreparedStatement ps = con.prepareStatement(BASE + " WHERE e.id = ?")) {
			ps.setObject(1, LocalDateTime.now());
			ps.setLong(2, id);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next() ? map(rs) : null;
			}
		}
	}

	private Result setMaintenance(Connection con, long id, boolean maintenance) throws SQLException {
		Equipment e = loadForChange(con, id);
		if (e == null) {
			return Result.error("Equipment not found.");
		}
		if (maintenance && e.isIssued()) {
			return Result.warn(e.getAssetCode() + " is currently issued. Record its return first.");
		}
		try (PreparedStatement ps = con.prepareStatement("UPDATE equipment SET status = ? WHERE id = ?")) {
			ps.setString(1, maintenance ? Equipment.MAINTENANCE : Equipment.AVAILABLE);
			ps.setLong(2, id);
			ps.executeUpdate();
		}
		if (!maintenance) {
			return Result.ok(e.getAssetCode() + " is back in service.");
		}
		String extra = e.getUpcomingBookings() > 0
				? " It still has " + e.getUpcomingBookings() + " approved booking(s) - review them under Requests."
				: "";
		return Result.ok(e.getAssetCode() + " marked unavailable for maintenance." + extra);
	}

	private Result setActive(Connection con, long id, boolean active) throws SQLException {
		Equipment e = loadForChange(con, id);
		if (e == null) {
			return Result.error("Equipment not found.");
		}
		if (!active && e.isIssued()) {
			return Result.warn(e.getAssetCode() + " is currently issued. Record its return first.");
		}
		try (PreparedStatement ps = con.prepareStatement("UPDATE equipment SET active = ? WHERE id = ?")) {
			ps.setInt(1, active ? 1 : 0);
			ps.setLong(2, id);
			ps.executeUpdate();
		}
		return Result.ok(e.getAssetCode() + (active ? " restored to the vault." : " retired from the vault."));
	}
}
