package com.model;

/** Per-category stock numbers for the dashboard capacity bars. */
public class CategoryStock {
	private final String category;
	private final int total;
	private final int ready;

	public CategoryStock(String category, int total, int ready) {
		this.category = category;
		this.total = total;
		this.ready = ready;
	}

	public String getCategory() {
		return category;
	}

	public int getTotal() {
		return total;
	}

	public int getReady() {
		return ready;
	}

	public int getPercent() {
		return total == 0 ? 0 : Math.round(ready * 100f / total);
	}

	/** Bars turn amber when fewer than 3/4 of the assets are ready. */
	public boolean isLow() {
		return getPercent() < 75;
	}
}
