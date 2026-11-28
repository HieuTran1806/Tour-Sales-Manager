package org.toursalesmanager.gui.dialog;

import org.toursalesmanager.bus.PaymentBUS;
import org.toursalesmanager.dto.PaymentDTO;
import org.toursalesmanager.dto.TourBookingDTO;
import org.toursalesmanager.enums.PaymentMethod;
import org.toursalesmanager.gui.component.ButtonFactory;
import org.toursalesmanager.gui.helper.UIColors;
import org.toursalesmanager.gui.helper.WindowHelper;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Màn hình thanh toán phiếu đặt tour của khách hàng.
 * Chỉ mở được khi phiếu đủ điều kiện (PaymentBUS.checkEligibility), xem {@link #open(Component, int)}.
 */
public class PaymentDialog extends JDialog {
    private static final String CARD_CASH = "CASH";
    private static final String CARD_QR = "QR";

    private final PaymentBUS paymentBUS;
    private final PaymentBUS.PaymentContext context;

    // Giao dịch chờ thanh toán đang hiển thị (QR hoặc trực tiếp), null nếu chưa tạo
    private PaymentDTO current;
    private Timer countdown;

    private JRadioButton rbCash, rbQr;
    private CardLayout cardLayout;
    private JPanel cards;

    private JLabel lblQrImage, lblBank, lblContent, lblQrAmount, lblCountdown;
    private JTextField txtTransactionRef;
    private JButton btnCreateQr, btnTransferred, btnCash, btnCancelPayment;
    private JTextArea txtCashGuide;

    // Bước 1-3: kiểm tra điều kiện trước, phiếu không hợp lệ thì báo lý do và không mở màn hình
    public static void open(Component parent, int idTourBooking) {
        PaymentBUS bus = new PaymentBUS();
        PaymentBUS.PaymentContext context;
        try {
            context = bus.checkEligibility(idTourBooking);
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(parent, e.getMessage(), "Không thể thanh toán", JOptionPane.WARNING_MESSAGE);
            return;
        }
        new PaymentDialog(WindowHelper.getParentFrame(parent), bus, context).setVisible(true);
    }

    private PaymentDialog(Frame owner, PaymentBUS paymentBUS, PaymentBUS.PaymentContext context) {
        super(owner, "Thanh toán phiếu đặt tour", true);
        this.paymentBUS = paymentBUS;
        this.context = context;

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                closeDialog();
            }
        });

        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        root.add(buildInfoPanel(), BorderLayout.NORTH);
        root.add(buildMethodPanel(), BorderLayout.CENTER);
        root.add(buildButtonPanel(), BorderLayout.SOUTH);
        setContentPane(root);

        restoreAwaitingPayment();

        pack();
        setMinimumSize(new Dimension(560, getHeight()));
        WindowHelper.centerOnParent(this);
    }

    // Bước 4: mã phiếu, tên tour, ngày khởi hành, số tiền, hạn thanh toán
    private JPanel buildInfoPanel() {
        TourBookingDTO booking = context.booking();
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(titled(" THÔNG TIN PHIẾU ĐẶT "));

        int row = 0;
        addInfoRow(panel, row++, "Mã phiếu:", booking.getBookingCode());
        addInfoRow(panel, row++, "Tên tour:", context.tourName() == null ? context.plan().getIdTour() : context.tourName());
        addInfoRow(panel, row++, "Kế hoạch / khởi hành:", booking.getIdTourPlan() + "  —  "
                + context.plan().getDepartureDate().format(PaymentBUS.DATE));
        addInfoRow(panel, row++, "Số vé:", String.valueOf(booking.getTickets()));
        addInfoRow(panel, row++, "Tổng tiền:", PaymentBUS.money(booking.getCostTotal()));
        addInfoRow(panel, row++, "Đã thanh toán:", PaymentBUS.money(context.paid()));
        JLabel remaining = addInfoRow(panel, row++, "Cần thanh toán:", PaymentBUS.money(context.remaining()));
        remaining.setFont(remaining.getFont().deriveFont(Font.BOLD, 15f));
        remaining.setForeground(new Color(192, 57, 43));
        addInfoRow(panel, row, "Hạn thanh toán:", context.deadline().format(PaymentBUS.DATE_TIME));
        return panel;
    }

    // Bước 5: chọn phương thức thanh toán
    private JPanel buildMethodPanel() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.setBorder(titled(" PHƯƠNG THỨC THANH TOÁN "));

        rbCash = new JRadioButton(PaymentMethod.CASH.getLabel() + " (tiền mặt / theo hướng dẫn nhân viên)");
        rbQr = new JRadioButton(PaymentMethod.BANK_QR.getLabel());
        ButtonGroup group = new ButtonGroup();
        group.add(rbCash);
        group.add(rbQr);
        rbQr.setSelected(true);
        rbCash.addActionListener(e -> cardLayout.show(cards, CARD_CASH));
        rbQr.addActionListener(e -> cardLayout.show(cards, CARD_QR));

        JPanel radios = new JPanel(new GridLayout(2, 1));
        radios.add(rbQr);
        radios.add(rbCash);
        panel.add(radios, BorderLayout.NORTH);

        cardLayout = new CardLayout();
        cards = new JPanel(cardLayout);
        cards.add(buildQrCard(), CARD_QR);
        cards.add(buildCashCard(), CARD_CASH);
        cardLayout.show(cards, CARD_QR);
        panel.add(cards, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildQrCard() {
        JPanel panel = new JPanel(new BorderLayout(12, 6));

        lblQrImage = new JLabel("Bấm \"Tạo mã QR\" để nhận mã chuyển khoản", SwingConstants.CENTER);
        lblQrImage.setPreferredSize(new Dimension(280, 280));
        lblQrImage.setBorder(BorderFactory.createLineBorder(new Color(210, 210, 210)));
        panel.add(lblQrImage, BorderLayout.WEST);

        JPanel detail = new JPanel();
        detail.setLayout(new BoxLayout(detail, BoxLayout.Y_AXIS));
        lblBank = new JLabel(" ");
        lblQrAmount = new JLabel(" ");
        lblContent = new JLabel(" ");
        lblCountdown = new JLabel(" ");
        lblCountdown.setFont(lblCountdown.getFont().deriveFont(Font.BOLD));
        JLabel guide = new JLabel("<html>Quét mã bằng ứng dụng ngân hàng, giữ nguyên số tiền và nội dung "
                + "chuyển khoản để hệ thống đối soát đúng phiếu.</html>");
        txtTransactionRef = new JTextField(18);
        txtTransactionRef.setMaximumSize(new Dimension(Integer.MAX_VALUE, txtTransactionRef.getPreferredSize().height));
        txtTransactionRef.setAlignmentX(Component.LEFT_ALIGNMENT);

        for (JComponent c : new JComponent[]{lblBank, lblQrAmount, lblContent, lblCountdown, guide}) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
            detail.add(c);
            detail.add(Box.createVerticalStrut(6));
        }
        JLabel refLabel = new JLabel("Mã giao dịch ngân hàng (không bắt buộc):");
        refLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        detail.add(refLabel);
        detail.add(txtTransactionRef);
        detail.add(Box.createVerticalStrut(8));

        btnCreateQr = ButtonFactory.create("Tạo mã QR", UIColors.SAVE, e -> createQr());
        btnTransferred = ButtonFactory.create("Tôi đã chuyển khoản", UIColors.SAVE, e -> reportTransferred());
        btnTransferred.setEnabled(false);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        buttons.add(btnCreateQr);
        buttons.add(Box.createHorizontalStrut(8));
        buttons.add(btnTransferred);
        buttons.setAlignmentX(Component.LEFT_ALIGNMENT);
        detail.add(buttons);

        panel.add(detail, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildCashCard() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        txtCashGuide = new JTextArea(cashGuide(null));
        txtCashGuide.setEditable(false);
        txtCashGuide.setLineWrap(true);
        txtCashGuide.setWrapStyleWord(true);
        txtCashGuide.setOpaque(false);
        txtCashGuide.setFont(new Font("SansSerif", Font.PLAIN, 13));
        panel.add(txtCashGuide, BorderLayout.CENTER);

        btnCash = ButtonFactory.create("Chọn thanh toán trực tiếp", UIColors.SAVE, e -> chooseCash());
        JPanel south = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        south.add(btnCash);
        panel.add(south, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildButtonPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnCancelPayment = ButtonFactory.create("Hủy giao dịch", UIColors.CANCEL, e -> cancelPayment());
        btnCancelPayment.setEnabled(false);
        panel.add(btnCancelPayment);
        panel.add(ButtonFactory.create("Đóng", UIColors.CANCEL, e -> closeDialog()));
        return panel;
    }

    // Khách mở lại màn hình khi đã có giao dịch chờ thanh toán: hiển thị lại thay vì tạo mới
    private void restoreAwaitingPayment() {
        try {
            PaymentDTO awaiting = paymentBUS.findAwaitingPayment(context.booking().getIdTourBooking());
            if (awaiting == null) {
                return;
            }
            if (awaiting.getMethod() == PaymentMethod.BANK_QR) {
                showQr(paymentBUS.rebuildQr(awaiting));
            } else {
                showCash(awaiting);
            }
        } catch (RuntimeException e) {
            // Không dựng lại được mã cũ (ví dụ cấu hình ngân hàng vừa đổi): khách tạo mã mới
            current = null;
        }
    }

    // ===================== QR =====================

    // Bước 6: tạo mã QR (tạo lại thì giao dịch QR cũ bị hủy)
    private void createQr() {
        try {
            showQr(paymentBUS.createQrPayment(context));
        } catch (RuntimeException e) {
            showError("Không tạo được mã QR", e);
        }
    }

    private void showQr(PaymentBUS.QrPayment qr) {
        current = qr.payment();
        rbQr.setSelected(true);
        cardLayout.show(cards, CARD_QR);

        lblQrImage.setText(null);
        lblQrImage.setIcon(new ImageIcon(qr.image()));
        String bank = qr.bankName().isEmpty() ? "" : qr.bankName() + " - ";
        lblBank.setText("<html>Tài khoản nhận: <b>" + bank + qr.accountNo() + "</b>"
                + (qr.accountName().isEmpty() ? "" : "<br>Chủ tài khoản: <b>" + qr.accountName() + "</b>") + "</html>");
        lblQrAmount.setText("<html>Số tiền: <b>" + PaymentBUS.money(current.getAmount()) + "</b></html>");
        lblContent.setText("<html>Nội dung chuyển khoản: <b>" + current.getTransferContent() + "</b></html>");

        btnCreateQr.setText("Tạo lại mã QR");
        btnTransferred.setEnabled(true);
        btnCancelPayment.setEnabled(true);
        startCountdown();
        pack();
    }

    private void startCountdown() {
        stopCountdown();
        countdown = new Timer(1000, e -> updateCountdown());
        countdown.setInitialDelay(0);
        countdown.start();
    }

    private void updateCountdown() {
        if (current == null || current.getExpiresAt() == null) {
            lblCountdown.setText(" ");
            return;
        }
        Duration left = Duration.between(LocalDateTime.now(), current.getExpiresAt());
        if (!left.isNegative() && !left.isZero()) {
            lblCountdown.setForeground(new Color(0, 102, 204));
            lblCountdown.setText(String.format("Mã QR hết hạn sau %02d:%02d", left.toMinutes(), left.toSecondsPart()));
            return;
        }
        onQrExpired();
    }

    private void onQrExpired() {
        stopCountdown();
        try {
            paymentBUS.expirePayment(current.getIdPayment());
        } catch (RuntimeException ignored) {
            // Giao dịch có thể đã được hệ thống chuyển sang hết hạn
        }
        current = null;
        lblQrImage.setIcon(null);
        lblQrImage.setText("Mã QR đã hết hạn");
        lblCountdown.setForeground(new Color(192, 57, 43));
        lblCountdown.setText("Mã QR đã hết hạn");
        btnTransferred.setEnabled(false);
        btnCancelPayment.setEnabled(false);
        JOptionPane.showMessageDialog(this,
                "Mã QR đã hết hạn. Vui lòng tạo lại mã QR hoặc đổi phương thức thanh toán.",
                "Mã QR hết hạn", JOptionPane.WARNING_MESSAGE);
    }

    // Bước 7-8: khách báo đã chuyển, giao dịch chờ nhân viên đối soát
    private void reportTransferred() {
        if (current == null) {
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this,
                "Xác nhận bạn đã chuyển " + PaymentBUS.money(current.getAmount())
                        + " với nội dung \"" + current.getTransferContent() + "\"?",
                "Xác nhận đã chuyển khoản", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            paymentBUS.reportTransferred(current.getIdPayment(), txtTransactionRef.getText());
        } catch (RuntimeException e) {
            if (current.isExpired(LocalDateTime.now())) {
                onQrExpired();
            } else {
                showError("Không ghi nhận được giao dịch", e);
            }
            return;
        }
        stopCountdown();
        JOptionPane.showMessageDialog(this,
                "Hệ thống đã ghi nhận giao dịch #" + current.getIdPayment() + ".\n"
                        + "Nhân viên sẽ đối soát và xác nhận thanh toán; bạn sẽ nhận thông báo khi phiếu được xác nhận.",
                "Đã ghi nhận chuyển khoản", JOptionPane.INFORMATION_MESSAGE);
        current = null;
        dispose();
    }

    // ===================== Thanh toán trực tiếp =====================

    private void chooseCash() {
        if (current != null && current.getMethod() == PaymentMethod.CASH) {
            return;
        }
        if (current != null) {
            int answer = JOptionPane.showConfirmDialog(this,
                    "Mã QR hiện tại sẽ bị hủy. Bạn có muốn đổi sang thanh toán trực tiếp?",
                    "Đổi phương thức", JOptionPane.YES_NO_OPTION);
            if (answer != JOptionPane.YES_OPTION) {
                return;
            }
        }
        try {
            PaymentDTO payment = paymentBUS.createCashPayment(context);
            stopCountdown();
            showCash(payment);
            JOptionPane.showMessageDialog(this,
                    "Đã ghi nhận yêu cầu thanh toán trực tiếp (giao dịch #" + payment.getIdPayment() + ").\n"
                            + "Vui lòng thanh toán " + PaymentBUS.money(payment.getAmount()) + " cho nhân viên trước "
                            + payment.getExpiresAt().format(PaymentBUS.DATE_TIME) + ".",
                    "Thanh toán trực tiếp", JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException e) {
            showError("Không thể chọn thanh toán trực tiếp", e);
        }
    }

    private void showCash(PaymentDTO payment) {
        current = payment;
        rbCash.setSelected(true);
        cardLayout.show(cards, CARD_CASH);
        txtCashGuide.setText(cashGuide(payment));
        btnCash.setEnabled(false);
        btnCancelPayment.setEnabled(true);
        // Mã QR cũ (nếu có) đã bị hủy khi đổi phương thức
        btnTransferred.setEnabled(false);
        lblQrImage.setIcon(null);
        lblQrImage.setText("Bấm \"Tạo mã QR\" để đổi sang chuyển khoản");
        lblCountdown.setText(" ");
        btnCreateQr.setText("Tạo mã QR");
    }

    private String cashGuide(PaymentDTO payment) {
        String code = context.booking().getBookingCode();
        if (payment == null) {
            return "Thanh toán tiền mặt tại quầy hoặc theo hướng dẫn của nhân viên.\n"
                    + "Khi đến quầy, vui lòng đọc mã phiếu " + code + ". Nhân viên sẽ xác nhận sau khi nhận đủ tiền.\n"
                    + "Hạn thanh toán: " + context.deadline().format(PaymentBUS.DATE_TIME) + ".";
        }
        return "Bạn đã chọn thanh toán trực tiếp (giao dịch #" + payment.getIdPayment() + ").\n"
                + "Số tiền: " + PaymentBUS.money(payment.getAmount()) + "\n"
                + "Mã phiếu cần đọc cho nhân viên: " + code + "\n"
                + "Hạn thanh toán: " + payment.getExpiresAt().format(PaymentBUS.DATE_TIME) + "\n"
                + "Phiếu chỉ được tính là đã thanh toán sau khi nhân viên xác nhận đã nhận tiền.";
    }

    // ===================== Hủy / đóng =====================

    // Bước 9: khách hủy giao dịch, không cập nhật trạng thái đã thanh toán
    private void cancelPayment() {
        if (current == null) {
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this,
                "Hủy giao dịch #" + current.getIdPayment() + "? Phiếu sẽ chưa được thanh toán.",
                "Hủy giao dịch", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            paymentBUS.cancelPayment(current.getIdPayment());
        } catch (RuntimeException e) {
            showError("Không hủy được giao dịch", e);
            return;
        }
        stopCountdown();
        JOptionPane.showMessageDialog(this,
                "Đã hủy giao dịch. Phiếu chưa được thanh toán; bạn có thể thanh toán lại hoặc liên hệ nhân viên.",
                "Đã hủy giao dịch", JOptionPane.WARNING_MESSAGE);
        current = null;
        dispose();
    }

    private void closeDialog() {
        // Mã QR chưa báo đã chuyển: hỏi có hủy không, để không còn giao dịch treo
        if (current != null && current.getMethod() == PaymentMethod.BANK_QR) {
            int answer = JOptionPane.showConfirmDialog(this,
                    "Bạn chưa xác nhận đã chuyển khoản.\n"
                            + "Chọn Yes để hủy mã QR, No để giữ mã (mở lại trong thời hạn để tiếp tục).",
                    "Đóng màn hình thanh toán", JOptionPane.YES_NO_CANCEL_OPTION);
            if (answer == JOptionPane.CANCEL_OPTION || answer == JOptionPane.CLOSED_OPTION) {
                return;
            }
            if (answer == JOptionPane.YES_OPTION) {
                try {
                    paymentBUS.cancelPayment(current.getIdPayment());
                } catch (RuntimeException e) {
                    showError("Không hủy được giao dịch", e);
                }
            }
        }
        dispose();
    }

    @Override
    public void dispose() {
        stopCountdown();
        super.dispose();
    }

    private void stopCountdown() {
        if (countdown != null) {
            countdown.stop();
            countdown = null;
        }
    }

    // ===================== Tiện ích giao diện =====================

    private void showError(String title, RuntimeException e) {
        JOptionPane.showMessageDialog(this, e.getMessage(), title, JOptionPane.ERROR_MESSAGE);
    }

    private static TitledBorder titled(String title) {
        TitledBorder border = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(0, 126, 145), 1), title);
        border.setTitleFont(new Font("Arial", Font.BOLD, 13));
        border.setTitleColor(new Color(0, 102, 204));
        return border;
    }

    private static JLabel addInfoRow(JPanel panel, int row, String label, String value) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(3, 8, 3, 8);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.gridy = row;

        gbc.gridx = 0;
        panel.add(new JLabel(label), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        JLabel valueLabel = new JLabel(value == null ? "" : value);
        valueLabel.setFont(valueLabel.getFont().deriveFont(Font.BOLD));
        panel.add(valueLabel, gbc);
        return valueLabel;
    }
}
