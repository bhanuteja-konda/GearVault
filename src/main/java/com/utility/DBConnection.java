package com.utility;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Single place that knows how to reach MySQL.
 *
 * Defaults match the original project (database university_equipment_tracker,
 * user root / password root on localhost:3306). They can be overridden without
 * touching the code by setting environment variables or JVM system properties:
 *
 *   GV_DB_URL / GV_DB_USER / GV_DB_PASSWORD
 *   -Dgv.db.url=... -Dgv.db.user=... -Dgv.db.password=...
 */
public class DBConnection {

	private static final String DEFAULT_URL = "jdbc:mysql://localhost:3306/university_equipment_tracker_2"
			+ "?useSSL=false&allowPublicKeyRetrieval=true&characterEncoding=UTF-8";
	private static final String DEFAULT_USER = "root";
	private static final String DEFAULT_PASSWORD = "root";

	static {
		try {
			Class.forName("com.mysql.cj.jdbc.Driver");
		} catch (ClassNotFoundException e) {
			throw new ExceptionInInitializerError(e);
		}
	}

	private static String setting(String envName, String propName, String fallback) {
		String value = System.getProperty(propName);
		if (value == null || value.isBlank()) {
			value = System.getenv(envName);
		}
		return (value == null || value.isBlank()) ? fallback : value;
	}

	/** Opens a new connection. Callers must close it (try-with-resources). */
	public Connection getConnection() {
		try {
			return DriverManager.getConnection(setting("GV_DB_URL", "gv.db.url", DEFAULT_URL),
					setting("GV_DB_USER", "gv.db.user", DEFAULT_USER),
					setting("GV_DB_PASSWORD", "gv.db.password", DEFAULT_PASSWORD));
		} catch (SQLException e) {
			throw new IllegalStateException("Could not connect to the GearVault database.", e);
		}
	}
}
