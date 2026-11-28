package org.toursalesmanager.gui.dialog;

import org.toursalesmanager.bus.PaymentBUS;
import org.toursalesmanager.dto.CustomerDTO;
import org.toursalesmanager.dto.PaymentDTO;
import org.toursalesmanager.dto.TourBookingDTO;
import org.toursalesmanager.dto.TourDTO;
import org.toursalesmanager.dto.TourPlanDTO;
import org.toursalesmanager.enums.BookingStatus;
import org.toursalesmanager.enums.Permission;
import org.toursalesmanager.enums.PaymentStatus;
import org.toursalesmanager.gui.helper.BookingLookup;
import org.toursalesmanager.gui.helper.TableLayoutHelper;
import org.toursalesmanager.login.SessionManager;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Toàn bộ thông tin một phiếu đặt tour: phiếu, khách hàng, kế hoạch tour và thanh toán. */
public class TourBookingDetailDialog extends DetailDialog {

    private TourBookingDetailDialog(Component parent, TourBookingDTO booking, BookingLookup lookup) {
        super(parent, "PHIẾU ĐẶT TOUR " + booking.getBookingCode());

        section("Thông tin phiếu đặt");
        field("Mã phiếu", booking.getBookingCode());
        field("Ngày đặt", date(booking.getBookingDate()));
        field("Trạng thái", booking.getBookingStatus());
        field("Số vé", booking.getTickets());
        field("Đơn giá", PaymentBUS.money(booking.getPrice()));
        field("Tổng tiền", PaymentBUS.money(booking.getCostTotal()));
        field("Ghi chú", booking.getNote());

        section("Khách hàng");
        CustomerDTO customer = lookup.customer(booking.getIdCustomer());
        field("Mã khách hàng", booking.getIdCustomer());
        field("Họ tên", lookup.customerName(booking.getIdCustomer()));
        if (customer != null) {
            field("Số điện thoại", customer.getPhoneNumber());
            field("Địa chỉ", customer.getAddress());
        }

        nextColumn();
        section("Tour");
        TourPlanDTO plan = lookup.plan(booking.getIdTourPlan());
        TourDTO tour = lookup.tourOfPlan(booking.getIdTourPlan());
        field("Mã kế hoạch tour", booking.getIdTourPlan());
        field("Tên tour", lookup.tourName(booking.getIdTourPlan()));
        if (tour != null) {
            field("Điểm khởi hành", tour.getDepartureLocation());
        }
        if (plan != null) {
            field("Thời gian", date(plan.getDepartureDate()) + " - " + date(plan.getEndDate()));
            field("Trạng thái kế hoạch", plan.getStatus());
            field("Hướng dẫn viên", lookup.staffName(plan.getIdTourGuide()));
        }

        if (SessionManager.hasPermission(Permission.VIEW_PAYMENT)) {
            addPaymentSection(booking, plan);
        }
    }

    public static void open(Component parent, TourBookingDTO booking, BookingLookup lookup) {
        new TourBookingDetailDialog(parent, booking, lookup).showDialog();
    }

    private void addPaymentSection(TourBookingDTO booking, TourPlanDTO plan) {
        section("Thanh toán");
        List<PaymentDTO> payments;
        try {
            payments = new PaymentBUS().getPaymentsOfBooking(booking.getIdTourBooking());
        } catch (RuntimeException e) {
            field("Lỗi", "Không tải được thanh toán: " + e.getMessage());
            return;
        }

        BigDecimal paid = payments.stream()
                .filter(p -> p.getStatus() == PaymentStatus.CONFIRMED)
                .map(PaymentDTO::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal total = booking.getCostTotal() == null ? BigDecimal.ZERO : booking.getCostTotal();
        BigDecimal remaining = total.subtract(paid).max(BigDecimal.ZERO);
        BookingStatus status = BookingStatus.fromLabel(booking.getBookingStatus());
        boolean closed = status == BookingStatus.CANCELLED || status == BookingStatus.EXPIRED;
        field("Đã thanh toán", PaymentBUS.money(paid));
        field("Còn phải trả", closed ? "Không áp dụng (phiếu " + status.getLabel().toLowerCase() + ")" : PaymentBUS.money(remaining));

        // Hạn thanh toán chỉ có ý nghĩa với phiếu còn nợ và chưa bị hủy / hết hạn
        if (!closed && remaining.signum() > 0 && plan != null && plan.getDepartureDate() != null
                && booking.getBookingDate() != null) {
            field("Hạn thanh toán", PaymentBUS.paymentDeadline(booking, plan).format(PaymentBUS.DATE_TIME));
        }

        if (payments.isEmpty()) {
            field("Lịch sử giao dịch", "Chưa có giao dịch");
            return;
        }

        DefaultTableModel model = new DefaultTableModel(
                new String[]{"Mã GD", "Phương thức", "Số tiền", "Trạng thái", "Tạo lúc", "Ghi chú"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        for (PaymentDTO p : payments) {
            model.addRow(new Object[]{p.getIdPayment(), p.getMethod(), p.getAmount(), p.getStatus(),
                    dateTime(p.getCreatedAt()), p.getNote()});
        }
        JTable table = new JTable(model);
        TableLayoutHelper.moneyColumns(table, "Số tiền");
        JScrollPane scroll = new JScrollPane(table);
        // Hiện tối đa 4 dòng, nhiều hơn thì cuộn
        int visibleRows = Math.min(payments.size(), 4);
        int headerHeight = table.getTableHeader().getPreferredSize().height;
        scroll.setPreferredSize(new Dimension(600, table.getRowHeight() * visibleRows + headerHeight + 4));

        footer("Lịch sử giao dịch (" + payments.size() + ")", scroll);
    }

    private static String date(LocalDateTime time) {
        return time == null ? "" : time.toLocalDate().format(PaymentBUS.DATE);
    }

    private static String date(LocalDate date) {
        return date == null ? "" : date.format(PaymentBUS.DATE);
    }

    private static String dateTime(LocalDateTime time) {
        return time == null ? "" : time.format(PaymentBUS.DATE_TIME);
    }
}
