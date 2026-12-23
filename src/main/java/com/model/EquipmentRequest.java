package com.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** A club's request to use one asset for one event and time slot. */
public class EquipmentRequest {

	public static final String PENDING = "PENDING";
	public static final String APPROVED = "APPROVED";
	public static final String REJECTED = "REJECTED";
	public static final String ISSUED = "ISSUED";
	public static final String RETURNED = "RETURNED";
	public static final String CANCELLED = "CANCELLED";

	private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);
	private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);
	private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a", Locale.ENGLISH);
	private static final DateTimeFormatter INPUT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

	private long id;
	private long clubId;
	private String clubName;
	private long requestedBy;
	private String organizerName;
	private long equipmentId;
	private String assetCode;
	private String equipmentName;
	private String equipmentCategory;
	private String equipmentStatus;
	private boolean equipmentActive;
	private String eventName;
	private String eventDetails;
	private String venue;
	private LocalDateTime start;
	private LocalDateTime end;
	private String status;
	private boolean conflictFlag;
	private String coordinatorNote;
	private LocalDateTime reviewedAt;
	private LocalDateTime issuedAt;
	private LocalDateTime returnedAt;
	private String returnCondition;
	private String returnNotes;
	private LocalDateTime createdAt;

	/** Filled by the review queue: approved / issued bookings that overlap this request. */
	private List<EquipmentRequest> conflicts = new ArrayList<>();
	/** Filled by the review queue / switch page: free assets for this time slot. */
	private List<Equipment> alternatives = new ArrayList<>();

	/* ---------- formatted values used directly by the JSP pages ---------- */

	public String getStartDisplay() {
		return start == null ? "" : STAMP.format(start);
	}

	public String getEndDisplay() {
		return end == null ? "" : STAMP.format(end);
	}

	public String getStartInput() {
		return start == null ? "" : INPUT.format(start);
	}

	public String getEndInput() {
		return end == null ? "" : INPUT.format(end);
	}

	/** Compact slot text, e.g. "15 Dec 2026, 4:00 PM - 6:00 PM". */
	public String getWindowDisplay() {
		if (start == null || end == null) {
			return "";
		}
		if (start.toLocalDate().equals(end.toLocalDate())) {
			return DATE.format(start) + ", " + TIME.format(start) + " – " + TIME.format(end);
		}
		return SHORT_DATE.format(start) + ", " + TIME.format(start) + " → " + SHORT_DATE.format(end) + ", "
				+ TIME.format(end);
	}

	public String getDateDisplay() {
		return start == null ? "" : DATE.format(start);
	}

	public String getTimeDisplay() {
		return (start == null || end == null) ? "" : TIME.format(start) + " – " + TIME.format(end);
	}

	/** Short "due" text for the return list, e.g. "Today, 5:00 PM". */
	public String getDueDisplay() {
		if (end == null) {
			return "";
		}
		LocalDateTime now = LocalDateTime.now();
		if (end.toLocalDate().equals(now.toLocalDate())) {
			return "Today, " + TIME.format(end);
		}
		if (end.toLocalDate().equals(now.toLocalDate().plusDays(1))) {
			return "Tomorrow, " + TIME.format(end);
		}
		if (end.toLocalDate().equals(now.toLocalDate().minusDays(1))) {
			return "Yesterday, " + TIME.format(end);
		}
		return SHORT_DATE.format(end) + ", " + TIME.format(end);
	}

	public String getCreatedDisplay() {
		return createdAt == null ? "" : STAMP.format(createdAt);
	}

	public String getIssuedDisplay() {
		return issuedAt == null ? "" : STAMP.format(issuedAt);
	}

	public String getReturnedDisplay() {
		return returnedAt == null ? "" : STAMP.format(returnedAt);
	}

	public String getReviewedDisplay() {
		return reviewedAt == null ? "" : STAMP.format(reviewedAt);
	}

	/* ---------- derived state ---------- */

	/** Issued and past its end time. */
	public boolean isOverdue() {
		return ISSUED.equals(status) && end != null && end.isBefore(LocalDateTime.now());
	}

	public String getStatusLabel() {
		if (isOverdue()) {
			return "Overdue";
		}
		return switch (status == null ? "" : status) {
		case PENDING -> "Pending";
		case APPROVED -> "Approved";
		case REJECTED -> "Rejected";
		case ISSUED -> "Issued";
		case RETURNED -> "Returned";
		case CANCELLED -> "Cancelled";
		default -> String.valueOf(status);
		};
	}

	public String getStatusBadge() {
		if (isOverdue()) {
			return "badge-danger";
		}
		return switch (status == null ? "" : status) {
		case PENDING -> "badge-warn";
		case APPROVED -> "badge-ok";
		case ISSUED -> "badge-info";
		case RETURNED -> "badge-good";
		case REJECTED -> "badge-danger";
		default -> "badge-neutral";
		};
	}

	public boolean isPending() {
		return PENDING.equals(status);
	}

	public boolean isApproved() {
		return APPROVED.equals(status);
	}

	public boolean isIssuedNow() {
		return ISSUED.equals(status);
	}

	/** Organisers may cancel until the gear has been handed over. */
	public boolean isCancellable() {
		return PENDING.equals(status) || APPROVED.equals(status);
	}

	/* ---------- plain getters / setters ---------- */

	public long getId() {
		return id;
	}

	public void setId(long id) {
		this.id = id;
	}

	public long getClubId() {
		return clubId;
	}

	public void setClubId(long clubId) {
		this.clubId = clubId;
	}

	public String getClubName() {
		return clubName;
	}

	public void setClubName(String clubName) {
		this.clubName = clubName;
	}

	public long getRequestedBy() {
		return requestedBy;
	}

	public void setRequestedBy(long requestedBy) {
		this.requestedBy = requestedBy;
	}

	public String getOrganizerName() {
		return organizerName;
	}

	public void setOrganizerName(String organizerName) {
		this.organizerName = organizerName;
	}

	public long getEquipmentId() {
		return equipmentId;
	}

	public void setEquipmentId(long equipmentId) {
		this.equipmentId = equipmentId;
	}

	public String getAssetCode() {
		return assetCode;
	}

	public void setAssetCode(String assetCode) {
		this.assetCode = assetCode;
	}

	public String getEquipmentName() {
		return equipmentName;
	}

	public void setEquipmentName(String equipmentName) {
		this.equipmentName = equipmentName;
	}

	public String getEquipmentCategory() {
		return equipmentCategory;
	}

	public void setEquipmentCategory(String equipmentCategory) {
		this.equipmentCategory = equipmentCategory;
	}

	public String getEquipmentStatus() {
		return equipmentStatus;
	}

	public void setEquipmentStatus(String equipmentStatus) {
		this.equipmentStatus = equipmentStatus;
	}

	public boolean isEquipmentActive() {
		return equipmentActive;
	}

	public void setEquipmentActive(boolean equipmentActive) {
		this.equipmentActive = equipmentActive;
	}

	public String getEventName() {
		return eventName;
	}

	public void setEventName(String eventName) {
		this.eventName = eventName;
	}

	public String getEventDetails() {
		return eventDetails;
	}

	public void setEventDetails(String eventDetails) {
		this.eventDetails = eventDetails;
	}

	public String getVenue() {
		return venue;
	}

	public void setVenue(String venue) {
		this.venue = venue;
	}

	public LocalDateTime getStart() {
		return start;
	}

	public void setStart(LocalDateTime start) {
		this.start = start;
	}

	public LocalDateTime getEnd() {
		return end;
	}

	public void setEnd(LocalDateTime end) {
		this.end = end;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public boolean isConflictFlag() {
		return conflictFlag;
	}

	public void setConflictFlag(boolean conflictFlag) {
		this.conflictFlag = conflictFlag;
	}

	public String getCoordinatorNote() {
		return coordinatorNote;
	}

	public void setCoordinatorNote(String coordinatorNote) {
		this.coordinatorNote = coordinatorNote;
	}

	public LocalDateTime getReviewedAt() {
		return reviewedAt;
	}

	public void setReviewedAt(LocalDateTime reviewedAt) {
		this.reviewedAt = reviewedAt;
	}

	public LocalDateTime getIssuedAt() {
		return issuedAt;
	}

	public void setIssuedAt(LocalDateTime issuedAt) {
		this.issuedAt = issuedAt;
	}

	public LocalDateTime getReturnedAt() {
		return returnedAt;
	}

	public void setReturnedAt(LocalDateTime returnedAt) {
		this.returnedAt = returnedAt;
	}

	public String getReturnCondition() {
		return returnCondition;
	}

	public void setReturnCondition(String returnCondition) {
		this.returnCondition = returnCondition;
	}

	public String getReturnNotes() {
		return returnNotes;
	}

	public void setReturnNotes(String returnNotes) {
		this.returnNotes = returnNotes;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public List<EquipmentRequest> getConflicts() {
		return conflicts;
	}

	public void setConflicts(List<EquipmentRequest> conflicts) {
		this.conflicts = conflicts;
	}

	public List<Equipment> getAlternatives() {
		return alternatives;
	}

	public void setAlternatives(List<Equipment> alternatives) {
		this.alternatives = alternatives;
	}
}
