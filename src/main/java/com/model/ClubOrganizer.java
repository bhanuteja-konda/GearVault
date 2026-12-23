package com.model;

public class ClubOrganizer {
    private final String clubName;
    private final Long organizerId;
    private final String organizerName;
    private final String organizerEmail;
    private final boolean active;

    public ClubOrganizer(String clubName, Long organizerId,
                         String organizerName, String organizerEmail,
                         boolean active) {
        this.clubName = clubName;
        this.organizerId = organizerId;
        this.organizerName = organizerName;
        this.organizerEmail = organizerEmail;
        this.active = active;
    }

    public String getClubName() {
        return clubName;
    }

    public Long getOrganizerId() {
        return organizerId;
    }

    public String getOrganizerName() {
        return organizerName;
    }

    public String getOrganizerEmail() {
        return organizerEmail;
    }

    public boolean isActive() {
        return active;
    }
}