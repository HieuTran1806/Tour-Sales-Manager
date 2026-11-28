package org.toursalesmanager.gui.panel;

import org.toursalesmanager.gui.helper.TableLayoutHelper;

import org.toursalesmanager.bus.PaymentBUS;
import org.toursalesmanager.dao.PaymentDAO;
import org.toursalesmanager.dto.PaymentDTO;
import org.toursalesmanager.enums.Permission;
import org.toursalesmanager.enums.PaymentStatus;
import org.toursalesmanager.enums.Role;
import org.toursalesmanager.gui.component.ButtonFactory;
import org.toursalesmanager.gui.dialog.PaymentDetailDialog;
import org.toursalesmanager.gui.helper.BookingLookup;
import org.toursalesmanager.gui.helper.TableSelectionHelper;
import org.toursalesmanager.gui.helper.UIColors;
import org.toursalesmanager.login.SessionManager;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Danh sách giao dịch thanh toán. Khách hàng chỉ xem giao dịch của mình;
 * nhân viên có quyền MANAGE_PAYMENT đối soát (xác nhận / từ chối) giao dịch.
 */
public class PaymentPanel extends JPanel {
    // Chỉ số cột trong model (không đổi khi ẩn cột khách hàng)
    private static final int COL_ID = 0, COL_BOOKING = 1, COL_CUSTOMER = 2, COL_METHOD = 3,
            COL_AMOUNT = 4, COL_STATUS = 5, COL_CREATED = 6, COL_EXPIRES = 7;
    private static final String ALL = "Tất cả";

    private final PaymentBUS paymentBUS = new PaymentBUS();
    private final boolean canManage = SessionManager.hasPermission(Permission.MANAGE_PAYMENT);

    private DefaultTableModel tableModel;
    private TableRowSorter<DefaultTableModel> rowSorter;
    private JTable table;
    private JTextField txtSearch;
    private JComboBox<Object> cmbStatus;
    private JButton btnConfirm, btnReject, btnDetail;
    private List<PaymentDTO> payments = new ArrayList<>();
    // Từ khóa "tìm tất cả" gồm cả các trường chỉ có trong dialog chi tiết
    private final Map<Integer, String> searchText = new HashMap<>();
    private BookingLookup lookup;

    public PaymentPanel() {
        setLayout(new BorderLayout());
        add(buildNorth(), BorderLayout.NORTH);
        add(buildTable(), BorderLayout.CENTER);
        add(buildSouth(), BorderLayout.SOUTH);

        TableSelectionHelper.bindButtons(table, () -> canManage && selectedPayment() != null
                && selectedPayment().getStatus().isOpen(), btnConfirm, btnReject);
        TableSelectionHelper.bindButtons(table, btnDetail);

        loadData();
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                loadData();
            }
        });
    }

    private JPanel buildNorth() {
        JPanel north = new JPanel(new BorderLayout());
        JLabel title = new JLabel(SessionManager.hasRole(Role.CUSTOMER) ? "THANH TOÁN CỦA TÔI" : "QUẢN LÝ THANH TOÁN",
                JLabel.CENTER);
        title.setFont(new Font("Arial", Font.BOLD, 18));
        north.add(title, BorderLayout.NORTH);

        JPanel search = new JPanel(new GridBagLayout());
        search.setBackground(Color.WHITE);
        TitledBorder border = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(Color.CYAN, 2), " TÌM KIẾM GIAO DỊCH ");
        border.setTitleFont(new Font("Arial", Font.BOLD, 14));
        border.setTitleColor(new Color(0, 102, 204));
        search.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createEmptyBorder(20, 10, 20, 10), border));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0;
        search.add(new JLabel("Trạng thái:"), gbc);

        List<Object> statuses = new ArrayList<>();
        statuses.add(ALL);
        statuses.addAll(List.of(PaymentStatus.values()));
        cmbStatus = new JComboBox<>(statuses.toArray());
        // Nhân viên đối soát thường cần xem các giao dịch đang chờ trước
        if (canManage) {
            cmbStatus.setSelectedItem(PaymentStatus.PENDING_VERIFICATION);
        }
        cmbStatus.addActionListener(e -> applyFilter());
        gbc.gridx = 1;
        search.add(cmbStatus, gbc);

        gbc.gridx = 2;
        search.add(new JLabel("Từ khóa:"), gbc);
        txtSearch = new JTextField(15);
        txtSearch.addCaretListener(e -> applyFilter());
        gbc.gridx = 3;
        gbc.weightx = 1;
        search.add(txtSearch, gbc);

        north.add(search, BorderLayout.CENTER);
        return north;
    }

    private JScrollPane buildTable() {
        // Thực nhận, nội dung CK, mã GD ngân hàng, các mốc thời gian xử lý, ghi chú... xem ở "Xem chi tiết"
        String[] columns = {"Mã GD", "Mã phiếu", "Khách hàng", "Phương thức", "Số tiền", "Trạng thái", "Tạo lúc", "Hạn thanh toán"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            // Kiểu thật của cột để sắp xếp đúng theo số / thời gian thay vì theo chữ
            @Override
            public Class<?> getColumnClass(int column) {
                return switch (column) {
                    case COL_ID -> Integer.class;
                    case COL_AMOUNT -> BigDecimal.class;
                    case COL_CREATED, COL_EXPIRES -> LocalDateTime.class;
                    default -> Object.class;
                };
            }
        };
        table = new JTable(tableModel);
        TableLayoutHelper.moneyColumns(table, "Số tiền");
        table.setDefaultRenderer(LocalDateTime.class, new DefaultTableCellRenderer() {
            @Override
            protected void setValue(Object value) {
                setText(value instanceof LocalDateTime time ? format(time) : "");
            }
        });
        rowSorter = new TableRowSorter<>(tableModel);
        table.setRowSorter(rowSorter);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        // Khách hàng chỉ xem giao dịch của mình nên không cần cột khách hàng
        if (SessionManager.hasRole(Role.CUSTOMER)) {
            table.removeColumn(table.getColumnModel().getColumn(COL_CUSTOMER));
        }
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() != -1) {
                    openDetail();
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        return scrollPane;
    }

    private JPanel buildSouth() {
        JPanel south = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
        btnConfirm = ButtonFactory.create("Xác nhận đã nhận tiền", UIColors.SAVE, e -> confirmSelected());
        btnReject = ButtonFactory.create("Từ chối", UIColors.DELETE, e -> rejectSelected());
        btnDetail = ButtonFactory.create("Xem chi tiết", UIColors.VIEW, e -> openDetail());
        btnConfirm.setVisible(canManage);
        btnReject.setVisible(canManage);
        south.add(btnDetail);
        south.add(btnConfirm);
        south.add(btnReject);
        south.add(ButtonFactory.create("Làm mới", UIColors.REFRESH, e -> loadData()));
        return south;
    }

    private void loadData() {
        try {
            payments = paymentBUS.getVisiblePayments();
        } catch (RuntimeException e) {
            payments = new ArrayList<>();
            JOptionPane.showMessageDialog(this, e.getMessage(), "Không tải được thanh toán", JOptionPane.ERROR_MESSAGE);
        }
        tableModel.setRowCount(0);
        searchText.clear();
        lookup = new BookingLookup();
        for (PaymentDTO p : payments) {
            String customerName = lookup.customerName(p.getIdCustomer());
            tableModel.addRow(new Object[]{
                    p.getIdPayment(),
                    PaymentBUS.bookingCode(p.getIdTourBooking()),
                    customerName,
                    p.getMethod(),
                    p.getAmount(),
                    p.getStatus(),
                    p.getCreatedAt(),
                    p.getExpiresAt()
            });
            searchText.put(p.getIdPayment(), String.join(" ",
                    String.valueOf(p.getIdPayment()), PaymentBUS.bookingCode(p.getIdTourBooking()), customerName,
                    String.valueOf(p.getIdCustomer()), String.valueOf(p.getMethod()), String.valueOf(p.getStatus()),
                    String.valueOf(p.getTransferContent()), String.valueOf(p.getTransactionRef()),
                    String.valueOf(p.getConfirmedBy()), String.valueOf(p.getNote())).toLowerCase());
        }
        applyFilter();
    }

    private void openDetail() {
        PaymentDTO payment = selectedPayment();
        if (payment == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn giao dịch cần xem");
            return;
        }
        PaymentDetailDialog.open(this, payment, lookup);
    }

    private void applyFilter() {
        String keyword = txtSearch.getText().trim().toLowerCase();
        Object status = cmbStatus.getSelectedItem();
        rowSorter.setRowFilter(new RowFilter<>() {
            @Override
            public boolean include(Entry<? extends DefaultTableModel, ? extends Integer> entry) {
                if (status instanceof PaymentStatus && entry.getValue(COL_STATUS) != status) {
                    return false;
                }
                return keyword.isEmpty()
                        || searchText.getOrDefault((Integer) entry.getValue(COL_ID), "").contains(keyword);
            }
        });
    }

    private PaymentDTO selectedPayment() {
        int modelRow = TableSelectionHelper.getSelectedModelRow(table);
        if (modelRow < 0) {
            return null;
        }
        int id = (Integer) tableModel.getValueAt(modelRow, COL_ID);
        return payments.stream().filter(p -> p.getIdPayment() == id).findFirst().orElse(null);
    }

    // Bước 10: nhân viên kiểm tra giao dịch, nhập số tiền thực nhận rồi xác nhận
    private void confirmSelected() {
        PaymentDTO payment = selectedPayment();
        if (payment == null) {
            return;
        }

        JTextField txtReceived = new JTextField(payment.getAmount().toPlainString(), 15);
        JTextField txtNote = new JTextField(20);
        JPanel form = new JPanel(new GridLayout(0, 1, 4, 4));
        form.add(new JLabel("Giao dịch #" + payment.getIdPayment() + " — phiếu "
                + PaymentBUS.bookingCode(payment.getIdTourBooking()) + " — " + payment.getMethod()));
        if (payment.getTransferContent() != null) {
            form.add(new JLabel("Nội dung CK: " + payment.getTransferContent()
                    + (payment.getTransactionRef() == null ? "" : "   |   Mã GD ngân hàng: " + payment.getTransactionRef())));
        }
        form.add(new JLabel("Số tiền cần thanh toán: " + PaymentBUS.money(payment.getAmount())));
        form.add(new JLabel("Số tiền thực nhận (đ):"));
        form.add(txtReceived);
        form.add(new JLabel("Ghi chú:"));
        form.add(txtNote);

        if (JOptionPane.showConfirmDialog(this, form, "Xác nhận thanh toán",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }

        BigDecimal received;
        try {
            received = new BigDecimal(txtReceived.getText().trim().replace(",", "").replace(".", ""));
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Số tiền thực nhận phải là số", "Lỗi nhập liệu", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (received.compareTo(payment.getAmount()) != 0) {
            int answer = JOptionPane.showConfirmDialog(this,
                    "Số tiền thực nhận (" + PaymentBUS.money(received) + ") khác số tiền cần thanh toán ("
                            + PaymentBUS.money(payment.getAmount()) + ").\n"
                            + "Giao dịch sẽ bị TỪ CHỐI và phiếu không được đánh dấu đã thanh toán. Tiếp tục?",
                    "Sai số tiền", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (answer != JOptionPane.YES_OPTION) {
                return;
            }
        }

        try {
            PaymentDAO.ConfirmOutcome outcome = paymentBUS.confirmPayment(payment.getIdPayment(), received, txtNote.getText());
            String message = switch (outcome) {
                case FULLY_PAID -> "Đã xác nhận thanh toán. Phiếu đã được thanh toán đủ và chuyển sang \"Đã xác nhận\".";
                case CONFIRMED -> "Đã xác nhận thanh toán.";
                case AMOUNT_MISMATCH -> "Giao dịch bị từ chối do sai số tiền. Vui lòng liên hệ khách hàng.";
            };
            JOptionPane.showMessageDialog(this, message + "\nKhách hàng sẽ nhận email thông báo (nếu có email).");
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Không thể xác nhận", JOptionPane.ERROR_MESSAGE);
        }
        loadData();
    }

    private void rejectSelected() {
        PaymentDTO payment = selectedPayment();
        if (payment == null) {
            return;
        }
        String reason = JOptionPane.showInputDialog(this,
                "Lý do từ chối giao dịch #" + payment.getIdPayment() + " (ví dụ: chưa nhận được tiền, sai nội dung):",
                "Từ chối giao dịch", JOptionPane.WARNING_MESSAGE);
        if (reason == null) {
            return;
        }
        try {
            paymentBUS.rejectPayment(payment.getIdPayment(), reason);
            JOptionPane.showMessageDialog(this, "Đã từ chối giao dịch #" + payment.getIdPayment() + ".");
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Không thể từ chối", JOptionPane.ERROR_MESSAGE);
        }
        loadData();
    }

    private static String format(LocalDateTime time) {
        return time == null ? "" : time.format(PaymentBUS.DATE_TIME);
    }
}
