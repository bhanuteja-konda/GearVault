package com.model;

import java.io.Serializable;

/** Signed-in account (loaded by UserDAO.authenticate and kept in the HttpSession). */
public class User implements Serializable {
	private static final long serialVersionUID = 1L;

	public static final String COORDINATOR = "COORDINATOR";
	public static final String ORGANIZER = "ORGANIZER";

	private long id;
	private String fullName;
	private String email;
	private String role;
	private Long clubId;
	private String clubName;
	private boolean active;
	private boolean mustChangePassword;

	public User() {
	}

	public long getId() {
		return id;
	}

	public void setId(long id) {
		this.id = id;
	}

	public String getFullName() {
		return fullName;
	}

	public void setFullName(String fullName) {
		this.fullName = fullName;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getRole() {
		return role;
	}

	public void setRole(String role) {
		this.role = role;
	}

	public Long getClubId() {
		return clubId;
	}

	public void setClubId(Long clubId) {
		this.clubId = clubId;
	}

	public String getClubName() {
		return clubName;
	}

	public void setClubName(String clubName) {
		this.clubName = clubName;
	}

	public boolean isActive() {
		return active;
	}

	public void setActive(boolean active) {
		this.active = active;
	}

	public boolean isMustChangePassword() {
		return mustChangePassword;
	}

	public void setMustChangePassword(boolean mustChangePassword) {
		this.mustChangePassword = mustChangePassword;
	}

	public boolean isCoordinator() {
		return COORDINATOR.equals(role);
	}

	public boolean isOrganizer() {
		return ORGANIZER.equals(role);
	}
}
