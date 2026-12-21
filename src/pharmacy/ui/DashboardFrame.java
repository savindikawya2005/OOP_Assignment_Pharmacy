package pharmacy.ui;

import pharmacy.exception.AccessDeniedException;
import pharmacy.model.User;
import pharmacy.util.FileUtil;
import pharmacy.util.Session;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;

// Main dashboard after login with role-based module buttons.
public class DashboardFrame extends JFrame {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private final User currentUser;

    public DashboardFrame(User currentUser) {
        this.currentUser = currentUser;
        setTitle("PharmaCare - Dashboard (" + currentUser.getRole() + ")");
        setSize(700, 420);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        initUI();
    }

    private void initUI() {
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        // Top bar
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Color.LIGHT_GRAY));

        JPanel userPanel = new JPanel(new GridLayout(2, 1));
        JLabel welcomeLabel = new JLabel("Welcome, " + currentUser.getFullName() + " [" + currentUser.getRole() + "]");
        welcomeLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        welcomeLabel.setForeground(new Color(20, 85, 130));

        String loginTime = currentUser.getLastLogin() != null
                ? currentUser.getLastLogin().format(TIME_FMT)
                : "First login";
        JLabel descLabel = new JLabel(currentUser.getRoleDescription() + " | Signed in: " + loginTime);
        descLabel.setForeground(Color.DARK_GRAY);

        userPanel.add(welcomeLabel);
        userPanel.add(descLabel);

        JButton logoutBtn = new JButton("Sign Out");
        logoutBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                Session.logout();
                new LoginFrame().setVisible(true);
                dispose();
            }
        });

        JPanel rightTop = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        rightTop.add(logoutBtn);
        topBar.add(userPanel, BorderLayout.CENTER);
        topBar.add(rightTop, BorderLayout.EAST);

        // 6 Module buttons
        JPanel grid = new JPanel(new GridLayout(2, 3, 14, 14));
        grid.setBorder(BorderFactory.createEmptyBorder(14, 0, 14, 0));

        grid.add(makeModuleButton("User Management", Session.USERS));
        grid.add(makeModuleButton("Medicine Inventory", Session.MEDICINES));
        grid.add(makeModuleButton("Billing & Sales", Session.SALES));
        grid.add(makeModuleButton("Customers & Prescriptions", Session.PRESCRIPTIONS));
        grid.add(makeModuleButton("Suppliers & Orders", Session.SUPPLIERS));
        grid.add(makeModuleButton("Reports & Summary", Session.REPORTS));

        // Bottom bar
        JPanel bottomBar = new JPanel(new BorderLayout());
        JLabel allowedLabel = new JLabel("Allowed modules: " + String.join(", ", currentUser.getAllowedModules()));
        allowedLabel.setForeground(Color.DARK_GRAY);

        JButton logBtn = new JButton("View Activity Log");
        logBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                showActivityLog();
            }
        });

        bottomBar.add(allowedLabel, BorderLayout.CENTER);
        bottomBar.add(logBtn, BorderLayout.EAST);

        root.add(topBar, BorderLayout.NORTH);
        root.add(grid, BorderLayout.CENTER);
        root.add(bottomBar, BorderLayout.SOUTH);

        add(root);
    }

    private JButton makeModuleButton(String title, final String moduleKey) {
        boolean allowed = currentUser.canAccess(moduleKey);
        JButton btn = new JButton(allowed ? title : title + " (Restricted)");
        btn.setFont(new Font("SansSerif", Font.BOLD, 13));
        if (!allowed) {
            btn.setForeground(Color.GRAY);
        }

        btn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                openModule(moduleKey);
            }
        });
        return btn;
    }

    private void openModule(String moduleKey) {
        try {
            Session.checkAccess(moduleKey);
            if (Session.USERS.equals(moduleKey)) {
                new UserDialog(this).setVisible(true);
            } else if (Session.MEDICINES.equals(moduleKey)) {
                JOptionPane.showMessageDialog(this, "Medicine Inventory module coming soon.");
            } else if (Session.SALES.equals(moduleKey)) {
                JOptionPane.showMessageDialog(this, "Billing & Sales module coming soon.");
            } else if (Session.PRESCRIPTIONS.equals(moduleKey)) {
                JOptionPane.showMessageDialog(this, "Customers & Prescriptions module coming soon.");
            } else if (Session.SUPPLIERS.equals(moduleKey)) {
                JOptionPane.showMessageDialog(this, "Suppliers & Orders module coming soon.");
            } else if (Session.REPORTS.equals(moduleKey)) {
                JOptionPane.showMessageDialog(this, "Reports & Summary module coming soon.");
            }
        } catch (AccessDeniedException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Access Denied", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void showActivityLog() {
        try {
            Session.checkAccess(Session.USERS);
            ArrayList<String> lines = FileUtil.readLogs();
            JTextArea area = new JTextArea(15, 52);
            area.setEditable(false);
            if (lines.isEmpty()) {
                area.setText("No activity recorded yet.");
            } else {
                area.setText(String.join("\n", lines));
            }
            JOptionPane.showMessageDialog(this, new JScrollPane(area), "Activity Log", JOptionPane.PLAIN_MESSAGE);
        } catch (AccessDeniedException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Access Denied", JOptionPane.WARNING_MESSAGE);
        }
    }
}
