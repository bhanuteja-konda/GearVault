package com.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import org.mindrot.jbcrypt.BCrypt;

import com.model.ClubOrganizer;
import com.utility.DBConnection;
import com.utility.Result;

public class ClubOrganizerDAO implements ClubsInterface {

	@Override
	public List<ClubOrganizer> findAll() {
		String sql = """
				SELECT c.name AS club_name,
				       u.id AS organizer_id,
				       u.full_name,
				       u.email,
				       u.active AS organizer_active
				FROM clubs c
				LEFT JOIN users u
				    ON u.club_id = c.id
				    AND u.role = 'ORGANIZER'
				ORDER BY c.name, u.full_name, u.id
				""";

		List<ClubOrganizer> rows = new ArrayList<>();

		try (Connection con = new DBConnection().getConnection();
				PreparedStatement ps = con.prepareStatement(sql);
				ResultSet rs = ps.executeQuery()) {

			while (rs.next()) {
				long id = rs.getLong("organizer_id");
				Long organizerId = rs.wasNull() ? null : id;
				rows.add(new ClubOrganizer(rs.getString("club_name"), organizerId, rs.getString("full_name"),
						rs.getString("email"), rs.getBoolean("organizer_active")));
			}

			return rows;
		} catch (SQLException e) {
			throw new IllegalStateException("Could not load club organizers.", e);
		}
	}

	@Override
	public Result create(String clubName, String organizerName, String email, String password) {

		String saveClubSql = """
				INSERT INTO clubs (name, category, active)
				VALUES (?, 'General', 1)
				ON DUPLICATE KEY UPDATE id = LAST_INSERT_ID(id)
				""";

		String saveOrganizerSql = """
				INSERT INTO users
				    (full_name, email, password_hash, role, club_id,
				     active, must_change_password)
				SELECT ?, ?, ?, 'ORGANIZER', id, 1, 1
				FROM clubs
				WHERE name = ? AND active = 1
				""";

		String passwordHash = BCrypt.hashpw(password, BCrypt.gensalt(12));

		try (Connection con = new DBConnection().getConnection()) {
			con.setAutoCommit(false);

			try (PreparedStatement club = con.prepareStatement(saveClubSql);
					PreparedStatement organizer = con.prepareStatement(saveOrganizerSql)) {

				club.setString(1, clubName);
				club.executeUpdate();

				organizer.setString(1, organizerName);
				organizer.setString(2, email);
				organizer.setString(3, passwordHash);
				organizer.setString(4, clubName);

				if (organizer.executeUpdate() != 1) {
					con.rollback();
					return Result.error("That club is inactive. Activate it under Clubs first.");
				}

				con.commit();
				return Result.ok("Club organizer created. They must change the password at first sign-in.");
			} catch (SQLException e) {
				try {
					con.rollback();
				} catch (SQLException rollbackError) {
					e.addSuppressed(rollbackError);
					throw e;
				}

				if (e.getErrorCode() == 1062) {
					return Result.error("That email is already registered.");
				}

				throw e;
			}
		} catch (SQLException e) {
			throw new IllegalStateException("Could not create the club organizer.", e);
		}
	}

	@Override
	public Result deactivate(long organizerId) {
		return setActive(organizerId, false);
	}

	@Override
	public Result activate(long organizerId) {
		return setActive(organizerId, true);
	}

	private Result setActive(long organizerId, boolean active) {
		String sql = """
				UPDATE users
				SET active = ?
				WHERE id = ? AND role = 'ORGANIZER' AND active = ?
				""";

		try (Connection con = new DBConnection().getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {

			ps.setInt(1, active ? 1 : 0);
			ps.setLong(2, organizerId);
			ps.setInt(3, active ? 0 : 1);
			if (ps.executeUpdate() == 1) {
				return Result.ok(active ? "Organizer re-activated." : "Organizer deactivated. History is kept.");
			}
			return Result.warn(active ? "That organizer is already active." : "No active organizer was found.");
		} catch (SQLException e) {
			throw new IllegalStateException("Could not change the organizer status.", e);
		}
	}

	@Override
	public Result resetPassword(long organizerId, String temporaryPassword) {
		String hash = BCrypt.hashpw(temporaryPassword, BCrypt.gensalt(12));
		String sql = "UPDATE users SET password_hash = ?, must_change_password = 1 WHERE id = ? AND role = 'ORGANIZER'";

		try (Connection con = new DBConnection().getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setString(1, hash);
			ps.setLong(2, organizerId);
			return ps.executeUpdate() == 1
					? Result.ok("Temporary password set. The organizer must choose a new one at next sign-in.")
					: Result.error("Organizer account could not be found.");
		} catch (SQLException e) {
			throw new IllegalStateException("Could not reset the password.", e);
		}
	}

	@Override
	public Result delete(long organizerId) {
		String sql = "DELETE FROM users WHERE id = ? AND role = 'ORGANIZER'";

		try (Connection con = new DBConnection().getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {

			ps.setLong(1, organizerId);

			return ps.executeUpdate() == 1 ? Result.ok("Organizer deleted. The club remains.")
					: Result.error("Organizer account could not be found.");
		} catch (SQLException e) {
			if (e.getErrorCode() == 1451) {
				return Result.warn(
						"This organizer has booking history, so it cannot be deleted. Deactivate the account to keep its history.");
			}
			throw new IllegalStateException("Could not delete the organizer.", e);
		}
	}
}
