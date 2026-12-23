package pharmacy.service;

import pharmacy.db.Database;
import pharmacy.exception.AccessDeniedException;
import pharmacy.exception.DuplicateRecordException;
import pharmacy.exception.InvalidInputException;
import pharmacy.model.Medicine;
import pharmacy.model.User;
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

// Member 2: Handles medicine catalog, stock quantities, and expiry checks.
public class MedicineService {

    public void addMedicine(int supplierId, String name, String category, String batchNo,
                            String rawPrice, String rawQty, String rawExpiry, boolean requiresRx)
            throws AccessDeniedException, InvalidInputException, DuplicateRecordException, SQLException {
        requireEditor();

        if (supplierId <= 0) {
            throw new InvalidInputException("Please select a supplier.");
        }
        String cleanName = ValidationUtil.requireText(name, "Medicine name", 2);
        String cleanCategory = ValidationUtil.requireText(category, "Category", 2);
        String cleanBatch = ValidationUtil.requireText(batchNo, "Batch number", 2).toUpperCase();
        double price = ValidationUtil.parsePositiveDouble(rawPrice, "Unit price");
        int qty = ValidationUtil.parseNonNegativeInt(rawQty, "Stock quantity");
        LocalDate expiry = ValidationUtil.parseDate(rawExpiry, "Expiry date");

        Connection conn = null;
        PreparedStatement stmt = null;

        try {
            conn = Database.getConnection();
            if (batchExists(conn, cleanBatch, 0)) {
                throw new DuplicateRecordException("Batch number '" + cleanBatch + "' already exists.");
            }

            String sql = "INSERT INTO medicines "
                    + "(supplier_id, medicine_name, category, batch_no, unit_price, stock_qty, expiry_date, requires_rx) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
            stmt = conn.prepareStatement(sql);
            stmt.setInt(1, supplierId);
            stmt.setString(2, cleanName);
            stmt.setString(3, cleanCategory);
            stmt.setString(4, cleanBatch);
            stmt.setDouble(5, price);
            stmt.setInt(6, qty);
            stmt.setDate(7, Date.valueOf(expiry));
            stmt.setBoolean(8, requiresRx);
            stmt.executeUpdate();

            FileUtil.writeLog(Session.getCurrentUsername(), "Added medicine " + cleanName + " [" + cleanBatch + "]");
        } finally {
            Database.close(conn, stmt, null);
        }
    }

    public void updateMedicine(int medicineId, int supplierId, String name, String category, String batchNo,
                               String rawPrice, String rawQty, String rawExpiry, boolean requiresRx)
            throws AccessDeniedException, InvalidInputException, DuplicateRecordException, SQLException {
        requireEditor();

        if (supplierId <= 0) {
            throw new InvalidInputException("Please select a supplier.");
        }
        String cleanName = ValidationUtil.requireText(name, "Medicine name", 2);
        String cleanCategory = ValidationUtil.requireText(category, "Category", 2);
        String cleanBatch = ValidationUtil.requireText(batchNo, "Batch number", 2).toUpperCase();
        double price = ValidationUtil.parsePositiveDouble(rawPrice, "Unit price");
        int qty = ValidationUtil.parseNonNegativeInt(rawQty, "Stock quantity");
        LocalDate expiry = ValidationUtil.parseDate(rawExpiry, "Expiry date");

        Connection conn = null;
        PreparedStatement stmt = null;

        try {
            conn = Database.getConnection();
            if (batchExists(conn, cleanBatch, medicineId)) {
                throw new DuplicateRecordException("Batch number '" + cleanBatch + "' is already used.");
            }

            String sql = "UPDATE medicines SET supplier_id = ?, medicine_name = ?, category = ?, "
                    + "batch_no = ?, unit_price = ?, stock_qty = ?, expiry_date = ?, requires_rx = ? "
                    + "WHERE medicine_id = ?";
            stmt = conn.prepareStatement(sql);
            stmt.setInt(1, supplierId);
            stmt.setString(2, cleanName);
            stmt.setString(3, cleanCategory);
            stmt.setString(4, cleanBatch);
            stmt.setDouble(5, price);
            stmt.setInt(6, qty);
            stmt.setDate(7, Date.valueOf(expiry));
            stmt.setBoolean(8, requiresRx);
            stmt.setInt(9, medicineId);
            stmt.executeUpdate();

            FileUtil.writeLog(Session.getCurrentUsername(), "Updated medicine ID " + medicineId);
        } finally {
            Database.close(conn, stmt, null);
        }
    }

    public void deleteMedicine(int medicineId) throws AccessDeniedException, SQLException {
        requireEditor();
        Connection conn = null;
        PreparedStatement stmt = null;
        try {
            conn = Database.getConnection();
            stmt = conn.prepareStatement("DELETE FROM medicines WHERE medicine_id = ?");
            stmt.setInt(1, medicineId);
            stmt.executeUpdate();
            FileUtil.writeLog(Session.getCurrentUsername(), "Deleted medicine ID " + medicineId);
        } finally {
            Database.close(conn, stmt, null);
        }
    }

    public ArrayList<Medicine> getAllMedicines() throws AccessDeniedException, SQLException {
        return findMedicines("", "ALL", "ALL");
    }

    public ArrayList<Medicine> findMedicines(String keyword) throws AccessDeniedException, SQLException {
        return findMedicines(keyword, "ALL", "ALL");
    }

    public ArrayList<Medicine> findMedicines(String keyword, String categoryFilter, String statusFilter)
            throws AccessDeniedException, SQLException {
        Session.checkAccess(Session.MEDICINES);

        ArrayList<Medicine> result = new ArrayList<Medicine>();
        String cleanKey = ValidationUtil.clean(keyword).toLowerCase();

        String sql = "SELECT m.*, s.supplier_name FROM medicines m "
                + "LEFT JOIN suppliers s ON m.supplier_id = s.supplier_id "
                + "ORDER BY m.medicine_name ASC";

        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;

        try {
            conn = Database.getConnection();
            stmt = conn.prepareStatement(sql);
            rs = stmt.executeQuery();

            while (rs.next()) {
                Medicine m = mapRow(rs);
                if (!matchesFilter(m, cleanKey, categoryFilter, statusFilter)) {
                    continue;
                }
                result.add(m);
            }
        } finally {
            Database.close(conn, stmt, rs);
        }
        return result;
    }

    // Used by Sales & Prescriptions to load available medicines
    public ArrayList<Medicine> getAvailableMedicines() throws SQLException {
        ArrayList<Medicine> result = new ArrayList<Medicine>();
        String sql = "SELECT m.*, s.supplier_name FROM medicines m "
                + "LEFT JOIN suppliers s ON m.supplier_id = s.supplier_id "
                + "ORDER BY m.medicine_name ASC";

        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;

        try {
            conn = Database.getConnection();
            stmt = conn.prepareStatement(sql);
            rs = stmt.executeQuery();
            while (rs.next()) {
                result.add(mapRow(rs));
            }
        } finally {
            Database.close(conn, stmt, rs);
        }
        return result;
    }

    private boolean matchesFilter(Medicine m, String key, String categoryFilter, String statusFilter) {
        if (!key.isEmpty()) {
            boolean matchName = m.getMedicineName().toLowerCase().contains(key);
            boolean matchBatch = m.getBatchNo().toLowerCase().contains(key);
            boolean matchSupplier = m.getSupplierName().toLowerCase().contains(key);
            if (!matchName && !matchBatch && !matchSupplier) {
                return false;
            }
        }
        if (categoryFilter != null && !"ALL".equalsIgnoreCase(categoryFilter)) {
            if (!m.getCategory().equalsIgnoreCase(categoryFilter)) {
                return false;
            }
        }
        if ("LOW_STOCK".equalsIgnoreCase(statusFilter)) {
            return m.isLowStock();
        } else if ("EXPIRED".equalsIgnoreCase(statusFilter)) {
            return m.isExpired();
        } else if ("EXPIRING_SOON".equalsIgnoreCase(statusFilter)) {
            return m.isExpiringSoon();
        } else if ("RX_ONLY".equalsIgnoreCase(statusFilter)) {
            return m.isRequiresRx();
        }
        return true;
    }

    private void requireEditor() throws AccessDeniedException {
        Session.checkAccess(Session.MEDICINES);
        User current = Session.getCurrentUser();
        if (!"ADMIN".equalsIgnoreCase(current.getRole()) && !"PHARMACIST".equalsIgnoreCase(current.getRole())) {
            throw new AccessDeniedException("Only Admin or Pharmacist can edit medicine stock.");
        }
    }

    private boolean batchExists(Connection conn, String batchNo, int ignoreId) throws SQLException {
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            stmt = conn.prepareStatement(
                    "SELECT COUNT(*) FROM medicines WHERE batch_no = ? AND medicine_id <> ?");
            stmt.setString(1, batchNo);
            stmt.setInt(2, ignoreId);
            rs = stmt.executeQuery();
            return rs.next() && rs.getInt(1) > 0;
        } finally {
            Database.close(null, stmt, rs);
        }
    }

    private Medicine mapRow(ResultSet rs) throws SQLException {
        Date expDate = rs.getDate("expiry_date");
        return new Medicine(
                rs.getInt("medicine_id"),
                rs.getInt("supplier_id"),
                rs.getString("supplier_name") != null ? rs.getString("supplier_name") : "",
                rs.getString("medicine_name"),
                rs.getString("category"),
                rs.getString("batch_no"),
                rs.getDouble("unit_price"),
                rs.getInt("stock_qty"),
                expDate != null ? expDate.toLocalDate() : null,
                rs.getBoolean("requires_rx")
        );
    }
}
