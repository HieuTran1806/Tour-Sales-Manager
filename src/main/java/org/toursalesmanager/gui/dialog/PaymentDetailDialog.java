package org.toursalesmanager.gui.dialog;

import org.toursalesmanager.bus.PaymentBUS;
import org.toursalesmanager.bus.TourBookingBUS;
import org.toursalesmanager.dto.PaymentDTO;
import org.toursalesmanager.dto.TourBookingDTO;
import org.toursalesmanager.dto.TourPlanDTO;
import org.toursalesmanager.gui.helper.BookingLookup;

import java.awt.*;
import java.time.LocalDateTime;

/** Toàn bộ thông tin một giao dịch thanh toán và phiếu đặt tour mà giao dịch thuộc về. */
public class PaymentDetailDialog extends DetailDialog {

    private PaymentDetailDialog(Component parent, PaymentDTO p, BookingLookup lookup) {
        super(parent, "GIAO DỊCH #" + p.getIdPayment());

        section("Giao dịch");
        field("Mã giao dịch", p.getIdPayment());
        field("Phương thức", p.getMethod());
        field("Trạng thái", p.getStatus());
        field("Số tiền cần trả", PaymentBUS.money(p.getAmount()));
        field("Số tiền thực nhận", PaymentBUS.money(p.getReceivedAmount()));
        field("Nội dung chuyển khoản", p.getTransferContent());
        field("Mã GD ngân hàng", p.getTransactionRef());
        field("Ghi chú", p.getNote());

        section("Thời gian xử lý");
        field("Tạo lúc", dateTime(p.getCreatedAt()));
        field("Hạn thanh toán", dateTime(p.getExpiresAt()));
        field("Khách báo đã trả", dateTime(p.getPaidAt()));
        field("Xử lý lúc", dateTime(p.getConfirmedAt()));
        field("Người xử lý", p.getConfirmedBy() == null ? "" : lookup.staffName(p.getConfirmedBy()));

        nextColumn();
        section("Phiếu đặt tour");
        field("Mã phiếu", PaymentBUS.bookingCode(p.getIdTourBooking()));
        field("Khách hàng", lookup.customerName(p.getIdCustomer()) + " (" + p.getIdCustomer() + ")");
        TourBookingDTO booking = findBooking(p.getIdTourBooking());
        if (booking != null) {
            TourPlanDTO plan = lookup.plan(booking.getIdTourPlan());
            field("Tour", lookup.tourName(booking.getIdTourPlan()));
            if (plan != null && plan.getDepartureDate() != null) {
                field("Ngày khởi hành", plan.getDepartureDate().format(PaymentBUS.DATE));
            }
            field("Số vé", booking.getTickets());
            field("Tổng tiền phiếu", PaymentBUS.money(booking.getCostTotal()));
            field("Trạng thái phiếu", booking.getBookingStatus());
        }
    }

    public static void open(Component parent, PaymentDTO payment, BookingLookup lookup) {
        new PaymentDetailDialog(parent, payment, lookup).showDialog();
    }

    // Phiếu đặt chỉ để hiển thị thêm; không có quyền xem phiếu thì bỏ qua phần này
    private static TourBookingDTO findBooking(int idTourBooking) {
        try {
            return new TourBookingBUS().findTourBookingById(idTourBooking);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static String dateTime(LocalDateTime time) {
        return time == null ? "" : time.format(PaymentBUS.DATE_TIME);
    }
}
