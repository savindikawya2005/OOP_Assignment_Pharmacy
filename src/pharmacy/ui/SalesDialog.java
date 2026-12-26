package pharmacy.ui;

import pharmacy.model.Customer;
import pharmacy.model.Medicine;
import pharmacy.model.Prescription;
import pharmacy.model.Sale;
import pharmacy.model.SaleItem;
import pharmacy.service.MedicineService;
import pharmacy.service.PrescriptionService;
import pharmacy.service.SalesService;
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
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;

// Member 3 UI: Counter Billing / POS checkout and Sales History with receipt export.
public class SalesDialog extends JDialog {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final SalesService salesService = new SalesService();
    private final MedicineService medicineService = new MedicineService();
    private final PrescriptionService prescriptionService = new PrescriptionService();

    // Tab 1: New Sale (POS)
    private final JComboBox<Customer> customerBox = new JComboBox<Customer>();
    private final JComboBox<Object> prescriptionBox = new JComboBox<Object>();
    private final JComboBox<Medicine> medicineBox = new JComboBox<Medicine>();
    private final JTextField qtyField = new JTextField("1", 5);
    private final JComboBox<String> paymentBox = new JComboBox<String>(
            new String[] { "CASH", "CARD", "BANK_TRANSFER" });
    private final JLabel totalLabel = new JLabel("Total: LKR 0.00");

    private final DefaultTableModel cartModel = new DefaultTableModel(
            new String[] { "Medicine", "Rx?", "Unit Price", "Qty", "Subtotal (LKR)" }, 0) {
        @Override
        public boolean isCellEditable(int row, int col) {
            return false;
        }
    };
    private final JTable cartTable = new JTable(cartModel);
    private final ArrayList<SaleItem> cartItems = new ArrayList<SaleItem>();

    // Tab 2: Sales History
    private final JTextField searchField = new JTextField(15);
    private final JComboBox<String> paymentFilter = new JComboBox<String>(
            new String[] { "ALL", "CASH", "CARD", "BANK_TRANSFER" });
    private final DefaultTableModel historyModel = new DefaultTableModel(
            new String[] { "Sale ID", "Date", "Customer", "Cashier", "Rx Ref", "Payment", "Total (LKR)" }, 0) {
        @Override
        public boolean isCellEditable(int row, int col) {
            return false;
        }
    };
    private final JTable historyTable = new JTable(historyModel);

    public SalesDialog(JFrame parent) {
        super(parent, "Billing & Sales", true);
        setSize(940, 580);
        setLocationRelativeTo(parent);

        initUI();
        loadDropdowns();
        loadSalesHistory();
    }

    private void initUI() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("New Sale (POS)", buildPosTab());
        tabs.addTab("Sales History", buildHistoryTab());
        add(tabs);
    }

    private JPanel buildPosTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        // Customer & Prescription selection
        JPanel detailsGrid = new JPanel(new GridLayout(2, 2, 8, 6));
        detailsGrid.add(new JLabel("Customer:"));
        detailsGrid.add(customerBox);
        detailsGrid.add(new JLabel("Approved Prescription (required for Rx items):"));
        detailsGrid.add(prescriptionBox);

        // Full-width medicine selector row so Qty and Add to Cart never get clipped
        JPanel qtyAndBtn = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        qtyAndBtn.add(new JLabel("Qty:"));
        qtyAndBtn.add(qtyField);
        JButton addCartBtn = new JButton("Add to Cart");
        qtyAndBtn.add(addCartBtn);

        JPanel addMedRow = new JPanel(new BorderLayout(8, 0));
        addMedRow.add(new JLabel("Select Medicine:"), BorderLayout.WEST);
        addMedRow.add(medicineBox, BorderLayout.CENTER);
        addMedRow.add(qtyAndBtn, BorderLayout.EAST);

        JPanel topSection = new JPanel(new BorderLayout(0, 8));
        topSection.setBorder(BorderFactory.createTitledBorder("Sale Details"));
        topSection.add(detailsGrid, BorderLayout.NORTH);
        topSection.add(addMedRow, BorderLayout.SOUTH);

        cartTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        cartTable.setRowHeight(22);

        // Bottom checkout bar
        JPanel bottomBar = new JPanel(new BorderLayout(8, 8));
        JPanel leftBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton removeBtn = new JButton("Remove Selected");
        JButton clearCartBtn = new JButton("Clear Cart");
        leftBtns.add(removeBtn);
        leftBtns.add(clearCartBtn);

        JPanel rightCheckout = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        totalLabel.setFont(new Font("SansSerif", Font.BOLD, 15));
        JButton checkoutBtn = new JButton("Complete Sale");
        checkoutBtn.setFont(new Font("SansSerif", Font.BOLD, 13));
        rightCheckout.add(new JLabel("Payment:"));
        rightCheckout.add(paymentBox);
        rightCheckout.add(totalLabel);
        rightCheckout.add(checkoutBtn);

        bottomBar.add(leftBtns, BorderLayout.WEST);
        bottomBar.add(rightCheckout, BorderLayout.EAST);

        panel.add(topSection, BorderLayout.NORTH);
        panel.add(new JScrollPane(cartTable), BorderLayout.CENTER);
        panel.add(bottomBar, BorderLayout.SOUTH);

        addCartBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                addItemToCart();
            }
        });

        removeBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                int row = cartTable.getSelectedRow();
                if (row >= 0) {
                    cartItems.remove(row);
                    refreshCartTable();
                }
            }
        });

        clearCartBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                cartItems.clear();
                refreshCartTable();
            }
        });

        checkoutBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                completeSale();
            }
        });

        return panel;
    }

    private JPanel buildHistoryTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filterPanel.add(new JLabel("Search (ID/Customer/Cashier):"));
        filterPanel.add(searchField);
        filterPanel.add(new JLabel("Payment:"));
        filterPanel.add(paymentFilter);

        JButton filterBtn = new JButton("Filter");
        JButton resetBtn = new JButton("Reset");
        filterPanel.add(filterBtn);
        filterPanel.add(resetBtn);

        historyTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        historyTable.setRowHeight(22);

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        JButton detailsBtn = new JButton("View Items");
        JButton exportBtn = new JButton("Export Receipt (.txt)");
        bottomPanel.add(detailsBtn);
        bottomPanel.add(exportBtn);

        panel.add(filterPanel, BorderLayout.NORTH);
        panel.add(new JScrollPane(historyTable), BorderLayout.CENTER);
        panel.add(bottomPanel, BorderLayout.SOUTH);

        filterBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                loadSalesHistory();
            }
        });

        resetBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                searchField.setText("");
                paymentFilter.setSelectedIndex(0);
                loadSalesHistory();
            }
        });

        detailsBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                showSelectedSaleItems();
            }
        });

        exportBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                exportSelectedReceipt();
            }
        });

        return panel;
    }

    private void loadDropdowns() {
        try {
            customerBox.removeAllItems();
            ArrayList<Customer> customers = prescriptionService.findCustomers("");
            for (int i = 0; i < customers.size(); i++) {
                customerBox.addItem(customers.get(i));
            }

            prescriptionBox.removeAllItems();
            prescriptionBox.addItem("None (Over-the-Counter)");
            ArrayList<Prescription> approved = prescriptionService.getApprovedPrescriptions();
            for (int i = 0; i < approved.size(); i++) {
                prescriptionBox.addItem(approved.get(i));
            }

            medicineBox.removeAllItems();
            ArrayList<Medicine> meds = medicineService.getAvailableMedicines();
            for (int i = 0; i < meds.size(); i++) {
                medicineBox.addItem(meds.get(i));
            }
        } catch (Exception ex) {
            showError("Could not load form data: " + ex.getMessage());
        }
    }

    private void addItemToCart() {
        Medicine med = (Medicine) medicineBox.getSelectedItem();
        if (med == null) {
            showError("Please select a medicine.");
            return;
        }
        try {
            int qty = ValidationUtil.parsePositiveInt(qtyField.getText(), "Quantity");
            if (med.isExpired()) {
                showError(med.getMedicineName() + " is expired and cannot be added.");
                return;
            }
            if (qty > med.getStockQty()) {
                showError("Only " + med.getStockQty() + " unit(s) available in stock.");
                return;
            }

            // Merge quantity if medicine is already in the cart
            for (int i = 0; i < cartItems.size(); i++) {
                SaleItem existing = cartItems.get(i);
                if (existing.getMedicineId() == med.getMedicineId()) {
                    int combined = existing.getQuantity() + qty;
                    if (combined > med.getStockQty()) {
                        showError("Total cart quantity exceeds available stock (" + med.getStockQty() + ").");
                        return;
                    }
                    existing.setQuantity(combined);
                    refreshCartTable();
                    qtyField.setText("1");
                    return;
                }
            }

            cartItems.add(new SaleItem(med.getMedicineId(), med.getMedicineName(),
                    med.isRequiresRx(), qty, med.getUnitPrice()));
            refreshCartTable();
            qtyField.setText("1");
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void refreshCartTable() {
        cartModel.setRowCount(0);
        double total = 0.0;
        for (int i = 0; i < cartItems.size(); i++) {
            SaleItem item = cartItems.get(i);
            total += item.getSubtotal();
            cartModel.addRow(new Object[] {
                    item.getMedicineName(),
                    item.isRequiresRx() ? "Yes" : "No",
                    String.format("%.2f", item.getUnitPrice()),
                    item.getQuantity(),
                    String.format("%.2f", item.getSubtotal())
            });
        }
        totalLabel.setText(String.format("Total: LKR %.2f", total));
    }

    private void completeSale() {
        Customer customer = (Customer) customerBox.getSelectedItem();
        if (customer == null) {
            showError("Please select a customer.");
            return;
        }

        Integer rxId = null;
        Object selectedRx = prescriptionBox.getSelectedItem();
        if (selectedRx instanceof Prescription) {
            rxId = ((Prescription) selectedRx).getPrescriptionId();
        }

        try {
            Sale saved = salesService.createSale(
                    customer.getCustomerId(),
                    rxId,
                    (String) paymentBox.getSelectedItem(),
                    cartItems
            );
            int exportChoice = JOptionPane.showConfirmDialog(
                    this,
                    "Sale #" + saved.getSaleId() + " completed! Total: LKR "
                            + String.format("%.2f", saved.getTotalAmount())
                            + "\n\nExport text receipt now?",
                    "Sale Completed",
                    JOptionPane.YES_NO_OPTION
            );
            if (exportChoice == JOptionPane.YES_OPTION) {
                File file = salesService.exportReceipt(saved.getSaleId());
                JOptionPane.showMessageDialog(this, "Receipt saved to:\n" + file.getAbsolutePath());
            }

            cartItems.clear();
            refreshCartTable();
            loadDropdowns();
            loadSalesHistory();
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void loadSalesHistory() {
        try {
            ArrayList<Sale> sales = salesService.findSales(
                    searchField.getText(),
                    (String) paymentFilter.getSelectedItem()
            );
            historyModel.setRowCount(0);
            for (int i = 0; i < sales.size(); i++) {
                Sale s = sales.get(i);
                historyModel.addRow(new Object[] {
                        s.getSaleId(),
                        s.getSaleDate() != null ? s.getSaleDate().format(TIME_FMT) : "-",
                        s.getCustomerName(),
                        s.getCashierName(),
                        s.getPrescriptionId() != null ? "RX-" + s.getPrescriptionId() : "-",
                        s.getPaymentMethod(),
                        String.format("%.2f", s.getTotalAmount())
                });
            }
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void showSelectedSaleItems() {
        int row = historyTable.getSelectedRow();
        if (row < 0) {
            showError("Select a sale first.");
            return;
        }
        int saleId = (Integer) historyModel.getValueAt(row, 0);
        try {
            Sale sale = salesService.getSaleById(saleId);
            StringBuilder sb = new StringBuilder();
            sb.append("Sale #").append(sale.getSaleId()).append(" - ").append(sale.getCustomerName()).append("\n\n");
            for (int i = 0; i < sale.getItems().size(); i++) {
                SaleItem item = sale.getItems().get(i);
                sb.append(String.format("- %s x%d @ LKR %.2f = LKR %.2f\n",
                        item.getMedicineName(), item.getQuantity(), item.getUnitPrice(), item.getSubtotal()));
            }
            sb.append(String.format("\nTotal: LKR %.2f (%s)", sale.getTotalAmount(), sale.getPaymentMethod()));
            JOptionPane.showMessageDialog(this, sb.toString(), "Sale Details", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void exportSelectedReceipt() {
        int row = historyTable.getSelectedRow();
        if (row < 0) {
            showError("Select a sale to export.");
            return;
        }
        int saleId = (Integer) historyModel.getValueAt(row, 0);
        try {
            File file = salesService.exportReceipt(saleId);
            JOptionPane.showMessageDialog(this, "Receipt saved to:\n" + file.getAbsolutePath());
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.WARNING_MESSAGE);
    }
}
