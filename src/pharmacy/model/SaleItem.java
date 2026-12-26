package pharmacy.model;

// Represents a single medicine line item inside a sale.
public class SaleItem {

    private int saleItemId;
    private int saleId;
    private int medicineId;
    private String medicineName;
    private boolean requiresRx;
    private int quantity;
    private double unitPrice;
    private double subtotal;

    public SaleItem(int medicineId, String medicineName, boolean requiresRx, int quantity, double unitPrice) {
        this(0, 0, medicineId, medicineName, requiresRx, quantity, unitPrice, quantity * unitPrice);
    }

    public SaleItem(int saleItemId, int saleId, int medicineId, String medicineName,
                    boolean requiresRx, int quantity, double unitPrice, double subtotal) {
        this.saleItemId = saleItemId;
        this.saleId = saleId;
        this.medicineId = medicineId;
        this.medicineName = medicineName;
        this.requiresRx = requiresRx;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.subtotal = subtotal;
    }

    public int getSaleItemId() { return saleItemId; }
    public void setSaleItemId(int saleItemId) { this.saleItemId = saleItemId; }

    public int getSaleId() { return saleId; }
    public void setSaleId(int saleId) { this.saleId = saleId; }

    public int getMedicineId() { return medicineId; }
    public void setMedicineId(int medicineId) { this.medicineId = medicineId; }

    public String getMedicineName() { return medicineName; }
    public void setMedicineName(String medicineName) { this.medicineName = medicineName; }

    public boolean isRequiresRx() { return requiresRx; }
    public void setRequiresRx(boolean requiresRx) { this.requiresRx = requiresRx; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) {
        this.quantity = quantity;
        this.subtotal = quantity * unitPrice;
    }

    public double getUnitPrice() { return unitPrice; }
    public void setUnitPrice(double unitPrice) { this.unitPrice = unitPrice; }

    public double getSubtotal() { return subtotal; }
    public void setSubtotal(double subtotal) { this.subtotal = subtotal; }
}
