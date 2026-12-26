package pharmacy.service;

import pharmacy.db.Database;
import pharmacy.exception.AccessDeniedException;
import pharmacy.model.Medicine;
import pharmacy.model.PurchaseOrder;
import pharmacy.model.Reportable;
import pharmacy.model.Sale;
import pharmacy.util.FileUtil;
import pharmacy.util.Session;

import java.io.File;
import java.io.IOException;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

// Member 6: Generates sales, inventory, and purchase summary reports and text exports.
public class ReportService {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public HashMap<String, Double> getSalesByPaymentMethod() throws AccessDeniedException, SQLException {
        Session.checkAccess(Session.REPORTS);
        HashMap<String, Double> totals = new HashMap<String, Double>();

        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = Database.getConnection();
            stmt = conn.prepareStatement(
                    "SELECT payment_method, SUM(total_amount) AS total FROM sales GROUP BY payment_method");
            rs = stmt.executeQuery();
            while (rs.next()) {
                totals.put(rs.getString("payment_method"), rs.getDouble("total"));
            }
        } finally {
            Database.close(conn, stmt, rs);
        }
        return totals;
    }

    public HashMap<String, Integer> getPurchaseCountsByStatus() throws AccessDeniedException, SQLException {
        Session.checkAccess(Session.REPORTS);
        HashMap<String, Integer> counts = new HashMap<String, Integer>();
        counts.put("ORDERED", 0);
        counts.put("RECEIVED", 0);
        counts.put("CANCELLED", 0);

        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = Database.getConnection();
            stmt = conn.prepareStatement(
                    "SELECT status, COUNT(*) AS cnt FROM purchase_orders GROUP BY status");
            rs = stmt.executeQuery();
            while (rs.next()) {
                counts.put(rs.getString("status"), rs.getInt("cnt"));
            }
        } finally {
            Database.close(conn, stmt, rs);
        }
        return counts;
    }

    public ArrayList<Sale> getSalesReport() throws AccessDeniedException, SQLException {
        Session.checkAccess(Session.REPORTS);
        ArrayList<Sale> list = new ArrayList<Sale>();

        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = Database.getConnection();
            String sql = "SELECT s.*, c.full_name AS customer_name, u.username AS cashier_name "
                    + "FROM sales s "
                    + "JOIN customers c ON s.customer_id = c.customer_id "
                    + "JOIN users u ON s.cashier_id = u.user_id "
                    + "ORDER BY s.sale_date DESC";
            stmt = conn.prepareStatement(sql);
            rs = stmt.executeQuery();
            while (rs.next()) {
                Timestamp ts = rs.getTimestamp("sale_date");
                int rxRaw = rs.getInt("prescription_id");
                Integer rxId = rs.wasNull() ? null : rxRaw;
                list.add(new Sale(
                        rs.getInt("sale_id"),
                        rs.getInt("customer_id"),
                        rs.getString("customer_name"),
                        rs.getInt("cashier_id"),
                        rs.getString("cashier_name"),
                        rxId,
                        ts != null ? ts.toLocalDateTime() : null,
                        rs.getDouble("total_amount"),
                        rs.getString("payment_method")
                ));
            }
        } finally {
            Database.close(conn, stmt, rs);
        }
        return list;
    }

    public ArrayList<Medicine> getInventoryReport() throws AccessDeniedException, SQLException {
        Session.checkAccess(Session.REPORTS);
        ArrayList<Medicine> list = new ArrayList<Medicine>();

        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = Database.getConnection();
            String sql = "SELECT m.*, s.supplier_name FROM medicines m "
                    + "LEFT JOIN suppliers s ON m.supplier_id = s.supplier_id "
                    + "ORDER BY m.expiry_date ASC";
            stmt = conn.prepareStatement(sql);
            rs = stmt.executeQuery();
            while (rs.next()) {
                Date exp = rs.getDate("expiry_date");
                list.add(new Medicine(
                        rs.getInt("medicine_id"),
                        rs.getInt("supplier_id"),
                        rs.getString("supplier_name") != null ? rs.getString("supplier_name") : "",
                        rs.getString("medicine_name"),
                        rs.getString("category"),
                        rs.getString("batch_no"),
                        rs.getDouble("unit_price"),
                        rs.getInt("stock_qty"),
                        exp != null ? exp.toLocalDate() : null,
                        rs.getBoolean("requires_rx")
                ));
            }
        } finally {
            Database.close(conn, stmt, rs);
        }
        return list;
    }

    public ArrayList<PurchaseOrder> getPurchaseReport() throws AccessDeniedException, SQLException {
        Session.checkAccess(Session.REPORTS);
        ArrayList<PurchaseOrder> list = new ArrayList<PurchaseOrder>();

        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = Database.getConnection();
            String sql = "SELECT po.*, s.supplier_name, u.username AS created_by_name "
                    + "FROM purchase_orders po "
                    + "JOIN suppliers s ON po.supplier_id = s.supplier_id "
                    + "JOIN users u ON po.created_by = u.user_id "
                    + "ORDER BY po.order_date DESC";
            stmt = conn.prepareStatement(sql);
            rs = stmt.executeQuery();
            while (rs.next()) {
                Date d = rs.getDate("order_date");
                list.add(new PurchaseOrder(
                        rs.getInt("order_id"),
                        rs.getInt("supplier_id"),
                        rs.getString("supplier_name"),
                        rs.getInt("created_by"),
                        rs.getString("created_by_name"),
                        d != null ? d.toLocalDate() : null,
                        rs.getDouble("total_cost"),
                        rs.getString("status")
                ));
            }
        } finally {
            Database.close(conn, stmt, rs);
        }
        return list;
    }

    public int countTableRows(String tableName) throws AccessDeniedException, SQLException {
        Session.checkAccess(Session.REPORTS);
        if (!tableName.equals("users") && !tableName.equals("customers")
                && !tableName.equals("prescriptions") && !tableName.equals("suppliers")) {
            return 0;
        }

        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = Database.getConnection();
            stmt = conn.prepareStatement("SELECT COUNT(*) FROM " + tableName);
            rs = stmt.executeQuery();
            return rs.next() ? rs.getInt(1) : 0;
        } finally {
            Database.close(conn, stmt, rs);
        }
    }

    // Exports a formatted summary using the Reportable interface
    public File exportReport(String title, ArrayList<Reportable> records, HashMap<String, Double> paymentTotals)
            throws AccessDeniedException, IOException {
        Session.checkAccess(Session.REPORTS);

        StringBuilder sb = new StringBuilder();
        sb.append("====================================================\n");
        sb.append("PHARMACARE - ").append(title.toUpperCase()).append("\n");
        sb.append("Generated By: ").append(Session.getCurrentUsername()).append("\n");
        sb.append("Generated At: ").append(LocalDateTime.now().format(TIME_FMT)).append("\n");
        sb.append("====================================================\n\n");

        if (paymentTotals != null && !paymentTotals.isEmpty()) {
            sb.append("Sales by Payment Method:\n");
            for (Map.Entry<String, Double> entry : paymentTotals.entrySet()) {
                sb.append(String.format("  %-15s : LKR %.2f\n", entry.getKey(), entry.getValue()));
            }
            sb.append("\n");
        }

        sb.append("Records (").append(records.size()).append("):\n");
        sb.append("----------------------------------------------------\n");
        for (int i = 0; i < records.size(); i++) {
            sb.append((i + 1)).append(". ").append(records.get(i).toReportLine()).append("\n");
        }
        sb.append("====================================================\n");

        File out = FileUtil.exportTextFile("report", "txt", sb.toString());
        FileUtil.writeLog(Session.getCurrentUsername(), "Exported report: " + title);
        return out;
    }
}
