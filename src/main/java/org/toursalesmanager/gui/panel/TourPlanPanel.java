package org.toursalesmanager.gui.panel;

import org.toursalesmanager.gui.helper.TableLayoutHelper;

import org.toursalesmanager.gui.helper.TableSelectionHelper;

import org.toursalesmanager.gui.helper.WindowHelper;

import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import org.toursalesmanager.bus.TourPlanBUS;
import org.toursalesmanager.bus.TourBUS;
import org.toursalesmanager.dto.TourPlanDTO;
import org.toursalesmanager.dto.TourDTO;
import org.toursalesmanager.enums.Permission;
import org.toursalesmanager.enums.Role;
import org.toursalesmanager.gui.MainFrame;
import org.toursalesmanager.gui.component.ButtonFactory;
import org.toursalesmanager.gui.dialog.TourPlanDialog;
import org.toursalesmanager.gui.dialog.TourBookingDialog;
import org.toursalesmanager.gui.helper.UIColors;
import org.toursalesmanager.login.SessionManager;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;


@FieldDefaults(level = AccessLevel.PRIVATE)
public class TourPlanPanel extends JPanel {
    final JComboBox<TourDTO> cbTour;

    DefaultComboBoxModel<TourDTO> toursModel;

    JButton addBtn, deleteBtn, editBtn, detailsBtn, refreshBtn, bookingBtn;

    DefaultTableModel tableModel;

    JTable table;

    JScrollPane scrollPane;

    TourPlanBUS tourPlanBUS;

    TourBUS tourBUS;

    JLabel jlbChonTour;

    ArrayList<TourPlanDTO> lsKeHoachTours;

    TourBookingDialog tourBookingDialog;

    // formatter
    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public TourPlanPanel(){
        tourPlanBUS = new TourPlanBUS();
        tourBUS = new TourBUS();
        cbTour = new JComboBox<>();

        init();

        // first load table
        TourDTO selectedTour = (TourDTO) cbTour.getSelectedItem();
        if(selectedTour != null)
            loadTable(selectedTour.getIdTour());
        hasSelectedRow();
    }

    private void init(){
        boolean canManageTourPlan = SessionManager.hasPermission(Permission.MANAGE_TOUR_PLAN);

        setLayout(new BorderLayout());

        //North Panel
        JPanel northPanel = new JPanel(new BorderLayout());
        JLabel lblTitle = new JLabel(
                canManageTourPlan ? "QUẢN LÝ KẾ HOẠCH TOUR" : "XEM KẾ HOẠCH TOUR", JLabel.CENTER);
        lblTitle.setFont(new Font("Arial", Font.BOLD, 18));
        northPanel.add(lblTitle, BorderLayout.NORTH);

        //center panel add jlabel chose tour
        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        jlbChonTour = new JLabel("Chọn Tour");
        filterPanel.add(jlbChonTour);

        // Load combo tours
        toursModel = new DefaultComboBoxModel<>();
        toursModel = CBTourPresent();
        cbTour.setModel(toursModel);
        configureTourRenderer();
        filterPanel.add(cbTour); // center panel add combobox tours

        cbTour.addActionListener(e -> {
            TourDTO selectedTour = (TourDTO) cbTour.getSelectedItem();
            if(selectedTour != null){
                loadTable(selectedTour.getIdTour());
            }
        });

        //northPanel add filterPanel
        northPanel.add(filterPanel, BorderLayout.CENTER);

        // init table tourPlan
        initTable();

        //South Panel contain buttons
        JPanel southPanel = new JPanel(new FlowLayout());
        add();
        addBtn.setVisible(canManageTourPlan);
        southPanel.add(addBtn);

        delete();
        deleteBtn.setVisible(canManageTourPlan);
        southPanel.add(deleteBtn);

        edit();
        editBtn.setVisible(canManageTourPlan);
        southPanel.add(editBtn);

        viewDetail();
        southPanel.add(detailsBtn);

        booking();
        bookingBtn.setVisible(SessionManager.canRequestBooking());
        southPanel.add(bookingBtn);

        refresh();
        southPanel.add(refreshBtn);

        add(northPanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
        add(southPanel, BorderLayout.SOUTH);
    }

    private void initTable(){
        // columns of table
        String[] columns = {"Mã kế hoạch Tour", "Ngày khởi hành", "Ngày kết thúc", "Tổng số vé", "Tổng chi dự kiến", "Số vé còn lại", "Trạng thái", "Mã nhân viên hướng dẫn", "Tour"};

        tableModel = new DefaultTableModel(columns, 0);
        table = new JTable(tableModel);
        TableLayoutHelper.moneyColumns(table, "Tổng chi dự kiến");
        if (!SessionManager.isLoggedIn() || SessionManager.hasRole(Role.CUSTOMER)) {
            table.removeColumn(table.getColumnModel().getColumn(4));
        }
        table.setDefaultEditor(Object.class, null);

        scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
    }

    private void loadTable(String maTour){
        tableModel.setRowCount(0);
        boolean publicCatalog = !SessionManager.isLoggedIn() || SessionManager.hasRole(Role.CUSTOMER);
        lsKeHoachTours = publicCatalog
                ? tourPlanBUS.getAvailableKeHoachToursByID(maTour)
                : tourPlanBUS.getAllKeHoachToursByID(maTour);

        for (TourPlanDTO kt : lsKeHoachTours){
            TourDTO tour = findTour(kt.getIdTour());
            tableModel.addRow(new Object[]{
                    kt.getIdTourPlan(),
                    kt.getDepartureDate().format(formatter),
                    kt.getEndDate().format(formatter),
                    kt.getTickets(),
                    kt.getEstimatedCost(),
                    kt.getRemainingTickets(),
                    kt.getStatus(),
                    kt.getIdTourGuide(),
                    tour == null ? kt.getIdTour() : tour.getTourName() + " (" + tour.getIdTour() + ")"
            });
        }
    }

    private void configureTourRenderer() {
        cbTour.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof TourDTO tour) {
                    setText(tour.getTourName() + " (" + tour.getIdTour() + ")");
                }
                return this;
            }
        });
    }

    private TourDTO findTour(String idTour) {
        if (idTour == null) {
            return null;
        }
        for (int i = 0; i < toursModel.getSize(); i++) {
            TourDTO tour = toursModel.getElementAt(i);
            if (idTour.equalsIgnoreCase(tour.getIdTour())) {
                return tour;
            }
        }
        return null;
    }

    // Chọn tour trong combo (tải lại danh sách tour để có cả tour mới thêm) và hiện kế hoạch của tour đó
    public void selectTour(String maTour) {
        toursModel = CBTourPresent();
        cbTour.setModel(toursModel);
        configureTourRenderer();
        for (int i = 0; i < toursModel.getSize(); i++) {
            TourDTO tour = toursModel.getElementAt(i);
            if (tour.getIdTour().trim().equalsIgnoreCase(maTour.trim())) {
                cbTour.setSelectedIndex(i);
                break;
            }
        }

        TourDTO selectedTour = (TourDTO) cbTour.getSelectedItem();
        if (selectedTour != null) {
            loadTable(selectedTour.getIdTour());
        }
    }

    private DefaultComboBoxModel<TourDTO> CBTourPresent(){
        DefaultComboBoxModel<TourDTO> model;
        model = new DefaultComboBoxModel<>();
        boolean publicCatalog = !SessionManager.isLoggedIn() || SessionManager.hasRole(Role.CUSTOMER);
        ArrayList<TourDTO> lsTours = publicCatalog
                ? tourBUS.getToursWithAvailablePlans()
                : tourBUS.getAllTours();
        for (TourDTO t : lsTours){
            model.addElement(t);
        }
        return model;
    }

    private void add(){
        addBtn = ButtonFactory.create("Thêm kế hoạch Tour", UIColors.ADD);
        TourPlanDTO tourPlanDTO = null;
        addBtn.addActionListener(e -> {
            if (!requireManagePermission()) {
                return;
            }
            openDiaLog(tourPlanDTO);
        });
    }

    private void openDiaLog(TourPlanDTO tourPlanDTO){
        TourDTO selectedTour = (TourDTO) cbTour.getSelectedItem();

        if(selectedTour == null){
            JOptionPane.showMessageDialog(this, "Vui lòng chọn tour");
            return;
        }
        TourPlanDialog tourPlanDialog = new TourPlanDialog(tourPlanBUS, tourPlanDTO, tourBUS,( (TourDTO)cbTour.getSelectedItem()).getIdTour());
        tourPlanDialog.setVisible(true);

        loadTable(selectedTour.getIdTour());
    }

    private void booking(){
        bookingBtn = ButtonFactory.create(
                !SessionManager.isLoggedIn() || SessionManager.hasRole(Role.CUSTOMER)
                        ? "Đặt tour" : "Tạo phiếu đặt",
                UIColors.BOOKING
        );
        bookingBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            String planId = row >= 0
                    ? tableModel.getValueAt(table.convertRowIndexToModel(row), 0).toString()
                    : null;
            // Sau khi đăng nhập, MainFrame dựng lại panel mới nên giữ lại cửa sổ cha
            Window owner = SwingUtilities.getWindowAncestor(this);

            MainFrame.requireLogin(this, () -> openBookingDialog(owner, planId));
        });
    }

    private void openBookingDialog(Window owner, String planId) {
        if (!SessionManager.hasPermission(Permission.CREATE_BOOKING)) {
            JOptionPane.showMessageDialog(owner,
                    "Tài khoản hiện tại không có quyền đặt tour.",
                    "Không đủ quyền",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (planId == null && !SessionManager.hasRole(Role.CUSTOMER)) {
            JOptionPane.showMessageDialog(owner, "Vui lòng chọn kế hoạch tour cần đặt.");
            return;
        }
        tourBookingDialog = new TourBookingDialog(
                WindowHelper.getParentFrame(this), true, TourBookingDialog.Mode.ADD, null, tourPlanBUS, planId);
        tourBookingDialog.setVisible(true);

        // Cập nhật số vé còn lại sau khi đặt
        TourDTO selectedTour = (TourDTO) cbTour.getSelectedItem();
        if (selectedTour != null) {
            loadTable(selectedTour.getIdTour());
        }
    }

    private void delete(){
        deleteBtn = ButtonFactory.create("Xóa kế hoạch tour", UIColors.DELETE);
        deleteBtn.setEnabled(false);
        deleteBtn.addActionListener(e ->{
            if (!requireManagePermission()) {
                return;
            }

            int row = table.getSelectedRow();
            if (row == -1){
                JOptionPane.showMessageDialog(this, "Vui lòng chọn kế hoạch tour cần xóa");
                return;
            }

            String maKHTour = tableModel.getValueAt(row, 0).toString();
            int confirm = JOptionPane.showConfirmDialog(this, "Xác nhận xóa?");
            if(confirm == JOptionPane.YES_OPTION){
                boolean result = tourPlanBUS.removeKeHoachTour(maKHTour);
                if(result)
                    JOptionPane.showMessageDialog(null, "Đã xóa kế hoạch tour có mã: " + maKHTour);
                else
                    JOptionPane.showMessageDialog(null, "Không thể xóa kế hoạch tour này");
                TourDTO selectedTour = (TourDTO) cbTour.getSelectedItem();
                loadTable(selectedTour.getIdTour());
            }
        });
    }

    private void edit(){
        editBtn = ButtonFactory.create("Chỉnh sửa", UIColors.EDIT);
        editBtn.setEnabled(false);
        editBtn.addActionListener(e -> {
            if(!requireManagePermission()) {
                return;
            }

            int row = table.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(this, "Vui lòng chọn kế hoạch tour cần sửa");
                return;
            }
            String maKHTour = tableModel.getValueAt(row, 0).toString();
            TourPlanDTO kt = tourPlanBUS.getById(maKHTour);
            openDiaLog(kt);
        });
    }

    private void viewDetail(){
        detailsBtn = ButtonFactory.create("Xem chi tiết", UIColors.VIEW);
        detailsBtn.setEnabled(false);
        detailsBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(this, "Vui lòng chọn kế hoạch tour để xem");
                return;
            }

            // Lấy mã kế hoạch tour của dòng đang chọn (không phải mã tour)
            String maKHTour = tableModel.getValueAt(table.convertRowIndexToModel(row), 0).toString();

            TourPlanDetailPanel dialog = new TourPlanDetailPanel(SwingUtilities.getWindowAncestor(this), maKHTour);
            dialog.setVisible(true);
        });
    }

    private void refresh(){
        refreshBtn = ButtonFactory.create("Làm mới", UIColors.REFRESH);
        refreshBtn.addActionListener(e -> {
            //load tours when press refresh
            toursModel = new DefaultComboBoxModel<>();
            toursModel = CBTourPresent();
            cbTour.setModel(toursModel);
            CBTourPresent();

            TourDTO selectedTour = (TourDTO) cbTour.getSelectedItem();
            assert selectedTour != null;
            loadTable(selectedTour.getIdTour());
        });
    }

    private void hasSelectedRow(){
        TableSelectionHelper.bindButtons(table, deleteBtn, editBtn, detailsBtn);
        // Khách (hoặc chưa đăng nhập) được đặt tour không cần chọn dòng; nhân viên phải chọn kế hoạch trước
        TableSelectionHelper.onSelectionChanged(table, selected ->
                bookingBtn.setEnabled(SessionManager.canRequestBooking()
                        && (!SessionManager.isLoggedIn() || SessionManager.hasRole(Role.CUSTOMER) || selected)));
    }

    private boolean requireManagePermission() {
        if (SessionManager.hasPermission(Permission.MANAGE_TOUR_PLAN)) {
            return true;
        }

        JOptionPane.showMessageDialog(
                this,
                "Bạn không có quyền quản lý kế hoạch tour.",
                "Không đủ quyền",
                JOptionPane.WARNING_MESSAGE
        );
        return false;
    }
}
