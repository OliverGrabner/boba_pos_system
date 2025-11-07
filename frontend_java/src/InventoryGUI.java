package frontend_java.src;

import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.FileWriter;
import java.sql.*;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.table.AbstractTableModel;

/**
 * InventoryGUI — Manager Inventory screen (standalone)
 * - Uses only core Java/Swing
 * - Charts are simple custom panels (no external libs)
 * - Left menu includes "Sales Report" which opens SalesReportDialog
 */
public class InventoryGUI extends JFrame {

    // UI constants
    private static final Insets CHART_INSETS = new Insets(20, 50, 44, 20); // Increased left inset for Y-axis labels
    private static final Color GRID = new Color(200, 200, 200);
    private static final Color SERIES_BLUE = new Color(60, 130, 240);
    private static final List<Color> PALETTE = Arrays.asList(
            new Color(84, 112, 198),
            new Color(145, 204, 117),
            new Color(250, 200, 88),
            new Color(240, 98, 146),
            new Color(115, 192, 222),
            new Color(171, 146, 223),
            new Color(214, 121, 93)
    );

    // SQL constants (identical behavior, less duplication)
    private static final String SQL_PRODUCTS_POP =
            "SELECT m.item_name AS label, SUM(o.quantity) AS value " +
            "FROM order_history o " +
            "JOIN menuitems m ON o.menuitemid = m.item_id " +
            "GROUP BY m.item_name " +
            "ORDER BY value DESC " +
            "LIMIT 10";

    private static final String SQL_PAYMENT_PIE =
            "SELECT paymentmethod AS label, SUM(quantity) AS value " +
            "FROM order_history " +
            "GROUP BY paymentmethod " +
            "ORDER BY value DESC " +
            "LIMIT 6";

    private static final String SQL_RESUPPLY =
            "SELECT item_name, supply, unit FROM inventory " +
            "WHERE supply < ? AND item_name NOT LIKE '%Water & Ice%' " +
            "ORDER BY supply ASC";

    private Connection conn;
    private boolean isSQLite;

    // Inventory table
    private JTable inventoryTable;
    private InventoryTableModel tableModel;

    // Resupply
    private DefaultListModel<String> resupplyModel;
    private JList<String> resupplyList;
    private JSpinner thresholdSpinner;

    // Charts
    private SimpleBarChart productsChart;
    private SimpleLineChart ordersTrendChart;
    private SimpleLineChart salesTrendChart;
    private SimplePieChart paymentPieChart;

    public InventoryGUI() {
        setTitle("Manager GUI - Inventory");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1300, 850);
        setLocationRelativeTo(null);

        try {
            conn = DBUtils.getConnectionFromEnv();
            isSQLite = DBUtils.isSQLite(conn);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Failed to connect to DB:\n" + e.getMessage(),
                    "DB Error", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }

        buildUI();
        refreshAll();

        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {
                DBUtils.closeQuietly(conn);
            }
        });
    }

    // ---------------------------------------------------------------------
    // UI
    // ---------------------------------------------------------------------
    private void buildUI() {
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(new EmptyBorder(10, 10, 10, 10));
        setContentPane(root);

        root.add(buildMenuPanel(), BorderLayout.WEST);
        root.add(buildTopChartsPanel(), BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(12, 12));
        root.add(center, BorderLayout.CENTER);
        center.add(buildInventoryPanel(), BorderLayout.CENTER);
        center.add(buildRightColumn(), BorderLayout.EAST);
    }

    // Entire left menu with Sales Report pop-up
    private Component buildMenuPanel() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(new TitledBorder("Menu Selection"));
        p.setPreferredSize(new Dimension(180, 0));

        // Renamed "Reports" to "Sales Report"
        String[] labels = {"Menu Items", "Inventory", "Order History", "Employees", "Sales Report", "Logout"};
        for (String label : labels) {
            JButton b = new JButton(label);
            b.setAlignmentX(Component.CENTER_ALIGNMENT);
            b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

            if (label.equalsIgnoreCase("Inventory")) {
                // Disable the button for the current screen
                b.setEnabled(false);
            } else {
                // Add the real navigation logic for all other buttons
                b.addActionListener(e -> {
                    switch (label) {
                        case "Menu Items":
                            new menuGuiPage().setVisible(true);
                            this.dispose();
                            break;
                        case "Order History":
                            new orderHistoryGuiPage().setVisible(true);
                            this.dispose();
                            break;
                        case "Employees":
                            new employeesPage().setVisible(true);
                            this.dispose();
                            break;
                        case "Sales Report":
                            // Open the Sales Report pop-up; keep the Inventory screen open
                            try {
                                new SalesReportDialog(this, conn).setVisible(true);
                            } catch (Throwable ex) {
                                JOptionPane.showMessageDialog(this,
                                        "Unable to open Sales Report:\n" + ex.getMessage(),
                                        "Error", JOptionPane.ERROR_MESSAGE);
                            }
                            break;
                        case "Logout":
                            new LoginScreen().setVisible(true);
                            this.dispose();
                            break;
                    }
                });
            }
            p.add(Box.createVerticalStrut(6));
            p.add(b);
        }
        p.add(Box.createVerticalGlue());
        return p;
    }

    private Component buildTopChartsPanel() {
        JPanel top = new JPanel(new GridLayout(1, 3, 12, 12));

        productsChart = new SimpleBarChart();
        productsChart.setBorder(new TitledBorder("Products Trend Graph"));
        productsChart.setPreferredSize(new Dimension(350, 200));

        ordersTrendChart = new SimpleLineChart();
        ordersTrendChart.setBorder(new TitledBorder("Orders Trend Graph"));
        ordersTrendChart.setPreferredSize(new Dimension(350, 200));

        salesTrendChart = new SimpleLineChart();
        salesTrendChart.setBorder(new TitledBorder("Sales Trend Graph"));
        salesTrendChart.setPreferredSize(new Dimension(350, 200));

        top.add(productsChart);
        top.add(ordersTrendChart);
        top.add(salesTrendChart);
        return top;
    }

    private Component buildInventoryPanel() {
        JPanel wrapper = new JPanel(new BorderLayout(8, 8));
        wrapper.setBorder(new TitledBorder("Inventory Table"));

        tableModel = new InventoryTableModel();
        inventoryTable = new JTable(tableModel);
        inventoryTable.setAutoCreateRowSorter(true);
        wrapper.add(new JScrollPane(inventoryTable), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton addBtn = new JButton("Add Item");
        JButton editBtn = new JButton("Edit Selected");
        JButton updateBtn = new JButton("Update Selected");
        JButton deleteBtn = new JButton("Delete Selected");
        JButton refreshBtn = new JButton("Refresh");

        addBtn.addActionListener(e -> onAddItem());
        editBtn.addActionListener(e -> onEditSelected());
        updateBtn.addActionListener(e -> onUpdateSelected());
        deleteBtn.addActionListener(e -> onDeleteSelected());
        refreshBtn.addActionListener(e -> refreshAll());

        actions.add(addBtn);
        actions.add(editBtn);
        actions.add(updateBtn);
        actions.add(deleteBtn);
        actions.add(refreshBtn);

        wrapper.add(actions, BorderLayout.SOUTH);
        return wrapper;
    }

    private Component buildRightColumn() {
        JPanel right = new JPanel();
        right.setLayout(new BoxLayout(right, BoxLayout.Y_AXIS));
        right.setPreferredSize(new Dimension(360, 0));

        JPanel resupplyPanel = new JPanel(new BorderLayout(6, 6));
        resupplyPanel.setBorder(new TitledBorder("Resupply Requests"));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Threshold:"));
        thresholdSpinner = new JSpinner(new SpinnerNumberModel(150, 0, 100000, 5));
        top.add(thresholdSpinner);
        JButton refreshResupply = new JButton("Refresh");
        refreshResupply.addActionListener(e -> loadResupply());
        top.add(refreshResupply);
        JButton exportCsv = new JButton("Export CSV");
        exportCsv.addActionListener(e -> onExportResupplyCsv());
        top.add(exportCsv);
        resupplyPanel.add(top, BorderLayout.NORTH);

        resupplyModel = new DefaultListModel<>();
        resupplyList = new JList<>(resupplyModel);
        resupplyPanel.add(new JScrollPane(resupplyList), BorderLayout.CENTER);

        paymentPieChart = new SimplePieChart();
        paymentPieChart.setBorder(new TitledBorder("Statistics Pie Chart"));
        paymentPieChart.setPreferredSize(new Dimension(340, 260));

        right.add(resupplyPanel);
        right.add(Box.createVerticalStrut(12));
        right.add(paymentPieChart);
        return right;
    }

    // ---------------------------------------------------------------------
    // Inventory CRUD
    // ---------------------------------------------------------------------
    private void onAddItem() {
        AddItemDialog dlg = new AddItemDialog(this);
        dlg.setVisible(true);
        if (dlg.result != null) {
            addItem(dlg.result);
            refreshAll();
        }
    }

    private void onEditSelected() {
        int row = inventoryTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a row to edit.");
            return;
        }
        int modelRow = inventoryTable.convertRowIndexToModel(row);
        InventoryItem itemToEdit = tableModel.getItem(modelRow);

        AddItemDialog dlg = new AddItemDialog(this, itemToEdit);
        dlg.setVisible(true);

        if (dlg.result != null) {
            updateItem(dlg.result);
            refreshAll();
        }
    }

    private void onUpdateSelected() {
        int row = inventoryTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a row to update.");
            return;
        }
        int modelRow = inventoryTable.convertRowIndexToModel(row);
        InventoryItem item = tableModel.getItem(modelRow);

        int c = JOptionPane.showConfirmDialog(this,
                "Update item '" + item.itemName() + "' (ID " + item.itemId() + ")?",
                "Confirm Update", JOptionPane.OK_CANCEL_OPTION);
        if (c == JOptionPane.OK_OPTION) {
            updateItem(item);
            refreshAll();
        }
    }

    private void onDeleteSelected() {
        int row = inventoryTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a row to delete.");
            return;
        }
        int modelRow = inventoryTable.convertRowIndexToModel(row);
        InventoryItem item = tableModel.getItem(modelRow);

        int c = JOptionPane.showConfirmDialog(this,
                "Delete item '" + item.itemName() + "' (ID " + item.itemId() + ")?",
                "Confirm Delete", JOptionPane.OK_CANCEL_OPTION);
        if (c == JOptionPane.OK_OPTION) {
            deleteItem(item.itemId());
            refreshAll();
        }
    }

    private int getNextInventoryId() throws SQLException {
        String sql = "SELECT COALESCE(MAX(item_id), 0) + 1 AS next_id FROM inventory";
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getInt("next_id");
        }
    }

    private void addItem(InventoryItem it) {
        String sql = "INSERT INTO inventory (item_id, item_name, supply, unit, cost) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, getNextInventoryId());
            ps.setString(2, it.itemName());
            ps.setInt(3, it.supply());
            ps.setString(4, it.unit());
            ps.setDouble(5, it.cost());
            ps.executeUpdate();
        } catch (SQLException e) {
            showSqlError("Add Item Failed", e);
        }
    }

    private void updateItem(InventoryItem it) {
        String sql = "UPDATE inventory SET item_name=?, supply=?, unit=?, cost=? WHERE item_id=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, it.itemName());
            ps.setInt(2, it.supply());
            ps.setString(3, it.unit());
            ps.setDouble(4, it.cost());
            ps.setInt(5, it.itemId());
            ps.executeUpdate();
        } catch (SQLException e) {
            showSqlError("Update Failed", e);
        }
    }

    private void deleteItem(int itemId) {
        String sql = "DELETE FROM inventory WHERE item_id=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, itemId);
            ps.executeUpdate();
        } catch (SQLException e) {
            showSqlError("Delete Failed", e);
        }
    }

    private void loadInventory() {
        List<InventoryItem> list = new ArrayList<>();
        String sql = "SELECT item_id, item_name, supply, unit, cost FROM inventory ORDER BY item_id";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                InventoryItem it = new InventoryItem(
                    rs.getInt("item_id"),
                    rs.getString("item_name"),
                    rs.getInt("supply"),
                    rs.getString("unit"),
                    rs.getDouble("cost")
                );
                list.add(it);
            }
        } catch (SQLException e) {
            showSqlError("Load Inventory Failed", e);
        }
        tableModel.setData(list);
    }

    // ---------------------------------------------------------------------
    // Resupply
    // ---------------------------------------------------------------------
    private void loadResupply() {
        resupplyModel.clear();
        int threshold = (int) thresholdSpinner.getValue();

        try (PreparedStatement ps = conn.prepareStatement(SQL_RESUPPLY)) {
            ps.setInt(1, threshold);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String name = rs.getString("item_name");
                    int supply = rs.getInt("supply");
                    String unit = rs.getString("unit");
                    resupplyModel.addElement(String.format("%s  —  %d %s", name, supply, unit));
                }
            }
        } catch (SQLException e) {
            showSqlError("Load Resupply Failed", e);
        }
    }

    private void onExportResupplyCsv() {
        if (resupplyModel.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Resupply list is empty.");
            return;
        }
        String filename = "resupply_requests.csv";
        try (FileWriter fw = new FileWriter(filename)) {
            fw.write("item_name,supply,unit\n");
            for (int i = 0; i < resupplyModel.size(); i++) {
                String line = resupplyModel.get(i);
                int sep = line.indexOf("—");
                String name = line.substring(0, sep).trim();
                String rhs = line.substring(sep + 1).trim();
                String[] parts = rhs.split(" ");
                String supply = parts[0];
                String unit = parts.length > 1 ? parts[1] : "";
                fw.write(String.format("\"%s\",%s,%s\n", name.replace("\"", "\"\""), supply, unit));
            }
            JOptionPane.showMessageDialog(this, "Exported: " + filename);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Export failed: " + ex.getMessage(),
                    "Export Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ---------------------------------------------------------------------
    // Charts
    // ---------------------------------------------------------------------
    private void loadCharts() {
        loadProductsPopularity();
        loadOrdersTrend();
        loadSalesTrend();
        loadPaymentPie();
    }

    private void loadProductsPopularity() {
        Map<String, Double> data = queryLabelValueMap(SQL_PRODUCTS_POP);
        productsChart.setData(data);
    }

    private void loadOrdersTrend() {
        List<DataPoint> pts = weeklySeries("COUNT(DISTINCT orderid)");
        applySeries(ordersTrendChart, pts);
    }

    private void loadSalesTrend() {
        List<DataPoint> pts = weeklySeries("SUM(totalprice)");
        applySeries(salesTrendChart, pts);
    }

    private void loadPaymentPie() {
        Map<String, Double> data = queryLabelValueMap(SQL_PAYMENT_PIE);
        paymentPieChart.setData(data);
    }

    // Weekly series builder (works for both PG and SQLite)
    private List<DataPoint> weeklySeries(String valueExpr) {
        String weekLabel = isSQLite
                ? "strftime('%Y-%W', orderdate)"
                : "to_char(date_trunc('week', orderdate),'IYYY-IW')";
        String sql = "SELECT " + weekLabel + " AS label, " + valueExpr + " AS value " +
                     "FROM order_history " +
                     "GROUP BY label " +
                     "ORDER BY label";
        return queryDataPoints(sql);
    }

    private void applySeries(SimpleLineChart chart, List<DataPoint> pts) {
        List<String> labels = new ArrayList<>(pts.size());
        List<Double> values = new ArrayList<>(pts.size());
        for (DataPoint p : pts) {
            labels.add(p.label());
            values.add(p.value());
        }
        chart.setData(labels, values);
    }

    // ---------------------------------------------------------------------
    // Data helpers
    // ---------------------------------------------------------------------
    private Map<String, Double> queryLabelValueMap(String sql) {
        Map<String, Double> map = new LinkedHashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String label = rs.getString("label");
                double val = rs.getDouble("value");
                map.put(label, val);
            }
        } catch (SQLException e) {
            showSqlError("Query Failed", e);
        }
        return map;
    }

    private List<DataPoint> queryDataPoints(String sql) {
        List<DataPoint> pts = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                pts.add(new DataPoint(rs.getString("label"), rs.getDouble("value")));
            }
        } catch (SQLException e) {
            showSqlError("Query Failed", e);
        }
        return pts;
    }

    private void showSqlError(String title, SQLException e) {
        JOptionPane.showMessageDialog(this, title + ":\n" + e.getMessage(),
                "SQL Error", JOptionPane.ERROR_MESSAGE);
    }

    private void refreshAll() {
        loadInventory();
        loadResupply();
        loadCharts();
    }

    // ---------------------------------------------------------------------
    // Table model and simple data classes
    // ---------------------------------------------------------------------
    private static record InventoryItem(int itemId, String itemName, int supply, String unit, double cost) {}
    private static record DataPoint(String label, double value) {}

    private class InventoryTableModel extends AbstractTableModel {
        private final String[] cols = {"ID", "Item Name", "Supply", "Unit", "Cost"};
        private List<InventoryItem> data = new ArrayList<>();

        public void setData(List<InventoryItem> list) {
            this.data = list;
            fireTableDataChanged();
        }

        public InventoryItem getItem(int row) {
            return data.get(row);
        }

        @Override public int getRowCount() { return data.size(); }
        @Override public int getColumnCount() { return cols.length; }
        @Override public String getColumnName(int c) { return cols[c]; }

        @Override
        public Object getValueAt(int row, int col) {
            InventoryItem it = data.get(row);
            switch (col) {
                case 0: return it.itemId();
                case 1: return it.itemName();
                case 2: return it.supply();
                case 3: return it.unit();
                case 4: return it.cost();
                default: return null;
            }
        }

        @Override
        public boolean isCellEditable(int row, int col) {
            return col != 0;
        }

        @Override
        public void setValueAt(Object aValue, int row, int col) {
            InventoryItem old = data.get(row);
            try {
                switch (col) {
                    case 1: {
                        String v = String.valueOf(aValue);
                        data.set(row, new InventoryItem(old.itemId(), v, old.supply(), old.unit(), old.cost()));
                        break;
                    }
                    case 2: {
                        int v = Integer.parseInt(String.valueOf(aValue));
                        data.set(row, new InventoryItem(old.itemId(), old.itemName(), v, old.unit(), old.cost()));
                        break;
                    }
                    case 3: {
                        String v = String.valueOf(aValue);
                        data.set(row, new InventoryItem(old.itemId(), old.itemName(), old.supply(), v, old.cost()));
                        break;
                    }
                    case 4: {
                        double v = Double.parseDouble(String.valueOf(aValue));
                        data.set(row, new InventoryItem(old.itemId(), old.itemName(), old.supply(), old.unit(), v));
                        break;
                    }
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(InventoryGUI.this,
                        "Invalid value: " + aValue, "Input Error", JOptionPane.ERROR_MESSAGE);
            }
            fireTableRowsUpdated(row, row);
        }
    }

    // ---------------------------------------------------------------------
    // Add/Edit Item Dialog
    // ---------------------------------------------------------------------
    private static class AddItemDialog extends JDialog {
        JTextField nameField = new JTextField(20);
        JSpinner supplySpinner = new JSpinner(new SpinnerNumberModel(0, 0, 1_000_000, 1));
        JTextField unitField = new JTextField(10);
        JSpinner costSpinner = new JSpinner(new SpinnerNumberModel(0.0, 0.0, 1_000_000.0, 0.1));

        InventoryItem result = null;
        private final InventoryItem originalItem;

        AddItemDialog(Frame owner) {
            this(owner, null);
        }

        AddItemDialog(Frame owner, InventoryItem itemToEdit) {
            super(owner, true);
            this.originalItem = itemToEdit;
            boolean isEditing = (originalItem != null);

            setTitle(isEditing ? "Edit Inventory Item" : "Add Inventory Item");

            setLayout(new BorderLayout(8, 8));
            JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
            form.setBorder(new EmptyBorder(10, 10, 10, 10));

            form.add(new JLabel("Item Name:")); form.add(nameField);
            form.add(new JLabel("Supply:"));    form.add(supplySpinner);
            form.add(new JLabel("Unit:"));      form.add(unitField);
            form.add(new JLabel("Cost:"));      form.add(costSpinner);

            JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            JButton cancel = new JButton("Cancel");
            JButton ok = new JButton(isEditing ? "Save Changes" : "Add");
            buttons.add(cancel);
            buttons.add(ok);

            cancel.addActionListener(e -> dispose());
            ok.addActionListener(e -> onOk());

            if (isEditing) {
                nameField.setText(originalItem.itemName());
                supplySpinner.setValue(originalItem.supply());
                unitField.setText(originalItem.unit());
                costSpinner.setValue(originalItem.cost());
            }

            add(form, BorderLayout.CENTER);
            add(buttons, BorderLayout.SOUTH);
            pack();
            setLocationRelativeTo(owner);
        }

        private void onOk() {
            if (nameField.getText().isBlank()) {
                JOptionPane.showMessageDialog(this, "Name is required.");
                return;
            }
            String name = nameField.getText().trim();
            int supply = (Integer) supplySpinner.getValue();
            String unit = unitField.getText().trim();
            double cost = (Double) costSpinner.getValue();

            if (originalItem != null) {
                result = new InventoryItem(originalItem.itemId(), name, supply, unit, cost);
            } else {
                result = new InventoryItem(0, name, supply, unit, cost); // id assigned during insert
            }
            dispose();
        }
    }

    // ---------------------------------------------------------------------
    // Charts
    // ---------------------------------------------------------------------

    private abstract static class BaseChart extends JPanel {
        protected Rectangle plotRect(Graphics2D g2) {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            int plotW = Math.max(1, w - CHART_INSETS.left - CHART_INSETS.right);
            int plotH = Math.max(1, h - CHART_INSETS.top - CHART_INSETS.bottom);
            return new Rectangle(CHART_INSETS.left, CHART_INSETS.top, plotW, plotH);
        }

        protected void drawAxes(Graphics2D g2, Rectangle r) {
            g2.setColor(GRID);
            int x0 = r.x;
            int y0 = r.y + r.height;
            g2.drawLine(x0, y0, x0 + r.width, y0);
            g2.drawLine(x0, y0, x0, r.y);
        }

        protected boolean drawNoData(Graphics2D g2, Rectangle r, boolean noData) {
            if (!noData) return false;
            g2.setColor(Color.GRAY);
            g2.drawString("No data", r.x + 10, r.y + r.height - 10);
            return true;
        }
    }

    private static class SimpleBarChart extends BaseChart {
        private Map<String, Double> data = new LinkedHashMap<>();

        public void setData(Map<String, Double> data) {
            this.data = (data == null) ? new LinkedHashMap<>() : data;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            Rectangle r = plotRect(g2);
            drawAxes(g2, r);

            if (drawNoData(g2, r, data.isEmpty())) {
                g2.dispose();
                return;
            }

            double max = data.values().stream().mapToDouble(v -> v).max().orElse(1d);
            int n = data.size();
            int gap = 6;
            int band = Math.max(1, (r.width - (n + 1) * gap) / Math.max(1, n) + gap);
            int barW = Math.max(4, band - gap);
            FontMetrics fm = g2.getFontMetrics();
            int maxLblW = 0;
            for (String k : data.keySet()) {
                maxLblW = Math.max(maxLblW, fm.stringWidth(trimLabel(k, 10)));
            }
            int step = Math.max(1, (int) Math.ceil((maxLblW + 6.0) / Math.max(1, band)));

            int x = r.x + gap;
            int yBase = r.y + r.height;
            int i = 0;
            for (Map.Entry<String, Double> e : data.entrySet()) {
                int barH = (int) Math.round((e.getValue() / max) * (r.height - 10));
                int y = yBase - barH;
                g2.setColor(SERIES_BLUE);
                g2.fillRect(x, y, barW, barH);

                if (i % step == 0) {
                    g2.setColor(Color.DARK_GRAY);
                    String lbl = trimLabel(e.getKey(), 10);
                    drawCentered(g2, lbl, x + barW / 2, yBase + 14);
                }
                x += band;
                i++;
            }
            g2.dispose();
        }
    }

    private record TickInfo(List<Double> ticks, double niceMax) {}

    private static class SimpleLineChart extends BaseChart {
        private List<String> labels = new ArrayList<>();
        private List<Double> values = new ArrayList<>();

        public void setData(List<String> labels, List<Double> values) {
            this.labels = (labels == null) ? new ArrayList<>() : new ArrayList<>(labels);
            this.values = (values == null) ? new ArrayList<>() : new ArrayList<>(values);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            Rectangle r = plotRect(g2);
            drawAxes(g2, r);

            if (drawNoData(g2, r, values.isEmpty())) {
                g2.dispose();
                return;
            }

            double min = 0.0;
            double max = values.stream().mapToDouble(v -> v).max().orElse(1d);

            TickInfo yAxisTicks = calculateNiceTicks(min, max, 5);
            double niceMax = yAxisTicks.niceMax();
            int yBase = r.y + r.height;

            // Draw Y-axis labels and grid lines
            FontMetrics fm = g2.getFontMetrics();
            for (double tickValue : yAxisTicks.ticks()) {
                int y = (int) Math.round(yBase - (tickValue - min) / Math.max(1e-9, (niceMax - min)) * (r.height - 10));
                g2.setColor(GRID);
                g2.drawLine(r.x, y, r.x + r.width, y); // Full width grid line

                g2.setColor(Color.DARK_GRAY);
                String label = formatAxisValue(tickValue);
                int labelWidth = fm.stringWidth(label);
                g2.drawString(label, r.x - labelWidth - 6, y + fm.getAscent() / 2 - 2);
            }

            // Draw X-axis labels
            int n = values.size();
            double dx = (n <= 1) ? r.width : (r.width * 1.0 / (n - 1));
            g2.setColor(Color.DARK_GRAY);
            int widest = 0;
            for (String s : labels) {
                widest = Math.max(widest, fm.stringWidth(trimLabel(s, 6)));
            }
            int pixelDx = Math.max(1, (int) Math.round(dx));
            int step = Math.max(1, (int) Math.ceil((widest + 8.0) / pixelDx));

            for (int i = 0; i < n; i += step) {
                int x = (int) Math.round(r.x + i * dx);
                String lbl = (i >= labels.size()) ? String.valueOf(i) : labels.get(i);
                lbl = trimLabel(lbl, 6);
                drawCentered(g2, lbl, x, yBase + 14);
            }

            // Draw the data line on top of the grid
            int prevX = -1;
            int prevY = -1;
            g2.setStroke(new BasicStroke(2f));
            g2.setColor(SERIES_BLUE);

            for (int i = 0; i < n; i++) {
                double v = values.get(i);
                int x = (int) Math.round(r.x + i * dx);
                int y = (int) Math.round(yBase - (v - min) / Math.max(1e-9, (niceMax - min)) * (r.height - 10));
                if (prevX >= 0) g2.drawLine(prevX, prevY, x, y);
                prevX = x;
                prevY = y;
                g2.fillOval(x - 3, y - 3, 6, 6);
            }

            g2.dispose();
        }
    }

    private static class SimplePieChart extends BaseChart {
        private Map<String, Double> data = new LinkedHashMap<>();

        public void setData(Map<String, Double> data) {
            this.data = (data == null) ? new LinkedHashMap<>() : data;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int topPad = CHART_INSETS.top - 2;
            int size = Math.min(w - 20, h - (topPad + 80));
            size = Math.max(10, size);
            int x = 10;
            int y = topPad + 10;

            if (data.isEmpty()) {
                g2.setColor(Color.DARK_GRAY);
                g2.drawString("No data", x, y + 16);
                g2.dispose();
                return;
            }

            double sum = data.values().stream().mapToDouble(v -> v).sum();
            int legendX = x + size + 14;
            int legendY = y + 10;
            FontMetrics fm = g2.getFontMetrics();
            int lineH = fm.getHeight();

            int start = 0;
            int i = 0;

            for (Map.Entry<String, Double> e : data.entrySet()) {
                double pct = (sum == 0) ? 0 : (e.getValue() / sum);
                int angle = (int) Math.round(pct * 360.0);
                g2.setColor(PALETTE.get(i % PALETTE.size()));
                g2.fillArc(x, y, size, size, start, angle);
                start += angle;

                g2.fillRect(legendX, legendY - (lineH - 12), 12, 12);
                g2.setColor(Color.DARK_GRAY);
                int maxLegendWidth = Math.max(0, w - legendX - 10);
                String base = String.format("%s (%.0f%%)", e.getKey(), pct * 100);
                String txt = ellipsize(base, fm, maxLegendWidth);
                g2.drawString(txt, legendX + 18, legendY);
                legendY += lineH;
                i++;
            }
            g2.dispose();
        }
    }

    // ---------------------------------------------------------------------
    // Chart helpers
    // ---------------------------------------------------------------------

    private static TickInfo calculateNiceTicks(double min, double max, int maxTicks) {
        if (max < min) max = min + 1;
        double range = max - min;
        if (range == 0) range = max > 0 ? max : 1;

        double roughTickSize = range / (maxTicks - 1);
        double power = Math.pow(10, -Math.floor(Math.log10(roughTickSize)));
        double niceTickSize = Math.ceil(roughTickSize * power) / power;

        // Common snapping for nicer intervals
        double magnitude = Math.pow(10, Math.floor(Math.log10(niceTickSize)));
        double residual = niceTickSize / magnitude;
        if (residual > 5) niceTickSize = 10 * magnitude;
        else if (residual > 2) niceTickSize = 5 * magnitude;
        else if (residual > 1) niceTickSize = 2 * magnitude;

        double niceMin = Math.floor(min / niceTickSize) * niceTickSize;
        double niceMax = Math.ceil(max / niceTickSize) * niceTickSize;
        if (niceMin == niceMax) niceMax += niceTickSize;

        List<Double> ticks = new ArrayList<>();
        for (double x = niceMin; x <= niceMax; x += niceTickSize) {
            ticks.add(x);
        }
        return new TickInfo(ticks, niceMax);
    }

    private static String formatAxisValue(double value) {
        if (value >= 1000) {
            return String.format("%.1fK", value / 1000.0).replace(".0K", "K");
        }
        if (value == (long) value) {
            return String.format("%d", (long) value);
        }
        return String.format("%.1f", value);
    }

    private static String ellipsize(String s, FontMetrics fm, int maxPx) {
        if (fm.stringWidth(s) <= maxPx) return s;
        String ell = "…";
        int lo = 0;
        int hi = s.length();
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            String t = s.substring(0, mid) + ell;
            if (fm.stringWidth(t) <= maxPx) lo = mid + 1; else hi = mid;
        }
        return s.substring(0, Math.max(0, lo - 1)) + ell;
    }

    private static void drawCentered(Graphics2D g2, String text, int cx, int y) {
        int w = g2.getFontMetrics().stringWidth(text);
        g2.drawString(text, cx - w / 2, y);
    }

    private static String trimLabel(String s, int max) {
        if (s == null) return "";
        if (s.length() <= max) return s;
        return s.substring(0, Math.max(0, max - 1)) + "…";
    }

    // ---------------------------------------------------------------------
    // Main
    // ---------------------------------------------------------------------
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            InventoryGUI gui = new InventoryGUI();
            gui.setVisible(true);
        });
    }

}