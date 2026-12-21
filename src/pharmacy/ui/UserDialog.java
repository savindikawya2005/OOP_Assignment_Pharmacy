package pharmacy.ui;

import pharmacy.model.User;
import pharmacy.service.UserService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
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
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;

// Member 1 UI: Manage staff accounts (Add, Update, Activate/Deactivate, Delete, Search).
public class UserDialog extends JDialog {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private final UserService userService = new UserService();

    private final JTextField searchField = new JTextField(15);
    private final JComboBox<String> roleFilter = new JComboBox<String>(
            new String[] { "ALL", "ADMIN", "PHARMACIST", "CASHIER" });
    private final JComboBox<String> statusFilter = new JComboBox<String>(
            new String[] { "ALL", "ACTIVE", "INACTIVE" });
    private final JLabel countLabel = new JLabel(" ");

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[] { "ID", "Full Name", "Username", "Email", "Role", "Status", "Last Login" }, 0) {
        @Override
        public boolean isCellEditable(int row, int col) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);

    private final JTextField nameField = new JTextField();
    private final JTextField usernameField = new JTextField();
    private final JTextField emailField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JComboBox<String> roleBox = new JComboBox<String>(
            new String[] { "ADMIN", "PHARMACIST", "CASHIER" });

    private int selectedUserId = -1;
    private boolean selectedActive = true;

    public UserDialog(JFrame parent) {
        super(parent, "User Management", true);
        setSize(860, 560);
        setLocationRelativeTo(parent);

        initUI();
        loadUsers();
    }

    private void initUI() {
        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        // Top filter bar
        JPanel topPanel = new JPanel(new BorderLayout(4, 4));
        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filterPanel.add(new JLabel("Search:"));
        filterPanel.add(searchField);
        filterPanel.add(new JLabel("Role:"));
        filterPanel.add(roleFilter);
        filterPanel.add(new JLabel("Status:"));
        filterPanel.add(statusFilter);

        JButton filterBtn = new JButton("Filter");
        JButton resetBtn = new JButton("Reset");
        filterPanel.add(filterBtn);
        filterPanel.add(resetBtn);

        topPanel.add(filterPanel, BorderLayout.NORTH);
        topPanel.add(countLabel, BorderLayout.SOUTH);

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
        formWrapper.setBorder(BorderFactory.createTitledBorder("User Details"));

        JPanel fields = new JPanel(new GridLayout(3, 4, 8, 6));
        fields.add(new JLabel("Full Name:"));
        fields.add(nameField);
        fields.add(new JLabel("Username:"));
        fields.add(usernameField);
        fields.add(new JLabel("Email:"));
        fields.add(emailField);
        fields.add(new JLabel("Password (blank=keep):"));
        fields.add(passwordField);
        fields.add(new JLabel("Role:"));
        fields.add(roleBox);
        fields.add(new JLabel(""));
        fields.add(new JLabel(""));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        JButton addBtn = new JButton("Add User");
        JButton updateBtn = new JButton("Update");
        JButton toggleBtn = new JButton("Activate / Deactivate");
        JButton deleteBtn = new JButton("Delete");
        JButton clearBtn = new JButton("Clear");

        buttons.add(addBtn);
        buttons.add(updateBtn);
        buttons.add(toggleBtn);
        buttons.add(deleteBtn);
        buttons.add(clearBtn);

        formWrapper.add(fields, BorderLayout.CENTER);
        formWrapper.add(buttons, BorderLayout.SOUTH);

        root.add(topPanel, BorderLayout.NORTH);
        root.add(new JScrollPane(table), BorderLayout.CENTER);
        root.add(formWrapper, BorderLayout.SOUTH);
        add(root);

        filterBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                loadUsers();
            }
        });

        resetBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                searchField.setText("");
                roleFilter.setSelectedIndex(0);
                statusFilter.setSelectedIndex(0);
                loadUsers();
            }
        });

        addBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                addUser();
            }
        });

        updateBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                updateUser();
            }
        });

        toggleBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                toggleUserStatus();
            }
        });

        deleteBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                deleteUser();
            }
        });

        clearBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                clearForm();
            }
        });
    }

    private void loadUsers() {
        try {
            ArrayList<User> users = userService.findUsers(
                    searchField.getText(),
                    (String) roleFilter.getSelectedItem(),
                    (String) statusFilter.getSelectedItem()
            );

            tableModel.setRowCount(0);
            for (int i = 0; i < users.size(); i++) {
                User u = users.get(i);
                String loginStr = u.getLastLogin() != null ? u.getLastLogin().format(TIME_FMT) : "Never";
                tableModel.addRow(new Object[] {
                        u.getUserId(), u.getFullName(), u.getUsername(), u.getEmail(),
                        u.getRole(), u.isActive() ? "Active" : "Inactive", loginStr
                });
            }

            HashMap<String, Integer> counts = userService.countUsersByRole();
            countLabel.setText("Showing " + users.size() + " user(s) | Admin: " + counts.get("ADMIN")
                    + ", Pharmacist: " + counts.get("PHARMACIST") + ", Cashier: " + counts.get("CASHIER"));
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void fillFormFromSelection() {
        int row = table.getSelectedRow();
        if (row < 0) {
            return;
        }
        selectedUserId = (Integer) tableModel.getValueAt(row, 0);
        nameField.setText((String) tableModel.getValueAt(row, 1));
        usernameField.setText((String) tableModel.getValueAt(row, 2));
        emailField.setText((String) tableModel.getValueAt(row, 3));
        roleBox.setSelectedItem(tableModel.getValueAt(row, 4));
        selectedActive = "Active".equals(tableModel.getValueAt(row, 5));
        passwordField.setText("");
    }

    private void addUser() {
        try {
            userService.addUser(
                    nameField.getText(),
                    usernameField.getText(),
                    emailField.getText(),
                    new String(passwordField.getPassword()),
                    (String) roleBox.getSelectedItem()
            );
            JOptionPane.showMessageDialog(this, "User added successfully.");
            clearForm();
            loadUsers();
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void updateUser() {
        if (selectedUserId < 0) {
            showError("Please select a user from the table first.");
            return;
        }
        try {
            userService.updateUser(
                    selectedUserId,
                    nameField.getText(),
                    usernameField.getText(),
                    emailField.getText(),
                    new String(passwordField.getPassword()),
                    (String) roleBox.getSelectedItem()
            );
            JOptionPane.showMessageDialog(this, "User updated.");
            clearForm();
            loadUsers();
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void toggleUserStatus() {
        if (selectedUserId < 0) {
            showError("Please select a user first.");
            return;
        }
        try {
            userService.setUserActive(selectedUserId, !selectedActive);
            JOptionPane.showMessageDialog(this, selectedActive ? "User deactivated." : "User activated.");
            clearForm();
            loadUsers();
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void deleteUser() {
        if (selectedUserId < 0) {
            showError("Please select a user to delete.");
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this,
                "Delete selected user? (Deactivate is safer if they have sales/orders)",
                "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            userService.deleteUser(selectedUserId);
            JOptionPane.showMessageDialog(this, "User deleted.");
            clearForm();
            loadUsers();
        } catch (Exception ex) {
            showError("Could not delete user: " + ex.getMessage());
        }
    }

    private void clearForm() {
        selectedUserId = -1;
        selectedActive = true;
        nameField.setText("");
        usernameField.setText("");
        emailField.setText("");
        passwordField.setText("");
        roleBox.setSelectedIndex(0);
        table.clearSelection();
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.WARNING_MESSAGE);
    }
}
