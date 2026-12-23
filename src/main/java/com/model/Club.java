package com.model;

public class Club {
	private long id;
	private String name;
	private String category;
	private boolean active;
	private int organizerCount;
	private int requestCount;

	public long getId() {
		return id;
	}

	public void setId(long id) {
		this.id = id;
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

	public boolean isActive() {
		return active;
	}

	public void setActive(boolean active) {
		this.active = active;
	}

	public int getOrganizerCount() {
		return organizerCount;
	}

	public void setOrganizerCount(int organizerCount) {
		this.organizerCount = organizerCount;
	}

	public int getRequestCount() {
		return requestCount;
	}

	public void setRequestCount(int requestCount) {
		this.requestCount = requestCount;
	}
}
