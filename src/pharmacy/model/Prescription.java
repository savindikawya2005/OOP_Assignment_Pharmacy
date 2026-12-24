package pharmacy.model;

import java.time.LocalDate;
import java.util.ArrayList;

// Represents a doctor's prescription in the prescriptions table.
public class Prescription {

    private int prescriptionId;
    private int customerId;
    private String customerName;
    private Integer verifiedBy;
    private String verifiedByName;
    private String doctorName;
    private LocalDate issuedDate;
    private String status; // PENDING, APPROVED, DISPENSED
    private ArrayList<PrescriptionItem> items;

    public Prescription(int customerId, String doctorName, LocalDate issuedDate) {
        this(0, customerId, "", null, "", doctorName, issuedDate, "PENDING");
    }

    public Prescription(int prescriptionId, int customerId, String customerName,
                        Integer verifiedBy, String verifiedByName, String doctorName,
                        LocalDate issuedDate, String status) {
        this.prescriptionId = prescriptionId;
        this.customerId = customerId;
        this.customerName = customerName;
        this.verifiedBy = verifiedBy;
        this.verifiedByName = verifiedByName;
        this.doctorName = doctorName;
        this.issuedDate = issuedDate;
        this.status = status;
        this.items = new ArrayList<PrescriptionItem>();
    }

    public int getPrescriptionId() { return prescriptionId; }
    public void setPrescriptionId(int prescriptionId) { this.prescriptionId = prescriptionId; }

    public int getCustomerId() { return customerId; }
    public void setCustomerId(int customerId) { this.customerId = customerId; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public Integer getVerifiedBy() { return verifiedBy; }
    public void setVerifiedBy(Integer verifiedBy) { this.verifiedBy = verifiedBy; }

    public String getVerifiedByName() { return verifiedByName; }
    public void setVerifiedByName(String verifiedByName) { this.verifiedByName = verifiedByName; }

    public String getDoctorName() { return doctorName; }
    public void setDoctorName(String doctorName) { this.doctorName = doctorName; }

    public LocalDate getIssuedDate() { return issuedDate; }
    public void setIssuedDate(LocalDate issuedDate) { this.issuedDate = issuedDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public ArrayList<PrescriptionItem> getItems() { return items; }
    public void setItems(ArrayList<PrescriptionItem> items) { this.items = items; }

    @Override
    public String toString() {
        return "RX-" + prescriptionId + " | " + customerName + " | " + doctorName + " [" + status + "]";
    }
}
