package com.utility;

import java.util.List;

/** Suggested equipment categories (the form also accepts a new one). */
public final class Categories {

	public static final List<String> EQUIPMENT = List.of("Audio", "Microphones", "Lighting", "Cameras",
			"Projection & Display", "Power & Cabling", "Stage & Props", "General");

	public static final List<String> CLUB = List.of("Music", "Dance", "Drama", "Media", "Technical", "Sports",
			"Community Service", "Literary", "Cultural", "General");

	private Categories() {
	}
}
