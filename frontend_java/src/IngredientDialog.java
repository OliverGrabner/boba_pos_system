package frontend_java.src;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.util.Vector;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

public class IngredientDialog extends JDialog {

    private final int drinkId;
    private final JTextField ingredientNameField;
    private final JTextField quantityField;
    private final JTextField unitField;
    private final JTextField costField; // <-- NEW FIELD
    private final JTable ingredientsTable;
    private final DefaultTableModel tableModel;

    public IngredientDialog(JFrame owner, int drinkId, String drinkName) {
        super(owner, "Add Ingredients for: " + drinkName, true);
        this.drinkId = drinkId;

        setSize(800, 400); // Made wider for the new field
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout(10, 10));

        // --- Top Panel for Adding (MODIFIED) ---
        JPanel addPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        addPanel.setBorder(BorderFactory.createTitledBorder("Add New Ingredient"));
        addPanel.add(new JLabel("Ingredient Name:"));
        ingredientNameField = new JTextField(15);
        addPanel.add(ingredientNameField);
        addPanel.add(new JLabel("Quantity:"));
        quantityField = new JTextField(5);
        addPanel.add(quantityField);
        
        addPanel.add(new JLabel("Unit (if new):"));
        unitField = new JTextField(8);
        addPanel.add(unitField);

        // --- NEW COST FIELD ADDED ---
        addPanel.add(new JLabel("Cost (if new):"));
        costField = new JTextField(5);
        addPanel.add(costField);
        // --- END NEW COST FIELD ---

        JButton addButton = new JButton("Add");
        addButton.addActionListener(e -> addIngredient());
        addPanel.add(addButton);

        // --- Center Panel for Table (Unchanged) ---
        String[] columnNames = {"Ingredient", "Quantity", "Unit"};
        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        ingredientsTable = new JTable(tableModel);
        ingredientsTable.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        ingredientsTable.setRowHeight(25);
        JScrollPane scrollPane = new JScrollPane(ingredientsTable);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Current Ingredients"));

        // --- Bottom Panel for 'Done' button (Unchanged) ---
        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton doneButton = new JButton("Done");
        doneButton.addActionListener(e -> dispose());
        bottomPanel.add(doneButton);

        add(addPanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);

        loadAddedIngredients();
    }

    /**
     * Handles the logic for the "Add" button click. (MODIFIED)
     */
    private void addIngredient() {
        String ingredientName = ingredientNameField.getText().trim();
        String quantityStr = quantityField.getText().trim();
        String unit = unitField.getText().trim();
        String costStr = costField.getText().trim(); // <-- NEW

        if (ingredientName.isEmpty() || quantityStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Ingredient name and quantity are required.", "Input Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        BigDecimal quantity;
        try {
            quantity = new BigDecimal(quantityStr);
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Invalid quantity. Please enter a number.", "Input Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Pass all values to the worker
        SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
            @Override
            protected Boolean doInBackground() throws Exception {
                int inventoryId = -1;

                // Step 1: Check if ingredient exists in inventory
                String checkSql = "SELECT item_id FROM inventory WHERE item_name = ?";
                try (Connection conn = DBUtils.getConnectionFromEnv();
                     PreparedStatement pstmt = conn.prepareStatement(checkSql)) {
                    pstmt.setString(1, ingredientName);
                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            inventoryId = rs.getInt(1);
                        }
                    }
                }

                // Step 2: If it doesn't exist, create it (MODIFIED)
                if (inventoryId == -1) {
                    
                    // --- NEW CHECKS ---
                    if (unit.isEmpty()) {
                        throw new Exception("New ingredient requires a unit.");
                    }
                    if (costStr.isEmpty()) { // <-- NEW
                        throw new Exception("New ingredient requires a cost.");
                    }
                    
                    BigDecimal cost; // <-- NEW
                    try {
                        cost = new BigDecimal(costStr);
                    } catch (NumberFormatException e) {
                        throw new Exception("Invalid cost format. Please enter a number.");
                    }
                    // --- END NEW CHECKS ---

                    int nextInvId = 1;
                    String idQuery = "SELECT MAX(item_id) FROM inventory";
                    try (Connection conn = DBUtils.getConnectionFromEnv();
                         Statement stmt = conn.createStatement();
                         ResultSet rs = stmt.executeQuery(idQuery)) {
                        if (rs.next()) {
                            nextInvId = rs.getInt(1) + 1;
                        }
                    }

                    String insertInvSql = "INSERT INTO inventory (item_id, item_name, supply, unit, cost) VALUES (?, ?, ?, ?, ?)";
                    try (Connection conn = DBUtils.getConnectionFromEnv();
                         PreparedStatement pstmt = conn.prepareStatement(insertInvSql)) {
                        pstmt.setInt(1, nextInvId);
                        pstmt.setString(2, ingredientName);
                        pstmt.setInt(3, 0); // Default supply 0
                        pstmt.setString(4, unit); // Use unit from text field
                        pstmt.setBigDecimal(5, cost); // <-- Use cost variable
                        
                        pstmt.executeUpdate();
                        inventoryId = nextInvId; // Set the inventoryId to our new ID
                    }
                }

                // Step 3: Add the entry to the drinkjointable (Unchanged)
                int nextJoinId = 1;
                String joinIdQuery = "SELECT MAX(id) FROM drinkjointable";
                try (Connection conn = DBUtils.getConnectionFromEnv();
                     Statement stmt = conn.createStatement();
                     ResultSet rs = stmt.executeQuery(joinIdQuery)) {
                    if (rs.next()) {
                        nextJoinId = rs.getInt(1) + 1;
                    }
                }

                String insertJoinSql = "INSERT INTO drinkjointable (id, drink_id, inventory_id, quantity) VALUES (?, ?, ?, ?)";
                try (Connection conn = DBUtils.getConnectionFromEnv();
                     PreparedStatement pstmt = conn.prepareStatement(insertJoinSql)) {
                    pstmt.setInt(1, nextJoinId);
                    pstmt.setInt(2, drinkId); 
                    pstmt.setInt(3, inventoryId);
                    pstmt.setBigDecimal(4, quantity);
                    
                    return pstmt.executeUpdate() > 0;
                }
            }

            @Override
            protected void done() {
                try {
                    if (get()) {
                        JOptionPane.showMessageDialog(IngredientDialog.this, "Ingredient added!", "Success", JOptionPane.INFORMATION_MESSAGE);
                        ingredientNameField.setText("");
                        quantityField.setText("");
                        unitField.setText("");
                        costField.setText(""); // <-- NEW: Clear cost field
                        loadAddedIngredients(); // Refresh the table
                    } else {
                        JOptionPane.showMessageDialog(IngredientDialog.this, "Failed to add ingredient.", "Database Error", JOptionPane.ERROR_MESSAGE);
                    }
                } catch (Exception e) {
                    // --- NEW ERROR HANDLING ---
                    String msg = e.getMessage();
                    if (e.getCause() != null) msg = e.getCause().getMessage();

                    if ("New ingredient requires a unit.".equals(msg)) {
                        JOptionPane.showMessageDialog(IngredientDialog.this, "That is a new ingredient. Please enter its unit.", "Input Error", JOptionPane.ERROR_MESSAGE);
                    } else if ("New ingredient requires a cost.".equals(msg)) {
                        JOptionPane.showMessageDialog(IngredientDialog.this, "That is a new ingredient. Please enter its cost.", "Input Error", JOptionPane.ERROR_MESSAGE);
                    } else if (msg.startsWith("Invalid cost format")) {
                         JOptionPane.showMessageDialog(IngredientDialog.this, "Invalid cost format. Please enter a valid number (e.g., 0.25).", "Input Error", JOptionPane.ERROR_MESSAGE);
                    } else {
                        e.printStackTrace();
                        JOptionPane.showMessageDialog(IngredientDialog.this, "An error occurred: " + msg, "Error", JOptionPane.ERROR_MESSAGE);
                    }
                    // --- END NEW ERROR HANDLING ---
                }
            }
        };
        worker.execute();
    }

    /**
     * Loads the table with all ingredients... (Unchanged)
     */
    private void loadAddedIngredients() {
        tableModel.setRowCount(0); // Clear the table first

        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                String sql = "SELECT i.item_name, dj.quantity, i.unit " +
                             "FROM drinkjointable dj " +
                             "JOIN inventory i ON dj.inventory_id = i.item_id " +
                             "WHERE dj.drink_id = ?";
                
                try (Connection conn = DBUtils.getConnectionFromEnv();
                     PreparedStatement pstmt = conn.prepareStatement(sql)) {
                    
                    pstmt.setInt(1, drinkId);
                    
                    try (ResultSet rs = pstmt.executeQuery()) {
                        while (rs.next()) {
                            Vector<Object> row = new Vector<>();
                            row.add(rs.getString("item_name"));
                            row.add(rs.getBigDecimal("quantity"));
                            row.add(rs.getString("unit"));
                            tableModel.addRow(row);
                        }
                    }
                }
                return null;
            }

            @Override
            protected void done() {
                try {
                    get(); 
                } catch (Exception e) {
                    e.printStackTrace();
                    JOptionPane.showMessageDialog(IngredientDialog.this, "Error loading ingredients: " + e.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }
}