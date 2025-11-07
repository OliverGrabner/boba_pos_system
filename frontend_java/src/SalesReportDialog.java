package frontend_java.src;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.CategoryAxis;
import org.jfree.chart.axis.CategoryLabelPositions;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.labels.ItemLabelPosition;
import org.jfree.chart.labels.ItemLabelAnchor;
import org.jfree.chart.labels.StandardCategoryItemLabelGenerator;
import org.jfree.chart.labels.StandardCategoryToolTipGenerator;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.chart.renderer.category.StandardBarPainter;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.chart.ui.TextAnchor;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.FileWriter;
import java.sql.*;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class SalesReportDialog extends JDialog {

    private final Connection conn;

    private final JSpinner fromSpinner;
    private final JSpinner toSpinner;
    private final JComboBox<String> presetCombo;
    private final JSpinner topNSpinner;
    private final JRadioButton unitsRadio;
    private final JRadioButton revenueRadio;
    private final JButton refreshBtn;

    private final JTable table;
    private final DefaultTableModel tableModel;

    private final DefaultCategoryDataset dataset;
    private final ChartPanel chartPanel;
    private final JScrollPane chartScroll;
    private JFreeChart chart;

    // Flat, modern palette (Tableau-like)
    private static final Color[] PALETTE = new Color[] {
            new Color(0x4E79A7),
            new Color(0xF28E2B),
            new Color(0xE15759),
            new Color(0x76B7B2),
            new Color(0x59A14F),
            new Color(0xEDC948),
            new Color(0xAF7AA1),
            new Color(0xFF9DA7),
            new Color(0x9C755F),
            new Color(0xBAB0AC)
    };

    // Renderer that assigns a flat color per column (bar) — no gradient, no shadow
    private static class PaletteBarRenderer extends BarRenderer {
        @Override
        public Paint getItemPaint(int row, int column) {
            return PALETTE[column % PALETTE.length];
        }
    }

    public SalesReportDialog(Frame owner, Connection conn) {
        super(owner, "Sales Report — Sales by Item", true);
        this.conn = conn;

        setMinimumSize(new Dimension(1100, 720));
        setLayout(new BorderLayout(8, 8));
        ((JComponent) getContentPane()).setBorder(new EmptyBorder(8, 8, 8, 8));

        // Top controls
        JPanel controls = new JPanel(new GridBagLayout());
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(4, 6, 4, 6);
        gc.gridy = 0;

        presetCombo = new JComboBox<>(new String[] {"Last 7 days", "Last 30 days", "This Month", "Today", "Custom"});
        presetCombo.addActionListener(e -> applyPreset());

        fromSpinner = new JSpinner(new SpinnerDateModel(new Date(), null, null, java.util.Calendar.DAY_OF_MONTH));
        toSpinner = new JSpinner(new SpinnerDateModel(new Date(), null, null, java.util.Calendar.DAY_OF_MONTH));
        fromSpinner.setEditor(new JSpinner.DateEditor(fromSpinner, "yyyy-MM-dd"));
        toSpinner.setEditor(new JSpinner.DateEditor(toSpinner, "yyyy-MM-dd"));

        topNSpinner = new JSpinner(new SpinnerNumberModel(20, 1, 200, 1));
        unitsRadio = new JRadioButton("Units Sold", true);
        revenueRadio = new JRadioButton("Revenue ($)");
        ButtonGroup grp = new ButtonGroup();
        grp.add(unitsRadio);
        grp.add(revenueRadio);

        refreshBtn = new JButton("Run Report");
        refreshBtn.addActionListener(e -> refreshReport());

        int col = 0;
        addL(controls, gc, col++, "Preset:");
        addC(controls, gc, col++, presetCombo);
        addL(controls, gc, col++, "From:");
        addC(controls, gc, col++, fromSpinner);
        addL(controls, gc, col++, "To:");
        addC(controls, gc, col++, toSpinner);
        addL(controls, gc, col++, "Top N:");
        addC(controls, gc, col++, topNSpinner);
        addC(controls, gc, col++, unitsRadio);
        addC(controls, gc, col++, revenueRadio);
        addC(controls, gc, col, refreshBtn);

        add(controls, BorderLayout.NORTH);

        // Chart
        dataset = new DefaultCategoryDataset();
        chart = ChartFactory.createBarChart(
                "Sales by Item", "Item", "Units",
                dataset, PlotOrientation.VERTICAL, false, true, false
        );

        // Flat styling
        CategoryPlot plot = chart.getCategoryPlot();
        PaletteBarRenderer renderer = new PaletteBarRenderer();
        renderer.setBarPainter(new StandardBarPainter()); // flat — no shine
        renderer.setShadowVisible(false);                 // no shadow
        renderer.setDrawBarOutline(false);
        renderer.setItemMargin(0.05);

        // Tooltips — updated again in updateChart() based on metric
        renderer.setDefaultToolTipGenerator(
                new StandardCategoryToolTipGenerator("{1}: {2}", new DecimalFormat("#,##0.##"))
        );
        plot.setRenderer(renderer);

        chart.setBackgroundPaint(Color.WHITE);
        plot.setBackgroundPaint(Color.WHITE);
        plot.setOutlineVisible(false);
        plot.setRangeGridlinePaint(new Color(225, 225, 225));

        CategoryAxis domain = plot.getDomainAxis();
        domain.setLowerMargin(0.02);
        domain.setUpperMargin(0.02);
        domain.setCategoryMargin(0.12);
        domain.setTickLabelFont(new Font("Segoe UI", Font.PLAIN, 11));
        domain.setMaximumCategoryLabelWidthRatio(1.0f); // don't clip labels

    NumberAxis range = (NumberAxis) plot.getRangeAxis();
    range.setTickLabelFont(new Font("Segoe UI", Font.PLAIN, 11));
    // Give some headroom so item labels painted above bars are not clipped
    range.setUpperMargin(0.18);
    range.setLowerMargin(0.05);

        chartPanel = new ChartPanel(chart);
        // Disable ALL zooming and wheel actions
        chartPanel.setMouseZoomable(false);
        chartPanel.setDomainZoomable(false);
        chartPanel.setRangeZoomable(false);
        chartPanel.setZoomAroundAnchor(false);
        chartPanel.setMouseWheelEnabled(false);
        chartPanel.setPopupMenu(null); // remove zoom items from popup
        chartPanel.setPreferredSize(new Dimension(980, 400));

        // Wrap chart in a horizontal scroll pane so labels can remain readable
        chartScroll = new JScrollPane(
                chartPanel,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED
        );

        // Table
        tableModel = new DefaultTableModel(new Object[]{"Item Name", "Units Sold", "Revenue ($)", "Avg Price ($)"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(tableModel);
        JScrollPane tableScroll = new JScrollPane(table);

        // Split pane
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, chartScroll, tableScroll);
        split.setResizeWeight(0.52);
        add(split, BorderLayout.CENTER);

        // Bottom actions: export + close
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        JButton exportBtn = new JButton("Export CSV");
        exportBtn.addActionListener(e -> exportCsv());
        JButton closeBtn = new JButton("Close");
        closeBtn.addActionListener(e -> dispose());
        actions.add(exportBtn);
        actions.add(closeBtn);
        add(actions, BorderLayout.SOUTH);

        // Defaults
        presetCombo.setSelectedItem("Last 30 days");
        applyPreset();
        refreshReport();
        setLocationRelativeTo(owner);
    }

    private void addL(JPanel p, GridBagConstraints gc, int gridx, String text) {
        gc.gridx = gridx;
        p.add(new JLabel(text), gc);
    }

    private void addC(JPanel p, GridBagConstraints gc, int gridx, Component c) {
        gc.gridx = gridx;
        p.add(c, gc);
    }

    private void applyPreset() {
        String sel = (String) presetCombo.getSelectedItem();
        LocalDate today = LocalDate.now();
        LocalDate from = today.minusDays(29);
        LocalDate to = today;

        switch (sel) {
            case "Today" -> { from = today; to = today; }
            case "This Month" -> { from = today.withDayOfMonth(1); to = today; }
            case "Last 7 days" -> { from = today.minusDays(6); to = today; }
            case "Last 30 days" -> { from = today.minusDays(29); to = today; }
            case "Custom" -> { return; }
        }
        fromSpinner.setValue(java.sql.Date.valueOf(from));
        toSpinner.setValue(java.sql.Date.valueOf(to));
    }

    private void refreshReport() {
        refreshBtn.setEnabled(false);
        try {
            LocalDate from = toLocalDate((Date) fromSpinner.getValue());
            LocalDate to = toLocalDate((Date) toSpinner.getValue());
            if (from.isAfter(to)) {
                JOptionPane.showMessageDialog(this, "From date cannot be after To date.");
                return;
            }
            List<SalesRow> rows = querySales(from, to.plusDays(1)); // end exclusive
            updateTable(rows);
            updateChart(rows);
        } finally {
            refreshBtn.setEnabled(true);
        }
    }

    private void updateTable(List<SalesRow> rows) {
        tableModel.setRowCount(0);
        for (SalesRow r : rows) {
            double avg = r.units == 0 ? 0.0 : (r.revenue / r.units);
            tableModel.addRow(new Object[]{
                    r.itemName, r.units, round2(r.revenue), round2(avg)
            });
        }
    }

    private void updateChart(List<SalesRow> rows) {
        dataset.clear();
        boolean byUnits = unitsRadio.isSelected();

        // Sort by selected metric, desc
        rows.sort((a, b) -> {
            double va = byUnits ? a.units : a.revenue;
            double vb = byUnits ? b.units : b.revenue;
            return Double.compare(vb, va);
        });

        int topN = ((Number) topNSpinner.getValue()).intValue();
        int count = 0;
        for (SalesRow r : rows) {
            if (count++ >= topN) break;
            double val = byUnits ? r.units : r.revenue;
            dataset.addValue(val, byUnits ? "Units" : "Revenue", r.itemName);
        }

        CategoryPlot plot = chart.getCategoryPlot();
        CategoryAxis domain = plot.getDomainAxis();
    NumberAxis range = (NumberAxis) plot.getRangeAxis();
    // Make sure there's enough headroom after auto-ranging so labels above bars aren't clipped
    range.setUpperMargin(0.18);
        BarRenderer renderer = (BarRenderer) plot.getRenderer();

        // Axis label
        plot.getRangeAxis().setLabel(byUnits ? "Units" : "Revenue ($)");

        // Axis number formatting and tooltips based on metric
        if (byUnits) {
            range.setNumberFormatOverride(NumberFormat.getIntegerInstance());
            renderer.setDefaultToolTipGenerator(
                    new StandardCategoryToolTipGenerator("{1}: {2} units", NumberFormat.getIntegerInstance())
            );
            renderer.setDefaultItemLabelGenerator(
                    new StandardCategoryItemLabelGenerator("{2}", NumberFormat.getIntegerInstance())
            );
        } else {
            range.setNumberFormatOverride(NumberFormat.getCurrencyInstance(Locale.US));
            renderer.setDefaultToolTipGenerator(
                    new StandardCategoryToolTipGenerator("{1}: {2}", NumberFormat.getCurrencyInstance(Locale.US))
            );
            renderer.setDefaultItemLabelGenerator(
                    new StandardCategoryItemLabelGenerator("{2}", NumberFormat.getCurrencyInstance(Locale.US))
            );
        }

        // Keep category label angle logic as before (for readability)
        int n = dataset.getColumnCount();
        double angle = (n > 28) ? Math.PI / 2 : (n > 18) ? Math.PI * 2 / 5 : Math.PI / 4; // 90° | 72° | 45°
        domain.setCategoryLabelPositions(CategoryLabelPositions.createUpRotationLabelPositions(angle));
        domain.setCategoryLabelPositionOffset(6);
        domain.setMaximumCategoryLabelLines(2);

        // Dynamic width — ensure enough pixels per bar; enables horizontal scrolling
        int pxPerBar = (n > 28) ? 42 : (n > 18) ? 56 : 72;
        int width = Math.max(980, Math.max(600, n * pxPerBar));
        chartPanel.setPreferredSize(new Dimension(width, 400));
        chartPanel.revalidate();

        // Always show values above the bars
        renderer.setDefaultItemLabelsVisible(true);
        renderer.setDefaultItemLabelPaint(new Color(40, 40, 40));

        // Position labels above the bars (outside, centered)
        ItemLabelPosition pos = new ItemLabelPosition(ItemLabelAnchor.OUTSIDE12, TextAnchor.BOTTOM_CENTER);
        renderer.setDefaultPositiveItemLabelPosition(pos);
        renderer.setDefaultNegativeItemLabelPosition(pos);

        // Adjust label font size slightly based on bar count to reduce overlap
        int fontSize = (n > 28) ? 9 : (n > 18) ? 10 : 11;
        renderer.setDefaultItemLabelFont(new Font("Segoe UI", Font.BOLD, fontSize));
    }

    private List<SalesRow> querySales(LocalDate fromIncl, LocalDate toExcl) {
        List<SalesRow> list = new ArrayList<>();
        String sql =
                "SELECT m.item_name AS item_name, " +
                "       SUM(o.quantity) AS units_sold, " +
                "       SUM(o.totalprice) AS revenue " +
                "FROM order_history o " +
                "JOIN menuitems m ON o.menuitemid = m.item_id " +
                "WHERE o.orderdate >= ? AND o.orderdate < ? " +
                "GROUP BY m.item_name";

        Timestamp tsFrom = Timestamp.valueOf(fromIncl.atStartOfDay());
        Timestamp tsTo = Timestamp.valueOf(toExcl.atStartOfDay());
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, tsFrom);
            ps.setTimestamp(2, tsTo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String name = rs.getString("item_name");
                    long units = rs.getLong("units_sold");
                    double revenue = rs.getDouble("revenue");
                    list.add(new SalesRow(name, units, revenue));
                }
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Sales query failed:\n" + e.getMessage(),
                    "SQL Error", JOptionPane.ERROR_MESSAGE);
        }
        list.sort(Comparator.comparingDouble((SalesRow r) -> r.revenue).reversed());
        return list;
    }

    private void exportCsv() {
        if (tableModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "No data to export.");
            return;
        }
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new java.io.File("sales_report.csv"));
        int res = fc.showSaveDialog(this);
        if (res != JFileChooser.APPROVE_OPTION) return;

        try (FileWriter fw = new FileWriter(fc.getSelectedFile())) {
            for (int c = 0; c < tableModel.getColumnCount(); c++) {
                fw.write(tableModel.getColumnName(c));
                if (c + 1 < tableModel.getColumnCount()) fw.write(",");
            }
            fw.write("\n");
            for (int r = 0; r < tableModel.getRowCount(); r++) {
                for (int c = 0; c < tableModel.getColumnCount(); c++) {
                    Object v = tableModel.getValueAt(r, c);
                    String s = (v == null) ? "" : v.toString();
                    s = s.replace("\"", "\"\"");
                    fw.write("\"" + s + "\"");
                    if (c + 1 < tableModel.getColumnCount()) fw.write(",");
                }
                fw.write("\n");
            }
            JOptionPane.showMessageDialog(this, "Exported: " + fc.getSelectedFile().getAbsolutePath());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Export failed: " + ex.getMessage(),
                    "Export Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static LocalDate toLocalDate(Date d) {
        return d.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private static class SalesRow {
        final String itemName;
        final long units;
        final double revenue;
        SalesRow(String itemName, long units, double revenue) {
            this.itemName = itemName;
            this.units = units;
            this.revenue = revenue;
        }
    }
}