package pharmacy.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;

// Represents a completed billing invoice in the sales table.
public class Sale implements Reportable {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private int saleId;
    private int customerId;
    private String customerName;
    private int cashierId;
    private String cashierName;
    private Integer prescriptionId;
    private LocalDateTime saleDate;
    private double totalAmount;
    private String paymentMethod;
    private ArrayList<SaleItem> items;

    public Sale(int customerId, int cashierId, Integer prescriptionId, double totalAmount, String paymentMethod) {
        this(0, customerId, "", cashierId, "", prescriptionId, LocalDateTime.now(), totalAmount, paymentMethod);
    }

    public Sale(int saleId, int customerId, String customerName, int cashierId, String cashierName,
                Integer prescriptionId, LocalDateTime saleDate, double totalAmount, String paymentMethod) {
        this.saleId = saleId;
        this.customerId = customerId;
        this.customerName = customerName;
        this.cashierId = cashierId;
        this.cashierName = cashierName;
        this.prescriptionId = prescriptionId;
        this.saleDate = saleDate;
        this.totalAmount = totalAmount;
        this.paymentMethod = paymentMethod;
        this.items = new ArrayList<SaleItem>();
    }

    @Override
    public String toReportLine() {
        String dateText = saleDate != null ? saleDate.format(TIME_FMT) : "-";
        return String.format("Sale #%d | %s | Customer: %s | Cashier: %s | %s | LKR %.2f",
                saleId, dateText, customerName, cashierName, paymentMethod, totalAmount);
    }

    public int getSaleId() { return saleId; }
    public void setSaleId(int saleId) { this.saleId = saleId; }

    public int getCustomerId() { return customerId; }
    public void setCustomerId(int customerId) { this.customerId = customerId; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public int getCashierId() { return cashierId; }
    public void setCashierId(int cashierId) { this.cashierId = cashierId; }

    public String getCashierName() { return cashierName; }
    public void setCashierName(String cashierName) { this.cashierName = cashierName; }

    public Integer getPrescriptionId() { return prescriptionId; }
    public void setPrescriptionId(Integer prescriptionId) { this.prescriptionId = prescriptionId; }

    public LocalDateTime getSaleDate() { return saleDate; }
    public void setSaleDate(LocalDateTime saleDate) { this.saleDate = saleDate; }

    public double getTotalAmount() { return totalAmount; }
    public void setTotalAmount(double totalAmount) { this.totalAmount = totalAmount; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }

    public ArrayList<SaleItem> getItems() { return items; }
    public void setItems(ArrayList<SaleItem> items) { this.items = items; }
}
