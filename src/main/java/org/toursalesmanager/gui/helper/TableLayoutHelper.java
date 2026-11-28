package org.toursalesmanager.gui.helper;

import org.toursalesmanager.bus.PaymentBUS;

import javax.swing.*;
import javax.swing.event.TableModelListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import javax.swing.table.TableColumnModel;
import javax.swing.table.TableModel;
import java.awt.*;
import java.awt.event.HierarchyBoundsAdapter;
import java.awt.event.HierarchyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.util.Set;

/**
 * Tự chia độ rộng cột theo nội dung thay vì chia đều:
 * cột ngắn (mã, số lượng, ngày) chỉ rộng vừa đủ, phần trống còn lại dành cho cột nhiều chữ (tên, địa chỉ, ghi chú).
 * Nếu bảng không đủ chỗ thì giữ độ rộng tối thiểu và hiện thanh cuộn ngang; ô bị cắt chữ có tooltip hiện đầy đủ.
 * Chỉ cần gọi {@link #autoFit(JTable)} một lần, bảng sẽ tự căn lại khi dữ liệu, model hoặc kích thước khung thay đổi.
 */
public final class TableLayoutHelper {
    private static final String INSTALLED = "TableLayoutHelper.installed";
    private static final String PENDING = "TableLayoutHelper.pending";
    private static final String MONEY_COLUMNS = "TableLayoutHelper.moneyColumns";
    private static final MoneyRenderer MONEY_RENDERER = new MoneyRenderer();

    private static final int CELL_PADDING = 18;   // khoảng đệm hai bên chữ
    private static final int MIN_WIDTH = 48;
    private static final int MAX_WIDTH = 380;     // cột chữ rất dài sẽ bị cắt và xem đầy đủ qua tooltip
    private static final int COMPACT_WIDTH = 130; // cột hẹp hơn mức này không được giãn thêm
    private static final int SAMPLE_ROWS = 500;   // giới hạn số dòng đo để bảng lớn không bị chậm
    private static final int SHRINK_FLOOR = 150;  // khi thiếu chỗ, cột chữ được thu hẹp tới mức này

    private TableLayoutHelper() {
    }

    /**
     * Hiển thị các cột tiền (tìm theo tên tiêu đề) dạng "5.780.000 đ", canh phải, đồng thời bật {@link #autoFit}.
     * Chỉ đổi cách hiển thị: giá trị trong model vẫn là số nên tìm kiếm, sắp xếp, xuất Excel không bị ảnh hưởng.
     */
    public static void moneyColumns(JTable table, String... headers) {
        table.putClientProperty(MONEY_COLUMNS, Set.of(headers));
        autoFit(table);
    }

    public static void autoFit(JTable table) {
        if (Boolean.TRUE.equals(table.getClientProperty(INSTALLED))) {
            schedule(table);
            return;
        }
        table.putClientProperty(INSTALLED, Boolean.TRUE);

        int minRowHeight = table.getFontMetrics(table.getFont()).getHeight() + 10;
        if (table.getRowHeight() < minRowHeight) {
            table.setRowHeight(minRowHeight);
        }

        TableModelListener modelListener = e -> schedule(table);
        table.getModel().addTableModelListener(modelListener);
        table.addPropertyChangeListener("model", e -> {
            if (e.getOldValue() instanceof TableModel oldModel) {
                oldModel.removeTableModelListener(modelListener);
            }
            if (e.getNewValue() instanceof TableModel newModel) {
                newModel.addTableModelListener(modelListener);
            }
            schedule(table);
        });

        // Khung chứa bảng đổi kích thước (phóng to cửa sổ, đổi trang) thì chia lại
        table.addHierarchyBoundsListener(new HierarchyBoundsAdapter() {
            @Override
            public void ancestorResized(HierarchyEvent e) {
                schedule(table);
            }
        });

        installTruncatedTooltip(table);
        schedule(table);
    }

    // Gộp nhiều sự kiện liên tiếp (vd. addRow trong vòng lặp) thành một lần tính lại
    private static void schedule(JTable table) {
        if (Boolean.TRUE.equals(table.getClientProperty(PENDING))) {
            return;
        }
        table.putClientProperty(PENDING, Boolean.TRUE);
        SwingUtilities.invokeLater(() -> {
            table.putClientProperty(PENDING, Boolean.FALSE);
            fit(table);
        });
    }

    private static void fit(JTable table) {
        TableColumnModel columns = table.getColumnModel();
        int count = columns.getColumnCount();
        if (count == 0) {
            return;
        }
        // Cột được tạo lại khi đổi model, nên gắn lại renderer tiền mỗi lần trước khi đo
        applyMoneyRenderer(table);

        int[] widths = new int[count];
        int total = 0;
        for (int c = 0; c < count; c++) {
            TableColumn column = columns.getColumn(c);
            int width = clamp(contentWidth(table, column, c) + CELL_PADDING, column);
            widths[c] = width;
            total += width;
        }

        int available = availableWidth(table);
        if (available > 0 && total > available) {
            // Thiếu chỗ: thu hẹp các cột nhiều chữ trước (ô bị cắt vẫn xem được qua tooltip)
            total = shrinkFlexible(columns, widths, total, available);
        }
        if (available <= 0 || total > available) {
            // Vẫn không đủ chỗ: giữ độ rộng tối thiểu, cho cuộn ngang
            table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
            for (int c = 0; c < count; c++) {
                columns.getColumn(c).setPreferredWidth(widths[c]);
            }
            return;
        }

        // Dư chỗ: chỉ giãn các cột nhiều chữ, theo tỉ lệ độ rộng nội dung
        int flexibleTotal = 0;
        for (int c = 0; c < count; c++) {
            if (isFlexible(columns.getColumn(c), widths[c])) {
                flexibleTotal += widths[c];
            }
        }
        boolean allFlexible = flexibleTotal == 0;
        if (allFlexible) {
            flexibleTotal = total;
        }

        int extra = available - total;
        int lastFlexible = -1;
        int given = 0;
        for (int c = 0; c < count; c++) {
            TableColumn column = columns.getColumn(c);
            if (!allFlexible && !isFlexible(column, widths[c])) {
                continue;
            }
            int add = (int) ((long) extra * widths[c] / flexibleTotal);
            int max = column.getMaxWidth();
            if (widths[c] + add > max) {
                add = Math.max(0, max - widths[c]);
            }
            widths[c] += add;
            given += add;
            lastFlexible = c;
        }
        if (lastFlexible >= 0) {
            // phần dư do làm tròn
            widths[lastFlexible] += extra - given;
        }

        table.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        for (int c = 0; c < count; c++) {
            columns.getColumn(c).setPreferredWidth(widths[c]);
        }
        table.doLayout();
    }

    // Giảm các cột rộng hơn SHRINK_FLOOR theo tỉ lệ, không cột nào nhỏ hơn SHRINK_FLOOR; trả về tổng mới
    private static int shrinkFlexible(TableColumnModel columns, int[] widths, int total, int available) {
        int shrinkable = 0;
        for (int c = 0; c < widths.length; c++) {
            shrinkable += Math.max(0, widths[c] - Math.max(SHRINK_FLOOR, columns.getColumn(c).getMinWidth()));
        }
        if (shrinkable == 0) {
            return total;
        }
        int needed = Math.min(total - available, shrinkable);
        int taken = 0;
        for (int c = 0; c < widths.length; c++) {
            int room = Math.max(0, widths[c] - Math.max(SHRINK_FLOOR, columns.getColumn(c).getMinWidth()));
            int cut = (int) Math.ceil((double) needed * room / shrinkable);
            cut = Math.min(cut, Math.min(room, needed - taken));
            widths[c] -= cut;
            taken += cut;
        }
        return total - taken;
    }

    private static boolean isFlexible(TableColumn column, int width) {
        return width > COMPACT_WIDTH && column.getMaxWidth() > width;
    }

    private static int clamp(int width, TableColumn column) {
        int min = Math.max(MIN_WIDTH, column.getMinWidth());
        int max = Math.min(MAX_WIDTH, column.getMaxWidth());
        return Math.max(min, Math.min(width, max));
    }

    private static int contentWidth(JTable table, TableColumn column, int viewColumn) {
        int width = 0;

        JTableHeader header = table.getTableHeader();
        if (header != null) {
            TableCellRenderer headerRenderer = column.getHeaderRenderer() != null
                    ? column.getHeaderRenderer()
                    : header.getDefaultRenderer();
            Component comp = headerRenderer.getTableCellRendererComponent(
                    table, column.getHeaderValue(), false, false, -1, viewColumn);
            width = comp.getPreferredSize().width;
        }

        int rows = Math.min(table.getRowCount(), SAMPLE_ROWS);
        for (int r = 0; r < rows; r++) {
            Component comp = table.prepareRenderer(table.getCellRenderer(r, viewColumn), r, viewColumn);
            width = Math.max(width, comp.getPreferredSize().width);
        }
        return width;
    }

    private static int availableWidth(JTable table) {
        Container parent = table.getParent();
        if (parent instanceof JViewport viewport) {
            return viewport.getExtentSize().width;
        }
        return table.getWidth();
    }

    private static void applyMoneyRenderer(JTable table) {
        if (!(table.getClientProperty(MONEY_COLUMNS) instanceof Set<?> headers)) {
            return;
        }
        TableColumnModel columns = table.getColumnModel();
        for (int c = 0; c < columns.getColumnCount(); c++) {
            TableColumn column = columns.getColumn(c);
            Object header = column.getHeaderValue();
            if (header != null && headers.contains(header.toString().trim()) && column.getCellRenderer() != MONEY_RENDERER) {
                column.setCellRenderer(MONEY_RENDERER);
            }
        }
    }

    // Số (BigDecimal, Long, "5780000"...) → "5.780.000 đ"; chuỗi đã định dạng sẵn thì giữ nguyên, chỉ canh phải
    private static final class MoneyRenderer extends DefaultTableCellRenderer {
        MoneyRenderer() {
            setHorizontalAlignment(SwingConstants.RIGHT);
        }

        @Override
        protected void setValue(Object value) {
            BigDecimal amount = toAmount(value);
            setText(amount != null ? PaymentBUS.money(amount) : value == null ? "" : value.toString());
        }

        private static BigDecimal toAmount(Object value) {
            if (value instanceof BigDecimal decimal) {
                return decimal;
            }
            if (value instanceof Number number) {
                return new BigDecimal(number.toString());
            }
            if (value instanceof String text && text.trim().matches("-?\\d+(\\.\\d+)?")) {
                return new BigDecimal(text.trim());
            }
            return null;
        }
    }

    // Hiện tooltip chứa nội dung đầy đủ khi ô bị cắt chữ ("...")
    private static void installTruncatedTooltip(JTable table) {
        table.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                int col = table.columnAtPoint(e.getPoint());
                String tip = null;
                if (row >= 0 && col >= 0) {
                    Component comp = table.prepareRenderer(table.getCellRenderer(row, col), row, col);
                    Object value = table.getValueAt(row, col);
                    if (value != null && comp.getPreferredSize().width > table.getCellRect(row, col, false).width) {
                        tip = value.toString();
                    }
                }
                table.setToolTipText(tip);
            }
        });
    }
}
