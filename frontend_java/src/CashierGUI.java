package frontend_java.src;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import java.sql.*;
import java.util.*;

/**
 * Cashier POS interface for taking customer orders
 * Allows selecting menu items, choosing payment method, and completing checkout
 *
 * @author Oliver Grabner
 */
public class CashierGUI extends JFrame {

    private DefaultListModel<String> orderListModel;
    private JLabel totalLabel;
    private double total = 0.0;
    private String selectedPaymentMethod = "card"; // 🐄 default to card
    private JTextField customerIdField;

    private final java.util.List<MenuItem> cart = new ArrayList<>();

    /**
     * Constructs the Cashier GUI with menu items, order panel, and payment 
     * Each menu item is pulled from database and sets up in UI
     */
    public CashierGUI() {
        setTitle("Cashier GUI");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 700);
        setLayout(new BorderLayout());

        // 🐄 --- left sidebar
        JPanel sidebar = new JPanel(new GridLayout(4, 1, 10, 10));
        sidebar.setBackground(Color.LIGHT_GRAY);
        sidebar.setPreferredSize(new Dimension(150, getHeight()));

        JButton mainMenuButton = new JButton("Main Menu");
        JButton libraryButton = new JButton("Library");
        JButton keypadButton = new JButton("Keypad");
        JButton logoutButton = new JButton("Log Out");

        logoutButton.addActionListener(e -> {
            Application.getInstance().getCashierView().setVisible(false);
            Application.getInstance().getLoginScreen().setVisible(true);
        });

        sidebar.add(mainMenuButton);
        sidebar.add(libraryButton);
        sidebar.add(keypadButton);
        sidebar.add(logoutButton);

        // 🐄 --- right order panel
        JPanel orderPanel = new JPanel(new BorderLayout());
        orderPanel.setBackground(Color.LIGHT_GRAY);
        orderPanel.setPreferredSize(new Dimension(260, getHeight()));
        JLabel orderLabel = new JLabel("Current Order", SwingConstants.CENTER);
        orderLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        orderPanel.add(orderLabel, BorderLayout.NORTH);

        orderListModel = new DefaultListModel<>();
        JList<String> orderList = new JList<>(orderListModel);
        orderPanel.add(new JScrollPane(orderList), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout());
        totalLabel = new JLabel("Total: $0.00", SwingConstants.CENTER);

        // 🐄 Customer ID field
        JPanel customerPanel = new JPanel(new BorderLayout());
        JLabel customerLabel = new JLabel("Customer ID:");
        customerIdField = new JTextField();
        customerPanel.add(customerLabel, BorderLayout.WEST);
        customerPanel.add(customerIdField, BorderLayout.CENTER);

        // 🐄 Payment method buttons 
        JPanel paymentPanel = new JPanel(new GridLayout(1, 3, 5, 5));
        JButton cardButton = new JButton("Card");
        JButton cashButton = new JButton("Cash");
        JButton stealButton = new JButton("Steal");

        cardButton.setBackground(Color.GREEN); // 🐄 default selected
        cardButton.addActionListener(e -> {
            selectedPaymentMethod = "card";
            cardButton.setBackground(Color.GREEN);
            cashButton.setBackground(null);
            stealButton.setBackground(null);
        });

        cashButton.addActionListener(e -> {
            selectedPaymentMethod = "cash";
            cashButton.setBackground(Color.GREEN);
            cardButton.setBackground(null);
            stealButton.setBackground(null);
        });

        stealButton.addActionListener(e -> {
            selectedPaymentMethod = "steal";
            stealButton.setBackground(Color.GREEN);
            cardButton.setBackground(null);
            cashButton.setBackground(null);
        });

        paymentPanel.add(cardButton);
        paymentPanel.add(cashButton);
        paymentPanel.add(stealButton);

        JButton checkout = new JButton("Checkout");
        checkout.addActionListener(e -> checkoutAndInsert());

        JPanel bottomContent = new JPanel(new GridLayout(3, 1, 5, 5));
        bottomContent.add(customerPanel);
        bottomContent.add(paymentPanel);
        bottomContent.add(checkout);

        bottom.add(totalLabel, BorderLayout.NORTH);
        bottom.add(bottomContent, BorderLayout.CENTER);
        orderPanel.add(bottom, BorderLayout.SOUTH);

        // 🐄 --- center: items grid (auto-rows, 4 columns)
        JPanel content = new JPanel(new GridLayout(0, 4, 10, 10));
        content.setBackground(Color.WHITE);
        content.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // 🐄 load menuitems from DB and build buttons
        for (MenuItem mi : getMenuItems()) {
            JButton btn = new JButton(
                    "<html><center>ID: " + mi.id + "<br>" + mi.name + "<br>$" + String.format("%.2f", mi.cost)
                            + "</center></html>");
            btn.addActionListener(ev -> {
                cart.add(mi);
                orderListModel.addElement("[" + mi.id + "] " + mi.name + " - $" + String.format("%.2f", mi.cost));
                total += mi.cost;
                updateTotal();
            });
            content.add(btn);
        }

        add(sidebar, BorderLayout.WEST);
        add(content, BorderLayout.CENTER);
        add(orderPanel, BorderLayout.EAST);
        setVisible(true);
    }

    /**
     * Loads all menu items from the database
     *
     * @return list of MenuItem objects containing id, name, and cost
     */
    private java.util.List<MenuItem> getMenuItems() {
        java.util.List<MenuItem> list = new ArrayList<>();
        try {
            Class.forName("org.postgresql.Driver"); // 🐄 ensure driver is loaded
            try (Connection c = DBUtils.getConnectionFromEnv();
                    Statement st = c.createStatement();
                    ResultSet rs = st.executeQuery(
                            "SELECT item_id, item_name, cost FROM menuitems ORDER BY item_id ASC")) {

                while (rs.next()) {
                    list.add(new MenuItem(rs.getInt("item_id"),
                            rs.getString("item_name"),
                            rs.getDouble("cost")));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Load menu failed:\n" + e.getMessage(),
                    "DB Error", JOptionPane.ERROR_MESSAGE);
        }
        return list;
    }

    /**
     * Processes checkout by recording order, updating inventory, and clearing the cart
     * Aggregates cart items, inserts into order_history table, deducts ingredients from inventory, updates sales report
     */
    private void checkoutAndInsert() {
        if (cart.isEmpty())
            return;

        // 🐄 Get customer ID from text field, default to 0 if empty or invalid
        int customerId = 0;
        String customerIdText = customerIdField.getText().trim();
        if (!customerIdText.isEmpty()) {
            try {
                customerId = Integer.parseInt(customerIdText);
            } catch (NumberFormatException ex) {
                customerId = 0; // 🐄 invalid input, use default
            }
        }

        final int employeeAtCheckout = 0;
        final String paymentMethod = selectedPaymentMethod;

        try {
            Class.forName("org.postgresql.Driver");

            try (Connection c = DBUtils.getConnectionFromEnv()) {
                c.setAutoCommit(false);

                int nextOrderId = getNextOrderId(c);

                // 🐄 aggregate by (item_id) -> quantity, keep name/unit price
                Map<Integer, OrderLine> lines = new LinkedHashMap<>();
                for (MenuItem mi : cart) {
                    lines.compute(mi.id, (k, v) -> {
                        if (v == null)
                            return new OrderLine(nextOrderId, mi.id, mi.name, 1, mi.cost);
                        v.quantity += 1;
                        return v;
                    });
                }

                // 🐄 insert each line
                String sql = "INSERT INTO order_history " +
                        "(orderid, customerid, orderdate, employeeatcheckout, paymentmethod, " +
                        " menuitemid, itemname, quantity, unitprice, totalprice) " +
                        "VALUES (?, ?, NOW(), ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    for (OrderLine ol : lines.values()) {
                        ps.setInt(1, ol.orderId);
                        ps.setInt(2, customerId);
                        ps.setInt(3, employeeAtCheckout);
                        ps.setString(4, paymentMethod);
                        ps.setInt(5, ol.menuItemId);
                        ps.setString(6, ol.itemName);
                        ps.setInt(7, ol.quantity);
                        ps.setDouble(8, ol.unitPrice);
                        ps.setDouble(9, ol.unitPrice * ol.quantity);
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }

                // 🐄 Update tables accordingly
                updateInventoryForOrder(c, lines);
                updateSalesReport(c, total, paymentMethod);

                c.commit();
            }

            // 🐄 clear UI/cart after successful insert
            cart.clear();
            orderListModel.clear();
            total = 0.0;
            updateTotal();

            JOptionPane.showMessageDialog(this, "Order submitted to order_history.", "Success",
                    JOptionPane.INFORMATION_MESSAGE);

        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Checkout failed:\n" + e.getMessage(),
                    "DB Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Inserts a sales record into the current_sales_report table for daily tracking.
     *
     * @param c the database connection to use
     * @param orderTotal the total cost of the order
     * @param paymentMethod the payment method used (card, cash, or steal)
     * @throws SQLException if database update fails
     */
    private void updateSalesReport(Connection c, double orderTotal, String paymentMethod) throws SQLException {
        String sql = "INSERT INTO current_sales_report (order_total, payment_method) VALUES (?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDouble(1, orderTotal);
            ps.setString(2, paymentMethod);
            ps.executeUpdate();
        }
    }

    /**
     * Updates inventory by deducting ingredients based on order quantities.
     * For each menu item, queries the recipe from drinkjointable and subtracts required ingredients from inventory supply
     *
     * @param c the database connection to use
     * @param lines map of menu item IDs to OrderLine objects containing quantities
     * @throws SQLException if database update fails
     */
    private void updateInventoryForOrder(Connection c, Map<Integer, OrderLine> lines) throws SQLException {
        // 🐄 For menu item in the order
        for (OrderLine ol : lines.values()) {
            int drinkId = ol.menuItemId;
            int orderQuantity = ol.quantity;

            // 🐄 Get ingredients needed for menu item
            String recipeSql = "SELECT inventory_id, quantity FROM drinkjointable WHERE drink_id = ?";
            try (PreparedStatement recipePs = c.prepareStatement(recipeSql)) {
                recipePs.setInt(1, drinkId);

                try (ResultSet rs = recipePs.executeQuery()) {
                    // 🐄 for ingredient in recipe
                    while (rs.next()) {
                        int inventoryId = rs.getInt("inventory_id");
                        int recipeQuantity = rs.getInt("quantity");

                        // 🐄 Calculate total needed
                        int totalNeeded = recipeQuantity * orderQuantity;

                        // 🐄 Subtract the amount used
                        String updateSql = "UPDATE inventory SET supply = supply - ? WHERE item_id = ?";
                        try (PreparedStatement updatePs = c.prepareStatement(updateSql)) {
                            updatePs.setInt(1, totalNeeded);
                            updatePs.setInt(2, inventoryId);
                            updatePs.executeUpdate();
                            System.out.println("Inventory ID " + inventoryId + ": -" + totalNeeded);
                        }
                    }
                }
            }
        }
    }

    /**
     * Gets the next available order ID 
     *
     * @param c the database connection to use
     * @return the next order ID to use
     * @throws SQLException if database query fails
     */
    private int getNextOrderId(Connection c) throws SQLException {
        try (Statement st = c.createStatement();
                ResultSet rs = st.executeQuery("SELECT COALESCE(MAX(orderid),0)+1 AS next_id FROM order_history")) {
            rs.next();
            return rs.getInt("next_id");
        }
    }

    /**
     * Updates the total label with the current cart total.
     */
    private void updateTotal() {
        totalLabel.setText(String.format("Total: $%.2f", total));
    }

    // 🐄 simple records
    private static class MenuItem {
        int id;
        String name;
        double cost;

        MenuItem(int id, String name, double cost) {
            this.id = id;
            this.name = name;
            this.cost = cost;
        }
    }

    /**
     * Represents an aggregated order line with quantity and pricing information
     */
    private static class OrderLine {
        int orderId, menuItemId, quantity;
        String itemName;
        double unitPrice;

        /**
         * Constructs an OrderLine
         *
         * @param orderId the order ID this line belongs to
         * @param menuItemId the menu item ID
         * @param itemName the name of the menu item
         * @param quantity the number of items ordered
         * @param unitPrice the price per item
         */
        OrderLine(int orderId, int menuItemId, String itemName, int quantity, double unitPrice) {
            this.orderId = orderId;
            this.menuItemId = menuItemId;
            this.itemName = itemName;
            this.quantity = quantity;
            this.unitPrice = unitPrice;
        }
    }

    /**
     * Main method to launch the Cashier GUI application.
     *
     * @param args command line arguments (not used)
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(CashierGUI::new);
    }
}
