package com.dao;

import com.model.User;

public interface UserInterfaceDAO {

	/** True when the name / email and password belong to an active Coordinator. */
	public boolean isValidAdmin(String username, String password);

	/**
	 * Checks the name or email and the BCrypt password for the given role.
	 *
	 * @return the signed-in user, or null when the credentials are wrong
	 */
	public User authenticate(String identifier, String password, String role);

	/** True while the account exists and is still active (checked on every request). */
	public boolean isActive(long userId);

	/** True when the plain password matches the stored BCrypt hash of this user. */
	public boolean verifyPassword(long userId, String password);

	/** Stores a new BCrypt hash and clears the must-change-password flag. */
	public boolean updatePassword(long userId, String newPassword);
}
