package pharmacy.model;

import java.time.LocalDate;

// Represents a supplier purchase order in the purchase_orders table.
public class PurchaseOrder implements Reportable {

    private int orderId;
    private int supplierId;
    private String supplierName;
    private int createdBy;
    private String createdByName;
    private LocalDate orderDate;
    private double totalCost;
    private String status; // ORDERED, RECEIVED, CANCELLED

    public PurchaseOrder(int supplierId, int createdBy, LocalDate orderDate, double totalCost) {
        this(0, supplierId, "", createdBy, "", orderDate, totalCost, "ORDERED");
    }

    public PurchaseOrder(int orderId, int supplierId, String supplierName, int createdBy,
                         String createdByName, LocalDate orderDate, double totalCost, String status) {
        this.orderId = orderId;
        this.supplierId = supplierId;
        this.supplierName = supplierName;
        this.createdBy = createdBy;
        this.createdByName = createdByName;
        this.orderDate = orderDate;
        this.totalCost = totalCost;
        this.status = status;
    }

    @Override
    public String toReportLine() {
        return String.format("PO #%d | %s | Supplier: %s | Cost: LKR %.2f | Status: %s",
                orderId, orderDate, supplierName, totalCost, status);
    }

    public int getOrderId() { return orderId; }
    public void setOrderId(int orderId) { this.orderId = orderId; }

    public int getSupplierId() { return supplierId; }
    public void setSupplierId(int supplierId) { this.supplierId = supplierId; }

    public String getSupplierName() { return supplierName; }
    public void setSupplierName(String supplierName) { this.supplierName = supplierName; }

    public int getCreatedBy() { return createdBy; }
    public void setCreatedBy(int createdBy) { this.createdBy = createdBy; }

    public String getCreatedByName() { return createdByName; }
    public void setCreatedByName(String createdByName) { this.createdByName = createdByName; }

    public LocalDate getOrderDate() { return orderDate; }
    public void setOrderDate(LocalDate orderDate) { this.orderDate = orderDate; }

    public double getTotalCost() { return totalCost; }
    public void setTotalCost(double totalCost) { this.totalCost = totalCost; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
