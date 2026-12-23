package pharmacy.model;

import java.time.LocalDate;

// Represents a medicine record in the medicines table.
public class Medicine implements Reportable {

    public static final int LOW_STOCK_THRESHOLD = 20;

    private int medicineId;
    private int supplierId;
    private String supplierName;
    private String medicineName;
    private String category;
    private String batchNo;
    private double unitPrice;
    private int stockQty;
    private LocalDate expiryDate;
    private boolean requiresRx;

    public Medicine(int supplierId, String medicineName, String category, String batchNo,
                    double unitPrice, int stockQty, LocalDate expiryDate, boolean requiresRx) {
        this(0, supplierId, "", medicineName, category, batchNo, unitPrice, stockQty, expiryDate, requiresRx);
    }

    public Medicine(int medicineId, int supplierId, String supplierName, String medicineName,
                    String category, String batchNo, double unitPrice, int stockQty,
                    LocalDate expiryDate, boolean requiresRx) {
        this.medicineId = medicineId;
        this.supplierId = supplierId;
        this.supplierName = supplierName;
        this.medicineName = medicineName;
        this.category = category;
        this.batchNo = batchNo;
        this.unitPrice = unitPrice;
        this.stockQty = stockQty;
        this.expiryDate = expiryDate;
        this.requiresRx = requiresRx;
    }

    public boolean isExpired() {
        return expiryDate != null && expiryDate.isBefore(LocalDate.now());
    }

    public boolean isExpiringSoon() {
        if (expiryDate == null || isExpired()) {
            return false;
        }
        return !expiryDate.isAfter(LocalDate.now().plusDays(30));
    }

    public boolean isLowStock() {
        return stockQty <= LOW_STOCK_THRESHOLD;
    }

    public String getStatusText() {
        if (isExpired()) {
            return "EXPIRED";
        }
        if (stockQty == 0) {
            return "OUT OF STOCK";
        }
        if (isLowStock()) {
            return "LOW STOCK";
        }
        if (isExpiringSoon()) {
            return "EXPIRING SOON";
        }
        return "OK";
    }

    @Override
    public String toReportLine() {
        return String.format("%s | Batch: %s | Price: LKR %.2f | Qty: %d | Exp: %s | %s",
                medicineName, batchNo, unitPrice, stockQty, expiryDate, getStatusText());
    }

    public int getMedicineId() { return medicineId; }
    public void setMedicineId(int medicineId) { this.medicineId = medicineId; }

    public int getSupplierId() { return supplierId; }
    public void setSupplierId(int supplierId) { this.supplierId = supplierId; }

    public String getSupplierName() { return supplierName; }
    public void setSupplierName(String supplierName) { this.supplierName = supplierName; }

    public String getMedicineName() { return medicineName; }
    public void setMedicineName(String medicineName) { this.medicineName = medicineName; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getBatchNo() { return batchNo; }
    public void setBatchNo(String batchNo) { this.batchNo = batchNo; }

    public double getUnitPrice() { return unitPrice; }
    public void setUnitPrice(double unitPrice) { this.unitPrice = unitPrice; }

    public int getStockQty() { return stockQty; }
    public void setStockQty(int stockQty) { this.stockQty = stockQty; }

    public LocalDate getExpiryDate() { return expiryDate; }
    public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }

    public boolean isRequiresRx() { return requiresRx; }
    public void setRequiresRx(boolean requiresRx) { this.requiresRx = requiresRx; }

    @Override
    public String toString() {
        return medicineName + " [" + batchNo + "] - LKR " + String.format("%.2f", unitPrice)
                + " (Qty: " + stockQty + ")";
    }
}
