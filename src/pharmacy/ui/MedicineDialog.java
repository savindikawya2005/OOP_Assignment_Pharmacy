package pharmacy.ui;

import pharmacy.model.Medicine;
import pharmacy.model.Supplier;
import pharmacy.model.User;
import pharmacy.service.MedicineService;
import pharmacy.service.SupplierService;
import pharmacy.util.Session;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.time.LocalDate;
import java.util.ArrayList;

// Member 2 UI: Medicine inventory CRUD, search, expiry and low-stock monitoring.
public class MedicineDialog extends JDialog {

    private final MedicineService medicineService = new MedicineService();
    private final SupplierService supplierService = new SupplierService();
    private final boolean canEdit;

    private final JTextField searchField = new JTextField(14);
    private final JComboBox<String> categoryFilter = new JComboBox<String>(
            new String[] { "ALL", "Tablet", "Capsule", "Syrup", "Inhaler", "Injection", "Ointment", "Other" });
    private final JComboBox<String> statusFilter = new JComboBox<String>(
            new String[] { "ALL", "LOW_STOCK", "EXPIRED", "EXPIRING_SOON", "RX_ONLY" });
    private final JLabel infoLabel = new JLabel(" ");

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[] { "ID", "Medicine", "Category", "Batch No", "Supplier", "Price (LKR)", "Qty", "Expiry", "Rx", "Status" }, 0) {
        @Override
        public boolean isCellEditable(int row, int col) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);

    private final JTextField nameField = new JTextField();
    private final JComboBox<String> categoryBox = new JComboBox<String>(
            new String[] { "Tablet", "Capsule", "Syrup", "Inhaler", "Injection", "Ointment", "Other" });
    private final JTextField batchField = new JTextField();
    private final JComboBox<Supplier> supplierBox = new JComboBox<Supplier>();
    private final JTextField priceField = new JTextField();
    private final JTextField qtyField = new JTextField();
    private final JTextField expiryField = new JTextField(LocalDate.now().plusMonths(6).toString());
    private final JCheckBox rxCheck = new JCheckBox("Prescription Required");

    private final JButton addBtn = new JButton("Add Medicine");
    private final JButton updateBtn = new JButton("Update");
    private final JButton deleteBtn = new JButton("Delete");

    private ArrayList<Medicine> currentList = new ArrayList<Medicine>();
    private int selectedMedicineId = -1;

    public MedicineDialog(JFrame parent) {
        super(parent, "Medicine Inventory", true);
        setSize(960, 600);
        setLocationRelativeTo(parent);

        User current = Session.getCurrentUser();
        this.canEdit = current != null && ("ADMIN".equalsIgnoreCase(current.getRole())
                || "PHARMACIST".equalsIgnoreCase(current.getRole()));

        initUI();
        loadSuppliers();
        loadMedicines();
    }

    private void initUI() {
        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        // Top search bar
        JPanel topPanel = new JPanel(new BorderLayout(4, 4));
        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filterPanel.add(new JLabel("Search:"));
        filterPanel.add(searchField);
        filterPanel.add(new JLabel("Category:"));
        filterPanel.add(categoryFilter);
        filterPanel.add(new JLabel("Alert Filter:"));
        filterPanel.add(statusFilter);

        JButton filterBtn = new JButton("Filter");
        JButton resetBtn = new JButton("Reset");
        filterPanel.add(filterBtn);
        filterPanel.add(resetBtn);

        topPanel.add(filterPanel, BorderLayout.NORTH);
        topPanel.add(infoLabel, BorderLayout.SOUTH);

        // Table
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(22);
        table.getSelectionModel().addListSelectionListener(new ListSelectionListener() {
            @Override
            public void valueChanged(ListSelectionEvent e) {
                if (!e.getValueIsAdjusting()) {
                    fillFormFromSelection();
                }
            }
        });

        // Bottom form
        JPanel formWrapper = new JPanel(new BorderLayout(6, 6));
        formWrapper.setBorder(BorderFactory.createTitledBorder(
                canEdit ? "Medicine Details" : "Medicine Details (Read-Only for Cashier)"));

        JPanel fields = new JPanel(new GridLayout(4, 4, 8, 6));
        fields.add(new JLabel("Medicine Name:"));
        fields.add(nameField);
        fields.add(new JLabel("Category:"));
        fields.add(categoryBox);
        fields.add(new JLabel("Batch No:"));
        fields.add(batchField);
        fields.add(new JLabel("Supplier:"));
        fields.add(supplierBox);
        fields.add(new JLabel("Unit Price (LKR):"));
        fields.add(priceField);
        fields.add(new JLabel("Stock Quantity:"));
        fields.add(qtyField);
        fields.add(new JLabel("Expiry (yyyy-MM-dd):"));
        fields.add(expiryField);
        fields.add(new JLabel(""));
        fields.add(rxCheck);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        JButton clearBtn = new JButton("Clear");
        buttons.add(addBtn);
        buttons.add(updateBtn);
        buttons.add(deleteBtn);
        buttons.add(clearBtn);

        if (!canEdit) {
            nameField.setEditable(false);
            batchField.setEditable(false);
            priceField.setEditable(false);
            qtyField.setEditable(false);
            expiryField.setEditable(false);
            categoryBox.setEnabled(false);
            supplierBox.setEnabled(false);
            rxCheck.setEnabled(false);
            addBtn.setEnabled(false);
            updateBtn.setEnabled(false);
            deleteBtn.setEnabled(false);
        }

        formWrapper.add(fields, BorderLayout.CENTER);
        formWrapper.add(buttons, BorderLayout.SOUTH);

        root.add(topPanel, BorderLayout.NORTH);
        root.add(new JScrollPane(table), BorderLayout.CENTER);
        root.add(formWrapper, BorderLayout.SOUTH);
        add(root);

        filterBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                loadMedicines();
            }
        });

        resetBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                searchField.setText("");
                categoryFilter.setSelectedIndex(0);
                statusFilter.setSelectedIndex(0);
                loadMedicines();
            }
        });

        addBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                addMedicine();
            }
        });

        updateBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                updateMedicine();
            }
        });

        deleteBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                deleteMedicine();
            }
        });

        clearBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                clearForm();
            }
        });
    }

    private void loadSuppliers() {
        try {
            supplierBox.removeAllItems();
            ArrayList<Supplier> suppliers = supplierService.getAllSuppliers();
            for (int i = 0; i < suppliers.size(); i++) {
                supplierBox.addItem(suppliers.get(i));
            }
        } catch (Exception ex) {
            showError("Could not load suppliers: " + ex.getMessage());
        }
    }

    private void loadMedicines() {
        try {
            currentList = medicineService.findMedicines(
                    searchField.getText(),
                    (String) categoryFilter.getSelectedItem(),
                    (String) statusFilter.getSelectedItem()
            );

            tableModel.setRowCount(0);
            int lowCount = 0;
            int expiredCount = 0;
            for (int i = 0; i < currentList.size(); i++) {
                Medicine m = currentList.get(i);
                if (m.isLowStock()) {
                    lowCount++;
                }
                if (m.isExpired()) {
                    expiredCount++;
                }
                tableModel.addRow(new Object[] {
                        m.getMedicineId(), m.getMedicineName(), m.getCategory(), m.getBatchNo(),
                        m.getSupplierName(), String.format("%.2f", m.getUnitPrice()), m.getStockQty(),
                        m.getExpiryDate(), m.isRequiresRx() ? "Yes" : "No", m.getStatusText()
                });
            }

            infoLabel.setText("Showing " + currentList.size() + " medicine(s) | Low Stock: " + lowCount
                    + " | Expired: " + expiredCount);
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void fillFormFromSelection() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= currentList.size()) {
            return;
        }
        Medicine m = currentList.get(row);
        selectedMedicineId = m.getMedicineId();
        nameField.setText(m.getMedicineName());
        categoryBox.setSelectedItem(m.getCategory());
        batchField.setText(m.getBatchNo());
        priceField.setText(String.format("%.2f", m.getUnitPrice()));
        qtyField.setText(String.valueOf(m.getStockQty()));
        expiryField.setText(m.getExpiryDate() != null ? m.getExpiryDate().toString() : "");
        rxCheck.setSelected(m.isRequiresRx());

        for (int i = 0; i < supplierBox.getItemCount(); i++) {
            if (supplierBox.getItemAt(i).getSupplierId() == m.getSupplierId()) {
                supplierBox.setSelectedIndex(i);
                break;
            }
        }
    }

    private void addMedicine() {
        Supplier supplier = (Supplier) supplierBox.getSelectedItem();
        int supplierId = supplier != null ? supplier.getSupplierId() : 0;
        try {
            medicineService.addMedicine(
                    supplierId, nameField.getText(), (String) categoryBox.getSelectedItem(),
                    batchField.getText(), priceField.getText(), qtyField.getText(),
                    expiryField.getText(), rxCheck.isSelected()
            );
            JOptionPane.showMessageDialog(this, "Medicine added.");
            clearForm();
            loadMedicines();
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void updateMedicine() {
        if (selectedMedicineId < 0) {
            showError("Please select a medicine from the table first.");
            return;
        }
        Supplier supplier = (Supplier) supplierBox.getSelectedItem();
        int supplierId = supplier != null ? supplier.getSupplierId() : 0;
        try {
            medicineService.updateMedicine(
                    selectedMedicineId, supplierId, nameField.getText(),
                    (String) categoryBox.getSelectedItem(), batchField.getText(),
                    priceField.getText(), qtyField.getText(), expiryField.getText(),
                    rxCheck.isSelected()
            );
            JOptionPane.showMessageDialog(this, "Medicine updated.");
            clearForm();
            loadMedicines();
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void deleteMedicine() {
        if (selectedMedicineId < 0) {
            showError("Please select a medicine to delete.");
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this, "Delete selected medicine?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            medicineService.deleteMedicine(selectedMedicineId);
            JOptionPane.showMessageDialog(this, "Medicine deleted.");
            clearForm();
            loadMedicines();
        } catch (Exception ex) {
            showError("Could not delete medicine (it may be linked to past sales or prescriptions): " + ex.getMessage());
        }
    }

    private void clearForm() {
        selectedMedicineId = -1;
        nameField.setText("");
        batchField.setText("");
        priceField.setText("");
        qtyField.setText("");
        expiryField.setText(LocalDate.now().plusMonths(6).toString());
        rxCheck.setSelected(false);
        table.clearSelection();
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.WARNING_MESSAGE);
    }
}
