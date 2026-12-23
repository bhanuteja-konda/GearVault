package com.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.model.Club;
import com.utility.DBConnection;
import com.utility.Result;

/** Clubs that own organiser accounts and equipment requests. */
public class ClubDAO {

	private static Club map(ResultSet rs) throws SQLException {
		Club club = new Club();
		club.setId(rs.getLong("id"));
		club.setName(rs.getString("name"));
		club.setCategory(rs.getString("category"));
		club.setActive(rs.getBoolean("active"));
		club.setOrganizerCount(rs.getInt("organizer_count"));
		club.setRequestCount(rs.getInt("request_count"));
		return club;
	}

	private static final String SELECT = """
			SELECT c.id, c.name, c.category, c.active,
			       (SELECT COUNT(*) FROM users u
			         WHERE u.club_id = c.id AND u.role = 'ORGANIZER') AS organizer_count,
			       (SELECT COUNT(*) FROM equipment_requests r
			         WHERE r.club_id = c.id) AS request_count
			FROM clubs c
			""";

	public List<Club> findAll() {
		List<Club> clubs = new ArrayList<>();
		try (Connection con = new DBConnection().getConnection();
				PreparedStatement ps = con.prepareStatement(SELECT + " ORDER BY c.name");
				ResultSet rs = ps.executeQuery()) {
			while (rs.next()) {
				clubs.add(map(rs));
			}
			return clubs;
		} catch (SQLException e) {
			throw new IllegalStateException("Could not load clubs.", e);
		}
	}

	public Club findById(long id) {
		try (Connection con = new DBConnection().getConnection();
				PreparedStatement ps = con.prepareStatement(SELECT + " WHERE c.id = ?")) {
			ps.setLong(1, id);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next() ? map(rs) : null;
			}
		} catch (SQLException e) {
			throw new IllegalStateException("Could not load the club.", e);
		}
	}

	public Result create(String name, String category) {
		try (Connection con = new DBConnection().getConnection();
				PreparedStatement ps = con
						.prepareStatement("INSERT INTO clubs (name, category, active) VALUES (?, ?, 1)")) {
			ps.setString(1, name);
			ps.setString(2, category);
			ps.executeUpdate();
			return Result.ok("Club \"" + name + "\" created. Add its organizer under Club Organizers.");
		} catch (SQLException e) {
			if (e.getErrorCode() == 1062) {
				return Result.error("A club with that name already exists.");
			}
			throw new IllegalStateException("Could not create the club.", e);
		}
	}

	public Result update(long id, String name, String category) {
		try (Connection con = new DBConnection().getConnection();
				PreparedStatement ps = con.prepareStatement("UPDATE clubs SET name = ?, category = ? WHERE id = ?")) {
			ps.setString(1, name);
			ps.setString(2, category);
			ps.setLong(3, id);
			ps.executeUpdate();
			return Result.ok("Club updated.");
		} catch (SQLException e) {
			if (e.getErrorCode() == 1062) {
				return Result.error("A club with that name already exists.");
			}
			throw new IllegalStateException("Could not update the club.", e);
		}
	}

	/**
	 * Deactivating a club blocks its organisers from signing in. It is refused
	 * while the club still holds issued equipment.
	 */
	public Result setActive(long id, boolean active) {
		try (Connection con = new DBConnection().getConnection()) {
			con.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
			con.setAutoCommit(false);
			try {
				try (PreparedStatement lock = con.prepareStatement("SELECT id FROM clubs WHERE id = ? FOR UPDATE")) {
					lock.setLong(1, id);
					try (ResultSet rs = lock.executeQuery()) {
						if (!rs.next()) {
							con.rollback();
							return Result.error("Club not found.");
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
		} catch (SQLException e) {
			throw new IllegalStateException("Could not change the club status.", e);
		}
	}

	private Result setActive(Connection con, long id, boolean active) throws SQLException {
		if (!active) {
			try (PreparedStatement check = con.prepareStatement(
					"SELECT COUNT(*) FROM equipment_requests WHERE club_id = ? AND status = 'ISSUED'")) {
				check.setLong(1, id);
				try (ResultSet rs = check.executeQuery()) {
					if (rs.next() && rs.getInt(1) > 0) {
						return Result.warn(
								"This club still holds issued equipment. Record the return before deactivating it.");
					}
				}
			}
		}
		try (PreparedStatement ps = con.prepareStatement("UPDATE clubs SET active = ? WHERE id = ?")) {
			ps.setInt(1, active ? 1 : 0);
			ps.setLong(2, id);
			return ps.executeUpdate() == 1
					? Result.ok(active ? "Club activated." : "Club deactivated. Its organizers can no longer sign in.")
					: Result.error("Club not found.");
		}
	}
}
