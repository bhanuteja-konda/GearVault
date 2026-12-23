package com.dao;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;

import org.mindrot.jbcrypt.BCrypt;

import com.model.User;
import com.utility.DBConnection;

public class UserDAO implements UserInterfaceDAO {

	/** Used to spend the same time on unknown accounts as on known ones. */
	private static volatile String dummyHash;

	private static String dummyHash() {
		String hash = dummyHash;
		if (hash == null) {
			hash = BCrypt.hashpw("gearvault-dummy-password", BCrypt.gensalt(12));
			dummyHash = hash;
		}
		return hash;
	}

	private static boolean passwordUsable(String password) {
		return password != null && !password.isBlank() && password.getBytes(StandardCharsets.UTF_8).length <= 72;
	}

	private static boolean matches(String password, String hash) {
		try {
			return hash != null && BCrypt.checkpw(password, hash);
		} catch (IllegalArgumentException e) {
			return false;
		}
	}

	@Override
	public boolean isValidAdmin(String username, String password) {
		return authenticate(username, password, User.COORDINATOR) != null;
	}

	@Override
	public User authenticate(String identifier, String password, String role) {
		if (identifier == null || identifier.isBlank() || !passwordUsable(password)
				|| (!User.COORDINATOR.equals(role) && !User.ORGANIZER.equals(role))) {
			return null;
		}

		String sql = """
				SELECT u.id, u.full_name, u.email, u.password_hash, u.role, u.club_id,
				       u.active, u.must_change_password, c.name AS club_name
				FROM users u
				LEFT JOIN clubs c ON c.id = u.club_id
				WHERE (u.email = ? OR u.full_name = ?)
				  AND u.role = ?
				  AND u.active = 1
				  AND (u.role = 'COORDINATOR' OR c.active = 1)
				""";

		String name = identifier.strip();
		User found = null;

		try (Connection con = new DBConnection().getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setString(1, name);
			ps.setString(2, name);
			ps.setString(3, role);

			boolean anyRow = false;
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					anyRow = true;
					if (found == null && matches(password, rs.getString("password_hash"))) {
						User user = new User();
						user.setId(rs.getLong("id"));
						user.setFullName(rs.getString("full_name"));
						user.setEmail(rs.getString("email"));
						user.setRole(rs.getString("role"));
						long clubId = rs.getLong("club_id");
						user.setClubId(rs.wasNull() ? null : clubId);
						user.setClubName(rs.getString("club_name"));
						user.setActive(rs.getBoolean("active"));
						user.setMustChangePassword(rs.getBoolean("must_change_password"));
						found = user;
					}
				}
			}

			if (!anyRow) {
				matches(password, dummyHash());
			}

			if (found != null) {
				try (PreparedStatement stamp = con.prepareStatement("UPDATE users SET last_login = ? WHERE id = ?")) {
					stamp.setObject(1, LocalDateTime.now());
					stamp.setLong(2, found.getId());
					stamp.executeUpdate();
				}
			}
			return found;
		} catch (SQLException e) {
			throw new IllegalStateException("Could not check the account.", e);
		}
	}

	@Override
	public boolean isActive(long userId) {
		String sql = """
				SELECT 1 FROM users u LEFT JOIN clubs c ON c.id = u.club_id
				WHERE u.id = ? AND u.active = 1 AND (u.role = 'COORDINATOR' OR c.active = 1)
				""";
		try (Connection con = new DBConnection().getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setLong(1, userId);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next();
			}
		} catch (SQLException e) {
			throw new IllegalStateException("Could not check the account status.", e);
		}
	}

	@Override
	public boolean verifyPassword(long userId, String password) {
		if (!passwordUsable(password)) {
			return false;
		}
		try (Connection con = new DBConnection().getConnection();
				PreparedStatement ps = con.prepareStatement("SELECT password_hash FROM users WHERE id = ?")) {
			ps.setLong(1, userId);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next() && matches(password, rs.getString(1));
			}
		} catch (SQLException e) {
			throw new IllegalStateException("Could not verify the password.", e);
		}
	}

	@Override
	public boolean updatePassword(long userId, String newPassword) {
		if (!passwordUsable(newPassword)) {
			return false;
		}
		String hash = BCrypt.hashpw(newPassword, BCrypt.gensalt(12));
		try (Connection con = new DBConnection().getConnection();
				PreparedStatement ps = con.prepareStatement(
						"UPDATE users SET password_hash = ?, must_change_password = 0 WHERE id = ? AND active = 1")) {
			ps.setString(1, hash);
			ps.setLong(2, userId);
			return ps.executeUpdate() == 1;
		} catch (SQLException e) {
			throw new IllegalStateException("Could not update the password.", e);
		}
	}
}
