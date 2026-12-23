package com.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.model.CategoryStock;
import com.utility.DBConnection;

/** Aggregate numbers for the dashboards and the sidebar badges. */
public class DashboardDAO {

	private static final String READY = """
			e.active = 1 AND e.status = 'AVAILABLE'
			AND NOT EXISTS (SELECT 1 FROM equipment_requests r
			                 WHERE r.equipment_id = e.id AND r.status = 'ISSUED')
			""";

	/** Coordinator KPI numbers. */
	public Map<String, Integer> adminStats() {
		String sql = """
				SELECT
				  (SELECT COUNT(*) FROM equipment WHERE active = 1) AS total,
				  (SELECT COUNT(*) FROM equipment WHERE active = 1 AND status = 'MAINTENANCE') AS maintenance,
				  (SELECT COUNT(*) FROM equipment_requests WHERE status = 'ISSUED') AS issued,
				  (SELECT COUNT(*) FROM equipment_requests WHERE status = 'ISSUED' AND end_time < ?) AS overdue,
				  (SELECT COUNT(*) FROM equipment_requests WHERE status = 'PENDING') AS pending,
				  (SELECT COUNT(*) FROM equipment_requests WHERE status = 'APPROVED') AS approved,
				  (SELECT COUNT(*) FROM equipment e WHERE %s) AS ready,
				  (SELECT COUNT(*) FROM equipment_requests
				    WHERE status = 'PENDING' AND start_time < ?) AS urgent
				""".formatted(READY);
		Map<String, Integer> stats = new LinkedHashMap<>();
		LocalDateTime now = LocalDateTime.now();
		try (Connection con = new DBConnection().getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setObject(1, now);
			ps.setObject(2, now.plusHours(48));
			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next()) {
					for (String key : new String[] { "total", "maintenance", "issued", "overdue", "pending",
							"approved", "ready", "urgent" }) {
						stats.put(key, rs.getInt(key));
					}
				}
			}
			return stats;
		} catch (SQLException e) {
			throw new IllegalStateException("Could not load the dashboard numbers.", e);
		}
	}

	/** Ready / total assets per category. */
	public List<CategoryStock> categoryStock() {
		String sql = "SELECT e.category, COUNT(*) AS total, "
				+ "SUM(CASE WHEN " + READY + " THEN 1 ELSE 0 END) AS ready "
				+ "FROM equipment e WHERE e.active = 1 GROUP BY e.category ORDER BY e.category";
		List<CategoryStock> list = new ArrayList<>();
		try (Connection con = new DBConnection().getConnection();
				PreparedStatement ps = con.prepareStatement(sql);
				ResultSet rs = ps.executeQuery()) {
			while (rs.next()) {
				list.add(new CategoryStock(rs.getString("category"), rs.getInt("total"), rs.getInt("ready")));
			}
			return list;
		} catch (SQLException e) {
			throw new IllegalStateException("Could not load the stock numbers.", e);
		}
	}

	/** Numbers for one club's dashboard. */
	public Map<String, Integer> clubStats(long clubId) {
		String sql = """
				SELECT
				  SUM(CASE WHEN status = 'PENDING' THEN 1 ELSE 0 END) AS pending,
				  SUM(CASE WHEN status = 'APPROVED' THEN 1 ELSE 0 END) AS approved,
				  SUM(CASE WHEN status = 'ISSUED' THEN 1 ELSE 0 END) AS issued,
				  SUM(CASE WHEN status = 'PENDING' AND conflict_flag = 1 THEN 1 ELSE 0 END) AS action,
				  COUNT(*) AS total
				FROM equipment_requests WHERE club_id = ?
				""";
		Map<String, Integer> stats = new LinkedHashMap<>();
		try (Connection con = new DBConnection().getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setLong(1, clubId);
			try (ResultSet rs = ps.executeQuery()) {
				rs.next();
				for (String key : new String[] { "pending", "approved", "issued", "action", "total" }) {
					stats.put(key, rs.getInt(key));
				}
			}
			return stats;
		} catch (SQLException e) {
			throw new IllegalStateException("Could not load the club numbers.", e);
		}
	}

	/** Sidebar / top-bar badge numbers for the Coordinator. */
	public Map<String, Integer> adminNavCounts() {
		String sql = """
				SELECT
				  (SELECT COUNT(*) FROM equipment_requests WHERE status = 'PENDING') AS pending,
				  (SELECT COUNT(*) FROM equipment WHERE active = 1) AS equipment,
				  (SELECT COUNT(*) FROM equipment_requests WHERE status IN ('APPROVED', 'ISSUED')) AS desk,
				  (SELECT COUNT(*) FROM equipment_requests WHERE status = 'ISSUED' AND end_time < ?) AS overdue
				""";
		Map<String, Integer> counts = new LinkedHashMap<>();
		try (Connection con = new DBConnection().getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setObject(1, LocalDateTime.now());
			try (ResultSet rs = ps.executeQuery()) {
				rs.next();
				for (String key : new String[] { "pending", "equipment", "desk", "overdue" }) {
					counts.put(key, rs.getInt(key));
				}
			}
			return counts;
		} catch (SQLException e) {
			throw new IllegalStateException("Could not load the menu counts.", e);
		}
	}

	/** Sidebar badge for organisers: requests that need their attention. */
	public int organizerActionCount(long clubId) {
		String sql = "SELECT COUNT(*) FROM equipment_requests WHERE club_id = ? AND status = 'PENDING' AND conflict_flag = 1";
		try (Connection con = new DBConnection().getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setLong(1, clubId);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next() ? rs.getInt(1) : 0;
			}
		} catch (SQLException e) {
			throw new IllegalStateException("Could not load the menu counts.", e);
		}
	}
}
