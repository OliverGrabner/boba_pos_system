package frontend_java.src;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;


public class employeesPage extends JFrame {
    
    // A map to cache all employee data, using employee_id as the key.
    private final Map<Integer, Employee> employeeCache = new HashMap<>();
    private final DefaultTableModel tableModel; // Keep a reference to the table model
    private final JTable employeeTable; // Keep a reference to the table

    /**
     * Helper class to store all data for a single employee.
     */
    private static class Employee {
        final int id;
        final String name;
        final String jobTitle;
        final double hourlyRate;
        final Date dateHired;

        public Employee(int id, String name, String jobTitle, double hourlyRate, Date dateHired) {
            this.id = id;
            this.name = name;
            this.jobTitle = jobTitle;
            this.hourlyRate = hourlyRate;
            this.dateHired = dateHired;
        }
    }

    private JButton menuButton1 = new JButton("Menu Items");
    private JButton menuButton2 = new JButton("Inventory");
    private JButton menuButton3 = new JButton("Order History");
    private JButton menuButton4 = new JButton("Employees");
    private JButton menuButton5 = new JButton("Reports");
    private JButton menuButton6 = new JButton("Log Out");

    // New UI components for employee actions
    private JButton hireButton = new JButton("Hire New Employee");
    private JButton editButton = new JButton("Edit Selected Employee");
    private JButton fireButton = new JButton("Fire Selected Employee");

    // Labels for employee details
    private JLabel idLabel = new JLabel("ID: ");
    private JLabel nameLabel = new JLabel("Name: ");
    private JLabel jobLabel = new JLabel("Job Title: ");
    private JLabel rateLabel = new JLabel("Hourly Rate: ");
    private JLabel dateLabel = new JLabel("Date Hired: ");

    public employeesPage() {
        setLayout(new BorderLayout());

        setTitle("Employee Management");
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        menuButton1.addActionListener(e -> {
            new menuGuiPage().setVisible(true); 
            this.dispose();
        });
        menuButton2.addActionListener(e -> {
            new InventoryGUI().setVisible(true); 
            this.dispose();
        });
        menuButton3.addActionListener(e -> {
            new orderHistoryGuiPage().setVisible(true); 
            this.dispose();
        });
        //reports page prolly
        menuButton6.addActionListener(e -> {
            new LoginScreen().setVisible(true); 
            this.dispose();
        });

        // --- Menu Panel (Sidebar) ---
        JPanel menuPanel = new JPanel();
        menuPanel.setLayout(new BoxLayout(menuPanel, BoxLayout.Y_AXIS));
        menuPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        menuPanel.setBackground(Color.LIGHT_GRAY);
        JLabel menuTitle = new JLabel("Menu Selection");
        menuTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        menuTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        menuPanel.add(menuTitle);   
        menuPanel.add(Box.createRigidArea(new Dimension(0, 15)));
        JButton[] menuButtons = {menuButton1, menuButton2, menuButton3, menuButton4, menuButton5, menuButton6};
        for (JButton button : menuButtons) {
            button.setAlignmentX(Component.CENTER_ALIGNMENT);
            button.setMaximumSize(new Dimension(300, 100));
            menuPanel.add(button);
            menuPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        }

        // === Employee List (Left side of split pane) ===
        String[] columns = {"ID", "Name"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        employeeTable = createStyledTable(tableModel);

        // --- Employee Action Buttons ---
        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        actionPanel.add(hireButton);
        actionPanel.add(editButton);
        actionPanel.add(fireButton);

        // Add table and action buttons to a panel for the left side
        JPanel employeeListPanel = new JPanel(new BorderLayout());
        employeeListPanel.add(new JScrollPane(employeeTable), BorderLayout.CENTER);
        employeeListPanel.add(actionPanel, BorderLayout.SOUTH);

        // === Employee Details (Right side of split pane) ===
        JPanel detailsPanel = new JPanel();
        detailsPanel.setLayout(new BoxLayout(detailsPanel, BoxLayout.Y_AXIS));
        detailsPanel.setBorder(new EmptyBorder(20, 20, 20, 20));

        JLabel title = new JLabel("Employee Details");
        title.setFont(new Font("SansSerif", Font.BOLD, 16));

        Font detailFont = new Font("SansSerif", Font.PLAIN, 14);
        idLabel.setFont(detailFont);
        nameLabel.setFont(detailFont);
        jobLabel.setFont(detailFont);
        rateLabel.setFont(detailFont);
        dateLabel.setFont(detailFont);

        detailsPanel.add(title);
        detailsPanel.add(Box.createVerticalStrut(10));
        detailsPanel.add(idLabel);
        detailsPanel.add(nameLabel);
        detailsPanel.add(jobLabel);
        detailsPanel.add(rateLabel);
        detailsPanel.add(dateLabel);

        //populate
        loadAllEmployeeData();

        employeeTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = employeeTable.getSelectedRow();
                if (row != -1) {
                    int id = (int) tableModel.getValueAt(row, 0);
                    displayEmployeeDetails(id);
                }
            }
        });
        
        if (employeeTable.getRowCount() > 0) {
            employeeTable.setRowSelectionInterval(0, 0); // Select the first row visually
            int firstId = (int) tableModel.getValueAt(0, 0); // Get ID from the model
            displayEmployeeDetails(firstId);
        }

        // --- Action Button Listeners ---
        hireButton.addActionListener(e -> openEmployeeDialog(null));
        editButton.addActionListener(e -> {
            int selectedRow = employeeTable.getSelectedRow();
            if (selectedRow != -1) {
                int employeeId = (int) tableModel.getValueAt(selectedRow, 0);
                Employee employee = employeeCache.get(employeeId);
                if (employee != null) {
                    openEmployeeDialog(employee);
                }
            } else {
                JOptionPane.showMessageDialog(this, "Please select an employee to edit.", "Selection Required", JOptionPane.WARNING_MESSAGE);
            }
        });
        fireButton.addActionListener(e -> {
            int selectedRow = employeeTable.getSelectedRow();
            if (selectedRow != -1) {
                int employeeId = (int) tableModel.getValueAt(selectedRow, 0);
                fireEmployee(employeeId);
            } else {
                JOptionPane.showMessageDialog(this, "Please select an employee to fire.", "Selection Required", JOptionPane.WARNING_MESSAGE);
            }
        });


        // === Split pane for employee list and details ===
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                employeeListPanel, detailsPanel);
        splitPane.setDividerLocation(400); // Increased divider location to accommodate action buttons

        // === Main content area (center) ===
        JPanel mainContent = new JPanel(new BorderLayout());
        mainContent.add(splitPane, BorderLayout.CENTER);

        // === Add sidebar + main content to frame ===
        add(menuPanel, BorderLayout.WEST);
        add(mainContent, BorderLayout.CENTER);

        setSize(1200, 700);
        setLocationRelativeTo(null);
        setVisible(true);
    }

    private JTable createStyledTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setRowHeight(28);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                         boolean isSelected, boolean hasFocus,
                                                         int row, int column) {
                JLabel c = (JLabel) super.getTableCellRendererComponent(
                        table, value, isSelected, hasFocus, row, column);
                c.setBorder(new EmptyBorder(6, 12, 6, 12));
                if (isSelected) {
                    c.setBackground(new Color(180, 200, 250));
                } else {
                    c.setBackground(row % 2 == 0 ? new Color(240, 240, 240) : Color.WHITE);
                }
                return c;
            }
        };

        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(renderer);
        }

        return table;
    }

    /** Reloads all employee data from the database into the cache and table. */
    private void loadAllEmployeeData() {
        employeeCache.clear();
        tableModel.setRowCount(0); // Clear existing table data

        String sql = "SELECT employee_id, employee_name, job_title, hourly_rate, date_hired FROM employee_data ORDER BY employee_id";

        try (Connection conn = DBUtils.getConnectionFromEnv();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                // Create a new Employee object from the full row data
                Employee employee = new Employee(
                        rs.getInt("employee_id"),
                        rs.getString("employee_name"),
                        rs.getString("job_title"),
                        rs.getDouble("hourly_rate"),
                        rs.getDate("date_hired")
                );

                // Store the full employee object in the cache
                employeeCache.put(employee.id, employee);

                // Add only the ID and Name to the table model
                tableModel.addRow(new Object[]{employee.id, employee.name});
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error loading employee list:\n" + e.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
        
        // Re-select and display the first employee after reload
        if (employeeTable.getRowCount() > 0) {
            employeeTable.setRowSelectionInterval(0, 0);
            displayEmployeeDetails((int) tableModel.getValueAt(0, 0));
        } else {
             // Clear details if no employees are present
            displayEmployeeDetails(-1); 
        }
    }

    /** Updates the detail labels with information from the employee cache. */
    private void displayEmployeeDetails(int id) {
        // Retrieve the full Employee object from the map
        Employee employee = employeeCache.get(id);

        if (employee != null) {
            idLabel.setText("ID: " + employee.id);
            nameLabel.setText("Name: " + employee.name);
            jobLabel.setText("Job Title: " + employee.jobTitle);
            rateLabel.setText(String.format("Hourly Rate: $%.2f", employee.hourlyRate));
            dateLabel.setText("Date Hired: " + employee.dateHired);
        } else {
            // Display 'N/A' when no employee is selected or found
            idLabel.setText("ID:");
            nameLabel.setText("Name:");
            jobLabel.setText("Job Title:");
            rateLabel.setText("Hourly Rate:");
            dateLabel.setText("Date Hired:");
        }
    }
    

    //crud
    private void openEmployeeDialog(Employee employee) {
        JTextField nameField = new JTextField(employee != null ? employee.name : "");
        JTextField jobTitleField = new JTextField(employee != null ? employee.jobTitle : "");
        JTextField hourlyRateField = new JTextField(employee != null ? String.valueOf(employee.hourlyRate) : "");

        JPanel panel = new JPanel(new GridLayout(0, 2, 5, 5));
        panel.add(new JLabel("Name:"));
        panel.add(nameField);
        panel.add(new JLabel("Job Title:"));
        panel.add(jobTitleField);
        panel.add(new JLabel("Hourly Rate:"));
        panel.add(hourlyRateField);

        int result = JOptionPane.showConfirmDialog(this, panel, 
                employee == null ? "Hire New Employee" : "Edit Employee ID: " + employee.id, 
                JOptionPane.OK_CANCEL_OPTION, 
                JOptionPane.PLAIN_MESSAGE);

        if (result == JOptionPane.OK_OPTION) {
            try {
                String name = nameField.getText().trim();
                String jobTitle = jobTitleField.getText().trim();
                double hourlyRate = Double.parseDouble(hourlyRateField.getText().trim());

                if (name.isEmpty() || jobTitle.isEmpty()) {
                     JOptionPane.showMessageDialog(this, "Name and Job Title cannot be empty.", "Input Error", JOptionPane.ERROR_MESSAGE);
                     return;
                }
                
                if (employee == null) {
                    hireNewEmployee(name, jobTitle, hourlyRate);
                } else {
                    editEmployee(employee.id, name, jobTitle, hourlyRate);
                }

            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this, "Hourly Rate must be a valid number.", "Input Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private int getNextEmployeeId() throws SQLException {
        String sql = "SELECT MAX(employee_id) FROM employee_data";
        try (Connection conn = DBUtils.getConnectionFromEnv();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            if (rs.next()) {
                // MAX(employee_id) + 1
                return rs.getInt(1) + 1;
            }
            return 1; // Default to ID 1 if table is completely empty
        }
    }
    
    /** Inserts a new employee record into the database. */
    private void hireNewEmployee(String name, String jobTitle, double hourlyRate) {
        // SQL will use CURRENT_DATE for date_hired
        String sql = "INSERT INTO employee_data (employee_id, employee_name, job_title, hourly_rate, date_hired) VALUES (?, ?, ?, ?, CURRENT_DATE)";


        int id;
        try {
            id = getNextEmployeeId();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error determining new employee ID:\n" + e.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
            return;
       }

        // SQL updated to include employee_id, as it must be specified
        try (Connection conn = DBUtils.getConnectionFromEnv();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, id);
            pstmt.setString(2, name);
            pstmt.setString(3, jobTitle);
            pstmt.setDouble(4, hourlyRate);
            
            int rowsAffected = pstmt.executeUpdate();
            if (rowsAffected > 0) {
                JOptionPane.showMessageDialog(this, "hired successfully", "Success", JOptionPane.INFORMATION_MESSAGE);
                loadAllEmployeeData(); // Reload data to show the new employee
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error hiring employee:\n" + e.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    /** Updates an existing employee's record in the database. */
    private void editEmployee(int id, String name, String jobTitle, double hourlyRate) {
        String sql = "UPDATE employee_data SET employee_name = ?, job_title = ?, hourly_rate = ? WHERE employee_id = ?";

        try (Connection conn = DBUtils.getConnectionFromEnv();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, name);
            pstmt.setString(2, jobTitle);
            pstmt.setDouble(3, hourlyRate);
            pstmt.setInt(4, id);
            
            int rowsAffected = pstmt.executeUpdate();
            if (rowsAffected > 0) {
                JOptionPane.showMessageDialog(this, name + "'s details were updated successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                loadAllEmployeeData(); // Reload data to show updated details
            } else {
                 JOptionPane.showMessageDialog(this, "Employee ID " + id + " not found.", "Update Error", JOptionPane.WARNING_MESSAGE);
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error editing employee:\n" + e.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }
    
    /** Deletes an employee record from the database. */
    private void fireEmployee(int id) {
        Employee employee = employeeCache.get(id);
        if (employee == null) return;

        int confirm = JOptionPane.showConfirmDialog(this, 
                "Are you sure you want to fire " + employee.name + " (ID: " + id + ")? This action is permanent.", 
                "Confirm Fire Employee", 
                JOptionPane.YES_NO_OPTION, 
                JOptionPane.WARNING_MESSAGE);

        if (confirm == JOptionPane.YES_OPTION) {
            String sql = "DELETE FROM employee_data WHERE employee_id = ?";

            try (Connection conn = DBUtils.getConnectionFromEnv();
                 PreparedStatement pstmt = conn.prepareStatement(sql)) {

                pstmt.setInt(1, id);
                
                int rowsAffected = pstmt.executeUpdate();
                if (rowsAffected > 0) {
                    JOptionPane.showMessageDialog(this, employee.name + " was successfully fired.", "Success", JOptionPane.INFORMATION_MESSAGE);
                    loadAllEmployeeData(); // Reload data
                } else {
                     JOptionPane.showMessageDialog(this, "Employee ID " + id + " not found.", "Deletion Error", JOptionPane.WARNING_MESSAGE);
                }

            } catch (SQLException e) {
                JOptionPane.showMessageDialog(this, "Error firing employee:\n" + e.getMessage(),
                        "Database Error", JOptionPane.ERROR_MESSAGE);
                e.printStackTrace();
            }
        }
    }

    public static void main(String[] args) {
        // Note: For this to run without modification, you must implement 
        // the DBUtils.getConnectionFromEnv() method to connect to your database.
        // It requires a table named 'employee_data' with columns: 
        SwingUtilities.invokeLater(employeesPage::new);
    }
}