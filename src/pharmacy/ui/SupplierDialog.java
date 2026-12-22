package pharmacy.ui;

import pharmacy.model.PurchaseOrder;
import pharmacy.model.Supplier;
import pharmacy.service.SupplierService;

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

// Member 5 UI: Manage suppliers and supplier purchase orders.
public class SupplierDialog extends JDialog {

    private final SupplierService supplierService = new SupplierService();

    // Tab 1: Suppliers
    private final JTextField supSearchField = new JTextField(15);
    private final DefaultTableModel supModel = new DefaultTableModel(
            new String[] { "ID", "Supplier Name", "Contact Person", "Phone", "Email", "Address" }, 0) {
        @Override
        public boolean isCellEditable(int row, int col) {
            return false;
        }
    };
    private final JTable supTable = new JTable(supModel);

    private final JTextField supNameField = new JTextField();
    private final JTextField contactField = new JTextField();
    private final JTextField phoneField = new JTextField();
    private final JTextField emailField = new JTextField();
    private final JTextField addressField = new JTextField();
    private int selectedSupplierId = -1;

    // Tab 2: Purchase Orders
    private final JTextField poSearchField = new JTextField(14);
    private final JComboBox<String> poStatusFilter = new JComboBox<String>(
            new String[] { "ALL", "ORDERED", "RECEIVED", "CANCELLED" });
    private final DefaultTableModel poModel = new DefaultTableModel(
            new String[] { "Order ID", "Supplier", "Created By", "Order Date", "Total Cost (LKR)", "Status" }, 0) {
        @Override
        public boolean isCellEditable(int row, int col) {
            return false;
        }
    };
    private final JTable poTable = new JTable(poModel);

    private final JComboBox<Supplier> poSupplierBox = new JComboBox<Supplier>();
    private final JTextField poDateField = new JTextField(LocalDate.now().toString());
    private final JTextField poCostField = new JTextField();

    public SupplierDialog(JFrame parent) {
        super(parent, "Suppliers & Purchase Orders", true);
        setSize(940, 580);
        setLocationRelativeTo(parent);

        initUI();
        loadSuppliers();
        loadPurchaseOrders();
    }

    private void initUI() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Suppliers", buildSupplierTab());
        tabs.addTab("Purchase Orders", buildPurchaseOrderTab());
        add(tabs);
    }

    private JPanel buildSupplierTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        searchBar.add(new JLabel("Search:"));
        searchBar.add(supSearchField);
        JButton searchBtn = new JButton("Search");
        JButton resetBtn = new JButton("Reset");
        searchBar.add(searchBtn);
        searchBar.add(resetBtn);

        supTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        supTable.setRowHeight(22);
        supTable.getSelectionModel().addListSelectionListener(new ListSelectionListener() {
            @Override
            public void valueChanged(ListSelectionEvent e) {
                if (!e.getValueIsAdjusting()) {
                    fillSupplierForm();
                }
            }
        });

        JPanel formPanel = new JPanel(new BorderLayout(6, 6));
        formPanel.setBorder(BorderFactory.createTitledBorder("Supplier Details"));

        JPanel grid = new JPanel(new GridLayout(3, 4, 8, 6));
        grid.add(new JLabel("Supplier Name:"));
        grid.add(supNameField);
        grid.add(new JLabel("Contact Person:"));
        grid.add(contactField);
        grid.add(new JLabel("Phone:"));
        grid.add(phoneField);
        grid.add(new JLabel("Email:"));
        grid.add(emailField);
        grid.add(new JLabel("Address:"));
        grid.add(addressField);
        grid.add(new JLabel(""));
        grid.add(new JLabel(""));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        JButton addBtn = new JButton("Add Supplier");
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
        panel.add(new JScrollPane(supTable), BorderLayout.CENTER);
        panel.add(formPanel, BorderLayout.SOUTH);

        searchBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                loadSuppliers();
            }
        });
        resetBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                supSearchField.setText("");
                loadSuppliers();
            }
        });
        addBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                addSupplier();
            }
        });
        updateBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                updateSupplier();
            }
        });
        deleteBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                deleteSupplier();
            }
        });
        clearBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                clearSupplierForm();
            }
        });

        return panel;
    }

    private JPanel buildPurchaseOrderTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filterBar.add(new JLabel("Search:"));
        filterBar.add(poSearchField);
        filterBar.add(new JLabel("Status:"));
        filterBar.add(poStatusFilter);

        JButton filterBtn = new JButton("Filter");
        JButton receiveBtn = new JButton("Mark Received");
        JButton cancelBtn = new JButton("Cancel Order");
        JButton deletePoBtn = new JButton("Delete");
        filterBar.add(filterBtn);
        filterBar.add(receiveBtn);
        filterBar.add(cancelBtn);
        filterBar.add(deletePoBtn);

        poTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        poTable.setRowHeight(22);

        JPanel formPanel = new JPanel(new BorderLayout(6, 6));
        formPanel.setBorder(BorderFactory.createTitledBorder("Create Purchase Order"));

        JPanel grid = new JPanel(new GridLayout(1, 6, 8, 6));
        grid.add(new JLabel("Supplier:"));
        grid.add(poSupplierBox);
        grid.add(new JLabel("Order Date:"));
        grid.add(poDateField);
        grid.add(new JLabel("Total Cost (LKR):"));
        grid.add(poCostField);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        JButton createPoBtn = new JButton("Create Order");
        btns.add(createPoBtn);

        formPanel.add(grid, BorderLayout.CENTER);
        formPanel.add(btns, BorderLayout.SOUTH);

        panel.add(filterBar, BorderLayout.NORTH);
        panel.add(new JScrollPane(poTable), BorderLayout.CENTER);
        panel.add(formPanel, BorderLayout.SOUTH);

        filterBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                loadPurchaseOrders();
            }
        });
        receiveBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                changeOrderStatus("RECEIVED");
            }
        });
        cancelBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                changeOrderStatus("CANCELLED");
            }
        });
        deletePoBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                deleteSelectedOrder();
            }
        });
        createPoBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                createOrder();
            }
        });

        return panel;
    }

    private void loadSuppliers() {
        try {
            ArrayList<Supplier> list = supplierService.findSuppliers(supSearchField.getText());
            supModel.setRowCount(0);
            poSupplierBox.removeAllItems();
            for (int i = 0; i < list.size(); i++) {
                Supplier s = list.get(i);
                supModel.addRow(new Object[] {
                        s.getSupplierId(), s.getSupplierName(), s.getContactPerson(),
                        s.getPhone(), s.getEmail(), s.getAddress()
                });
                poSupplierBox.addItem(s);
            }
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void loadPurchaseOrders() {
        try {
            ArrayList<PurchaseOrder> list = supplierService.findPurchaseOrders(
                    poSearchField.getText(), (String) poStatusFilter.getSelectedItem());
            poModel.setRowCount(0);
            for (int i = 0; i < list.size(); i++) {
                PurchaseOrder po = list.get(i);
                poModel.addRow(new Object[] {
                        po.getOrderId(), po.getSupplierName(), po.getCreatedByName(),
                        po.getOrderDate(), String.format("%.2f", po.getTotalCost()), po.getStatus()
                });
            }
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void fillSupplierForm() {
        int row = supTable.getSelectedRow();
        if (row < 0) {
            return;
        }
        selectedSupplierId = (Integer) supModel.getValueAt(row, 0);
        supNameField.setText((String) supModel.getValueAt(row, 1));
        contactField.setText((String) supModel.getValueAt(row, 2));
        phoneField.setText((String) supModel.getValueAt(row, 3));
        emailField.setText((String) supModel.getValueAt(row, 4));
        addressField.setText((String) supModel.getValueAt(row, 5));
    }

    private void addSupplier() {
        try {
            supplierService.addSupplier(supNameField.getText(), contactField.getText(),
                    phoneField.getText(), emailField.getText(), addressField.getText());
            JOptionPane.showMessageDialog(this, "Supplier added.");
            clearSupplierForm();
            loadSuppliers();
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void updateSupplier() {
        if (selectedSupplierId < 0) {
            showError("Select a supplier first.");
            return;
        }
        try {
            supplierService.updateSupplier(selectedSupplierId, supNameField.getText(),
                    contactField.getText(), phoneField.getText(), emailField.getText(), addressField.getText());
            JOptionPane.showMessageDialog(this, "Supplier updated.");
            clearSupplierForm();
            loadSuppliers();
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void deleteSupplier() {
        if (selectedSupplierId < 0) {
            showError("Select a supplier to delete.");
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this, "Delete selected supplier?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            supplierService.deleteSupplier(selectedSupplierId);
            JOptionPane.showMessageDialog(this, "Supplier deleted.");
            clearSupplierForm();
            loadSuppliers();
        } catch (Exception ex) {
            showError("Could not delete supplier (linked to medicines or orders): " + ex.getMessage());
        }
    }

    private void clearSupplierForm() {
        selectedSupplierId = -1;
        supNameField.setText("");
        contactField.setText("");
        phoneField.setText("");
        emailField.setText("");
        addressField.setText("");
        supTable.clearSelection();
    }

    private void createOrder() {
        Supplier s = (Supplier) poSupplierBox.getSelectedItem();
        if (s == null) {
            showError("Please select a supplier.");
            return;
        }
        try {
            supplierService.createPurchaseOrder(s.getSupplierId(), poDateField.getText(), poCostField.getText());
            JOptionPane.showMessageDialog(this, "Purchase order created.");
            poCostField.setText("");
            loadPurchaseOrders();
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void changeOrderStatus(String newStatus) {
        int row = poTable.getSelectedRow();
        if (row < 0) {
            showError("Select a purchase order first.");
            return;
        }
        int orderId = (Integer) poModel.getValueAt(row, 0);
        try {
            supplierService.updateOrderStatus(orderId, newStatus);
            JOptionPane.showMessageDialog(this, "Order #" + orderId + " marked as " + newStatus + ".");
            loadPurchaseOrders();
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void deleteSelectedOrder() {
        int row = poTable.getSelectedRow();
        if (row < 0) {
            showError("Select a purchase order first.");
            return;
        }
        int orderId = (Integer) poModel.getValueAt(row, 0);
        try {
            supplierService.deletePurchaseOrder(orderId);
            JOptionPane.showMessageDialog(this, "Order deleted.");
            loadPurchaseOrders();
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.WARNING_MESSAGE);
    }
}
