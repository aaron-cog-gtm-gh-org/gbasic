package com.citi.cosmos.gbasic.ui.runtime;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.WindowConstants;
import javax.swing.table.DefaultTableModel;

/**
 * Swing-backed declarative desktop window mirroring gBASIC's `window` declaration
 * and `ui.*` runtime verbs (`read`, `write`, `set`, `subject`, `at`, `select`,
 * `selected`, `cell`, `heading`, `open`, `stop`).
 */
public final class GbUiWindow {
    private static final Color ACCENT_OUTLINE = new Color(0x0052CC);
    private static final Color ACCENT_STRONG_BG = new Color(0x0052CC);

    private final String name;
    private final String title;
    private final int width;
    private final int height;
    private final JPanel rootPanel;
    private JFrame frame;
    private JButton defaultButton;
    private boolean open;
    private boolean stopped;

    private final Map<String, JComponent> parts = new LinkedHashMap<>();
    private final Map<String, GbCellPosition> gridPositions = new LinkedHashMap<>();
    private final Map<String, List<FormFieldBinding>> formBindings = new LinkedHashMap<>();
    private final Map<String, Map<String, Object>> formOriginalSubjects = new LinkedHashMap<>();
    private final Map<String, TableBinding> tables = new LinkedHashMap<>();
    private final Map<String, TabsBinding> tabsMap = new LinkedHashMap<>();
    private final Map<String, Runnable> buttonHandlers = new LinkedHashMap<>();

    public GbUiWindow(String name, String title, int width, int height) {
        this.name = Objects.requireNonNull(name, "name");
        this.title = Objects.requireNonNull(title, "title");
        this.width = width;
        this.height = height;
        this.rootPanel = new JPanel(new BorderLayout());
    }

    public String name() {
        return name;
    }

    public String title() {
        return title;
    }

    public JPanel rootPanel() {
        return rootPanel;
    }

    public JFrame frame() {
        return frame;
    }

    public boolean isOpen() {
        return open && !stopped;
    }

    public boolean isStopped() {
        return stopped;
    }

    public void setContent(JComponent content) {
        rootPanel.removeAll();
        rootPanel.add(content, BorderLayout.CENTER);
    }

    /**
     * Marks the window open (applies any active global theme). Does not require a physical
     * X11 display so automated `check` mode works in headless CI as well as on desktop.
     */
    public void open() {
        this.open = true;
        this.stopped = false;
        GbUiRuntime.registerWindow(this);
    }

    /**
     * Opens and displays a real interactive Swing JFrame on the desktop display.
     */
    public void showInteractive() {
        if (!open) {
            open();
        }
        if (frame == null) {
            frame = new JFrame(title);
            frame.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
            frame.setContentPane(rootPanel);
            if (defaultButton != null) {
                frame.getRootPane().setDefaultButton(defaultButton);
            }
            if (width > 0 && height > 0) {
                frame.setSize(width, height);
            } else if (width > 0) {
                frame.pack();
                frame.setSize(Math.max(width, frame.getWidth()), Math.max(frame.getHeight(), 260));
            } else {
                frame.pack();
            }
            frame.setLocationByPlatform(true);
            frame.addWindowListener(new java.awt.event.WindowAdapter() {
                @Override
                public void windowClosed(java.awt.event.WindowEvent e) {
                    stop();
                }
            });
        }
        frame.setVisible(true);
        frame.toFront();
    }

    public void stop() {
        this.stopped = true;
        this.open = false;
        GbUiRuntime.unregisterWindow(this);
        if (frame != null) {
            frame.setVisible(false);
            frame.dispose();
            frame = null;
        }
    }

    // ---- Layout & Container Builders ----

    public JPanel createColumn(int margin, int spacing) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        if (margin > 0) {
            panel.setBorder(BorderFactory.createEmptyBorder(margin, margin, margin, margin));
        }
        panel.putClientProperty("gb_spacing", spacing);
        return panel;
    }

    public void addToColumn(JPanel column, Component child) {
        Object sp = column.getClientProperty("gb_spacing");
        int spacing = sp instanceof Integer i ? i : 0;
        if (column.getComponentCount() > 0 && spacing > 0) {
            column.add(Box.createRigidArea(new Dimension(0, spacing)));
        }
        if (child instanceof JComponent jc) {
            jc.setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        column.add(child);
    }

    public JPanel createRow(int spacing) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.X_AXIS));
        panel.putClientProperty("gb_spacing", spacing);
        return panel;
    }

    public void addToRow(JPanel row, Component child) {
        Object sp = row.getClientProperty("gb_spacing");
        int spacing = sp instanceof Integer i ? i : 6;
        if (row.getComponentCount() > 0 && spacing > 0 && !(child instanceof Box.Filler)) {
            Component prev = row.getComponent(row.getComponentCount() - 1);
            if (!(prev instanceof Box.Filler)) {
                row.add(Box.createRigidArea(new Dimension(spacing, 0)));
            }
        }
        row.add(child);
    }

    public Component createStretch() {
        return Box.createHorizontalGlue();
    }

    public JPanel createGroup(String caption, JComponent inner) {
        JPanel group = new JPanel(new BorderLayout());
        group.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(caption),
                BorderFactory.createEmptyBorder(6, 8, 8, 8)));
        group.add(inner, BorderLayout.CENTER);
        return group;
    }

    // ---- Leaf Widgets ----

    public JLabel addText(String partName, String label) {
        return addText(partName, label, "none");
    }

    public JLabel addText(String partName, String label, String emphasis) {
        JLabel lbl = new JLabel(label);
        String eff = emphasis == null || emphasis.isEmpty() ? "none" : emphasis;
        applyEmphasis(lbl, eff);
        registerPart(partName, lbl);
        return lbl;
    }

    public JButton addButton(String partName, String text, boolean isDefault) {
        JButton btn = new JButton(text);
        btn.putClientProperty("gb_emphasis", "none");
        btn.addActionListener(e -> {
            Runnable handler = buttonHandlers.get(partName);
            if (handler != null) {
                handler.run();
            }
        });
        if (isDefault) {
            this.defaultButton = btn;
        }
        registerPart(partName, btn);
        return btn;
    }

    public void onPressed(String buttonName, Runnable handler) {
        buttonHandlers.put(buttonName, Objects.requireNonNull(handler, "handler"));
    }

    public void invokePress(String buttonName) {
        JComponent comp = requirePart(buttonName);
        if (comp instanceof JButton btn) {
            btn.doClick();
        } else {
            throw new GbUiException("ui.invoke: `" + buttonName + "` is not a button");
        }
    }

    public JTextField addStandaloneField(String partName, String initialValue) {
        JTextField tf = new JTextField(initialValue == null ? "" : initialValue, 16);
        tf.putClientProperty("gb_emphasis", "none");
        registerPart(partName, tf);
        return tf;
    }

    public JPanel createLabelledFieldRow(String partName, String label, String initialValue) {
        JPanel p = new JPanel(new BorderLayout(8, 0));
        JLabel lbl = new JLabel(label);
        JTextField tf = addStandaloneField(partName, initialValue);
        p.add(lbl, BorderLayout.WEST);
        p.add(tf, BorderLayout.CENTER);
        return p;
    }

    public JCheckBox addStandaloneCheck(String partName, String label, boolean initialValue) {
        JCheckBox cb = new JCheckBox(label, initialValue);
        cb.putClientProperty("gb_emphasis", "none");
        registerPart(partName, cb);
        return cb;
    }

    public JScrollPane addMemo(String partName, String label) {
        JTextArea area = new JTextArea(label == null ? "" : label, 5, 24);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.putClientProperty("gb_emphasis", "none");
        registerPart(partName, area);
        return new JScrollPane(area);
    }

    // ---- Form Builder ----

    public FormBuilder createForm(String subjectName, boolean editable, Map<String, Object> subjectRecord) {
        formOriginalSubjects.putIfAbsent(subjectName, subjectRecord == null ? Map.of() : subjectRecord);
        formBindings.computeIfAbsent(subjectName, k -> new ArrayList<>());
        return new FormBuilder(this, subjectName, editable, subjectRecord == null ? Map.of() : subjectRecord);
    }

    public static final class FormBuilder {
        private final GbUiWindow window;
        private final String subjectName;
        private final boolean editable;
        private final Map<String, Object> subjectRecord;
        private final JPanel panel = new JPanel(new GridBagLayout());
        private int rowIndex = 0;

        FormBuilder(GbUiWindow window, String subjectName, boolean editable, Map<String, Object> subjectRecord) {
            this.window = window;
            this.subjectName = subjectName;
            this.editable = editable;
            this.subjectRecord = subjectRecord;
        }

        public FormBuilder field(String fieldName, String label) {
            return field(fieldName, label, null);
        }

        public FormBuilder field(String fieldName, String label, String moneyCurrency) {
            Object val = subjectRecord.get(fieldName);
            JTextField tf = new JTextField(GbUiRuntime.formatValue(val), 18);
            tf.setEditable(editable);
            tf.putClientProperty("gb_emphasis", "none");
            window.registerPart(fieldName, tf);
            window.formBindings.get(subjectName).add(new FormFieldBinding(fieldName, tf, moneyCurrency, false));

            GridBagConstraints lc = new GridBagConstraints();
            lc.gridx = 0;
            lc.gridy = rowIndex;
            lc.anchor = GridBagConstraints.WEST;
            lc.insets = new Insets(3, 0, 3, 10);
            panel.add(new JLabel(label), lc);

            GridBagConstraints fc = new GridBagConstraints();
            fc.gridx = 1;
            fc.gridy = rowIndex;
            fc.weightx = 1.0;
            fc.fill = GridBagConstraints.HORIZONTAL;
            fc.insets = new Insets(3, 0, 3, 0);
            panel.add(tf, fc);

            rowIndex++;
            return this;
        }

        public FormBuilder check(String fieldName, String label) {
            Object val = subjectRecord.get(fieldName);
            boolean checked = Boolean.TRUE.equals(val);
            JCheckBox cb = new JCheckBox("", checked);
            cb.setEnabled(editable);
            cb.putClientProperty("gb_emphasis", "none");
            window.registerPart(fieldName, cb);
            window.formBindings.get(subjectName).add(new FormFieldBinding(fieldName, cb, null, true));

            GridBagConstraints lc = new GridBagConstraints();
            lc.gridx = 0;
            lc.gridy = rowIndex;
            lc.anchor = GridBagConstraints.WEST;
            lc.insets = new Insets(3, 0, 3, 10);
            panel.add(new JLabel(label), lc);

            GridBagConstraints fc = new GridBagConstraints();
            fc.gridx = 1;
            fc.gridy = rowIndex;
            fc.anchor = GridBagConstraints.WEST;
            fc.insets = new Insets(3, 0, 3, 0);
            panel.add(cb, fc);

            rowIndex++;
            return this;
        }

        public JPanel build() {
            return panel;
        }
    }

    // ---- Cells Grid Builder ----

    public CellsBuilder createCells() {
        return new CellsBuilder(this);
    }

    public static final class CellsBuilder {
        private final GbUiWindow window;
        private final JPanel panel = new JPanel(new GridBagLayout());
        private int currentRow = -1;
        private int currentCol = 0;

        CellsBuilder(GbUiWindow window) {
            this.window = window;
        }

        public CellsBuilder newRow() {
            currentRow++;
            currentCol = 0;
            return this;
        }

        public CellsBuilder text(String partName, String label, int across) {
            if (currentRow < 0) newRow();
            int span = Math.max(1, across);
            JLabel lbl = window.addText(partName, label);
            GridBagConstraints c = new GridBagConstraints();
            c.gridx = currentCol;
            c.gridy = currentRow;
            c.gridwidth = span;
            c.anchor = GridBagConstraints.WEST;
            c.insets = new Insets(3, 4, 3, 8);
            panel.add(lbl, c);
            window.gridPositions.put(partName, new GbCellPosition(currentRow, currentCol, span));
            currentCol += span;
            return this;
        }

        public CellsBuilder field(String partName, String label) {
            return field(partName, label, 1);
        }

        public CellsBuilder field(String partName, String label, int across) {
            if (currentRow < 0) newRow();
            int span = Math.max(1, across);
            JLabel lbl = new JLabel(label);
            GridBagConstraints lc = new GridBagConstraints();
            lc.gridx = currentCol;
            lc.gridy = currentRow;
            lc.anchor = GridBagConstraints.WEST;
            lc.insets = new Insets(3, 4, 3, 6);
            panel.add(lbl, lc);

            int fieldCol = currentCol + 1;
            JTextField tf = window.addStandaloneField(partName, "");
            GridBagConstraints fc = new GridBagConstraints();
            fc.gridx = fieldCol;
            fc.gridy = currentRow;
            fc.gridwidth = span;
            fc.weightx = 1.0;
            fc.fill = GridBagConstraints.HORIZONTAL;
            fc.insets = new Insets(3, 0, 3, 10);
            panel.add(tf, fc);

            window.gridPositions.put(partName, new GbCellPosition(currentRow, fieldCol, span));
            currentCol = fieldCol + span;
            return this;
        }

        public JPanel build() {
            return panel;
        }
    }

    // ---- Table Builder ----

    public record TableColumnSpec(String fieldName, String label, String moneyCurrency) {
        public TableColumnSpec(String fieldName, String label) {
            this(fieldName, label, null);
        }
    }

    public JScrollPane addTable(
            String tableName,
            List<TableColumnSpec> columns,
            List<Map<String, Object>> rows,
            Runnable onChosen) {
        String[] headers = columns.stream().map(TableColumnSpec::label).toArray(String[]::new);
        DefaultTableModel model = new DefaultTableModel(headers, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        for (Map<String, Object> row : rows) {
            Object[] cells = new Object[columns.size()];
            for (int i = 0; i < columns.size(); i++) {
                cells[i] = GbUiRuntime.formatValue(row.get(columns.get(i).fieldName()));
            }
            model.addRow(cells);
        }
        JTable jtable = new JTable(model);
        jtable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        jtable.setRowHeight(24);
        jtable.putClientProperty("gb_emphasis", "none");

        TableBinding binding = new TableBinding(jtable, columns, onChosen);
        tables.put(tableName, binding);
        registerPart(tableName, jtable);

        jtable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && binding.onChosen != null && jtable.getSelectedRow() >= 0) {
                binding.onChosen.run();
            }
        });

        JScrollPane scroll = new JScrollPane(jtable);
        scroll.setPreferredSize(new Dimension(Math.max(width - 40, 320), 140));
        return scroll;
    }

    public void onTableChosen(String tableName, Runnable handler) {
        TableBinding tb = requireTable(tableName);
        tb.onChosen = handler;
    }

    public void select(String tableName, int rowIndex) {
        TableBinding tb = requireTable(tableName);
        if (rowIndex < 0 || rowIndex >= tb.table.getRowCount()) {
            throw new GbUiException("ui.select: row " + rowIndex + " out of range for `" + tableName + "`");
        }
        tb.table.setRowSelectionInterval(rowIndex, rowIndex);
    }

    public Integer selected(String tableName) {
        TableBinding tb = requireTable(tableName);
        int idx = tb.table.getSelectedRow();
        return idx < 0 ? null : idx;
    }

    public String cell(String tableName, int rowIndex, String fieldName) {
        TableBinding tb = requireTable(tableName);
        int col = tb.columnIndexByField(fieldName);
        Object val = tb.table.getValueAt(rowIndex, col);
        return val == null ? "" : val.toString();
    }

    public String heading(String tableName, String fieldName) {
        TableBinding tb = requireTable(tableName);
        int col = tb.columnIndexByField(fieldName);
        return tb.columns.get(col).label();
    }

    public String heading(String tableName, int colIndex) {
        TableBinding tb = requireTable(tableName);
        if (colIndex < 0 || colIndex >= tb.columns.size()) {
            throw new GbUiException("ui.heading: column " + colIndex + " out of range for `" + tableName + "`");
        }
        return tb.columns.get(colIndex).label();
    }

    // ---- Tabs Builder ----

    public JTabbedPane addTabs(String tabsName, Runnable onChanged) {
        JTabbedPane pane = new JTabbedPane();
        pane.putClientProperty("gb_emphasis", "none");
        TabsBinding binding = new TabsBinding(pane, onChanged);
        tabsMap.put(tabsName, binding);
        registerPart(tabsName, pane);
        pane.addChangeListener(e -> {
            if (!binding.suppressEvents && binding.onChanged != null) {
                binding.onChanged.run();
            }
        });
        return pane;
    }

    public void addTabPage(String tabsName, String caption, JComponent pageContent) {
        TabsBinding tb = requireTabs(tabsName);
        tb.suppressEvents = true;
        try {
            tb.pane.addTab(caption, pageContent);
        } finally {
            tb.suppressEvents = false;
        }
    }

    public void onTabsChanged(String tabsName, Runnable handler) {
        TabsBinding tb = requireTabs(tabsName);
        tb.onChanged = handler;
    }

    // ---- Generic Part Verbs (`read`, `write`, `set`, `subject`, `at`) ----

    public Object read(String partName) {
        JComponent comp = requirePart(partName);
        if (comp instanceof JTextField tf) return tf.getText();
        if (comp instanceof JTextArea ta) return ta.getText();
        if (comp instanceof JLabel lbl) return lbl.getText();
        if (comp instanceof JCheckBox cb) return cb.isSelected();
        if (comp instanceof JButton btn) return btn.getText();
        throw new GbUiException("ui.read: unsupported part `" + partName + "`");
    }

    public String readText(String partName) {
        return GbUiRuntime.formatValue(read(partName));
    }

    public Object read(String partName, String property) {
        JComponent comp = requirePart(partName);
        if ("emphasis".equals(property)) {
            Object val = comp.getClientProperty("gb_emphasis");
            return val == null ? "none" : val.toString();
        }
        if (comp instanceof JTabbedPane pane) {
            TabsBinding tb = tabsMap.get(partName);
            return switch (property) {
                case "count" -> pane.getTabCount();
                case "index" -> pane.getSelectedIndex();
                case "movable" -> tb != null && tb.movable;
                default -> throw new GbUiException("ui.read: unknown tabs property `" + property + "`");
            };
        }
        if (comp instanceof JButton btn && "text".equals(property)) {
            return btn.getText();
        }
        throw new GbUiException("ui.read: unknown property `" + property + "` on `" + partName + "`");
    }

    public void write(String partName, Object value) {
        JComponent comp = requirePart(partName);
        if (comp instanceof JTextField tf) {
            tf.setText(GbUiRuntime.formatValue(value));
            return;
        }
        if (comp instanceof JTextArea ta) {
            ta.setText(GbUiRuntime.formatValue(value));
            return;
        }
        if (comp instanceof JLabel lbl) {
            lbl.setText(GbUiRuntime.formatValue(value));
            return;
        }
        if (comp instanceof JCheckBox cb) {
            cb.setSelected(Boolean.TRUE.equals(value));
            return;
        }
        throw new GbUiException("ui.write: unsupported part `" + partName + "`");
    }

    public void set(String partName, String property, Object value) {
        JComponent comp = requirePart(partName);
        if ("emphasis".equals(property)) {
            applyEmphasis(comp, String.valueOf(value));
            return;
        }
        if (comp instanceof JTabbedPane pane) {
            TabsBinding tb = tabsMap.get(partName);
            switch (property) {
                case "movable" -> {
                    if (tb != null) tb.movable = Boolean.TRUE.equals(value);
                }
                case "index" -> {
                    int idx = ((Number) value).intValue();
                    pane.setSelectedIndex(idx);
                }
                default -> throw new GbUiException("ui.set: unknown tabs property `" + property + "`");
            }
            return;
        }
        throw new GbUiException("ui.set: unknown property `" + property + "` on `" + partName + "`");
    }

    /**
     * Folds all form widgets bound to `subjectName` into a fresh Map, preserving
     * money (`GbMoney`) and boolean (`Boolean`) types and leaving the caller's
     * original record untouched (gBASIC value semantics).
     */
    public Map<String, Object> subject(String subjectName) {
        List<FormFieldBinding> bindings = formBindings.get(subjectName);
        if (bindings == null) {
            throw new GbUiException("ui.subject: unknown subject `" + subjectName + "`");
        }
        Map<String, Object> orig = formOriginalSubjects.getOrDefault(subjectName, Map.of());
        Map<String, Object> folded = new LinkedHashMap<>(orig);
        for (FormFieldBinding b : bindings) {
            if (b.isCheck && b.component instanceof JCheckBox cb) {
                folded.put(b.fieldName, cb.isSelected());
            } else if (b.component instanceof JTextField tf) {
                String text = tf.getText();
                if (b.moneyCurrency != null) {
                    folded.put(b.fieldName, GbMoney.of(b.moneyCurrency, text));
                } else {
                    folded.put(b.fieldName, text);
                }
            }
        }
        return Collections.unmodifiableMap(folded);
    }

    public GbCellPosition at(String partName) {
        requirePart(partName);
        GbCellPosition pos = gridPositions.get(partName);
        if (pos == null) {
            throw new GbUiException(
                    "ui.at: `" + partName + "` is not in a `cells` in window `" + name + "`");
        }
        return pos;
    }

    // ---- Internal Helpers ----

    private void applyEmphasis(JComponent comp, String how) {
        if (!"none".equals(how) && !"outline".equals(how) && !"strong".equals(how)) {
            throw new GbUiException("`emphasis` is \"none\", \"outline\" or \"strong\"");
        }
        comp.putClientProperty("gb_emphasis", how);
        if ("outline".equals(how)) {
            comp.setForeground(ACCENT_OUTLINE);
            comp.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(ACCENT_OUTLINE, 2),
                    BorderFactory.createEmptyBorder(4, 8, 4, 8)));
        } else if ("strong".equals(how)) {
            comp.setOpaque(true);
            comp.setBackground(ACCENT_STRONG_BG);
            comp.setForeground(Color.WHITE);
            comp.setFont(comp.getFont().deriveFont(Font.BOLD));
            comp.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        } else {
            comp.setOpaque(false);
            comp.setForeground(null);
            comp.setBackground(null);
            comp.setBorder(null);
        }
    }

    private void registerPart(String partName, JComponent component) {
        parts.put(partName, component);
    }

    private JComponent requirePart(String partName) {
        JComponent comp = parts.get(partName);
        if (comp == null) {
            throw new GbUiException("unknown part `" + partName + "` in window `" + name + "`");
        }
        return comp;
    }

    private TableBinding requireTable(String tableName) {
        TableBinding tb = tables.get(tableName);
        if (tb == null) {
            throw new GbUiException("unknown table `" + tableName + "` in window `" + name + "`");
        }
        return tb;
    }

    private TabsBinding requireTabs(String tabsName) {
        TabsBinding tb = tabsMap.get(tabsName);
        if (tb == null) {
            throw new GbUiException("unknown tabs `" + tabsName + "` in window `" + name + "`");
        }
        return tb;
    }

    private record FormFieldBinding(
            String fieldName, JComponent component, String moneyCurrency, boolean isCheck) {
    }

    private static final class TableBinding {
        final JTable table;
        final List<TableColumnSpec> columns;
        Runnable onChosen;

        TableBinding(JTable table, List<TableColumnSpec> columns, Runnable onChosen) {
            this.table = table;
            this.columns = List.copyOf(columns);
            this.onChosen = onChosen;
        }

        int columnIndexByField(String fieldName) {
            for (int i = 0; i < columns.size(); i++) {
                if (columns.get(i).fieldName().equals(fieldName)) {
                    return i;
                }
            }
            throw new GbUiException("unknown column `" + fieldName + "`");
        }
    }

    private static final class TabsBinding {
        final JTabbedPane pane;
        Runnable onChanged;
        boolean movable;
        boolean suppressEvents;

        TabsBinding(JTabbedPane pane, Runnable onChanged) {
            this.pane = pane;
            this.onChanged = onChanged;
        }
    }
}
