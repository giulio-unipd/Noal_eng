package citylogic.view;

import citylogic.domain.CityState;
import citylogic.domain.GridCell;
import citylogic.domain.SatisfactionIndices;
import citylogic.engine.SimulationEngine;
import citylogic.model.BuildingType;
import citylogic.observer.CityStateObserver;
import citylogic.observer.StatusLogger;
import citylogic.policy.EnvironmentalTaxPolicy;
import citylogic.policy.IndustrialExpansionPolicy;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class CityDashboard extends JFrame implements CityStateObserver {

    private final JLabel lblBudget;
    private final JLabel lblPopulation;
    private final JLabel lblPollution;
    private final JLabel lblJobs;
    private final JLabel lblHealth;
    private final JLabel lblSafety;
    private final JLabel lblHappiness;
    private final JLabel lblTick;
    private final JLabel lblPolicy;
    private final JLabel lblElectricity;
    private final JLabel lblWater;
    private final JTextArea txtEventLog;
    private final DefaultTableModel trendModel;
    private final DefaultTableModel inventoryModel;
    private final JScrollPane eventLogScrollPane;
    private final JScrollPane trendScrollPane;
    private final StatusLogger statusLogger;
    private final SimulationEngine engine;
    private final List<double[]> trendHistory;
    private final GridPanel gridPanel;
    private final TrendChartPanel trendChartPanel;

    private String activePolicyName;
    private Timer autoTimer;
    private JButton btnAutoRun;
    private JButton btnNextTick;
    private JToggleButton btnDemolish;
    private JComboBox<String> policyCombo;
    private JCheckBox chkAutoBuild;
    private JCheckBox chkEventLogFollowTail;
    private JCheckBox chkTrendFollowTail;
    private int lastRenderedTick = -1;
    private BuildingType selectedBuildingType = BuildingType.ROAD;
    private boolean demolishMode = false;
    private final JLabel lblCellInfo;

    private static Map<BuildingType, Color> createBuildingColorPalette() {
        Map<BuildingType, Color> palette = new EnumMap<>(BuildingType.class);
        palette.put(BuildingType.ROAD,        new Color(180, 180, 180));
        palette.put(BuildingType.RESIDENTIAL, new Color(228, 145, 166));
        palette.put(BuildingType.COMMERCIAL,  new Color(135, 77, 191));
        palette.put(BuildingType.INDUSTRIAL,  new Color(230, 180,  60));
        palette.put(BuildingType.PARK,        new Color( 60, 180,  80));
        palette.put(BuildingType.POWER_PLANT, new Color(220,  80,  80));
        palette.put(BuildingType.WATER_TOWER, new Color( 80, 180, 220));
        return palette;
    }

    private JPanel createColorLegendPanel() {
        JPanel legend = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        legend.setBorder(BorderFactory.createTitledBorder("Building Colors"));
        Map<BuildingType, Color> palette = createBuildingColorPalette();
        for (BuildingType type : BuildingType.values()) {
            Color c = palette.getOrDefault(type, Color.DARK_GRAY);
            JLabel swatch = new JLabel("  ");
            swatch.setOpaque(true);
            swatch.setBackground(c);
            swatch.setBorder(BorderFactory.createLineBorder(Color.DARK_GRAY));
            legend.add(swatch);
            legend.add(new JLabel(type.toString()));
        }
        return legend;
    }

    public CityDashboard(StatusLogger statusLogger, SimulationEngine engine) {
        super("SimCity Lite — Dashboard");
        this.engine = engine;
        this.statusLogger = statusLogger;
        this.trendHistory = new ArrayList<>();
        this.activePolicyName = "None";

        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(1200, 750);
        setLayout(new BorderLayout(8, 8));

        // --- Top: metrics ---
        JPanel metricsPanel = new JPanel(new GridLayout(5, 4, 8, 4));
        metricsPanel.setBorder(BorderFactory.createTitledBorder("City Metrics"));

        lblTick       = createValueLabel("0");
        lblBudget     = createValueLabel("15000.0");
        lblPopulation = createValueLabel("0");
        lblPollution  = createValueLabel("0.0");
        lblJobs       = createValueLabel("50.0");
        lblHealth     = createValueLabel("50.0");
        lblSafety     = createValueLabel("50.0");
        lblHappiness  = createValueLabel("50.0");
        lblPolicy     = createValueLabel("None");
        lblElectricity = createValueLabel("0.0 / 0.0");
        lblWater       = createValueLabel("0.0 / 0.0");

        metricsPanel.add(new JLabel("Tick:"));        metricsPanel.add(lblTick);
        metricsPanel.add(new JLabel("Budget:"));      metricsPanel.add(lblBudget);
        metricsPanel.add(new JLabel("Population:"));  metricsPanel.add(lblPopulation);
        metricsPanel.add(new JLabel("Pollution:"));   metricsPanel.add(lblPollution);
        metricsPanel.add(new JLabel("Jobs:"));        metricsPanel.add(lblJobs);
        metricsPanel.add(new JLabel("Health:"));      metricsPanel.add(lblHealth);
        metricsPanel.add(new JLabel("Safety:"));      metricsPanel.add(lblSafety);
        metricsPanel.add(new JLabel("Happiness:"));   metricsPanel.add(lblHappiness);
        metricsPanel.add(new JLabel("Electricity (S/D):"));  metricsPanel.add(lblElectricity);
        metricsPanel.add(new JLabel("Water (S/D):"));        metricsPanel.add(lblWater);

        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.add(metricsPanel, BorderLayout.CENTER);
        JPanel policyPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        policyPanel.add(new JLabel("Active Policy: "));
        policyPanel.add(lblPolicy);
        topPanel.add(policyPanel, BorderLayout.SOUTH);
        add(topPanel, BorderLayout.NORTH);

        // --- Center: grid (left) + log/inventory (right) ---
        gridPanel = new GridPanel(engine);
        JScrollPane gridScroll = new JScrollPane(gridPanel);
        gridScroll.setBorder(BorderFactory.createTitledBorder("City Grid — click to place/demolish"));
        gridScroll.setPreferredSize(new Dimension(520, 520));

        // Cell info label (shows preview on hover)
        lblCellInfo = new JLabel(" ");
        lblCellInfo.setFont(new Font("SansSerif", Font.PLAIN, 11));
        lblCellInfo.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
        JPanel gridWithInfo = new JPanel(new BorderLayout());
        gridWithInfo.add(createColorLegendPanel(), BorderLayout.NORTH);
        gridWithInfo.add(gridScroll, BorderLayout.CENTER);
        gridWithInfo.add(lblCellInfo, BorderLayout.SOUTH);

        txtEventLog = new JTextArea();
        txtEventLog.setEditable(false);
        txtEventLog.setFont(new Font("Monospaced", Font.PLAIN, 12));
        eventLogScrollPane = new JScrollPane(txtEventLog);

        JPanel eventLogHeader = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        eventLogHeader.add(new JLabel("Event Log"));
        chkEventLogFollowTail = new JCheckBox("Follow tail", true);
        eventLogHeader.add(chkEventLogFollowTail);

        JPanel eventLogPanel = new JPanel(new BorderLayout(0, 4));
        eventLogPanel.setBorder(BorderFactory.createTitledBorder(""));
        eventLogPanel.add(eventLogHeader, BorderLayout.NORTH);
        eventLogPanel.add(eventLogScrollPane, BorderLayout.CENTER);

        String[] invColumns = {"Type", "Count"};
        inventoryModel = new DefaultTableModel(invColumns, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable inventoryTable = new JTable(inventoryModel);
        inventoryTable.getColumnModel().getColumn(0).setPreferredWidth(130);
        inventoryTable.getColumnModel().getColumn(1).setPreferredWidth(50);
        JScrollPane invScroll = new JScrollPane(inventoryTable);
        invScroll.setBorder(BorderFactory.createTitledBorder("Building Inventory"));

        JSplitPane rightSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, eventLogPanel, invScroll);
        rightSplit.setResizeWeight(0.65);
        rightSplit.setDividerLocation(260);
        rightSplit.setPreferredSize(new Dimension(340, 400));

        JSplitPane centerSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, gridWithInfo, rightSplit);
        centerSplit.setResizeWeight(0.6);
        centerSplit.setDividerLocation(560);
        add(centerSplit, BorderLayout.CENTER);

        // --- Bottom: trend + controls ---
        String[] columns = {"Tick", "Budget", "Population", "Pollution",
                "Jobs", "Health", "Safety", "Happiness", "Elec S/D", "Water S/D"};
        trendModel = new DefaultTableModel(columns, 0);
        JTable trendTable = new JTable(trendModel);
        trendScrollPane = new JScrollPane(trendTable);
        trendScrollPane.setPreferredSize(new Dimension(1200, 150));

        trendChartPanel = new TrendChartPanel();
        JScrollPane chartScroll = new JScrollPane(trendChartPanel);
        chartScroll.setPreferredSize(new Dimension(1200, 150));

        JTabbedPane trendTabs = new JTabbedPane();
        trendTabs.addTab("Table", trendScrollPane);
        trendTabs.addTab("Chart", chartScroll);
        trendTabs.setPreferredSize(new Dimension(1200, 180));

        JPanel trendHeader = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        trendHeader.add(new JLabel("Historical Trend"));
        chkTrendFollowTail = new JCheckBox("Follow tail", true);
        trendHeader.add(chkTrendFollowTail);

        JPanel trendPanel = new JPanel(new BorderLayout(0, 4));
        trendPanel.setBorder(BorderFactory.createTitledBorder(""));
        trendPanel.add(trendHeader, BorderLayout.NORTH);
        trendPanel.add(trendTabs, BorderLayout.CENTER);

        JPanel southPanel = new JPanel(new BorderLayout());
        southPanel.add(trendPanel, BorderLayout.CENTER);
        southPanel.add(buildControlPanel(), BorderLayout.SOUTH);
        add(southPanel, BorderLayout.SOUTH);
    }

    // -----------------------------------------------------------------------
    // Inner class: GridPanel — interactive city grid with hover info
    // -----------------------------------------------------------------------

    private class GridPanel extends JPanel implements Scrollable {

        private static final int CELL_PX = 24;
        private final SimulationEngine eng;
        private final Map<BuildingType, Color> palette;

        GridPanel(SimulationEngine eng) {
            this.eng = eng;
            this.palette = createBuildingColorPalette();

            int rows = eng.getCityGrid().getHeight();
            int cols = eng.getCityGrid().getWidth();
            setPreferredSize(new Dimension(cols * CELL_PX, rows * CELL_PX));
            setBackground(Color.WHITE);

            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    handleClick(e.getX(), e.getY());
                }
            });
            addMouseMotionListener(new MouseAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    updateCellInfo(e.getX(), e.getY());
                }
                @Override
                public void mouseDragged(MouseEvent e) {
                    // Allow drag-placing only for roads
                    if (!demolishMode && selectedBuildingType == BuildingType.ROAD) {
                        handleClick(e.getX(), e.getY());
                    }
                }
            });
        }

        private void handleClick(int px, int py) {
            int cols = eng.getCityGrid().getWidth();
            int col = px * cols / getWidth();
            int row = py / CELL_PX;
            int maxR = eng.getCityGrid().getHeight();
            int maxC = eng.getCityGrid().getWidth();
            if (row < 0 || row >= maxR || col < 0 || col >= maxC) return;

            if (demolishMode) {
                String reason = eng.canDemolish(row, col);
                if (reason != null) {
                    lblCellInfo.setText("⛔ " + reason);
                    return;
                }
                GridCell cell = eng.getCityGrid().getCell(row, col);
                if (cell.isEmpty()) {
                    lblCellInfo.setText("(" + row + "," + col + ") Empty — nothing to demolish");
                    return;
                }
                BuildingType bt = cell.getOccupant().getType();
                double refund = cell.getOccupant().getDemolitionRefund();
                int choice = JOptionPane.showConfirmDialog(
                        SwingUtilities.getWindowAncestor(GridPanel.this),
                        String.format(
                            "<html><b>Demolish %s at (%d, %d)?</b><br><br>" +
                            "You will receive a refund of <b>$%.0f</b>.</html>",
                            bt, row, col, refund),
                        "Confirm Demolition",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.WARNING_MESSAGE);
                if (choice != JOptionPane.YES_OPTION) return;
                try {
                    eng.safeDemolish(row, col);
                    lblCellInfo.setText("✓ Demolished " + bt + " at (" + row + "," + col + ") — refunded $" + String.format("%.0f", refund));
                } catch (Exception ex) {
                    lblCellInfo.setText("⛔ " + ex.getMessage());
                }
            } else {
                String reason = eng.canPlaceBuilding(selectedBuildingType, row, col);
                if (reason != null) {
                    lblCellInfo.setText("⛔ " + reason);
                    return;
                }
                try {
                    eng.placeBuilding(selectedBuildingType, row, col);
                    lblCellInfo.setText("✓ " + selectedBuildingType + " placed at (" + row + "," + col + ")");
                } catch (Exception ex) {
                    lblCellInfo.setText("⛔ " + ex.getMessage());
                }
            }
            repaint();
        }

        private void updateCellInfo(int px, int py) {
            int cols = eng.getCityGrid().getWidth();
            int col = px * cols / getWidth();
            int row = py / CELL_PX;
            int maxR = eng.getCityGrid().getHeight();
            int maxC = eng.getCityGrid().getWidth();
            if (row < 0 || row >= maxR || col < 0 || col >= maxC) {
                lblCellInfo.setText(" ");
                return;
            }
            GridCell cell = eng.getCityGrid().getCell(row, col);

            if (demolishMode) {
                if (cell.isEmpty()) {
                    lblCellInfo.setText("(" + row + "," + col + ") Empty — nothing to demolish");
                } else {
                    BuildingType bt = cell.getOccupant().getType();
                    double refund = cell.getOccupant().getDemolitionRefund();
                    String reason = eng.canDemolish(row, col);
                    if (reason != null) {
                        lblCellInfo.setText("(" + row + "," + col + ") " + bt + " — ⛔ " + reason);
                    } else {
                        lblCellInfo.setText("(" + row + "," + col + ") Demolish " + bt + " → refund $" + String.format("%.0f", refund));
                    }
                }
            } else {
                if (!cell.isEmpty()) {
                    BuildingType bt = cell.getOccupant().getType();
                    lblCellInfo.setText("(" + row + "," + col + ") Occupied: " + bt);
                } else {
                    var proto = eng.getFactory().createBuilding(selectedBuildingType);
                    double cost = proto.getConstructionCost();
                    double elec = proto.getElectricityConsumption();
                    double water = proto.getWaterConsumption();
                    String reason = eng.canPlaceBuilding(selectedBuildingType, row, col);
                    String status = (reason == null) ? "✓ can build" : "⛔ " + reason;
                    lblCellInfo.setText(String.format("(%d,%d) %s | Cost $%.0f | Elec %.1f | Water %.1f | %s",
                            row, col, selectedBuildingType, cost, elec, water, status));
                }
            }
        }

        // -----------------------------------------------------------------------
        // Scrollable — force the panel to stretch and fill the viewport width,
        // eliminating the residual gap between the last column and the scrollbar.
        // -----------------------------------------------------------------------

        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int orientation, int direction) { return CELL_PX; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int orientation, int direction) { return CELL_PX * 5; }
        @Override public boolean getScrollableTracksViewportWidth()  { return true;  }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            int rows = eng.getCityGrid().getHeight();
            int cols = eng.getCityGrid().getWidth();

            // Use the actual panel width (which the viewport may have stretched)
            // so each cell gets an equal share of any extra pixels.
            int panelW = getWidth();
            int panelH = rows * CELL_PX;

            for (GridCell cell : eng.getCityGrid().getOccupiedCells()) {
                int cx = cell.getCol() * panelW / cols;
                int cy = cell.getRow() * CELL_PX;
                int cw = (cell.getCol() + 1) * panelW / cols - cx;
                int ch = CELL_PX;

                Color baseColor = palette.getOrDefault(cell.getOccupant().getType(), Color.DARK_GRAY);
                g.setColor(baseColor);
                g.fillRect(cx, cy, cw, ch);

                if (demolishMode) {
                    // Semi-transparent red overlay so original color remains visible
                    Graphics2D g2 = (Graphics2D) g;
                    g2.setColor(new Color(200, 60, 60, 120));
                    g2.fillRect(cx, cy, cw, ch);

                    g.setColor(Color.WHITE);
                    g.setFont(new Font("SansSerif", Font.BOLD, Math.max(8, CELL_PX / 2)));
                    FontMetrics fm = g.getFontMetrics();
                    String icon = "\u2715";
                    int tx = cx + (cw - fm.stringWidth(icon)) / 2;
                    int ty = cy + (ch + fm.getAscent() - fm.getDescent()) / 2;
                    g.drawString(icon, tx, ty);
                }
            }

            if (demolishMode) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setColor(new Color(200, 0, 0, 40));
                g2.fillRect(0, 0, panelW, panelH);
            }

            g.setColor(demolishMode ? new Color(180, 60, 60) : new Color(220, 220, 220));
            for (int r = 0; r <= rows; r++) {
                g.drawLine(0, r * CELL_PX, panelW, r * CELL_PX);
            }
            for (int c = 0; c <= cols; c++) {
                int x = c * panelW / cols;
                g.drawLine(x, 0, x, panelH);
            }
        }
    }

    // -----------------------------------------------------------------------
    // Controls
    // -----------------------------------------------------------------------

    private JPanel buildControlPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createTitledBorder("Controls"));

        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));

        btnNextTick = new JButton("▶ Next Tick");
        btnNextTick.setBackground(new Color(80, 180, 80));
        btnNextTick.setForeground(Color.WHITE);
        btnNextTick.setOpaque(true);
        btnNextTick.setBorderPainted(false);
        btnNextTick.addActionListener(e -> engine.nextTick());

        btnAutoRun = new JButton("⏵ Auto-Run");
        autoTimer = new Timer(500, e -> engine.nextTick());
        btnAutoRun.addActionListener(e -> {
            if (autoTimer.isRunning()) {
                autoTimer.stop();
                btnAutoRun.setText("⏵ Auto-Run");
                btnNextTick.setEnabled(true);
                btnNextTick.setBackground(new Color(80, 180, 80));
                btnNextTick.setForeground(Color.WHITE);
            } else {
                autoTimer.start();
                btnAutoRun.setText("⏸ Pause");
                btnNextTick.setEnabled(false);
                btnNextTick.setBackground(new Color(200, 200, 200));
                btnNextTick.setForeground(new Color(130, 130, 130));
            }
        });

        chkAutoBuild = new JCheckBox("Auto-Build");
        chkAutoBuild.setSelected(engine.isAutoConstructEnabled());
        chkAutoBuild.addActionListener(e -> engine.setAutoConstructEnabled(chkAutoBuild.isSelected()));

        row1.add(btnNextTick);
        row1.add(btnAutoRun);
        row1.add(chkAutoBuild);
        row1.add(new JSeparator(SwingConstants.VERTICAL));

        row1.add(new JLabel("Policy:"));
        String[] policyOptions = {"No Policy", "Industrial Expansion", "Environmental Tax"};
        policyCombo = new JComboBox<>(policyOptions);
        policyCombo.setSelectedItem(activePolicyName.equals("None") ? "No Policy" : activePolicyName);

        JButton btnApplyPolicy = new JButton("Apply");
        btnApplyPolicy.addActionListener(e -> {
            String selected = (String) policyCombo.getSelectedItem();
            if ("Industrial Expansion".equals(selected)) {
                engine.activatePolicy(new IndustrialExpansionPolicy());
                activePolicyName = "Industrial Expansion";
            } else if ("Environmental Tax".equals(selected)) {
                engine.activatePolicy(new EnvironmentalTaxPolicy());
                activePolicyName = "Environmental Tax";
            } else {
                engine.deactivatePolicy();
                activePolicyName = "None";
            }
            lblPolicy.setText(activePolicyName);
        });

        row1.add(policyCombo);
        row1.add(btnApplyPolicy);

        row1.add(new JSeparator(SwingConstants.VERTICAL));
        row1.add(new JLabel("Place:"));
        JComboBox<BuildingType> buildingCombo = new JComboBox<>(BuildingType.values());
        buildingCombo.setSelectedItem(selectedBuildingType);
        buildingCombo.addActionListener(e -> {
            selectedBuildingType = (BuildingType) buildingCombo.getSelectedItem();
            demolishMode = false;
            btnDemolish.setSelected(false);
        });
        row1.add(buildingCombo);

        btnDemolish = new JToggleButton("🗑 Demolish");
        btnDemolish.addActionListener(e -> {
            demolishMode = btnDemolish.isSelected();
            gridPanel.repaint();
        });
        row1.add(btnDemolish);

        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        row2.add(new JLabel("Path:"));
        JTextField txtPath = new JTextField(30);
        txtPath.setToolTipText("Type a folder or file path — the file chooser will open there");
        row2.add(txtPath);

        JButton btnSave = new JButton("💾 Save");
        btnSave.addActionListener(e -> saveCity(txtPath.getText().trim()));
        JButton btnLoad = new JButton("📂 Load");
        btnLoad.addActionListener(e -> loadCity(txtPath.getText().trim()));
        row2.add(btnSave);
        row2.add(btnLoad);

        row2.add(new JSeparator(SwingConstants.VERTICAL));
        JButton btnNewCity = new JButton("🏗 New City");
        btnNewCity.addActionListener(e -> resetCity());
        row2.add(btnNewCity);

        panel.add(row1);
        panel.add(row2);
        return panel;
    }

    private JFileChooser createFileChooser(String title, String path) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle(title);
        chooser.setFileFilter(new FileNameExtensionFilter("JSON files (*.json)", "json"));
        chooser.putClientProperty("FileChooser.useShellFolder", Boolean.FALSE);
        if (!path.isEmpty()) {
            File f = new File(path);
            if (f.isDirectory()) {
                chooser.setCurrentDirectory(f);
            } else if (f.isFile()) {
                chooser.setCurrentDirectory(f.getParentFile());
                chooser.setSelectedFile(f);
            } else if (f.getParentFile() != null && f.getParentFile().isDirectory()) {
                chooser.setCurrentDirectory(f.getParentFile());
            }
        }
        return chooser;
    }

    private void saveCity(String path) {
        JFileChooser chooser = createFileChooser("Save City State", path);
        chooser.setSelectedFile(new File("citylogic_save.json"));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            if (!file.getName().endsWith(".json")) file = new File(file.getAbsolutePath() + ".json");
            try {
                engine.saveCity(file.getAbsolutePath());
                JOptionPane.showMessageDialog(this, "City saved to:\n" + file.getAbsolutePath(),
                        "Save Successful", JOptionPane.INFORMATION_MESSAGE);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Save failed: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void loadCity(String path) {
        if (autoTimer.isRunning()) {
            autoTimer.stop();
            btnAutoRun.setText("⏵ Auto-Run");
            btnNextTick.setEnabled(true);
            btnNextTick.setBackground(new Color(80, 180, 80));
            btnNextTick.setForeground(Color.WHITE);
        }
        JFileChooser chooser = createFileChooser("Load City State", path);

        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                engine.loadCity(chooser.getSelectedFile().getAbsolutePath());
                trendModel.setRowCount(0);
                trendHistory.clear();
                txtEventLog.setText("");
                lastRenderedTick = -1;
                gridPanel.setPreferredSize(new Dimension(
                        engine.getCityGrid().getWidth() * 24,
                        engine.getCityGrid().getHeight() * 24));
                gridPanel.revalidate();
                gridPanel.repaint();
                JOptionPane.showMessageDialog(this, "City loaded from:\n" + chooser.getSelectedFile().getAbsolutePath(),
                        "Load Successful", JOptionPane.INFORMATION_MESSAGE);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Load failed: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void resetCity() {
        int confirm = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to start a new city?\nAll current progress will be lost.",
                "New City", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        if (autoTimer.isRunning()) {
            autoTimer.stop();
            btnAutoRun.setText("⏵ Auto-Run");
            btnNextTick.setEnabled(true);
            btnNextTick.setBackground(new Color(80, 180, 80));
            btnNextTick.setForeground(Color.WHITE);
        }
        engine.reset(15000.0);
        engine.setAutoConstructEnabled(true);
        if (chkAutoBuild != null) chkAutoBuild.setSelected(true);

        trendModel.setRowCount(0);
        trendHistory.clear();
        txtEventLog.setText("");
        lastRenderedTick = -1;
        activePolicyName = "None";
        lblPolicy.setText("None");
        policyCombo.setSelectedItem("No Policy");
        gridPanel.repaint();
        engine.getCityState().notifyObservers();
    }

    // -----------------------------------------------------------------------
    // Observer callback
    // -----------------------------------------------------------------------

    @Override
    public void onCityStateUpdated(CityState state) {
        SwingUtilities.invokeLater(() -> updateUI(state));
    }

    private void updateUI(CityState state) {
        SatisfactionIndices idx = state.getIndices();
        int tick = state.getCurrentTick();

        lblTick.setText(String.valueOf(tick));
        lblBudget.setText(String.format("%.1f", state.getBudget()));
        lblPopulation.setText(String.valueOf(state.getPopulation()));
        lblPollution.setText(String.format("%.1f", state.getPollution()));
        lblJobs.setText(String.format("%.1f", idx.getJobs()));
        lblHealth.setText(String.format("%.1f", idx.getHealth()));
        lblSafety.setText(String.format("%.1f", idx.getSafety()));
        lblHappiness.setText(String.format("%.2f", state.getHappiness()));
        lblPolicy.setText(activePolicyName);
        lblElectricity.setText(String.format("%.1f / %.1f", state.getElectricitySupply(), state.getElectricityDemand()));
        lblWater.setText(String.format("%.1f / %.1f", state.getWaterSupply(), state.getWaterDemand()));

        gridPanel.repaint();

        Map<BuildingType, Integer> counts = new EnumMap<>(BuildingType.class);
        for (GridCell cell : engine.getCityGrid().getOccupiedCells()) {
            counts.merge(cell.getOccupant().getType(), 1, Integer::sum);
        }
        inventoryModel.setRowCount(0);
        for (BuildingType bt : BuildingType.values()) {
            int n = counts.getOrDefault(bt, 0);
            if (n > 0) inventoryModel.addRow(new Object[]{bt.toString(), n});
        }

        if (tick > lastRenderedTick) {
            lastRenderedTick = tick;
            trendModel.addRow(new Object[]{
                    tick,
                    String.format("%.1f", state.getBudget()),
                    state.getPopulation(),
                    String.format("%.1f", state.getPollution()),
                    String.format("%.1f", idx.getJobs()),
                    String.format("%.1f", idx.getHealth()),
                    String.format("%.1f", idx.getSafety()),
                    String.format("%.2f", state.getHappiness()),
                    String.format("%.1f/%.1f", state.getElectricitySupply(), state.getElectricityDemand()),
                    String.format("%.1f/%.1f", state.getWaterSupply(), state.getWaterDemand())
            });

            trendHistory.add(new double[]{
                    tick,
                    state.getBudget(),
                    state.getPopulation(),
                    state.getPollution(),
                    idx.getJobs(),
                    idx.getHealth(),
                    idx.getSafety(),
                    state.getHappiness()
            });
            trendChartPanel.repaint();

            if (chkTrendFollowTail != null && chkTrendFollowTail.isSelected()) {
                JScrollBar verticalBar = trendScrollPane.getVerticalScrollBar();
                verticalBar.setValue(verticalBar.getMaximum());
            }

            List<String> latest = statusLogger.getLogForTick(tick);
            if (!latest.isEmpty()) {
                StringBuilder sb = new StringBuilder();
                sb.append("=== Tick ").append(tick).append(" ===\n");
                for (String entry : latest) sb.append("  ").append(entry).append("\n");
                txtEventLog.append(sb.toString());
                if (chkEventLogFollowTail != null && chkEventLogFollowTail.isSelected()) {
                    JScrollBar verticalBar = eventLogScrollPane.getVerticalScrollBar();
                    verticalBar.setValue(verticalBar.getMaximum());
                }
            }
        }
    }

    private JLabel createValueLabel(String initial) {
        JLabel label = new JLabel(initial);
        label.setFont(new Font("SansSerif", Font.BOLD, 14));
        return label;
    }

    // -----------------------------------------------------------------------
    // Inner class: TrendChartPanel — 4 side-by-side mini charts
    // -----------------------------------------------------------------------

    private class TrendChartPanel extends JPanel {

        private static final int MARGIN_LEFT = 50;
        private static final int MARGIN_RIGHT = 10;
        private static final int MARGIN_TOP = 22;
        private static final int MARGIN_BOTTOM = 28;
        private static final int GAP = 12;

        // Chart definitions: title, series indices (into trendHistory double[]), colors
        private static final String[] CHART_TITLES = {"Budget", "Population", "Pollution", "Satisfaction"};

        // Series indices in trendHistory: [0]=tick, [1]=budget, [2]=pop, [3]=pollution,
        //                                 [4]=jobs, [5]=health, [6]=safety, [7]=happiness
        private static final int[][] CHART_SERIES = {
                {1},          // Budget
                {2},          // Population
                {3},          // Pollution
                {4, 5, 6, 7} // Jobs, Health, Safety, Happiness
        };
        private static final String[][] CHART_LEGEND = {
                {"Budget"},
                {"Population"},
                {"Pollution"},
                {"Jobs", "Health", "Safety", "Happiness"}
        };
        private static final Color[][] CHART_COLORS = {
                {new Color(34, 139, 34)},
                {new Color(70, 130, 180)},
                {new Color(178, 34, 34)},
                {new Color(255, 165, 0), new Color(220, 20, 60), new Color(75, 0, 130), new Color(255, 105, 180)}
        };

        TrendChartPanel() {
            setBackground(Color.WHITE);
            setPreferredSize(new Dimension(1200, 300));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int totalW = getWidth();
            int h = getHeight();

            if (trendHistory.isEmpty()) {
                g2.setColor(Color.GRAY);
                g2.drawString("No data yet — run ticks to populate the charts", totalW / 2 - 130, h / 2);
                return;
            }

            int chartW = (totalW - GAP * 3) / 4;
            int n = trendHistory.size();

            for (int c = 0; c < 4; c++) {
                int offsetX = c * (chartW + GAP);
                int plotW = chartW - MARGIN_LEFT - MARGIN_RIGHT;
                int plotH = h - MARGIN_TOP - MARGIN_BOTTOM;
                if (plotW <= 0 || plotH <= 0) continue;

                // Title
                g2.setColor(Color.BLACK);
                g2.setFont(new Font("SansSerif", Font.BOLD, 11));
                g2.drawString(CHART_TITLES[c], offsetX + MARGIN_LEFT + plotW / 2
                        - g2.getFontMetrics().stringWidth(CHART_TITLES[c]) / 2, 14);

                // Compute local min/max
                double localMin = Double.MAX_VALUE;
                double localMax = -Double.MAX_VALUE;
                for (double[] point : trendHistory) {
                    for (int idx : CHART_SERIES[c]) {
                        localMin = Math.min(localMin, point[idx]);
                        localMax = Math.max(localMax, point[idx]);
                    }
                }
                if (localMax == localMin) { localMax = localMin + 1; }

                // Axes
                g2.setColor(Color.DARK_GRAY);
                g2.setStroke(new BasicStroke(1f));
                g2.drawLine(offsetX + MARGIN_LEFT, MARGIN_TOP,
                        offsetX + MARGIN_LEFT, MARGIN_TOP + plotH);
                g2.drawLine(offsetX + MARGIN_LEFT, MARGIN_TOP + plotH,
                        offsetX + MARGIN_LEFT + plotW, MARGIN_TOP + plotH);

                // Y-axis labels & grid
                g2.setFont(new Font("SansSerif", Font.PLAIN, 9));
                for (int i = 0; i <= 4; i++) {
                    double val = localMin + (localMax - localMin) * (4 - i) / 4.0;
                    int y = MARGIN_TOP + plotH * i / 4;
                    g2.setColor(new Color(230, 230, 230));
                    g2.drawLine(offsetX + MARGIN_LEFT, y, offsetX + MARGIN_LEFT + plotW, y);
                    g2.setColor(Color.DARK_GRAY);
                    String label = Math.abs(val) >= 1000 ? String.format("%.0fk", val / 1000)
                            : String.format("%.0f", val);
                    g2.drawString(label, offsetX + 2, y + 4);
                }

                // X-axis labels
                int xLabelStep = Math.max(1, n / 5);
                for (int i = 0; i < n; i += xLabelStep) {
                    int x = offsetX + MARGIN_LEFT + (n == 1 ? plotW / 2 : (int) ((double) i / (n - 1) * plotW));
                    g2.setColor(Color.DARK_GRAY);
                    g2.drawString(String.valueOf((int) trendHistory.get(i)[0]), x - 5, MARGIN_TOP + plotH + 14);
                }

                // Draw series lines
                for (int s = 0; s < CHART_SERIES[c].length; s++) {
                    int seriesIdx = CHART_SERIES[c][s];
                    g2.setColor(CHART_COLORS[c][s]);
                    g2.setStroke(new BasicStroke(1.8f));
                    int prevX = -1, prevY = -1;
                    for (int i = 0; i < n; i++) {
                        double val = trendHistory.get(i)[seriesIdx];
                        int x = offsetX + MARGIN_LEFT + (n == 1 ? plotW / 2 : (int) ((double) i / (n - 1) * plotW));
                        int y = MARGIN_TOP + plotH - (int) ((val - localMin) / (localMax - localMin) * plotH);
                        if (prevX >= 0) g2.drawLine(prevX, prevY, x, y);
                        prevX = x;
                        prevY = y;
                    }
                }

                // Legend (only for multi-series chart)
                if (CHART_LEGEND[c].length > 1) {
                    g2.setFont(new Font("SansSerif", Font.PLAIN, 9));
                    int lx = offsetX + MARGIN_LEFT + plotW - 70;
                    int ly = MARGIN_TOP + 4;
                    for (int s = 0; s < CHART_LEGEND[c].length; s++) {
                        g2.setColor(CHART_COLORS[c][s]);
                        g2.fillRect(lx, ly + s * 12, 10, 8);
                        g2.setColor(Color.BLACK);
                        g2.drawString(CHART_LEGEND[c][s], lx + 13, ly + s * 12 + 8);
                    }
                }
            }
        }
    }
}