package org.toursalesmanager.gui.helper;

import org.toursalesmanager.bus.CustomerBUS;
import org.toursalesmanager.bus.StaffBUS;
import org.toursalesmanager.bus.TourBUS;
import org.toursalesmanager.bus.TourPlanBUS;
import org.toursalesmanager.dto.CustomerDTO;
import org.toursalesmanager.dto.StaffDTO;
import org.toursalesmanager.dto.TourDTO;
import org.toursalesmanager.dto.TourPlanDTO;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Tra cứu tên khách hàng / kế hoạch tour / tour / nhân viên theo mã để hiển thị trên bảng và dialog chi tiết.
 * Mỗi lần tải lại bảng tạo một đối tượng mới để lấy dữ liệu mới nhất.
 * Nhóm nào không tải được (vd. thiếu quyền) thì bỏ qua và hiển thị mã thay cho tên.
 */
public final class BookingLookup {
    private final Map<String, CustomerDTO> customers = load(() -> new CustomerBUS().getAllCustomers(), CustomerDTO::getIdCustomer);
    private final Map<String, TourPlanDTO> plans = load(() -> new TourPlanBUS().getAllKeHoachTours(), TourPlanDTO::getIdTourPlan);
    private final Map<String, TourDTO> tours = load(() -> new TourBUS().getAllTours(), TourDTO::getIdTour);
    private final Map<String, StaffDTO> staffs = load(() -> new StaffBUS(false).getAllStaffs(), StaffDTO::getIdStaff);

    public CustomerDTO customer(String idCustomer) {
        return customers.get(key(idCustomer));
    }

    public String customerName(String idCustomer) {
        CustomerDTO c = customer(idCustomer);
        return c == null ? orEmpty(idCustomer) : fullName(c.getFirstName(), c.getLastName());
    }

    public TourPlanDTO plan(String idTourPlan) {
        return plans.get(key(idTourPlan));
    }

    public TourDTO tourOfPlan(String idTourPlan) {
        TourPlanDTO plan = plan(idTourPlan);
        return plan == null ? null : tours.get(key(plan.getIdTour()));
    }

    public String tourName(String idTourPlan) {
        TourDTO tour = tourOfPlan(idTourPlan);
        return tour == null ? orEmpty(idTourPlan) : tour.getTourName();
    }

    public String staffName(String idStaff) {
        StaffDTO s = staffs.get(key(idStaff));
        return s == null ? orEmpty(idStaff) : fullName(s.getFirstName(), s.getLastName()) + " (" + s.getIdStaff() + ")";
    }

    private static String fullName(String ho, String ten) {
        return (orEmpty(ho) + " " + orEmpty(ten)).trim();
    }

    private static String orEmpty(String s) {
        return s == null ? "" : s.trim();
    }

    private static String key(String id) {
        return id == null ? "" : id.trim().toUpperCase();
    }

    private static <T> Map<String, T> load(Supplier<List<T>> source, Function<T, String> id) {
        Map<String, T> map = new HashMap<>();
        try {
            for (T item : source.get()) {
                map.put(key(id.apply(item)), item);
            }
        } catch (RuntimeException e) {
            System.err.println("Không tải được dữ liệu tra cứu: " + e.getMessage());
        }
        return map;
    }
}
