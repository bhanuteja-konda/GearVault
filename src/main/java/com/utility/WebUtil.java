package com.utility;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/** Small request / session helpers shared by the controllers. */
public final class WebUtil {

	public static final DateTimeFormatter INPUT_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

	private WebUtil() {
	}

	/** Trimmed request parameter, never null. */
	public static String field(HttpServletRequest request, String name) {
		String value = request.getParameter(name);
		return value == null ? "" : value.strip();
	}

	/** Positive long parameter, or null when missing / invalid. */
	public static Long id(HttpServletRequest request, String name) {
		String value = request.getParameter(name);
		if (value == null) {
			return null;
		}
		try {
			long parsed = Long.parseLong(value.strip());
			return parsed > 0 ? parsed : null;
		} catch (NumberFormatException e) {
			return null;
		}
	}

	/** Parses a value from an HTML datetime-local input; null when invalid. */
	public static LocalDateTime dateTime(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		try {
			String text = value.strip();
			if (text.length() > 16) {
				text = text.substring(0, 16);
			}
			return LocalDateTime.parse(text, INPUT_FORMAT);
		} catch (DateTimeParseException e) {
			return null;
		}
	}

	/** Stores a one-time message that the next rendered page shows and removes. */
	public static void flash(HttpSession session, String level, String message) {
		session.setAttribute("flashLevel", level);
		session.setAttribute("flashMessage", message);
	}

	public static void flash(HttpSession session, Result result) {
		flash(session, result.getLevel(), result.getMessage());
	}

	/** Escapes text for inclusion inside a JSON string literal. */
	public static String jsonEscape(String text) {
		if (text == null) {
			return "";
		}
		StringBuilder out = new StringBuilder(text.length() + 8);
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			switch (c) {
			case '"' -> out.append("\\\"");
			case '\\' -> out.append("\\\\");
			case '\n' -> out.append("\\n");
			case '\r' -> out.append("\\r");
			case '\t' -> out.append("\\t");
			default -> {
				if (c < 0x20) {
					out.append(String.format("\\u%04x", (int) c));
				} else {
					out.append(c);
				}
			}
			}
		}
		return out.toString();
	}
}
