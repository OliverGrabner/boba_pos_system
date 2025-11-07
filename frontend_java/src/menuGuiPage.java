package frontend_java.src;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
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
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

public class menuGuiPage extends JFrame {

    // --- All your existing fields are unchanged ---
    private JTable menuTable;
    private final JScrollPane scrollPane;
    private final JButton refreshButton;
    private final JPanel mainPanel;
    private final JPanel updatePanel;
    private final JButton updatePriceButton;
    private final JButton deleteItemButton;
    private final JTextField priceTextField;
    private final JLabel selectedItemLabel;
    private Integer selectedItemId = null;
    private String selectedItemName = null;
    private final JPanel addPanel;
    private final JButton addItemButton;
    private final JTextField newItemNameField;
    private final JTextField newItemCostField;
    private JButton menuButton1 = new JButton("Menu Items");
    private JButton menuButton2 = new JButton("Inventory");
    private JButton menuButton3 = new JButton("Order History");
    private JButton menuButton4 = new JButton("Employees");
    private JButton menuButton5 = new JButton("Log Out");

    public menuGuiPage() {
        // --- Frame Setup (Unchanged) ---
        setTitle("Manager GUI - Menu Items");
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        mainPanel = new JPanel(new BorderLayout());

        menuButton2.addActionListener(e -> {
            new InventoryGUI().setVisible(true);
            this.dispose();
        });
        menuButton3.addActionListener(e -> {
            new orderHistoryGuiPage().setVisible(true);
            this.dispose();
        });
        menuButton4.addActionListener(e -> {
            new employeesPage().setVisible(true);
            this.dispose();
        });
        menuButton5.addActionListener(e -> {
            new LoginScreen().setVisible(true);
            this.dispose();
        });


        // --- Left Menu Panel Setup (Unchanged) ---
        JPanel menuPanel = new JPanel();
        menuPanel.setLayout(new BoxLayout(menuPanel, BoxLayout.Y_AXIS));
        menuPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        menuPanel.setBackground(Color.LIGHT_GRAY);
        JLabel menuTitle = new JLabel("Menu Selection");
        menuTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        menuTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        menuPanel.add(menuTitle);
        menuPanel.add(Box.createRigidArea(new Dimension(0, 15)));
        JButton[] menuButtons = {menuButton1, menuButton2, menuButton3, menuButton4, menuButton5};
        for (JButton button : menuButtons) {
            button.setAlignmentX(Component.CENTER_ALIGNMENT);
            button.setMaximumSize(new Dimension(300, 100));
            menuPanel.add(button);
            menuPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        }

        // --- Main Content Panel (Unchanged) ---
        JPanel menuItemsPanel = new JPanel(new BorderLayout());
        menuItemsPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        JLabel itemsTitle = new JLabel("Menu Items");
        itemsTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        itemsTitle.setHorizontalAlignment(SwingConstants.CENTER);
        menuItemsPanel.add(itemsTitle, BorderLayout.NORTH);
        menuTable = new JTable();
        menuTable.setFillsViewportHeight(true);
        scrollPane = new JScrollPane(menuTable);
        menuItemsPanel.add(scrollPane, BorderLayout.CENTER);
        
        JPanel southPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 5));
        refreshButton = new JButton("Refresh Menu");
        refreshButton.addActionListener(e -> loadMenuItems());
        southPanel.add(refreshButton);

        // --- Price Update Panel Setup (Unchanged) ---
        updatePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        updatePanel.setBorder(BorderFactory.createTitledBorder("Manage Selected Item"));
        selectedItemLabel = new JLabel("Select an item to manage.");
        priceTextField = new JTextField(8);
        updatePriceButton = new JButton("Update Price");
        deleteItemButton = new JButton("Delete Item");
        updatePanel.add(selectedItemLabel);
        updatePanel.add(new JLabel("New Price:"));
        updatePanel.add(priceTextField);
        updatePanel.add(updatePriceButton);
        updatePanel.add(deleteItemButton);
        southPanel.add(updatePanel);

        // --- Add New Item Panel Setup (Unchanged) ---
        addPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        addPanel.setBorder(BorderFactory.createTitledBorder("Add New Item"));
        newItemNameField = new JTextField(12);
        newItemCostField = new JTextField(8);
        addItemButton = new JButton("Add Item");
        addPanel.add(new JLabel("Item Name:"));
        addPanel.add(newItemNameField);
        addPanel.add(new JLabel("Cost:"));
        addPanel.add(newItemCostField);
        addPanel.add(addItemButton);
        southPanel.add(addPanel);
        
        menuItemsPanel.add(southPanel, BorderLayout.SOUTH);

        // --- Table selection listener (Unchanged) ---
        menuTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && menuTable.getSelectedRow() != -1) {
                int selectedRow = menuTable.getSelectedRow();
                selectedItemId = (Integer) menuTable.getValueAt(selectedRow, 0);
                selectedItemName = (String) menuTable.getValueAt(selectedRow, 1);
                
                selectedItemLabel.setText("Item: " + selectedItemName);
                priceTextField.setEnabled(true);
                updatePriceButton.setEnabled(true);
                deleteItemButton.setEnabled(true);
            } else {
                selectedItemLabel.setText("Select an item to manage.");
                priceTextField.setText("");
                priceTextField.setEnabled(false);
                updatePriceButton.setEnabled(false);
                deleteItemButton.setEnabled(false);
            }
        });
        
        // --- Button actions (Unchanged) ---
        updatePriceButton.addActionListener(e -> updateItemPrice());
        addItemButton.addActionListener(e -> addNewItem());
        deleteItemButton.addActionListener(e -> deleteSelectedItem());
        
        priceTextField.setEnabled(false);
        updatePriceButton.setEnabled(false);
        deleteItemButton.setEnabled(false);

        mainPanel.add(menuPanel, BorderLayout.WEST);
        mainPanel.add(menuItemsPanel, BorderLayout.CENTER);
        setContentPane(mainPanel);
        loadMenuItems();
    }

    // --- ================================== ---
    // ---    MODIFIED deleteSelectedItem()   ---
    // --- ================================== ---
    private void deleteSelectedItem() {
        if (selectedItemId == null) return;
        String message = "Are you sure you want to delete '" + selectedItemName + "'?\nThis will also remove all its ingredient links. This action cannot be undone.";
        int choice = JOptionPane.showConfirmDialog(this, message, "Confirm Deletion", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);

        if (choice == JOptionPane.YES_OPTION) {
            SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
                @Override
                protected Boolean doInBackground() throws Exception {
                    String deleteJoinSql = "DELETE FROM drinkjointable WHERE drink_id = ?";
                    String deleteMenuSql = "DELETE FROM menuitems WHERE item_id = ?";
                    Connection conn = null;
                    try {
                        conn = DBUtils.getConnectionFromEnv();
                        // Start a transaction
                        conn.setAutoCommit(false);

                        // 1. Delete from drinkjointable
                        try (PreparedStatement pstmtJoin = conn.prepareStatement(deleteJoinSql)) {
                            pstmtJoin.setInt(1, selectedItemId);
                            pstmtJoin.executeUpdate();
                        }

                        // 2. Delete from menuitems
                        int rowsAffected;
                        try (PreparedStatement pstmtMenu = conn.prepareStatement(deleteMenuSql)) {
                            pstmtMenu.setInt(1, selectedItemId);
                            rowsAffected = pstmtMenu.executeUpdate();
                        }

                        // If all is good, commit the transaction
                        conn.commit();
                        return rowsAffected > 0;

                    } catch (Exception e) {
                        // If anything goes wrong, roll back the transaction
                        if (conn != null) {
                            conn.rollback();
                        }
                        throw e; // Re-throw the exception to be caught by done()
                    } finally {
                        // Always restore auto-commit and close connection
                        if (conn != null) {
                            conn.setAutoCommit(true);
                            conn.close();
                        }
                    }
                }
                
                @Override
                protected void done() {
                    try {
                        if (get()) {
                            JOptionPane.showMessageDialog(menuGuiPage.this, "Item deleted successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
                            loadMenuItems();
                        } else {
                            JOptionPane.showMessageDialog(menuGuiPage.this, "Failed to delete item.", "Database Error", JOptionPane.ERROR_MESSAGE);
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                        JOptionPane.showMessageDialog(menuGuiPage.this, "An error occurred during deletion: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                    }
                }
            };
            worker.execute();
        }
    }

    // --- addNewItem() is unchanged ---
    private void addNewItem() {
        String itemName = newItemNameField.getText();
        String itemCostStr = newItemCostField.getText();
        if (itemName.trim().isEmpty() || itemCostStr.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Item name and cost cannot be empty.", "Input Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        BigDecimal itemCost;
        try {
            itemCost = new BigDecimal(itemCostStr);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Invalid cost format. Please enter a valid number.", "Input Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        SwingWorker<Integer, Void> worker = new SwingWorker<>() {
            @Override
            protected Integer doInBackground() throws Exception {
                int nextId = 1;
                String idQuery = "SELECT MAX(item_id) FROM menuitems";
                try (Connection conn = DBUtils.getConnectionFromEnv();
                     Statement stmt = conn.createStatement();
                     ResultSet rs = stmt.executeQuery(idQuery)) {
                    if (rs.next()) {
                        nextId = rs.getInt(1) + 1;
                    }
                }

                String sql = "INSERT INTO menuitems (item_id, item_name, cost) VALUES (?, ?, ?)";
                try (Connection conn = DBUtils.getConnectionFromEnv();
                     PreparedStatement pstmt = conn.prepareStatement(sql)) {
                    pstmt.setInt(1, nextId);
                    pstmt.setString(2, itemName);
                    pstmt.setBigDecimal(3, itemCost);
                    
                    int rowsAffected = pstmt.executeUpdate();
                    if (rowsAffected > 0) {
                        return nextId;
                    } else {
                        return -1;
                    }
                }
            }

            @Override
            protected void done() {
                try {
                    Integer newDrinkId = get();
                    
                    if (newDrinkId > -1) {
                        JOptionPane.showMessageDialog(menuGuiPage.this, "Item added successfully!\nNow, please add its ingredients.", "Success", JOptionPane.INFORMATION_MESSAGE);
                        newItemNameField.setText("");
                        newItemCostField.setText("");
                        loadMenuItems();

                        IngredientDialog ingredientDialog = new IngredientDialog(menuGuiPage.this, newDrinkId, itemName);
                        ingredientDialog.setVisible(true);

                    } else {
                        JOptionPane.showMessageDialog(menuGuiPage.this, "Failed to add new item.", "Database Error", JOptionPane.ERROR_MESSAGE);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    JOptionPane.showMessageDialog(menuGuiPage.this, "An error occurred: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    // --- updateItemPrice() is unchanged ---
    private void updateItemPrice() {
        String newPriceStr = priceTextField.getText();
        if (selectedItemId == null || newPriceStr.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please select an item and enter a new price.", "Input Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        BigDecimal newPrice;
        try {
            newPrice = new BigDecimal(newPriceStr);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Invalid price format. Please enter a valid number.", "Input Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
            @Override
            protected Boolean doInBackground() throws Exception {
                String sql = "UPDATE menuitems SET cost = ? WHERE item_id = ?";
                try (Connection conn = DBUtils.getConnectionFromEnv(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
                    pstmt.setBigDecimal(1, newPrice);
                    pstmt.setInt(2, selectedItemId);
                    return pstmt.executeUpdate() > 0;
                }
            }
            @Override
            protected void done() {
                try {
                    if (get()) {
                        JOptionPane.showMessageDialog(menuGuiPage.this, "Price updated successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
                        loadMenuItems();
                    } else {
                        JOptionPane.showMessageDialog(menuGuiPage.this, "Failed to update price.", "Database Error", JOptionPane.ERROR_MESSAGE);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    JOptionPane.showMessageDialog(menuGuiPage.this, "An error occurred: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }
    
    // --- loadMenuItems() is unchanged ---
    private void loadMenuItems() {
        refreshButton.setEnabled(false);
        refreshButton.setText("Loading...");
        SwingWorker<DefaultTableModel, Void> worker = new SwingWorker<>() {
            @Override
            protected DefaultTableModel doInBackground() throws Exception {
                String sql = "SELECT * FROM menuitems ORDER BY item_id ASC";
                try (Connection conn = DBUtils.getConnectionFromEnv(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
                    return buildTableModel(rs);
                }
            }
            @Override
            protected void done() {
                try {
                    DefaultTableModel model = get();
                    menuTable.setModel(model);
                    menuTable.clearSelection();
                } catch (Exception e) {
                    e.printStackTrace();
                    JOptionPane.showMessageDialog(menuGuiPage.this, "Error loading menu items: " + e.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
                } finally {
                    refreshButton.setEnabled(true);
                    refreshButton.setText("Refresh Menu");
                }
            }
        };
        worker.execute();
    }

    // --- buildTableModel() is unchanged ---
    public static DefaultTableModel buildTableModel(ResultSet rs) throws Exception {
        ResultSetMetaData metaData = rs.getMetaData();
        int columnCount = metaData.getColumnCount();

        Vector<String> columnNames = new Vector<>();
        columnNames.add("Item ID");
        columnNames.add("Item Name");
        columnNames.add("Cost");

        Vector<Vector<Object>> data = new Vector<>();
        while (rs.next()) {
            Vector<Object> vector = new Vector<>();
            for (int columnIndex = 1; columnIndex <= columnCount; columnIndex++) {
                vector.add(rs.getObject(columnIndex));
            }
            data.add(vector);
        }
        return new DefaultTableModel(data, columnNames) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    // --- main() is unchanged ---
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            menuGuiPage frame = new menuGuiPage();
            frame.setVisible(true);
        });
    }
}