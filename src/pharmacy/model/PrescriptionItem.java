package pharmacy.model;

// Represents a single medicine line item inside a prescription.
public class PrescriptionItem {

    private int rxItemId;
    private int prescriptionId;
    private int medicineId;
    private String medicineName;
    private String dosage;
    private int quantity;

    public PrescriptionItem(int medicineId, String medicineName, String dosage, int quantity) {
        this(0, 0, medicineId, medicineName, dosage, quantity);
    }

    public PrescriptionItem(int rxItemId, int prescriptionId, int medicineId,
                            String medicineName, String dosage, int quantity) {
        this.rxItemId = rxItemId;
        this.prescriptionId = prescriptionId;
        this.medicineId = medicineId;
        this.medicineName = medicineName;
        this.dosage = dosage;
        this.quantity = quantity;
    }

    public int getRxItemId() { return rxItemId; }
    public void setRxItemId(int rxItemId) { this.rxItemId = rxItemId; }

    public int getPrescriptionId() { return prescriptionId; }
    public void setPrescriptionId(int prescriptionId) { this.prescriptionId = prescriptionId; }

    public int getMedicineId() { return medicineId; }
    public void setMedicineId(int medicineId) { this.medicineId = medicineId; }

    public String getMedicineName() { return medicineName; }
    public void setMedicineName(String medicineName) { this.medicineName = medicineName; }

    public String getDosage() { return dosage; }
    public void setDosage(String dosage) { this.dosage = dosage; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
}
