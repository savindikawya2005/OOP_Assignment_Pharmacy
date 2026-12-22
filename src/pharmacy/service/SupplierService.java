package pharmacy.service;

import pharmacy.db.Database;
import pharmacy.exception.AccessDeniedException;
import pharmacy.exception.DuplicateRecordException;
import pharmacy.exception.InvalidInputException;
import pharmacy.model.PurchaseOrder;
import pharmacy.model.Supplier;
import pharmacy.util.FileUtil;
import pharmacy.util.Session;
import pharmacy.util.ValidationUtil;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;

// Member 5: Handles suppliers and supplier purchase orders.
public class SupplierService {

    // --- Supplier CRUD ---

    public void addSupplier(String supplierName, String contactPerson, String phone, String email, String address)
            throws AccessDeniedException, InvalidInputException, DuplicateRecordException, SQLException {
        Session.checkAccess(Session.SUPPLIERS);

        String cleanName = ValidationUtil.requireText(supplierName, "Supplier name", 2);
        String cleanContact = ValidationUtil.requireText(contactPerson, "Contact person", 2);
        String cleanPhone = ValidationUtil.validatePhone(phone);
        String cleanEmail = ValidationUtil.validateEmail(email, false);
        String cleanAddress = ValidationUtil.clean(address);

        Connection conn = null;
        PreparedStatement stmt = null;
        try {
            conn = Database.getConnection();
            if (phoneExists(conn, cleanPhone, 0)) {
                throw new DuplicateRecordException("A supplier with phone " + cleanPhone + " already exists.");
            }
            stmt = conn.prepareStatement(
                    "INSERT INTO suppliers (supplier_name, contact_person, phone, email, address) "
                            + "VALUES (?, ?, ?, ?, ?)");
            stmt.setString(1, cleanName);
            stmt.setString(2, cleanContact);
            stmt.setString(3, cleanPhone);
            stmt.setString(4, cleanEmail.isEmpty() ? null : cleanEmail);
            stmt.setString(5, cleanAddress.isEmpty() ? null : cleanAddress);
            stmt.executeUpdate();
            FileUtil.writeLog(Session.getCurrentUsername(), "Added supplier " + cleanName);
        } finally {
            Database.close(conn, stmt, null);
        }
    }

    public void updateSupplier(int supplierId, String supplierName, String contactPerson,
                               String phone, String email, String address)
            throws AccessDeniedException, InvalidInputException, DuplicateRecordException, SQLException {
        Session.checkAccess(Session.SUPPLIERS);

        String cleanName = ValidationUtil.requireText(supplierName, "Supplier name", 2);
        String cleanContact = ValidationUtil.requireText(contactPerson, "Contact person", 2);
        String cleanPhone = ValidationUtil.validatePhone(phone);
        String cleanEmail = ValidationUtil.validateEmail(email, false);
        String cleanAddress = ValidationUtil.clean(address);

        Connection conn = null;
        PreparedStatement stmt = null;
        try {
            conn = Database.getConnection();
            if (phoneExists(conn, cleanPhone, supplierId)) {
                throw new DuplicateRecordException("Phone number " + cleanPhone + " is already in use.");
            }
            stmt = conn.prepareStatement(
                    "UPDATE suppliers SET supplier_name = ?, contact_person = ?, phone = ?, "
                            + "email = ?, address = ? WHERE supplier_id = ?");
            stmt.setString(1, cleanName);
            stmt.setString(2, cleanContact);
            stmt.setString(3, cleanPhone);
            stmt.setString(4, cleanEmail.isEmpty() ? null : cleanEmail);
            stmt.setString(5, cleanAddress.isEmpty() ? null : cleanAddress);
            stmt.setInt(6, supplierId);
            stmt.executeUpdate();
            FileUtil.writeLog(Session.getCurrentUsername(), "Updated supplier ID " + supplierId);
        } finally {
            Database.close(conn, stmt, null);
        }
    }

    public void deleteSupplier(int supplierId) throws AccessDeniedException, SQLException {
        Session.checkAccess(Session.SUPPLIERS);
        Connection conn = null;
        PreparedStatement stmt = null;
        try {
            conn = Database.getConnection();
            stmt = conn.prepareStatement("DELETE FROM suppliers WHERE supplier_id = ?");
            stmt.setInt(1, supplierId);
            stmt.executeUpdate();
            FileUtil.writeLog(Session.getCurrentUsername(), "Deleted supplier ID " + supplierId);
        } finally {
            Database.close(conn, stmt, null);
        }
    }

    public ArrayList<Supplier> getAllSuppliers() throws SQLException {
        return findSuppliers("");
    }

    public ArrayList<Supplier> findSuppliers(String keyword) throws SQLException {
        ArrayList<Supplier> list = new ArrayList<Supplier>();
        String cleanKey = ValidationUtil.clean(keyword).toLowerCase();

        String sql = "SELECT * FROM suppliers ORDER BY supplier_name ASC";
        if (!cleanKey.isEmpty()) {
            sql = "SELECT * FROM suppliers WHERE LOWER(supplier_name) LIKE ? "
                    + "OR LOWER(contact_person) LIKE ? OR phone LIKE ? ORDER BY supplier_name ASC";
        }

        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = Database.getConnection();
            stmt = conn.prepareStatement(sql);
            if (!cleanKey.isEmpty()) {
                String pattern = "%" + cleanKey + "%";
                stmt.setString(1, pattern);
                stmt.setString(2, pattern);
                stmt.setString(3, pattern);
            }
            rs = stmt.executeQuery();
            while (rs.next()) {
                list.add(new Supplier(
                        rs.getInt("supplier_id"),
                        rs.getString("supplier_name"),
                        rs.getString("contact_person"),
                        rs.getString("phone"),
                        rs.getString("email") != null ? rs.getString("email") : "",
                        rs.getString("address") != null ? rs.getString("address") : ""
                ));
            }
        } finally {
            Database.close(conn, stmt, rs);
        }
        return list;
    }

    // --- Purchase Orders ---

    public void createPurchaseOrder(int supplierId, String rawOrderDate, String rawTotalCost)
            throws AccessDeniedException, InvalidInputException, SQLException {
        Session.checkAccess(Session.SUPPLIERS);

        if (supplierId <= 0) {
            throw new InvalidInputException("Please select a supplier.");
        }
        LocalDate orderDate = ValidationUtil.parseDate(rawOrderDate, "Order date");
        double totalCost = ValidationUtil.parsePositiveDouble(rawTotalCost, "Total cost");
        int createdBy = Session.getCurrentUser().getUserId();

        Connection conn = null;
        PreparedStatement stmt = null;
        try {
            conn = Database.getConnection();
            stmt = conn.prepareStatement(
                    "INSERT INTO purchase_orders (supplier_id, created_by, order_date, total_cost, status) "
                            + "VALUES (?, ?, ?, ?, 'ORDERED')");
            stmt.setInt(1, supplierId);
            stmt.setInt(2, createdBy);
            stmt.setDate(3, Date.valueOf(orderDate));
            stmt.setDouble(4, totalCost);
            stmt.executeUpdate();
            FileUtil.writeLog(Session.getCurrentUsername(),
                    "Created Purchase Order for supplier ID " + supplierId + " (LKR " + totalCost + ")");
        } finally {
            Database.close(conn, stmt, null);
        }
    }

    public void updateOrderStatus(int orderId, String newStatus)
            throws AccessDeniedException, InvalidInputException, SQLException {
        Session.checkAccess(Session.SUPPLIERS);

        String cleanStatus = ValidationUtil.clean(newStatus).toUpperCase();
        if (!cleanStatus.equals("RECEIVED") && !cleanStatus.equals("CANCELLED")) {
            throw new InvalidInputException("Status can only be changed to RECEIVED or CANCELLED.");
        }

        Connection conn = null;
        PreparedStatement stmt = null;
        try {
            conn = Database.getConnection();
            stmt = conn.prepareStatement(
                    "UPDATE purchase_orders SET status = ? WHERE order_id = ? AND status = 'ORDERED'");
            stmt.setString(1, cleanStatus);
            stmt.setInt(2, orderId);
            int updated = stmt.executeUpdate();
            if (updated == 0) {
                throw new InvalidInputException("Only ORDERED purchase orders can be updated.");
            }
            FileUtil.writeLog(Session.getCurrentUsername(),
                    "Marked Purchase Order #" + orderId + " as " + cleanStatus);
        } finally {
            Database.close(conn, stmt, null);
        }
    }

    public void deletePurchaseOrder(int orderId)
            throws AccessDeniedException, InvalidInputException, SQLException {
        Session.checkAccess(Session.SUPPLIERS);
        Connection conn = null;
        PreparedStatement stmt = null;
        try {
            conn = Database.getConnection();
            stmt = conn.prepareStatement(
                    "DELETE FROM purchase_orders WHERE order_id = ? AND status <> 'RECEIVED'");
            stmt.setInt(1, orderId);
            int deleted = stmt.executeUpdate();
            if (deleted == 0) {
                throw new InvalidInputException("Received purchase orders cannot be deleted.");
            }
            FileUtil.writeLog(Session.getCurrentUsername(), "Deleted Purchase Order #" + orderId);
        } finally {
            Database.close(conn, stmt, null);
        }
    }

    public ArrayList<PurchaseOrder> findPurchaseOrders(String keyword) throws AccessDeniedException, SQLException {
        return findPurchaseOrders(keyword, "ALL");
    }

    public ArrayList<PurchaseOrder> findPurchaseOrders(String keyword, String statusFilter)
            throws AccessDeniedException, SQLException {
        Session.checkAccess(Session.SUPPLIERS);

        ArrayList<PurchaseOrder> list = new ArrayList<PurchaseOrder>();
        String cleanKey = ValidationUtil.clean(keyword).toLowerCase();

        StringBuilder sql = new StringBuilder(
                "SELECT po.*, s.supplier_name, u.username AS created_by_name "
                        + "FROM purchase_orders po "
                        + "JOIN suppliers s ON po.supplier_id = s.supplier_id "
                        + "JOIN users u ON po.created_by = u.user_id WHERE 1=1");

        if (!cleanKey.isEmpty()) {
            sql.append(" AND (LOWER(s.supplier_name) LIKE ? OR CAST(po.order_id AS CHAR) LIKE ? OR LOWER(u.username) LIKE ?)");
        }
        if (statusFilter != null && !"ALL".equalsIgnoreCase(statusFilter)) {
            sql.append(" AND po.status = ?");
        }
        sql.append(" ORDER BY po.order_id DESC");

        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;

        try {
            conn = Database.getConnection();
            stmt = conn.prepareStatement(sql.toString());
            int idx = 1;
            if (!cleanKey.isEmpty()) {
                String pattern = "%" + cleanKey + "%";
                stmt.setString(idx++, pattern);
                stmt.setString(idx++, pattern);
                stmt.setString(idx++, pattern);
            }
            if (statusFilter != null && !"ALL".equalsIgnoreCase(statusFilter)) {
                stmt.setString(idx++, statusFilter.toUpperCase());
            }

            rs = stmt.executeQuery();
            while (rs.next()) {
                Date orderSql = rs.getDate("order_date");
                list.add(new PurchaseOrder(
                        rs.getInt("order_id"),
                        rs.getInt("supplier_id"),
                        rs.getString("supplier_name"),
                        rs.getInt("created_by"),
                        rs.getString("created_by_name"),
                        orderSql != null ? orderSql.toLocalDate() : null,
                        rs.getDouble("total_cost"),
                        rs.getString("status")
                ));
            }
        } finally {
            Database.close(conn, stmt, rs);
        }
        return list;
    }

    private boolean phoneExists(Connection conn, String phone, int ignoreId) throws SQLException {
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            stmt = conn.prepareStatement(
                    "SELECT COUNT(*) FROM suppliers WHERE phone = ? AND supplier_id <> ?");
            stmt.setString(1, phone);
            stmt.setInt(2, ignoreId);
            rs = stmt.executeQuery();
            return rs.next() && rs.getInt(1) > 0;
        } finally {
            Database.close(null, stmt, rs);
        }
    }
}
