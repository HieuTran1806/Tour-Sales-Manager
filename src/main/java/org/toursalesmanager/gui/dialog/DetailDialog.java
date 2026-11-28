package org.toursalesmanager.gui.dialog;

import org.toursalesmanager.gui.component.ButtonFactory;
import org.toursalesmanager.gui.helper.UIColors;
import org.toursalesmanager.gui.helper.UIFontHelper;
import org.toursalesmanager.gui.helper.WindowHelper;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Khung chung cho các dialog "Xem chi tiết" (cùng kiểu với xem chi tiết tour):
 * các nhóm thông tin, mỗi dòng gồm nhãn + ô chỉ đọc, nút Thoát ở dưới.
 * Gọi {@link #nextColumn()} để chia nội dung thành nhiều cột, tránh dialog quá cao trên màn hình nhỏ.
 */
public class DetailDialog extends JDialog {
    private static final int MIN_HEIGHT = 400;

    private final List<JPanel> columns = new ArrayList<>();
    private JComponent footer;
    private JPanel form;
    private int row;

    protected DetailDialog(Component parent, String title) {
        super(WindowHelper.getParentFrame(parent), title, true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());
        nextColumn();
    }

    // Các nhóm thông tin tiếp theo nằm ở cột mới bên phải
    protected void nextColumn() {
        form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(6, 16, 10, 16));
        columns.add(form);
        row = 0;
    }

    // Tiêu đề một nhóm thông tin
    protected void section(String title) {
        JLabel label = new JLabel(title);
        label.setFont(UIFontHelper.SECTION_TITLE);
        label.setForeground(UIColors.BUTTON);

        GridBagConstraints gbc = constraints(0);
        gbc.gridwidth = 2;
        gbc.insets = new Insets(row == 0 ? 6 : 16, 0, 4, 0);
        form.add(label, gbc);

        row++;
        gbc = constraints(0);
        gbc.gridwidth = 2;
        gbc.insets = new Insets(0, 0, 4, 0);
        form.add(new JSeparator(), gbc);
        row++;
    }

    protected void field(String label, Object value) {
        GridBagConstraints gbc = constraints(0);
        form.add(new JLabel(label + ":"), gbc);

        JTextField text = new JTextField(value == null ? "" : value.toString(), 22);
        text.setEditable(false);
        text.setCaretPosition(0);
        gbc = constraints(1);
        gbc.weightx = 1;
        form.add(text, gbc);
        row++;
    }

    // Thành phần chiếm cả chiều ngang của cột (vd. bảng lịch sử thanh toán)
    protected void block(JComponent component) {
        GridBagConstraints gbc = constraints(0);
        gbc.gridwidth = 2;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.BOTH;
        form.add(component, gbc);
        row++;
    }

    // Phần trải hết chiều ngang dialog, nằm dưới các cột (vd. bảng lịch sử giao dịch)
    protected void footer(String title, JComponent component) {
        JPanel panel = new JPanel(new BorderLayout(0, 4));
        panel.setBorder(BorderFactory.createEmptyBorder(4, 16, 4, 16));
        JLabel label = new JLabel(title);
        label.setFont(UIFontHelper.SECTION_TITLE);
        label.setForeground(UIColors.BUTTON);
        panel.add(label, BorderLayout.NORTH);
        panel.add(component, BorderLayout.CENTER);
        footer = panel;
    }

    // Thêm nút Thoát, tính kích thước và hiển thị (dialog modal)
    protected void showDialog() {
        JPanel columnsPanel = new JPanel(new GridLayout(1, columns.size(), 8, 0));
        JPanel body = new JPanel(new BorderLayout());
        body.add(columnsPanel, BorderLayout.CENTER);
        if (footer != null) {
            body.add(footer, BorderLayout.SOUTH);
        }
        for (JPanel column : columns) {
            // Đẩy nội dung lên trên khi cột này ngắn hơn cột bên cạnh
            GridBagConstraints filler = new GridBagConstraints();
            // số thành phần luôn >= số dòng đã dùng, nên đây là dòng trống ngay sau nội dung
            filler.gridy = column.getComponentCount();
            filler.weighty = 1;
            column.add(Box.createGlue(), filler);
            columnsPanel.add(column);
        }

        JScrollPane scroll = new JScrollPane(body);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);

        JPanel south = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        south.add(ButtonFactory.create("Thoát", UIColors.CANCEL, e -> dispose()));
        add(south, BorderLayout.SOUTH);

        pack();
        Dimension size = getSize();
        // Vừa nội dung nhưng không vượt quá màn hình; nội dung dài hơn thì cuộn
        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int maxHeight = Math.max(MIN_HEIGHT, screen.height - 40);
        setSize(Math.min(Math.max(size.width + 20, 480), screen.width - 40), Math.min(size.height, maxHeight));
        WindowHelper.centerOnParent(this);
        setVisible(true);
    }

    private GridBagConstraints constraints(int column) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = column;
        gbc.gridy = row;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.insets = new Insets(3, column == 0 ? 0 : 10, 3, 0);
        return gbc;
    }
}
