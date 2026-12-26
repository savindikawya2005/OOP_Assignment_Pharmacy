package pharmacy.ui;

import pharmacy.model.Medicine;
import pharmacy.model.PurchaseOrder;
import pharmacy.model.Reportable;
import pharmacy.model.Sale;
import pharmacy.service.ReportService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;

// Member 6 UI: Summary cards and Sales / Inventory / Purchase reports with TXT export.
public class ReportDialog extends JDialog {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private final ReportService reportService = new ReportService();

    private final JLabel revenueLabel = new JLabel("LKR 0.00");
    private final JLabel stockValueLabel = new JLabel("LKR 0.00");
    private final JLabel alertCountLabel = new JLabel("0");
    private final JLabel countsLabel = new JLabel(" ");

    private final JTabbedPane tabs = new JTabbedPane();

    private final DefaultTableModel salesModel = new DefaultTableModel(
            new String[] { "Sale ID", "Date", "Customer", "Cashier", "Payment", "Total (LKR)" }, 0) {
        @Override
        public boolean isCellEditable(int r, int c) { return false; }
    };
    private final DefaultTableModel inventoryModel = new DefaultTableModel(
            new String[] { "Medicine", "Batch", "Category", "Qty", "Unit Price", "Stock Value", "Expiry", "Status" }, 0) {
        @Override
        public boolean isCellEditable(int r, int c) { return false; }
    };
    private final DefaultTableModel purchaseModel = new DefaultTableModel(
            new String[] { "Order ID", "Date", "Supplier", "Created By", "Cost (LKR)", "Status" }, 0) {
        @Override
        public boolean isCellEditable(int r, int c) { return false; }
    };

    private ArrayList<Sale> salesData = new ArrayList<Sale>();
    private ArrayList<Medicine> inventoryData = new ArrayList<Medicine>();
    private ArrayList<PurchaseOrder> purchaseData = new ArrayList<PurchaseOrder>();
    private HashMap<String, Double> paymentTotals = new HashMap<String, Double>();

    public ReportDialog(JFrame parent) {
        super(parent, "Reports & Summary", true);
        setSize(940, 580);
        setLocationRelativeTo(parent);

        initUI();
        loadAllReports();
    }

    private void initUI() {
        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        // Top summary cards
        JPanel topSection = new JPanel(new BorderLayout(6, 6));
        JPanel cards = new JPanel(new GridLayout(1, 3, 10, 6));
        cards.add(makeCard("Total Sales Revenue", revenueLabel, new Color(20, 90, 140)));
        cards.add(makeCard("Inventory Stock Value", stockValueLabel, new Color(30, 125, 90)));
        cards.add(makeCard("Low-Stock / Expired Items", alertCountLabel, new Color(180, 75, 25)));

        topSection.add(cards, BorderLayout.CENTER);
        topSection.add(countsLabel, BorderLayout.SOUTH);

        // Tabs for the 3 reports
        JTable salesTable = new JTable(salesModel);
        salesTable.setRowHeight(22);
        JTable inventoryTable = new JTable(inventoryModel);
        inventoryTable.setRowHeight(22);
        JTable purchaseTable = new JTable(purchaseModel);
        purchaseTable.setRowHeight(22);

        tabs.addTab("Sales Report", new JScrollPane(salesTable));
        tabs.addTab("Inventory & Expiry Report", new JScrollPane(inventoryTable));
        tabs.addTab("Purchase Orders Report", new JScrollPane(purchaseTable));

        // Bottom actions
        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        JButton refreshBtn = new JButton("Refresh");
        JButton exportBtn = new JButton("Export Current Tab (.txt)");
        bottomBar.add(refreshBtn);
        bottomBar.add(exportBtn);

        root.add(topSection, BorderLayout.NORTH);
        root.add(tabs, BorderLayout.CENTER);
        root.add(bottomBar, BorderLayout.SOUTH);
        add(root);

        refreshBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                loadAllReports();
            }
        });

        exportBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                exportCurrentTab();
            }
        });
    }

    private JPanel makeCard(String heading, JLabel valueLabel, Color borderColor) {
        JPanel card = new JPanel(new GridLayout(2, 1, 2, 2));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(3, 1, 1, 1, borderColor),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));
        JLabel title = new JLabel(heading);
        title.setForeground(Color.DARK_GRAY);
        valueLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        valueLabel.setForeground(borderColor);
        card.add(title);
        card.add(valueLabel);
        return card;
    }

    private void loadAllReports() {
        try {
            salesData = reportService.getSalesReport();
            inventoryData = reportService.getInventoryReport();
            purchaseData = reportService.getPurchaseReport();
            paymentTotals = reportService.getSalesByPaymentMethod();
            HashMap<String, Integer> poCounts = reportService.getPurchaseCountsByStatus();

            // Fill Sales table
            salesModel.setRowCount(0);
            double totalRevenue = 0.0;
            for (int i = 0; i < salesData.size(); i++) {
                Sale s = salesData.get(i);
                totalRevenue += s.getTotalAmount();
                salesModel.addRow(new Object[] {
                        s.getSaleId(),
                        s.getSaleDate() != null ? s.getSaleDate().format(TIME_FMT) : "-",
                        s.getCustomerName(),
                        s.getCashierName(),
                        s.getPaymentMethod(),
                        String.format("%.2f", s.getTotalAmount())
                });
            }

            // Fill Inventory table
            inventoryModel.setRowCount(0);
            double totalStockVal = 0.0;
            int alerts = 0;
            for (int i = 0; i < inventoryData.size(); i++) {
                Medicine m = inventoryData.get(i);
                double val = m.getUnitPrice() * m.getStockQty();
                if (!m.isExpired()) {
                    totalStockVal += val;
                }
                if (m.isLowStock() || m.isExpired() || m.isExpiringSoon()) {
                    alerts++;
                }
                inventoryModel.addRow(new Object[] {
                        m.getMedicineName(), m.getBatchNo(), m.getCategory(), m.getStockQty(),
                        String.format("%.2f", m.getUnitPrice()), String.format("%.2f", val),
                        m.getExpiryDate(), m.getStatusText()
                });
            }

            // Fill Purchase Orders table
            purchaseModel.setRowCount(0);
            for (int i = 0; i < purchaseData.size(); i++) {
                PurchaseOrder po = purchaseData.get(i);
                purchaseModel.addRow(new Object[] {
                        po.getOrderId(), po.getOrderDate(), po.getSupplierName(),
                        po.getCreatedByName(), String.format("%.2f", po.getTotalCost()), po.getStatus()
                });
            }

            revenueLabel.setText(String.format("LKR %.2f (%d sales)", totalRevenue, salesData.size()));
            stockValueLabel.setText(String.format("LKR %.2f", totalStockVal));
            alertCountLabel.setText(alerts + " item(s)");

            int customers = reportService.countTableRows("customers");
            int prescriptions = reportService.countTableRows("prescriptions");
            int suppliers = reportService.countTableRows("suppliers");
            countsLabel.setText("Customers: " + customers + " | Prescriptions: " + prescriptions
                    + " | Suppliers: " + suppliers + " | POs (Ordered: " + poCounts.get("ORDERED")
                    + ", Received: " + poCounts.get("RECEIVED") + ", Cancelled: " + poCounts.get("CANCELLED") + ")");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Report Error", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void exportCurrentTab() {
        int tab = tabs.getSelectedIndex();
        ArrayList<Reportable> items = new ArrayList<Reportable>();
        String title;
        HashMap<String, Double> payments = null;

        if (tab == 0) {
            title = "Sales Report";
            items.addAll(salesData);
            payments = paymentTotals;
        } else if (tab == 1) {
            title = "Inventory Report";
            items.addAll(inventoryData);
        } else {
            title = "Purchase Orders Report";
            items.addAll(purchaseData);
        }

        try {
            File file = reportService.exportReport(title, items, payments);
            JOptionPane.showMessageDialog(this, "Report saved to:\n" + file.getAbsolutePath());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Export failed: " + ex.getMessage(),
                    "Error", JOptionPane.WARNING_MESSAGE);
        }
    }
}
