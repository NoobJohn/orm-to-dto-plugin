package com.devtool.ormtodto;

import com.devtool.ormtodto.model.ModelField;
import com.devtool.ormtodto.model.ModelInfo;
import com.intellij.ui.components.JBLabel;
import com.intellij.ui.components.JBScrollPane;
import com.intellij.ui.components.JBTextField;
import com.intellij.util.ui.JBUI;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.util.List;

public class DtoDialog extends JDialog {

    public static class Result {
        public String dtoClassName;
        public boolean toClipboard;
        public String targetDirectory;
        public String fileName;
    }

    private final ModelInfo model;
    private final JBTextField classNameField;
    private final JRadioButton clipboardRadio;
    private final JRadioButton fileRadio;
    private final JBTextField dirField;
    private final JBTextField fileNameField;
    private final FieldTableModel tableModel;
    private boolean confirmed = false;

    private static final class FieldTableModel extends AbstractTableModel {
        private final String[] cols = {"包含", "字段名", "类型", "注释（可编辑）", "Optional"};
        private final List<ModelField> fields;

        FieldTableModel(List<ModelField> fields) { this.fields = fields; }

        public int getRowCount() { return fields.size(); }
        public int getColumnCount() { return cols.length; }
        public String getColumnName(int c) { return cols[c]; }
        public Class<?> getColumnClass(int c) {
            return (c == 0 || c == 4) ? Boolean.class : String.class;
        }
        public Object getValueAt(int r, int c) {
            ModelField f = fields.get(r);
            return switch (c) {
                case 0 -> f.included;
                case 1 -> f.name;
                case 2 -> f.dtoType();
                case 3 -> f.comment == null ? "" : f.comment;
                case 4 -> f.optional;
                default -> "";
            };
        }
        public void setValueAt(Object v, int r, int c) {
            ModelField f = fields.get(r);
            switch (c) {
                case 0 -> f.included = Boolean.TRUE.equals(v);
                case 3 -> f.comment = v == null ? "" : v.toString();
                case 4 -> f.optional = Boolean.TRUE.equals(v);
                default -> { return; }
            }
            fireTableCellUpdated(r, c);
        }
        public boolean isCellEditable(int r, int c) { return c == 0 || c == 3 || c == 4; }
    }

    public DtoDialog(Component parent, ModelInfo model, String suggestedName, String initialDir) {
        super(parent != null ? SwingUtilities.getWindowAncestor(parent) : null,
                "生成 Pydantic DTO", ModalityType.APPLICATION_MODAL);
        this.model = model;
        setSize(880, 640);

        setTitle("生成 Pydantic DTO  —  " + model.dialect.getDisplayName());
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout(0, 0));
        ((JComponent) getContentPane()).setBorder(JBUI.Borders.empty(14, 16, 12, 16));

        JPanel top = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = JBUI.insets(0, 0, 10, 10);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        top.add(new JBLabel("DTO 类名:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        classNameField = new JBTextField(suggestedName);
        top.add(classNameField, gbc);
        add(top, BorderLayout.NORTH);

        tableModel = new FieldTableModel(model.fields);
        JTable table = new JTable(tableModel);
        table.setRowHeight(JBUI.scale(30));
        table.setShowGrid(true);
        table.setGridColor(UIManager.getColor("Table.gridColor"));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(0).setPreferredWidth(JBUI.scale(58));
        table.getColumnModel().getColumn(0).setMaxWidth(JBUI.scale(70));
        table.getColumnModel().getColumn(1).setPreferredWidth(JBUI.scale(150));
        table.getColumnModel().getColumn(2).setPreferredWidth(JBUI.scale(90));
        table.getColumnModel().getColumn(3).setPreferredWidth(JBUI.scale(360));
        table.getColumnModel().getColumn(4).setPreferredWidth(JBUI.scale(90));
        table.getColumnModel().getColumn(4).setMaxWidth(JBUI.scale(100));

        JBScrollPane tableScroll = new JBScrollPane(table);
        tableScroll.setBorder(JBUI.Borders.empty());

        JPanel fieldPanel = new JPanel(new BorderLayout(0, 8));
        fieldPanel.setBorder(BorderFactory.createTitledBorder("字段（勾选=包含；注释可双击编辑；Optional=是否可选）"));

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        toolbar.add(new JBLabel("批量:"));
        toolbar.add(makeButton("全选", e -> setAll(true)));
        toolbar.add(makeButton("全不选", e -> setAll(false)));
        toolbar.add(makeButton("反选", e -> invert()));
        fieldPanel.add(toolbar, BorderLayout.NORTH);
        fieldPanel.add(tableScroll, BorderLayout.CENTER);
        add(fieldPanel, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new GridBagLayout());
        bottom.setBorder(BorderFactory.createTitledBorder("输出方式"));
        GridBagConstraints bg = new GridBagConstraints();
        bg.insets = JBUI.insets(5, 8, 5, 8);
        bg.anchor = GridBagConstraints.WEST;
        bg.fill = GridBagConstraints.HORIZONTAL;

        clipboardRadio = new JRadioButton("复制到剪贴板", true);
        fileRadio = new JRadioButton("保存到目标目录");
        ButtonGroup group = new ButtonGroup();
        group.add(clipboardRadio);
        group.add(fileRadio);

        bg.gridx = 0; bg.gridy = 0; bg.weightx = 0;
        bottom.add(clipboardRadio, bg);
        bg.gridx = 1; bg.gridy = 0; bg.weightx = 1;
        bottom.add(fileRadio, bg);

        JPanel dirPanel = new JPanel(new GridBagLayout());
        GridBagConstraints dg = new GridBagConstraints();
        dg.insets = JBUI.insets(5, 8, 5, 8);
        dg.anchor = GridBagConstraints.WEST;
        dg.fill = GridBagConstraints.HORIZONTAL;

        dg.gridx = 0; dg.gridy = 0; dg.weightx = 0;
        dirPanel.add(new JBLabel("目录:"), dg);
        dg.gridx = 1; dg.gridy = 0; dg.weightx = 1;
        dirField = new JBTextField(initialDir == null ? "" : initialDir);
        dirPanel.add(dirField, dg);
        JButton browse = makeButton("选择...", e -> chooseDirectory());
        dg.gridx = 2; dg.gridy = 0; dg.weightx = 0;
        dirPanel.add(browse, dg);

        dg.gridx = 0; dg.gridy = 1; dg.weightx = 0;
        dirPanel.add(new JBLabel("文件名:"), dg);
        dg.gridx = 1; dg.gridy = 1; dg.weightx = 1;
        fileNameField = new JBTextField(suggestedName + ".py");
        dirPanel.add(fileNameField, dg);

        bg.gridx = 0; bg.gridy = 1; bg.weightx = 1; bg.gridwidth = 2;
        bottom.add(dirPanel, bg);

        java.awt.event.ActionListener toggle = e -> {
            dirPanel.setVisible(fileRadio.isSelected());
            bottom.revalidate();
            bottom.repaint();
        };
        clipboardRadio.addActionListener(toggle);
        fileRadio.addActionListener(toggle);
        dirPanel.setVisible(fileRadio.isSelected());

        JButton ok = new JButton("生成");
        JButton cancel = new JButton("取消");
        ok.addActionListener(e -> { confirmed = true; dispose(); });
        cancel.addActionListener(e -> dispose());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setBorder(JBUI.Borders.emptyTop(10));
        buttons.add(ok);
        buttons.add(cancel);

        JPanel south = new JPanel(new BorderLayout(0, 0));
        south.add(bottom, BorderLayout.CENTER);
        south.add(buttons, BorderLayout.SOUTH);
        add(south, BorderLayout.SOUTH);

        getRootPane().setDefaultButton(ok);
    }

    private JButton makeButton(String text, java.awt.event.ActionListener l) {
        JButton b = new JButton(text);
        b.addActionListener(l);
        return b;
    }

    private void setAll(boolean value) {
        for (int i = 0; i < model.fields.size(); i++) tableModel.setValueAt(value, i, 0);
    }

    private void invert() {
        for (int i = 0; i < model.fields.size(); i++) {
            boolean cur = Boolean.TRUE.equals(tableModel.getValueAt(i, 0));
            tableModel.setValueAt(!cur, i, 0);
        }
    }

    private void chooseDirectory() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        String current = dirField.getText().trim();
        if (!current.isEmpty()) {
            java.io.File dir = new java.io.File(current);
            if (dir.isDirectory()) chooser.setCurrentDirectory(dir);
        }
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            dirField.setText(chooser.getSelectedFile().getAbsolutePath());
        }
    }

    public Result showDialog() {
        setVisible(true);
        if (!confirmed) return null;
        Result r = new Result();
        r.dtoClassName = classNameField.getText().trim();
        r.toClipboard = clipboardRadio.isSelected();
        r.targetDirectory = dirField.getText().trim();
        r.fileName = fileNameField.getText().trim();
        return r;
    }
}
