
package org.toursalesmanager.gui.panel;

import org.toursalesmanager.gui.helper.TableSelectionHelper;

import com.toedter.calendar.JDateChooser;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import org.toursalesmanager.dto.*;
import org.toursalesmanager.bus.*;
import org.toursalesmanager.enums.Permission;
import org.toursalesmanager.gui.component.ButtonFactory;
import org.toursalesmanager.gui.dialog.*;
import org.toursalesmanager.gui.helper.*;
import org.toursalesmanager.login.SessionManager;

import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.Date;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@FieldDefaults(level = AccessLevel.PRIVATE)
public class InvoicePanel extends JPanel {
    JButton viewDetailBtn, refreshBtn, editBtn, addBtn, deleteBtn, exportBtn;

    JComboBox<String> cbtim;

    JScrollPane jScrollPane1;

    JLabel lbname, lbtim;

    JPanel pnlfooter, pnlheader, pnlsearch, pnltable;

    JTable tblhoadon;

    JDateChooser txtday;
    JTextField txttim;

    InvoiceBUS bus;
    DefaultTableModel model;
    InvoiceDTO invoiceDTO;
    CustomerBUS customerBUS;
    TourPlanBUS tourPlanBUS;
    PromotionBUS promotionBUS;
    StaffBUS staffBUS;

    public InvoicePanel() {
        bus = new InvoiceBUS();
        customerBUS = new CustomerBUS();
        tourPlanBUS = new TourPlanBUS();
        promotionBUS = new PromotionBUS();
        staffBUS = new StaffBUS();
        initComponents();
        model=(DefaultTableModel) tblhoadon.getModel();
        txtday.setVisible(false);
        loadData();
        TableSelectionHelper.bindButtons(tblhoadon, editBtn, deleteBtn, viewDetailBtn);
    }

    private void loadData(){
        model.setRowCount(0);

        ArrayList<InvoiceDTO> ds = bus.getAllInvoices();
        if(ds==null) return;
        for(InvoiceDTO hd: ds){
            model.addRow(new Object[]{
                    hd.getIdInvoice(),hd.getIdTourPlan(),hd.getIdCustomer(),hd.getIdStaff(), DateHelper.toString(hd.getDate()),hd.getTickets(), hd.getIdPromotion(),String.format("%.0f",hd.getCostTotal())
            });
        }
    }
    private void loadData(Date ngay){
        model.setRowCount(0);

        ArrayList<InvoiceDTO> ds =bus.getHDtheongay(ngay);
        if(ds==null) return;
        for(InvoiceDTO hd: ds){
            model.addRow(new Object[]{
                    hd.getIdInvoice(),hd.getIdTourPlan(),hd.getIdCustomer(),hd.getIdStaff(),DateHelper.toString(hd.getDate()),hd.getTickets(),hd.getIdPromotion(),String.format("%.0f",hd.getCostTotal())
            });
        }
    }
    private void loadData(String loai,String key){
        model.setRowCount(0);

        ArrayList<InvoiceDTO> ds =bus.timNangcao(loai, key);
        if(ds==null) return;
        for(InvoiceDTO hd: ds){
            model.addRow(new Object[]{
                    hd.getIdInvoice(),hd.getIdTourPlan(),hd.getIdCustomer(),hd.getIdStaff(),DateHelper.toString(hd.getDate()),hd.getTickets(), hd.getIdPromotion(),hd.getCostTotal()
            });
        }
    }

    private void initComponents() {
        boolean canManageInvoice = SessionManager.hasPermission(Permission.MANAGE_INVOICE);

        pnlheader = new JPanel();
        lbname = new JLabel();
        pnlsearch = new JPanel();
        lbtim = new JLabel();
        cbtim = new JComboBox<>();
        txttim = new JTextField();
        txtday = new com.toedter.calendar.JDateChooser();
        pnlfooter = new JPanel();
        addBtn = new JButton();
        deleteBtn = new JButton();
        editBtn = new JButton();
        viewDetailBtn = new JButton();
        refreshBtn = new JButton();
        exportBtn = new JButton();
        pnltable = new JPanel();
        jScrollPane1 = new JScrollPane();
        tblhoadon = new JTable();
        TableLayoutHelper.moneyColumns(tblhoadon, "Tổng tiền");

        setLayout(new BorderLayout());

        pnlheader.setLayout(new BorderLayout());

        lbname.setFont(UIFontHelper.PAGE_TITLE); // NOI18N
        lbname.setHorizontalAlignment(SwingConstants.CENTER);
        lbname.setText("QUẢN LÝ HÓA ĐƠN");
        pnlheader.add(lbname, BorderLayout.CENTER);

        lbtim.setText("Tìm theo:");
        pnlsearch.add(lbtim);

        cbtim.setModel(new DefaultComboBoxModel<>(new String[] { "Mã hóa đơn", "Mã kế hoạch tour", "Mã khách hàng đặt", "Mã nhân viên", "Ngày" }));
        cbtim.addItemListener(new ItemListener() {
            public void itemStateChanged(ItemEvent evt) {
                cbtimItemStateChanged(evt);
            }
        });
        pnlsearch.add(cbtim);

        txttim.setColumns(10);
        txttim.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent evt) {
                txttimActionPerformed(evt);
            }
        });
        txttim.addKeyListener(new KeyAdapter() {
            public void keyReleased(KeyEvent evt) {
                txttimKeyReleased(evt);
            }
        });
        pnlsearch.add(txttim);

        txtday.setPreferredSize(new Dimension(90, 22));
        txtday.addPropertyChangeListener(new java.beans.PropertyChangeListener() {
            public void propertyChange(java.beans.PropertyChangeEvent evt) {
                txtdayPropertyChange(evt);
            }
        });
        txtday.addKeyListener(new KeyAdapter() {
            public void keyReleased(KeyEvent evt) {
                txtdayKeyReleased(evt);
            }
        });
        pnlsearch.add(txtday);

        pnlheader.add(pnlsearch, BorderLayout.PAGE_END);

        add(pnlheader, BorderLayout.NORTH);

        addInvoice();
        addBtn.setVisible(canManageInvoice);
        pnlfooter.add(addBtn);

        deleteInvoice();
        deleteBtn.setVisible(canManageInvoice);
        pnlfooter.add(deleteBtn);

        updateInvoice();
        editBtn.setVisible(canManageInvoice);
        pnlfooter.add(editBtn);

        viewDetail();
        pnlfooter.add(viewDetailBtn);

        refresh();
        pnlfooter.add(refreshBtn);

        exportToExcel();
        pnlfooter.add(exportBtn);

        add(pnlfooter, BorderLayout.PAGE_END);

        pnltable.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        pnltable.setLayout(new BorderLayout());

        tblhoadon.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        tblhoadon.setModel(new DefaultTableModel(
                new Object [][] {

                },
                new String [] {
                        "Mã hóa đơn", "Mã kế hoạch tour", "Mã khách hàng đặt", "Mã nhân viên", "Ngày", "Số lượng", "Khuyến mãi","Tổng tiền"
                }
        ) {
            boolean[] canEdit = new boolean [] {
                    false, false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblhoadon.setRowSelectionAllowed(true);
        tblhoadon.setColumnSelectionAllowed(false);
        tblhoadon.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent evt) {
                tblhoadonMouseClicked(evt);
            }
        });
        jScrollPane1.setViewportView(tblhoadon);
        tblhoadon.getColumnModel().getSelectionModel().setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        if (tblhoadon.getColumnModel().getColumnCount() > 0) {
            tblhoadon.getColumnModel().getColumn(0).setPreferredWidth(120);
            tblhoadon.getColumnModel().getColumn(1).setPreferredWidth(120);
            tblhoadon.getColumnModel().getColumn(2).setPreferredWidth(120);
            tblhoadon.getColumnModel().getColumn(3).setPreferredWidth(120);
            tblhoadon.getColumnModel().getColumn(4).setPreferredWidth(120);
            tblhoadon.getColumnModel().getColumn(5).setPreferredWidth(120);
            tblhoadon.getColumnModel().getColumn(6).setPreferredWidth(120);
            tblhoadon.getColumnModel().getColumn(6).setPreferredWidth(120);
        }

        pnltable.add(jScrollPane1, BorderLayout.CENTER);

        add(pnltable, BorderLayout.CENTER);
    }

    private void addInvoice(){
        addBtn = ButtonFactory.create("Thêm hóa đơn", UIColors.ADD);
        addBtn.addActionListener(v -> {
            if (!requireManagePermission()) {
                return;
            }
            openDiaLog(null);
        });
    }

    private void openDiaLog(InvoiceDTO invoiceDTO){
        InvoiceDialog invoiceDialog = new InvoiceDialog(bus, tourPlanBUS, customerBUS,
                promotionBUS, staffBUS, invoiceDTO);
        invoiceDialog.setModal(true);
        invoiceDialog.setVisible(true);
        loadData();
    }

    private void deleteInvoice(){
        deleteBtn = ButtonFactory.create("Xóa hóa đơn", UIColors.DELETE);
        deleteBtn.setEnabled(false);
        deleteBtn.addActionListener(v -> {
            if (!requireManagePermission()) {
                return;
            }

            try{
                int row =tblhoadon.getSelectedRow();

                if(row==-1){
                    JOptionPane.showMessageDialog(this, "Vui lòng chọn hóa đơn cần xóa");
                    return;
                }
                int cf =JOptionPane.showConfirmDialog(this, "Bạn có muốn xóa không?","Xác nhận",JOptionPane.YES_NO_OPTION);
                if(cf==JOptionPane.YES_OPTION){
                    String ma = tblhoadon.getValueAt(row, 0).toString();
                    if(bus.deleteInvoice(ma)){
                        DefaultTableModel model=(DefaultTableModel) tblhoadon.getModel();

                        model.removeRow(row);
                        loadData();
                        JOptionPane.showMessageDialog(this, "Xóa thành công");
                    }

                }
            }catch(Exception ex){
                ex.printStackTrace();
            }
        });
    }

    private void updateInvoice(){
        editBtn = ButtonFactory.create("Chỉnh sửa hóa đơn", UIColors.EDIT);
        editBtn.setEnabled(false);
        editBtn.addActionListener(v -> {
            if (!requireManagePermission()) {
                return;
            }

            int row =tblhoadon.getSelectedRow();
            if(row==-1){
                JOptionPane.showMessageDialog(this, "Vui lòng chọn dòng cần sửa");
                return;
            }
            String ma =tblhoadon.getValueAt(row, 0).toString().trim();
            InvoiceDTO hd=bus.getInvoiceById(ma);
            if(hd!=null){
                InvoiceDialog hdd=new InvoiceDialog(bus, tourPlanBUS, customerBUS,
                        promotionBUS, staffBUS, hd);
                hdd.setModal(true);
                hdd.setVisible(true);
                loadData();
            }else{
                JOptionPane.showMessageDialog(this, "Không tìm thấy dữ liệu hóa đơn");
            }
        });
    }

    private void viewDetail(){
        viewDetailBtn = ButtonFactory.create("Xem chi tiết", UIColors.VIEW);
        viewDetailBtn.addActionListener(v -> {
            int row=tblhoadon.getSelectedRow();
            if(row!=-1){
                String ma =tblhoadon.getValueAt(row, 0).toString().trim();
                NhapCTHD nhap=new NhapCTHD(ma);
                nhap.setModal(true);
                nhap.setVisible(true);
            } else {
                JOptionPane.showMessageDialog(this, "Vui lòng chọn hóa đơn cần xem chi tiết.");
            }
        });
    }

    private void refresh(){
        refreshBtn = ButtonFactory.create("Làm mới", UIColors.REFRESH);
        refreshBtn.addActionListener(v -> {
            loadData();
        });
    }

    private void exportToExcel(){
        exportBtn = ButtonFactory.create("Xuất excel", UIColors.EXPORT_EXCEL);
        exportBtn.addActionListener(v -> {
            String date = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
            ExcelHelper.xuatHoaDon(tblhoadon, this, "Danh sách hóa đơn",
                    "HoaDon_DanhSach_" + date);
        });
    }

    private void txttimActionPerformed(ActionEvent evt) {
        // TODO add your handling code here:
    }

    private void txttimKeyReleased(KeyEvent evt) {
        if ("Ngày".equals(cbtim.getSelectedItem())) {
            return;
        }
        String text=txttim.getText().trim();
        String loai =cbtim.getSelectedItem().toString().trim();
        loadData(loai, text);
    }

    private void cbtimItemStateChanged(ItemEvent evt) {
        // TODO add your handling code here:
        String item=cbtim.getSelectedItem().toString();
        if(item.equals("Ngày")){
            txttim.setVisible(false);
            txtday.setVisible(true);
        }else{
            txttim.setVisible(true);
            txtday.setVisible(false);
        }
    }

    private void txtdayKeyReleased(KeyEvent evt) {
        // TODO add your handling code here:
    }

    private void txtdayPropertyChange(java.beans.PropertyChangeEvent evt) {
        if ("date".equals(evt.getPropertyName()) && txtday.getDate() != null) {
            loadData(txtday.getDate());
        }
    }

    private void tblhoadonMouseClicked(MouseEvent evt) {
        // TODO add your handling code here:
        int row=tblhoadon.getSelectedRow();
        if(row == -1) {
            return;
        }
        String ma =tblhoadon.getValueAt(row, 0).toString().trim();
        if(evt.getClickCount()==2){
            int cf=JOptionPane.showConfirmDialog(this, "Bạn có muốn xuất excel dòng này không?");
            if(cf==JOptionPane.YES_OPTION){
                String date = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
                ExcelHelper.xuatMotHoaDon(tblhoadon, row, this, ma,
                        "HoaDon_" + ma + "_" + date);
            }
        }
    }

    private boolean requireManagePermission() {
        if (!SessionManager.hasPermission(Permission.MANAGE_INVOICE)) {
            JOptionPane.showMessageDialog(this, "Bạn không có quyền quản lý hóa đơn.");
            return false;
        }
        return true;
    }
}