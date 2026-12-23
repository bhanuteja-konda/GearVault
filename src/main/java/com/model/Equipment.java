package com.model;

/** One physical asset (for example MIC-01). */
public class Equipment {
	public static final String AVAILABLE = "AVAILABLE";
	public static final String MAINTENANCE = "MAINTENANCE";

	private long id;
	private String assetCode;
	private String name;
	private String category;
	private String description;
	private String status;
	private boolean active;

	/** True while the asset is out with a club (an ISSUED request exists). */
	private boolean issued;
	/** Approved / issued bookings that have not finished yet. */
	private int upcomingBookings;
	/** FREE, BOOKED or MAINTENANCE for the time slot that was searched (organiser browse). */
	private String slotState;

	public long getId() {
		return id;
	}

	public void setId(long id) {
		this.id = id;
	}

	public String getAssetCode() {
		return assetCode;
	}

	public void setAssetCode(String assetCode) {
		this.assetCode = assetCode;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getCategory() {
		return category;
	}

	public void setCategory(String category) {
		this.category = category;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public boolean isActive() {
		return active;
	}

	public void setActive(boolean active) {
		this.active = active;
	}

	public boolean isIssued() {
		return issued;
	}

	public void setIssued(boolean issued) {
		this.issued = issued;
	}

	public int getUpcomingBookings() {
		return upcomingBookings;
	}

	public void setUpcomingBookings(int upcomingBookings) {
		this.upcomingBookings = upcomingBookings;
	}

	public String getSlotState() {
		return slotState;
	}

	public void setSlotState(String slotState) {
		this.slotState = slotState;
	}

	public boolean isInMaintenance() {
		return MAINTENANCE.equals(status);
	}

	/** True when new requests may be made for this asset. */
	public boolean isBookable() {
		return active && AVAILABLE.equals(status);
	}

	/** Text shown in the status badge. */
	public String getStateLabel() {
		if (!active) {
			return "Retired";
		}
		if (isInMaintenance()) {
			return "Maintenance";
		}
		return issued ? "Issued" : "Available";
	}

	/** CSS badge class for the status badge. */
	public String getStateBadge() {
		if (!active) {
			return "badge-neutral";
		}
		if (isInMaintenance()) {
			return "badge-warn";
		}
		return issued ? "badge-info" : "badge-good";
	}
}
