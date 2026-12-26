package pharmacy.service;

import pharmacy.db.Database;
import pharmacy.exception.AccessDeniedException;
import pharmacy.exception.ExpiredMedicineException;
import pharmacy.exception.InsufficientStockException;
import pharmacy.exception.InvalidInputException;
import pharmacy.model.Sale;
import pharmacy.model.SaleItem;
import pharmacy.util.FileUtil;
import pharmacy.util.Session;
import pharmacy.util.ValidationUtil;

import java.io.File;
import java.io.IOException;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;

// Member 3: Handles counter sales, stock deduction, invoice lookup, and receipt export.
public class SalesService {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public Sale createSale(int customerId, Integer prescriptionId, String paymentMethod, ArrayList<SaleItem> cart)
            throws AccessDeniedException, InvalidInputException, InsufficientStockException,
            ExpiredMedicineException, SQLException {
        Session.checkAccess(Session.SALES);

        if (customerId <= 0) {
            throw new InvalidInputException("Please select a customer.");
        }
        if (cart == null || cart.isEmpty()) {
            throw new InvalidInputException("Cart is empty. Add at least one medicine.");
        }
        String cleanMethod = ValidationUtil.requireText(paymentMethod, "Payment method", 2).toUpperCase();

        boolean needsPrescription = false;
        double totalAmount = 0.0;
        for (int i = 0; i < cart.size(); i++) {
            SaleItem item = cart.get(i);
            if (item.getQuantity() <= 0) {
                throw new InvalidInputException("Quantity must be greater than 0 for " + item.getMedicineName());
            }
            if (item.isRequiresRx()) {
                needsPrescription = true;
            }
            totalAmount += item.getSubtotal();
        }
        totalAmount = Math.round(totalAmount * 100.0) / 100.0;

        if (needsPrescription && prescriptionId == null) {
            throw new InvalidInputException(
                    "Cart contains a prescription-only medicine. Please select an APPROVED prescription.");
        }

        int cashierId = Session.getCurrentUser().getUserId();
        Connection conn = null;
        PreparedStatement saleStmt = null;
        PreparedStatement itemStmt = null;
        PreparedStatement stockStmt = null;
        PreparedStatement rxStmt = null;
        ResultSet keys = null;

        try {
            conn = Database.getConnection();
            conn.setAutoCommit(false);

            // Check stock and expiry for each item before saving
            for (int i = 0; i < cart.size(); i++) {
                verifyMedicineStockAndExpiry(conn, cart.get(i));
            }

            // Insert main sale record
            String saleSql = "INSERT INTO sales (customer_id, cashier_id, prescription_id, total_amount, payment_method) "
                    + "VALUES (?, ?, ?, ?, ?)";
            saleStmt = conn.prepareStatement(saleSql, Statement.RETURN_GENERATED_KEYS);
            saleStmt.setInt(1, customerId);
            saleStmt.setInt(2, cashierId);
            if (prescriptionId != null) {
                saleStmt.setInt(3, prescriptionId);
            } else {
                saleStmt.setNull(3, Types.INTEGER);
            }
            saleStmt.setDouble(4, totalAmount);
            saleStmt.setString(5, cleanMethod);
            saleStmt.executeUpdate();

            keys = saleStmt.getGeneratedKeys();
            if (!keys.next()) {
                throw new SQLException("Could not get generated sale ID.");
            }
            int saleId = keys.getInt(1);

            // Insert sale items and deduct stock from medicines table
            itemStmt = conn.prepareStatement(
                    "INSERT INTO sale_items (sale_id, medicine_id, quantity, unit_price, subtotal) "
                            + "VALUES (?, ?, ?, ?, ?)");
            stockStmt = conn.prepareStatement(
                    "UPDATE medicines SET stock_qty = stock_qty - ? WHERE medicine_id = ?");

            for (int i = 0; i < cart.size(); i++) {
                SaleItem item = cart.get(i);
                itemStmt.setInt(1, saleId);
                itemStmt.setInt(2, item.getMedicineId());
                itemStmt.setInt(3, item.getQuantity());
                itemStmt.setDouble(4, item.getUnitPrice());
                itemStmt.setDouble(5, item.getSubtotal());
                itemStmt.executeUpdate();

                stockStmt.setInt(1, item.getQuantity());
                stockStmt.setInt(2, item.getMedicineId());
                stockStmt.executeUpdate();
            }

            // Mark linked prescription as DISPENSED
            if (prescriptionId != null) {
                rxStmt = conn.prepareStatement(
                        "UPDATE prescriptions SET status = 'DISPENSED' WHERE prescription_id = ?");
                rxStmt.setInt(1, prescriptionId);
                rxStmt.executeUpdate();
            }

            conn.commit();
            FileUtil.writeLog(Session.getCurrentUsername(),
                    "Completed Sale #" + saleId + " (LKR " + String.format("%.2f", totalAmount) + ")");
            return getSaleById(saleId);
        } catch (SQLException | InsufficientStockException | ExpiredMedicineException e) {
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
            Database.close(null, rxStmt, null);
            Database.close(null, stockStmt, null);
            Database.close(null, itemStmt, null);
            Database.close(conn, saleStmt, keys);
        }
    }

    public ArrayList<Sale> findSales(String keyword) throws AccessDeniedException, SQLException {
        return findSales(keyword, "ALL");
    }

    public ArrayList<Sale> findSales(String keyword, String paymentFilter)
            throws AccessDeniedException, SQLException {
        Session.checkAccess(Session.SALES);

        ArrayList<Sale> list = new ArrayList<Sale>();
        String cleanKey = ValidationUtil.clean(keyword).toLowerCase();

        StringBuilder sql = new StringBuilder(
                "SELECT s.*, c.full_name AS customer_name, u.username AS cashier_name "
                        + "FROM sales s "
                        + "JOIN customers c ON s.customer_id = c.customer_id "
                        + "JOIN users u ON s.cashier_id = u.user_id WHERE 1=1");

        if (!cleanKey.isEmpty()) {
            sql.append(" AND (CAST(s.sale_id AS CHAR) LIKE ? OR LOWER(c.full_name) LIKE ? OR LOWER(u.username) LIKE ?)");
        }
        if (paymentFilter != null && !"ALL".equalsIgnoreCase(paymentFilter)) {
            sql.append(" AND s.payment_method = ?");
        }
        sql.append(" ORDER BY s.sale_date DESC, s.sale_id DESC");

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
            if (paymentFilter != null && !"ALL".equalsIgnoreCase(paymentFilter)) {
                stmt.setString(idx++, paymentFilter.toUpperCase());
            }

            rs = stmt.executeQuery();
            while (rs.next()) {
                list.add(mapSaleRow(rs));
            }
        } finally {
            Database.close(conn, stmt, rs);
        }
        return list;
    }

    public Sale getSaleById(int saleId) throws AccessDeniedException, SQLException {
        Session.checkAccess(Session.SALES);

        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;

        try {
            conn = Database.getConnection();
            String sql = "SELECT s.*, c.full_name AS customer_name, u.username AS cashier_name "
                    + "FROM sales s "
                    + "JOIN customers c ON s.customer_id = c.customer_id "
                    + "JOIN users u ON s.cashier_id = u.user_id "
                    + "WHERE s.sale_id = ?";
            stmt = conn.prepareStatement(sql);
            stmt.setInt(1, saleId);
            rs = stmt.executeQuery();
            if (!rs.next()) {
                return null;
            }

            Sale sale = mapSaleRow(rs);
            sale.setItems(loadSaleItems(conn, saleId));
            return sale;
        } finally {
            Database.close(conn, stmt, rs);
        }
    }

    public File exportReceipt(int saleId) throws AccessDeniedException, InvalidInputException, SQLException, IOException {
        Sale sale = getSaleById(saleId);
        if (sale == null) {
            throw new InvalidInputException("Sale #" + saleId + " not found.");
        }

        StringBuilder sb = new StringBuilder();
        sb.append("========================================\n");
        sb.append("         PHARMACARE RECEIPT\n");
        sb.append("========================================\n");
        sb.append("Sale ID   : #").append(sale.getSaleId()).append("\n");
        sb.append("Date      : ").append(sale.getSaleDate() != null ? sale.getSaleDate().format(TIME_FMT) : "-").append("\n");
        sb.append("Customer  : ").append(sale.getCustomerName()).append("\n");
        sb.append("Cashier   : ").append(sale.getCashierName()).append("\n");
        sb.append("Payment   : ").append(sale.getPaymentMethod()).append("\n");
        if (sale.getPrescriptionId() != null) {
            sb.append("Rx Ref    : RX-").append(sale.getPrescriptionId()).append("\n");
        }
        sb.append("----------------------------------------\n");
        for (int i = 0; i < sale.getItems().size(); i++) {
            SaleItem item = sale.getItems().get(i);
            sb.append(String.format("%-22s x%-3d  LKR %8.2f\n",
                    item.getMedicineName(), item.getQuantity(), item.getSubtotal()));
        }
        sb.append("----------------------------------------\n");
        sb.append(String.format("TOTAL AMOUNT:              LKR %8.2f\n", sale.getTotalAmount()));
        sb.append("========================================\n");
        sb.append("       Thank you for visiting!\n");

        File file = FileUtil.exportTextFile("receipt_" + saleId, "txt", sb.toString());
        FileUtil.writeLog(Session.getCurrentUsername(), "Exported receipt for Sale #" + saleId);
        return file;
    }

    private void verifyMedicineStockAndExpiry(Connection conn, SaleItem item)
            throws SQLException, InsufficientStockException, ExpiredMedicineException {
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            stmt = conn.prepareStatement(
                    "SELECT medicine_name, stock_qty, expiry_date FROM medicines WHERE medicine_id = ?");
            stmt.setInt(1, item.getMedicineId());
            rs = stmt.executeQuery();

            if (!rs.next()) {
                throw new InsufficientStockException("Medicine not found: " + item.getMedicineName());
            }

            String medName = rs.getString("medicine_name");
            int currentQty = rs.getInt("stock_qty");
            Date expSql = rs.getDate("expiry_date");

            if (expSql != null && expSql.toLocalDate().isBefore(LocalDate.now())) {
                throw new ExpiredMedicineException(medName + " expired on " + expSql.toLocalDate() + " and cannot be sold.");
            }
            if (currentQty < item.getQuantity()) {
                throw new InsufficientStockException(
                        "Not enough stock for " + medName + ". Available: " + currentQty + ", Requested: " + item.getQuantity());
            }
        } finally {
            Database.close(null, stmt, rs);
        }
    }

    private ArrayList<SaleItem> loadSaleItems(Connection conn, int saleId) throws SQLException {
        ArrayList<SaleItem> items = new ArrayList<SaleItem>();
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            String sql = "SELECT si.*, m.medicine_name, m.requires_rx "
                    + "FROM sale_items si "
                    + "JOIN medicines m ON si.medicine_id = m.medicine_id "
                    + "WHERE si.sale_id = ?";
            stmt = conn.prepareStatement(sql);
            stmt.setInt(1, saleId);
            rs = stmt.executeQuery();
            while (rs.next()) {
                items.add(new SaleItem(
                        rs.getInt("sale_item_id"),
                        rs.getInt("sale_id"),
                        rs.getInt("medicine_id"),
                        rs.getString("medicine_name"),
                        rs.getBoolean("requires_rx"),
                        rs.getInt("quantity"),
                        rs.getDouble("unit_price"),
                        rs.getDouble("subtotal")
                ));
            }
        } finally {
            Database.close(null, stmt, rs);
        }
        return items;
    }

    private Sale mapSaleRow(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("sale_date");
        int rxRaw = rs.getInt("prescription_id");
        Integer rxId = rs.wasNull() ? null : rxRaw;
        return new Sale(
                rs.getInt("sale_id"),
                rs.getInt("customer_id"),
                rs.getString("customer_name"),
                rs.getInt("cashier_id"),
                rs.getString("cashier_name"),
                rxId,
                ts != null ? ts.toLocalDateTime() : null,
                rs.getDouble("total_amount"),
                rs.getString("payment_method")
        );
    }
}
