package pharmacy.service;

import pharmacy.db.Database;
import pharmacy.exception.AccessDeniedException;
import pharmacy.exception.DuplicateRecordException;
import pharmacy.exception.InvalidInputException;
import pharmacy.model.Customer;
import pharmacy.model.Prescription;
import pharmacy.model.PrescriptionItem;
import pharmacy.util.FileUtil;
import pharmacy.util.Session;
import pharmacy.util.ValidationUtil;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;

// Member 4: Handles customer records and prescription entry/approval workflow.
public class PrescriptionService {

    // --- Customer CRUD ---

    public void addCustomer(String fullName, String phone, String email, String address)
            throws AccessDeniedException, InvalidInputException, DuplicateRecordException, SQLException {
        Session.checkAccess(Session.PRESCRIPTIONS);

        String cleanName = ValidationUtil.requireText(fullName, "Customer name", 2);
        String cleanPhone = ValidationUtil.validatePhone(phone);
        String cleanEmail = ValidationUtil.validateEmail(email, false);
        String cleanAddress = ValidationUtil.clean(address);

        Connection conn = null;
        PreparedStatement stmt = null;
        try {
            conn = Database.getConnection();
            if (phoneExists(conn, cleanPhone, 0)) {
                throw new DuplicateRecordException("A customer with phone " + cleanPhone + " already exists.");
            }
            stmt = conn.prepareStatement(
                    "INSERT INTO customers (full_name, phone, email, address) VALUES (?, ?, ?, ?)");
            stmt.setString(1, cleanName);
            stmt.setString(2, cleanPhone);
            stmt.setString(3, cleanEmail.isEmpty() ? null : cleanEmail);
            stmt.setString(4, cleanAddress.isEmpty() ? null : cleanAddress);
            stmt.executeUpdate();
            FileUtil.writeLog(Session.getCurrentUsername(), "Added customer " + cleanName);
        } finally {
            Database.close(conn, stmt, null);
        }
    }

    public void updateCustomer(int customerId, String fullName, String phone, String email, String address)
            throws AccessDeniedException, InvalidInputException, DuplicateRecordException, SQLException {
        Session.checkAccess(Session.PRESCRIPTIONS);

        String cleanName = ValidationUtil.requireText(fullName, "Customer name", 2);
        String cleanPhone = ValidationUtil.validatePhone(phone);
        String cleanEmail = ValidationUtil.validateEmail(email, false);
        String cleanAddress = ValidationUtil.clean(address);

        Connection conn = null;
        PreparedStatement stmt = null;
        try {
            conn = Database.getConnection();
            if (phoneExists(conn, cleanPhone, customerId)) {
                throw new DuplicateRecordException("Phone number " + cleanPhone + " is already in use.");
            }
            stmt = conn.prepareStatement(
                    "UPDATE customers SET full_name = ?, phone = ?, email = ?, address = ? WHERE customer_id = ?");
            stmt.setString(1, cleanName);
            stmt.setString(2, cleanPhone);
            stmt.setString(3, cleanEmail.isEmpty() ? null : cleanEmail);
            stmt.setString(4, cleanAddress.isEmpty() ? null : cleanAddress);
            stmt.setInt(5, customerId);
            stmt.executeUpdate();
            FileUtil.writeLog(Session.getCurrentUsername(), "Updated customer ID " + customerId);
        } finally {
            Database.close(conn, stmt, null);
        }
    }

    public void deleteCustomer(int customerId) throws AccessDeniedException, SQLException {
        Session.checkAccess(Session.PRESCRIPTIONS);
        Connection conn = null;
        PreparedStatement stmt = null;
        try {
            conn = Database.getConnection();
            stmt = conn.prepareStatement("DELETE FROM customers WHERE customer_id = ?");
            stmt.setInt(1, customerId);
            stmt.executeUpdate();
            FileUtil.writeLog(Session.getCurrentUsername(), "Deleted customer ID " + customerId);
        } finally {
            Database.close(conn, stmt, null);
        }
    }

    public ArrayList<Customer> findCustomers(String keyword) throws SQLException {
        ArrayList<Customer> list = new ArrayList<Customer>();
        String cleanKey = ValidationUtil.clean(keyword).toLowerCase();

        String sql = "SELECT * FROM customers ORDER BY full_name ASC";
        if (!cleanKey.isEmpty()) {
            sql = "SELECT * FROM customers WHERE LOWER(full_name) LIKE ? OR phone LIKE ? ORDER BY full_name ASC";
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
            }
            rs = stmt.executeQuery();
            while (rs.next()) {
                list.add(new Customer(
                        rs.getInt("customer_id"),
                        rs.getString("full_name"),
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

    // --- Prescription Workflow ---

    public void addPrescription(int customerId, String doctorName, String rawIssuedDate,
                                ArrayList<PrescriptionItem> items)
            throws AccessDeniedException, InvalidInputException, SQLException {
        Session.checkAccess(Session.PRESCRIPTIONS);

        if (customerId <= 0) {
            throw new InvalidInputException("Please select a customer.");
        }
        String cleanDoctor = ValidationUtil.requireText(doctorName, "Doctor name", 3);
        LocalDate issuedDate = ValidationUtil.parseDate(rawIssuedDate, "Issued date");
        if (items == null || items.isEmpty()) {
            throw new InvalidInputException("Add at least one medicine item to the prescription.");
        }

        Connection conn = null;
        PreparedStatement rxStmt = null;
        PreparedStatement itemStmt = null;
        ResultSet keys = null;

        try {
            conn = Database.getConnection();
            conn.setAutoCommit(false);

            rxStmt = conn.prepareStatement(
                    "INSERT INTO prescriptions (customer_id, doctor_name, issued_date, status) VALUES (?, ?, ?, 'PENDING')",
                    Statement.RETURN_GENERATED_KEYS);
            rxStmt.setInt(1, customerId);
            rxStmt.setString(2, cleanDoctor);
            rxStmt.setDate(3, Date.valueOf(issuedDate));
            rxStmt.executeUpdate();

            keys = rxStmt.getGeneratedKeys();
            if (!keys.next()) {
                throw new SQLException("Could not get generated prescription ID.");
            }
            int rxId = keys.getInt(1);

            itemStmt = conn.prepareStatement(
                    "INSERT INTO prescription_items (prescription_id, medicine_id, dosage, quantity) VALUES (?, ?, ?, ?)");
            for (int i = 0; i < items.size(); i++) {
                PrescriptionItem item = items.get(i);
                itemStmt.setInt(1, rxId);
                itemStmt.setInt(2, item.getMedicineId());
                itemStmt.setString(3, item.getDosage());
                itemStmt.setInt(4, item.getQuantity());
                itemStmt.executeUpdate();
            }

            conn.commit();
            FileUtil.writeLog(Session.getCurrentUsername(), "Added Prescription RX-" + rxId);
        } catch (SQLException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ignored) {
                }
            }
            throw e;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                } catch (SQLException ignored) {
                }
            }
            Database.close(null, itemStmt, null);
            Database.close(conn, rxStmt, keys);
        }
    }

    public void approvePrescription(int prescriptionId)
            throws AccessDeniedException, InvalidInputException, SQLException {
        Session.checkAccess(Session.PRESCRIPTIONS);
        int verifierId = Session.getCurrentUser().getUserId();

        Connection conn = null;
        PreparedStatement stmt = null;
        try {
            conn = Database.getConnection();
            stmt = conn.prepareStatement(
                    "UPDATE prescriptions SET status = 'APPROVED', verified_by = ? "
                            + "WHERE prescription_id = ? AND status = 'PENDING'");
            stmt.setInt(1, verifierId);
            stmt.setInt(2, prescriptionId);
            int updated = stmt.executeUpdate();
            if (updated == 0) {
                throw new InvalidInputException("Only PENDING prescriptions can be approved.");
            }
            FileUtil.writeLog(Session.getCurrentUsername(), "Approved Prescription RX-" + prescriptionId);
        } finally {
            Database.close(conn, stmt, null);
        }
    }

    public void deletePrescription(int prescriptionId)
            throws AccessDeniedException, InvalidInputException, SQLException {
        Session.checkAccess(Session.PRESCRIPTIONS);
        Connection conn = null;
        PreparedStatement stmt = null;
        try {
            conn = Database.getConnection();
            stmt = conn.prepareStatement(
                    "DELETE FROM prescriptions WHERE prescription_id = ? AND status = 'PENDING'");
            stmt.setInt(1, prescriptionId);
            int deleted = stmt.executeUpdate();
            if (deleted == 0) {
                throw new InvalidInputException("Only PENDING prescriptions can be deleted.");
            }
            FileUtil.writeLog(Session.getCurrentUsername(), "Deleted Prescription RX-" + prescriptionId);
        } finally {
            Database.close(conn, stmt, null);
        }
    }

    public ArrayList<Prescription> findPrescriptions(String keyword) throws AccessDeniedException, SQLException {
        return findPrescriptions(keyword, "ALL");
    }

    public ArrayList<Prescription> findPrescriptions(String keyword, String statusFilter)
            throws AccessDeniedException, SQLException {
        Session.checkAccess(Session.PRESCRIPTIONS);
        return queryPrescriptions(keyword, statusFilter);
    }

    // Used by Sales dialog so Cashier can pick an APPROVED prescription during checkout
    public ArrayList<Prescription> getApprovedPrescriptions() throws SQLException {
        return queryPrescriptions("", "APPROVED");
    }

    private ArrayList<Prescription> queryPrescriptions(String keyword, String statusFilter) throws SQLException {
        ArrayList<Prescription> list = new ArrayList<Prescription>();
        String cleanKey = ValidationUtil.clean(keyword).toLowerCase();

        StringBuilder sql = new StringBuilder(
                "SELECT p.*, c.full_name AS customer_name, u.username AS verified_by_name "
                        + "FROM prescriptions p "
                        + "JOIN customers c ON p.customer_id = c.customer_id "
                        + "LEFT JOIN users u ON p.verified_by = u.user_id WHERE 1=1");

        if (!cleanKey.isEmpty()) {
            sql.append(" AND (LOWER(c.full_name) LIKE ? OR LOWER(p.doctor_name) LIKE ? OR CAST(p.prescription_id AS CHAR) LIKE ?)");
        }
        if (statusFilter != null && !"ALL".equalsIgnoreCase(statusFilter)) {
            sql.append(" AND p.status = ?");
        }
        sql.append(" ORDER BY p.prescription_id DESC");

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
                int rxId = rs.getInt("prescription_id");
                int vRaw = rs.getInt("verified_by");
                Integer verifiedBy = rs.wasNull() ? null : vRaw;
                Date issuedSql = rs.getDate("issued_date");

                Prescription rx = new Prescription(
                        rxId,
                        rs.getInt("customer_id"),
                        rs.getString("customer_name"),
                        verifiedBy,
                        rs.getString("verified_by_name") != null ? rs.getString("verified_by_name") : "-",
                        rs.getString("doctor_name"),
                        issuedSql != null ? issuedSql.toLocalDate() : null,
                        rs.getString("status")
                );
                rx.setItems(loadItems(conn, rxId));
                list.add(rx);
            }
        } finally {
            Database.close(conn, stmt, rs);
        }
        return list;
    }

    private ArrayList<PrescriptionItem> loadItems(Connection conn, int rxId) throws SQLException {
        ArrayList<PrescriptionItem> items = new ArrayList<PrescriptionItem>();
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            stmt = conn.prepareStatement(
                    "SELECT pi.*, m.medicine_name FROM prescription_items pi "
                            + "JOIN medicines m ON pi.medicine_id = m.medicine_id "
                            + "WHERE pi.prescription_id = ?");
            stmt.setInt(1, rxId);
            rs = stmt.executeQuery();
            while (rs.next()) {
                items.add(new PrescriptionItem(
                        rs.getInt("rx_item_id"),
                        rs.getInt("prescription_id"),
                        rs.getInt("medicine_id"),
                        rs.getString("medicine_name"),
                        rs.getString("dosage"),
                        rs.getInt("quantity")
                ));
            }
        } finally {
            Database.close(null, stmt, rs);
        }
        return items;
    }

    private boolean phoneExists(Connection conn, String phone, int ignoreId) throws SQLException {
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            stmt = conn.prepareStatement(
                    "SELECT COUNT(*) FROM customers WHERE phone = ? AND customer_id <> ?");
            stmt.setString(1, phone);
            stmt.setInt(2, ignoreId);
            rs = stmt.executeQuery();
            return rs.next() && rs.getInt(1) > 0;
        } finally {
            Database.close(null, stmt, rs);
        }
    }
}
