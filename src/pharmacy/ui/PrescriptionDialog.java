package pharmacy.ui;

import pharmacy.model.Customer;
import pharmacy.model.Medicine;
import pharmacy.model.Prescription;
import pharmacy.model.PrescriptionItem;
import pharmacy.service.MedicineService;
import pharmacy.service.PrescriptionService;
import pharmacy.util.ValidationUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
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

// Member 4 UI: Manage customers and prescriptions (create, approve, view items, delete).
public class PrescriptionDialog extends JDialog {

    private final PrescriptionService rxService = new PrescriptionService();
    private final MedicineService medicineService = new MedicineService();

    // Tab 1: Customers
    private final JTextField custSearchField = new JTextField(15);
    private final DefaultTableModel custModel = new DefaultTableModel(
            new String[] { "ID", "Full Name", "Phone", "Email", "Address" }, 0) {
        @Override
        public boolean isCellEditable(int row, int col) {
            return false;
        }
    };
    private final JTable custTable = new JTable(custModel);
    private final JTextField custNameField = new JTextField();
    private final JTextField custPhoneField = new JTextField();
    private final JTextField custEmailField = new JTextField();
    private final JTextField custAddressField = new JTextField();
    private int selectedCustomerId = -1;

    // Tab 2: Prescriptions
    private final JTextField rxSearchField = new JTextField(14);
    private final JComboBox<String> statusFilter = new JComboBox<String>(
            new String[] { "ALL", "PENDING", "APPROVED", "DISPENSED" });
    private final DefaultTableModel rxModel = new DefaultTableModel(
            new String[] { "RX ID", "Customer", "Doctor", "Issued Date", "Verified By", "Status", "Items" }, 0) {
        @Override
        public boolean isCellEditable(int row, int col) {
            return false;
        }
    };
    private final JTable rxTable = new JTable(rxModel);
    private ArrayList<Prescription> rxList = new ArrayList<Prescription>();

    private final JComboBox<Customer> rxCustomerBox = new JComboBox<Customer>();
    private final JTextField doctorField = new JTextField();
    private final JTextField issuedDateField = new JTextField(LocalDate.now().toString());
    private final JComboBox<Medicine> medBox = new JComboBox<Medicine>();
    private final JTextField dosageField = new JTextField("1 tablet twice daily");
    private final JTextField itemQtyField = new JTextField("10");

    public PrescriptionDialog(JFrame parent) {
        super(parent, "Customers & Prescriptions", true);
        setSize(950, 600);
        setLocationRelativeTo(parent);

        initUI();
        loadCustomers();
        loadMedicines();
        loadPrescriptions();
    }

    private void initUI() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Customers", buildCustomerTab());
        tabs.addTab("Prescriptions", buildPrescriptionTab());
        add(tabs);
    }

    private JPanel buildCustomerTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        searchBar.add(new JLabel("Search (Name / Phone):"));
        searchBar.add(custSearchField);
        JButton searchBtn = new JButton("Search");
        JButton resetBtn = new JButton("Reset");
        searchBar.add(searchBtn);
        searchBar.add(resetBtn);

        custTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        custTable.setRowHeight(22);
        custTable.getSelectionModel().addListSelectionListener(new ListSelectionListener() {
            @Override
            public void valueChanged(ListSelectionEvent e) {
                if (!e.getValueIsAdjusting()) {
                    fillCustomerForm();
                }
            }
        });

        JPanel formPanel = new JPanel(new BorderLayout(6, 6));
        formPanel.setBorder(BorderFactory.createTitledBorder("Customer Details"));

        JPanel grid = new JPanel(new GridLayout(2, 4, 8, 6));
        grid.add(new JLabel("Full Name:"));
        grid.add(custNameField);
        grid.add(new JLabel("Phone:"));
        grid.add(custPhoneField);
        grid.add(new JLabel("Email:"));
        grid.add(custEmailField);
        grid.add(new JLabel("Address:"));
        grid.add(custAddressField);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        JButton addBtn = new JButton("Add Customer");
        JButton updateBtn = new JButton("Update");
        JButton deleteBtn = new JButton("Delete");
        JButton clearBtn = new JButton("Clear");
        btns.add(addBtn);
        btns.add(updateBtn);
        btns.add(deleteBtn);
        btns.add(clearBtn);

        formPanel.add(grid, BorderLayout.CENTER);
        formPanel.add(btns, BorderLayout.SOUTH);

        panel.add(searchBar, BorderLayout.NORTH);
        panel.add(new JScrollPane(custTable), BorderLayout.CENTER);
        panel.add(formPanel, BorderLayout.SOUTH);

        searchBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                loadCustomers();
            }
        });
        resetBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                custSearchField.setText("");
                loadCustomers();
            }
        });
        addBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                addCustomer();
            }
        });
        updateBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                updateCustomer();
            }
        });
        deleteBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                deleteCustomer();
            }
        });
        clearBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                clearCustomerForm();
            }
        });

        return panel;
    }

    private JPanel buildPrescriptionTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filterBar.add(new JLabel("Search:"));
        filterBar.add(rxSearchField);
        filterBar.add(new JLabel("Status:"));
        filterBar.add(statusFilter);

        JButton filterBtn = new JButton("Filter");
        JButton approveBtn = new JButton("Approve Selected");
        JButton viewItemsBtn = new JButton("View Items");
        JButton deleteRxBtn = new JButton("Delete Pending");
        filterBar.add(filterBtn);
        filterBar.add(approveBtn);
        filterBar.add(viewItemsBtn);
        filterBar.add(deleteRxBtn);

        rxTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        rxTable.setRowHeight(22);

        // Quick create prescription form
        JPanel formPanel = new JPanel(new BorderLayout(6, 6));
        formPanel.setBorder(BorderFactory.createTitledBorder("Add New Prescription"));

        JPanel grid = new JPanel(new GridLayout(3, 4, 8, 6));
        grid.add(new JLabel("Customer:"));
        grid.add(rxCustomerBox);
        grid.add(new JLabel("Doctor Name:"));
        grid.add(doctorField);
        grid.add(new JLabel("Issued Date (yyyy-MM-dd):"));
        grid.add(issuedDateField);
        grid.add(new JLabel("Medicine:"));
        grid.add(medBox);
        grid.add(new JLabel("Dosage:"));
        grid.add(dosageField);
        grid.add(new JLabel("Quantity:"));
        grid.add(itemQtyField);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        JButton saveRxBtn = new JButton("Save Prescription");
        btns.add(saveRxBtn);

        formPanel.add(grid, BorderLayout.CENTER);
        formPanel.add(btns, BorderLayout.SOUTH);

        panel.add(filterBar, BorderLayout.NORTH);
        panel.add(new JScrollPane(rxTable), BorderLayout.CENTER);
        panel.add(formPanel, BorderLayout.SOUTH);

        filterBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                loadPrescriptions();
            }
        });
        approveBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                approveSelected();
            }
        });
        viewItemsBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                viewSelectedItems();
            }
        });
        deleteRxBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                deleteSelectedRx();
            }
        });
        saveRxBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                savePrescription();
            }
        });

        return panel;
    }

    private void loadCustomers() {
        try {
            ArrayList<Customer> list = rxService.findCustomers(custSearchField.getText());
            custModel.setRowCount(0);
            rxCustomerBox.removeAllItems();
            for (int i = 0; i < list.size(); i++) {
                Customer c = list.get(i);
                custModel.addRow(new Object[] {
                        c.getCustomerId(), c.getFullName(), c.getPhone(), c.getEmail(), c.getAddress()
                });
                rxCustomerBox.addItem(c);
            }
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void loadMedicines() {
        try {
            medBox.removeAllItems();
            ArrayList<Medicine> meds = medicineService.getAvailableMedicines();
            for (int i = 0; i < meds.size(); i++) {
                medBox.addItem(meds.get(i));
            }
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void loadPrescriptions() {
        try {
            rxList = rxService.findPrescriptions(rxSearchField.getText(), (String) statusFilter.getSelectedItem());
            rxModel.setRowCount(0);
            for (int i = 0; i < rxList.size(); i++) {
                Prescription rx = rxList.get(i);
                rxModel.addRow(new Object[] {
                        "RX-" + rx.getPrescriptionId(),
                        rx.getCustomerName(),
                        rx.getDoctorName(),
                        rx.getIssuedDate(),
                        rx.getVerifiedByName(),
                        rx.getStatus(),
                        rx.getItems().size() + " item(s)"
                });
            }
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void fillCustomerForm() {
        int row = custTable.getSelectedRow();
        if (row < 0) {
            return;
        }
        selectedCustomerId = (Integer) custModel.getValueAt(row, 0);
        custNameField.setText((String) custModel.getValueAt(row, 1));
        custPhoneField.setText((String) custModel.getValueAt(row, 2));
        custEmailField.setText((String) custModel.getValueAt(row, 3));
        custAddressField.setText((String) custModel.getValueAt(row, 4));
    }

    private void addCustomer() {
        try {
            rxService.addCustomer(custNameField.getText(), custPhoneField.getText(),
                    custEmailField.getText(), custAddressField.getText());
            JOptionPane.showMessageDialog(this, "Customer added.");
            clearCustomerForm();
            loadCustomers();
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void updateCustomer() {
        if (selectedCustomerId < 0) {
            showError("Select a customer first.");
            return;
        }
        try {
            rxService.updateCustomer(selectedCustomerId, custNameField.getText(),
                    custPhoneField.getText(), custEmailField.getText(), custAddressField.getText());
            JOptionPane.showMessageDialog(this, "Customer updated.");
            clearCustomerForm();
            loadCustomers();
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void deleteCustomer() {
        if (selectedCustomerId < 0) {
            showError("Select a customer to delete.");
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this, "Delete selected customer?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            rxService.deleteCustomer(selectedCustomerId);
            JOptionPane.showMessageDialog(this, "Customer deleted.");
            clearCustomerForm();
            loadCustomers();
        } catch (Exception ex) {
            showError("Could not delete customer (linked to existing sales/prescriptions): " + ex.getMessage());
        }
    }

    private void clearCustomerForm() {
        selectedCustomerId = -1;
        custNameField.setText("");
        custPhoneField.setText("");
        custEmailField.setText("");
        custAddressField.setText("");
        custTable.clearSelection();
    }

    private void savePrescription() {
        Customer customer = (Customer) rxCustomerBox.getSelectedItem();
        Medicine med = (Medicine) medBox.getSelectedItem();
        if (customer == null || med == null) {
            showError("Please select both a customer and a medicine.");
            return;
        }
        try {
            String dosage = ValidationUtil.requireText(dosageField.getText(), "Dosage", 3);
            int qty = ValidationUtil.parsePositiveInt(itemQtyField.getText(), "Quantity");
            ArrayList<PrescriptionItem> items = new ArrayList<PrescriptionItem>();
            items.add(new PrescriptionItem(med.getMedicineId(), med.getMedicineName(), dosage, qty));

            rxService.addPrescription(customer.getCustomerId(), doctorField.getText(),
                    issuedDateField.getText(), items);
            JOptionPane.showMessageDialog(this, "Prescription saved as PENDING.");
            doctorField.setText("");
            loadPrescriptions();
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void approveSelected() {
        int row = rxTable.getSelectedRow();
        if (row < 0 || row >= rxList.size()) {
            showError("Select a prescription first.");
            return;
        }
        try {
            rxService.approvePrescription(rxList.get(row).getPrescriptionId());
            JOptionPane.showMessageDialog(this, "Prescription approved. Cashier can now dispense it.");
            loadPrescriptions();
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void viewSelectedItems() {
        int row = rxTable.getSelectedRow();
        if (row < 0 || row >= rxList.size()) {
            showError("Select a prescription first.");
            return;
        }
        Prescription rx = rxList.get(row);
        StringBuilder sb = new StringBuilder();
        sb.append("RX-").append(rx.getPrescriptionId()).append(" | ").append(rx.getCustomerName())
                .append(" | ").append(rx.getDoctorName()).append("\nStatus: ").append(rx.getStatus()).append("\n\n");
        for (int i = 0; i < rx.getItems().size(); i++) {
            PrescriptionItem item = rx.getItems().get(i);
            sb.append("- ").append(item.getMedicineName()).append(" | Qty: ").append(item.getQuantity())
                    .append(" | Dosage: ").append(item.getDosage()).append("\n");
        }
        JOptionPane.showMessageDialog(this, sb.toString(), "Prescription Items", JOptionPane.INFORMATION_MESSAGE);
    }

    private void deleteSelectedRx() {
        int row = rxTable.getSelectedRow();
        if (row < 0 || row >= rxList.size()) {
            showError("Select a pending prescription first.");
            return;
        }
        try {
            rxService.deletePrescription(rxList.get(row).getPrescriptionId());
            JOptionPane.showMessageDialog(this, "Prescription deleted.");
            loadPrescriptions();
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.WARNING_MESSAGE);
    }
}
