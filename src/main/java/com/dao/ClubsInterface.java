package com.dao;

import java.util.List;

import com.model.ClubOrganizer;
import com.utility.Result;

/** Club organiser accounts managed by the Coordinator. */
public interface ClubsInterface {
	List<ClubOrganizer> findAll();

	/** Creates the club (when new) and its organiser account in one transaction. */
	public Result create(String clubName, String organizerName, String email, String password);

	public Result deactivate(long organizerId);

	public Result activate(long organizerId);

	/** Sets a new temporary password; the organiser must change it at next sign-in. */
	public Result resetPassword(long organizerId, String temporaryPassword);

	/** Deletes the account when it has no booking history; otherwise asks to deactivate. */
	public Result delete(long organizerId);
}
