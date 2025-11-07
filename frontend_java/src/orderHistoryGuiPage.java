package frontend_java.src;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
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
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;

public class orderHistoryGuiPage extends JFrame {

    private JTable orderTable;
    private final JButton refreshButton;
    private final JPanel mainPanel;
    private JButton menuButton1 = new JButton("Menu Items");
    private JButton menuButton2 = new JButton("Inventory");
    private JButton menuButton3 = new JButton("Order History");
    private JButton menuButton4 = new JButton("Employees");
    private JButton menuButton5 = new JButton("Log Out");

    private JTable xReportTable;
    private JTable paymentReportTable;
    private JButton generateReportsButton;
    private JButton zReportButton;
    private JPanel xReportPanel;
    private JPanel paymentReportPanel;
    private TitledBorder xReportBorder;
    private TitledBorder paymentReportBorder;

    public orderHistoryGuiPage() {
        setTitle("Manager GUI - Order History & Reports");
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        mainPanel = new JPanel(new BorderLayout());

        menuButton2.addActionListener(e -> { new InventoryGUI().setVisible(true); this.dispose(); });
        menuButton1.addActionListener(e -> { new menuGuiPage().setVisible(true); this.dispose(); });
        menuButton4.addActionListener(e -> { new employeesPage().setVisible(true); this.dispose(); });
        menuButton5.addActionListener(e -> { new LoginScreen().setVisible(true); this.dispose(); });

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

        JPanel orderHistoryPanel = new JPanel(new BorderLayout());
        orderHistoryPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        JLabel historyTitle = new JLabel("Order History");
        historyTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        historyTitle.setHorizontalAlignment(SwingConstants.CENTER);
        orderHistoryPanel.add(historyTitle, BorderLayout.NORTH);
        orderTable = new JTable();
        orderTable.setFillsViewportHeight(true);
        orderHistoryPanel.add(new JScrollPane(orderTable), BorderLayout.CENTER);
        refreshButton = new JButton("Refresh Order History");
        refreshButton.addActionListener(e -> loadOrderHistory());
        JPanel buttonPanel = new JPanel();
        buttonPanel.add(refreshButton);
        orderHistoryPanel.add(buttonPanel, BorderLayout.SOUTH);

        xReportPanel = new JPanel(new BorderLayout(5, 5));
        xReportBorder = BorderFactory.createTitledBorder("X-Report (Sales by Hour Today)");
        xReportPanel.setBorder(xReportBorder);
        xReportTable = new JTable();
        xReportTable.setFillsViewportHeight(true);
        initializeXReportTable();
        xReportPanel.add(new JScrollPane(xReportTable), BorderLayout.CENTER);

        paymentReportPanel = new JPanel(new BorderLayout(5, 5));
        paymentReportBorder = BorderFactory.createTitledBorder("X-Report (Payment Totals Today)");
        paymentReportPanel.setBorder(paymentReportBorder);
        paymentReportTable = new JTable();
        paymentReportTable.setFillsViewportHeight(true);
        initializePaymentReportTable();
        paymentReportPanel.add(new JScrollPane(paymentReportTable), BorderLayout.CENTER);

        JPanel rightPanel = new JPanel();
        rightPanel.setLayout(new BoxLayout(rightPanel, BoxLayout.Y_AXIS));
        rightPanel.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 10));

        generateReportsButton = new JButton("Generate Today's X-Reports");
        generateReportsButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        generateReportsButton.addActionListener(e -> generateXReports());
        
        zReportButton = new JButton("RUN Z-REPORT (END OF DAY)");
        zReportButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        zReportButton.setBackground(new Color(220, 53, 69));
        zReportButton.setForeground(Color.WHITE);
        zReportButton.addActionListener(e -> generateZReport());

        rightPanel.add(generateReportsButton);
        rightPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        rightPanel.add(xReportPanel);
        rightPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        rightPanel.add(paymentReportPanel);
        rightPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        rightPanel.add(zReportButton);

        mainPanel.add(menuPanel, BorderLayout.WEST);
        mainPanel.add(orderHistoryPanel, BorderLayout.CENTER);
        mainPanel.add(rightPanel, BorderLayout.EAST);
        setContentPane(mainPanel);
        
        loadOrderHistory();
        checkZReportStatusOnLoad();
    }
    
    private void loadOrderHistory() {
        refreshButton.setEnabled(false);
        refreshButton.setText("Loading...");
        new SwingWorker<DefaultTableModel, Void>() {
            @Override
            protected DefaultTableModel doInBackground() throws Exception {
                return buildTableModelFromSql("SELECT * FROM order_history ORDER BY orderid DESC");
            }
            @Override
            protected void done() {
                try {
                    orderTable.setModel(get());
                } catch (Exception e) {
                    e.printStackTrace();
                } finally {
                    refreshButton.setEnabled(true);
                    refreshButton.setText("Refresh Order History");
                }
            }
        }.execute();
    }

    private DefaultTableModel buildTableModelFromSql(String sql) throws Exception {
        try (Connection conn = DBUtils.getConnectionFromEnv();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            ResultSetMetaData metaData = rs.getMetaData();
            Vector<String> columnNames = new Vector<>();
            int columnCount = metaData.getColumnCount();
            for (int column = 1; column <= columnCount; column++) {
                columnNames.add(metaData.getColumnLabel(column));
            }
            Vector<Vector<Object>> data = new Vector<>();
            while (rs.next()) {
                Vector<Object> vector = new Vector<>();
                for (int columnIndex = 1; columnIndex <= columnCount; columnIndex++) {
                    vector.add(rs.getObject(columnIndex));
                }
                data.add(vector);
            }
            return new DefaultTableModel(data, columnNames) {
                public boolean isCellEditable(int row, int column) { return false; }
            };
        }
    }

    private void initializeXReportTable() {
        Vector<String> columnNames = new Vector<>();
        columnNames.add("Hour of Day");
        columnNames.add("Total Orders");
        columnNames.add("Total Revenue ($)");
        Vector<Vector<Object>> data = new Vector<>();
        for (int i = 0; i < 24; i++) {
            Vector<Object> row = new Vector<>();
            row.add(String.format("%02d:00 - %02d:59", i, i));
            row.add(0);
            row.add(BigDecimal.ZERO);
            data.add(row);
        }
        xReportTable.setModel(new DefaultTableModel(data, columnNames) {
            public boolean isCellEditable(int r, int c) { return false; }
        });
    }

    private void initializePaymentReportTable() {
        Vector<String> columnNames = new Vector<>();
        columnNames.add("Payment Method");
        columnNames.add("Total Orders");
        columnNames.add("Total Revenue ($)");
        paymentReportTable.setModel(new DefaultTableModel(null, columnNames) {
            public boolean isCellEditable(int r, int c) { return false; }
        });
    }

    private void generateXReports() {
        if (!zReportButton.isEnabled()) {
            JOptionPane.showMessageDialog(this, "The Z-Report has been run. Displaying final totals for the day.", "Day Closed", JOptionPane.INFORMATION_MESSAGE);
            return; 
        }

        generateReportsButton.setEnabled(false);
        generateReportsButton.setText("Generating...");
        new SwingWorker<List<DefaultTableModel>, Void>() {
            @Override
            protected List<DefaultTableModel> doInBackground() throws Exception {
                List<DefaultTableModel> models = new ArrayList<>();
                String hourlySql = "SELECT EXTRACT(HOUR FROM sale_time) AS hour_of_day, COUNT(*) AS sales_count, SUM(order_total) AS sales_total FROM current_sales_report GROUP BY hour_of_day";
                String paymentSql = "SELECT payment_method, COUNT(*) AS \"Total Orders\", SUM(order_total) AS \"Total Revenue ($)\" FROM current_sales_report GROUP BY payment_method";
                
                HashMap<Integer, Object[]> hourlySales = new HashMap<>();
                try (Connection conn = DBUtils.getConnectionFromEnv(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(hourlySql)) {
                    while (rs.next()) {
                        hourlySales.put(rs.getInt("hour_of_day"), new Object[]{rs.getInt("sales_count"), rs.getBigDecimal("sales_total")});
                    }
                }
                models.add(createHourlyTableModel(hourlySales));
                models.add(buildTableModelFromSql(paymentSql));
                return models;
            }
            @Override
            protected void done() {
                try {
                    List<DefaultTableModel> models = get();
                    xReportTable.setModel(models.get(0));
                    paymentReportTable.setModel(models.get(1));
                } catch (Exception e) {
                    e.printStackTrace();
                } finally {
                    generateReportsButton.setEnabled(true);
                    generateReportsButton.setText("Generate Today's X-Reports");
                }
            }
        }.execute();
    }

    private DefaultTableModel createHourlyTableModel(HashMap<Integer, Object[]> hourlySales) {
        Vector<String> columnNames = new Vector<>();
        columnNames.add("Hour of Day");
        columnNames.add("Total Orders");
        columnNames.add("Total Revenue ($)");
        Vector<Vector<Object>> data = new Vector<>();
        for (int i = 0; i < 24; i++) {
            Vector<Object> row = new Vector<>();
            row.add(String.format("%02d:00 - %02d:59", i, i));
            if (hourlySales.containsKey(i)) {
                Object[] salesData = hourlySales.get(i);
                row.add(salesData[0]);
                row.add(salesData[1]);
            } else {
                row.add(0);
                row.add(BigDecimal.ZERO);
            }
            data.add(row);
        }
        return new DefaultTableModel(data, columnNames) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    private void generateZReport() {
        int choice = JOptionPane.showConfirmDialog(this, "Are you sure you want to run the Z-Report?\nThis will end the current sales day and reset all totals.\nThis action CANNOT be undone.", "Confirm Z-Report", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) return;

        zReportButton.setEnabled(false);
        zReportButton.setText("RUNNING...");

        new SwingWorker<List<DefaultTableModel>, Void>() {
            private String error = null;
            @Override
            protected List<DefaultTableModel> doInBackground() throws Exception {
                List<DefaultTableModel> models = new ArrayList<>();
                String checkSql = "SELECT 1 FROM z_report_log WHERE report_date = CURRENT_DATE";
                String hourlySql = "SELECT EXTRACT(HOUR FROM sale_time) AS hour_of_day, COUNT(*) AS sales_count, SUM(order_total) AS sales_total FROM current_sales_report GROUP BY hour_of_day";
                String paymentSql = "SELECT payment_method AS \"Payment Method\", COUNT(*) AS \"Total Orders\", SUM(order_total) AS \"Total Revenue ($)\" FROM current_sales_report GROUP BY payment_method";
                String grandTotalSql = "SELECT SUM(order_total) FROM current_sales_report";
                String resetSql = "TRUNCATE TABLE current_sales_report";
                String insertLogSql = "INSERT INTO z_report_log (report_date, total_day_sales) VALUES (CURRENT_DATE, ?)";
                
                Connection conn = null;
                try {
                    conn = DBUtils.getConnectionFromEnv();
                    conn.setAutoCommit(false);

                    try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(checkSql)) {
                        if (rs.next()) {
                            error = "Z-Report for today has already been run.";
                            conn.rollback();
                            return null;
                        }
                    }

                    HashMap<Integer, Object[]> hourlySales = new HashMap<>();
                    try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(hourlySql)) {
                        while (rs.next()) {
                            hourlySales.put(rs.getInt("hour_of_day"), new Object[]{rs.getInt("sales_count"), rs.getBigDecimal("sales_total")});
                        }
                    }
                    models.add(createHourlyTableModel(hourlySales));
                    models.add(buildTableModelFromSql(paymentSql));
                    
                    BigDecimal grandTotal = BigDecimal.ZERO;
                    try(Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(grandTotalSql)) {
                        if (rs.next()) {
                            grandTotal = rs.getBigDecimal(1);
                        }
                    }

                    try (Statement stmt = conn.createStatement()) {
                        stmt.executeUpdate(resetSql);
                    }
                    try (PreparedStatement pstmt = conn.prepareStatement(insertLogSql)) {
                        pstmt.setBigDecimal(1, grandTotal != null ? grandTotal : BigDecimal.ZERO);
                        pstmt.executeUpdate();
                    }
                    conn.commit();
                    return models;
                } catch (Exception e) {
                    if (conn != null) conn.rollback();
                    throw e;
                } finally {
                    if (conn != null) {
                        conn.setAutoCommit(true);
                        conn.close();
                    }
                }
            }

            @Override
            protected void done() {
                try {
                    if (error != null) {
                        JOptionPane.showMessageDialog(orderHistoryGuiPage.this, error, "Error", JOptionPane.ERROR_MESSAGE);
                        setGuiToZReportClosedState();
                        return;
                    }
                    List<DefaultTableModel> resultModels = get();
                    if (resultModels != null) {
                        xReportTable.setModel(resultModels.get(0));
                        paymentReportTable.setModel(resultModels.get(1));
                        JOptionPane.showMessageDialog(orderHistoryGuiPage.this, "Z-Report generated successfully. Daily totals have been reset.", "Success", JOptionPane.INFORMATION_MESSAGE);
                        setGuiToZReportClosedState();
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                } finally {
                    zReportButton.setEnabled(true);
                    zReportButton.setText("RUN Z-REPORT (END OF DAY)");
                }
            }
        }.execute();
    }

    private void checkZReportStatusOnLoad() {
        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() throws Exception {
                String checkSql = "SELECT 1 FROM z_report_log WHERE report_date = CURRENT_DATE";
                try (Connection conn = DBUtils.getConnectionFromEnv(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(checkSql)) {
                    return rs.next();
                }
            }
            @Override
            protected void done() {
                try {
                    if (get()) {
                        setGuiToZReportClosedState();
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }.execute();
    }

    private void setGuiToZReportClosedState() {
        zReportButton.setEnabled(false);
        
        LocalDate today = LocalDate.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        String dateString = today.format(formatter);
        
        xReportBorder.setTitle("FINAL Z-REPORT for " + dateString + " (Hourly)");
        paymentReportBorder.setTitle("FINAL Z-REPORT for " + dateString + " (Payments)");
        xReportPanel.repaint();
        paymentReportPanel.repaint();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new orderHistoryGuiPage().setVisible(true);
        });
    }
}

