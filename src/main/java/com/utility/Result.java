package com.utility;

/**
 * Small value object returned by DAO write operations so that controllers can
 * show a coloured flash message (ok / warn / error) without throwing exceptions
 * for ordinary business-rule failures.
 */
public final class Result {

	public static final String OK = "ok";
	public static final String WARN = "warn";
	public static final String ERROR = "error";

	private final String level;
	private final String message;

	private Result(String level, String message) {
		this.level = level;
		this.message = message;
	}

	public static Result ok(String message) {
		return new Result(OK, message);
	}

	public static Result warn(String message) {
		return new Result(WARN, message);
	}

	public static Result error(String message) {
		return new Result(ERROR, message);
	}

	public boolean isOk() {
		return OK.equals(level);
	}

	public String getLevel() {
		return level;
	}

	public String getMessage() {
		return message;
	}
}
