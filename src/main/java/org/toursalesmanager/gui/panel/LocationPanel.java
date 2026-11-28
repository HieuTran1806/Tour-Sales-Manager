package org.toursalesmanager.gui.panel;

import org.toursalesmanager.gui.helper.TableLayoutHelper;

import org.toursalesmanager.gui.helper.TableSelectionHelper;

import java.awt.*;
import java.awt.event.*;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Locale;

import com.toedter.calendar.JDateChooser;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import org.toursalesmanager.enums.LocationDeleteResult;
import org.toursalesmanager.enums.Permission;
import org.toursalesmanager.gui.component.ButtonFactory;
import org.toursalesmanager.gui.dialog.LocationDialog;
import org.toursalesmanager.bus.*;
import org.toursalesmanager.dto.*;
import org.toursalesmanager.gui.helper.UIColors;
import org.toursalesmanager.login.SessionManager;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;

@FieldDefaults(level = AccessLevel.PRIVATE)
public class LocationPanel extends JPanel {
    // define variables
    JButton resetBtn, editBtn, addBtn, deleteBtn;

    JComboBox<String> cbtim;

    JScrollPane jScrollPane2;

    JLabel lbname, lbtim;

    JPanel pnlfooter, pnlheader, pnltable, pnlsearch;

    JTable tbldd;

    JDateChooser txtdate;

    JTextField txttendd;

    DefaultTableModel model;
    LocationBUS bus;

    public LocationPanel() {
        initComponents();
        bus=new LocationBUS();
        txtdate.setVisible(false);
        model = (DefaultTableModel) tbldd.getModel();
        loadData();
        TableSelectionHelper.bindButtons(tbldd, this::requireManagePermission, deleteBtn, editBtn);
    }

    private void loadData(java.util.Date ngay){
        model.setRowCount(0);

        ArrayList<LocationDTO> ds =bus.getDstheongay(ngay);
        if(ds==null) return;
        for(LocationDTO dd: ds){
            model.addRow(new Object[]{
                    dd.getIdLocation(), dd.getLocationName(), dd.getAddress(),dd.getNation()});
        }
    }
    private void loadData(){
        model.setRowCount(0);

        ArrayList<LocationDTO> ds = bus.getAllLocations();
        if(ds==null) return;
        for(LocationDTO dd: ds){
            model.addRow(new Object[]{
                    dd.getIdLocation() ,dd.getLocationName(),dd.getAddress(),dd.getNation()});
        }
    }

    private void loadData(String ma){
        model.setRowCount(0);

        ArrayList<LocationDTO> ds = bus.getAllLocations();
        if(ds==null) return;
        String query = normalizeSearchText(ma);
        String searchField = String.valueOf(cbtim.getSelectedItem());
        for(LocationDTO dd: ds){
            String value;
            if ("Địa chỉ".equals(searchField)) {
                value = dd.getAddress();
            } else if ("Quốc gia".equals(searchField)) {
                value = dd.getNation();
            } else {
                value = dd.getLocationName();
            }
            if (!normalizeSearchText(value).contains(query)) {
                continue;
            }
            model.addRow(new Object[]{
                    dd.getIdLocation(), dd.getLocationName(),dd.getAddress(),dd.getNation()});
        }
    }

    private String normalizeSearchText(String value) {
        if (value == null) {
            return "";
        }
        return Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .replace('đ', 'd')
                .replace('Đ', 'D')
                .toLowerCase(Locale.ROOT);
    }

    private void initComponents() {
        boolean canManageLocation = requireManagePermission();

        pnlheader = new JPanel();
        lbname = new JLabel();
        pnlsearch = new JPanel();
        lbtim = new JLabel();
        cbtim = new JComboBox<>();
        txttendd = new JTextField();
        txtdate = new com.toedter.calendar.JDateChooser();
        pnlfooter = new JPanel();
        addBtn = new JButton();
        deleteBtn = new JButton();
        editBtn = new JButton();
        resetBtn = new JButton();
        pnltable = new JPanel();
        jScrollPane2 = new JScrollPane();
        tbldd = new JTable();
        TableLayoutHelper.autoFit(tbldd);

        setLayout(new BorderLayout());

        pnlheader.setLayout(new BorderLayout());

        lbname.setFont(new Font("Arial", 0, 18)); // NOI18N
        lbname.setHorizontalAlignment(SwingConstants.CENTER);
        lbname.setText("Quản lý địa điểm");
        pnlheader.add(lbname, BorderLayout.CENTER);

        lbtim.setText("Tìm theo:");
        pnlsearch.add(lbtim);

        cbtim.setModel(new DefaultComboBoxModel<>(new String[] { "Tên địa điểm", "Địa chỉ", "Quốc gia" }));
        cbtim.addItemListener(new ItemListener() {
            public void itemStateChanged(ItemEvent evt) {
                cbTimItemStateChanged(evt);
            }
        });
        pnlsearch.add(cbtim);

        txttendd.setColumns(20);
        txttendd.addKeyListener(new KeyAdapter() {
            public void keyReleased(KeyEvent evt) {
                txtTenDdKeyReleased(evt);
            }
        });
        pnlsearch.add(txttendd);

        txtdate.addPropertyChangeListener(new PropertyChangeListener() {
            public void propertyChange(PropertyChangeEvent evt) {
                txtDatePropertyChange(evt);
            }
        });
        pnlsearch.add(txtdate);

        pnlheader.add(pnlsearch, BorderLayout.PAGE_END);

        add(pnlheader, BorderLayout.PAGE_START);

        addLocation();
        addBtn.setVisible(canManageLocation);
        pnlfooter.add(addBtn);

        deleteLocation();
        deleteBtn.setVisible(canManageLocation);
        pnlfooter.add(deleteBtn);

        updateLocation();
        editBtn.setVisible(canManageLocation);
        pnlfooter.add(editBtn);

        refresh();
        pnlfooter.add(resetBtn);

        add(pnlfooter, BorderLayout.PAGE_END);

        pnltable.setBorder(BorderFactory.createEmptyBorder(1, 10, 1, 10));
        pnltable.setLayout(new BorderLayout());

        tbldd.setModel(new DefaultTableModel(
                new Object [][] {
                        {null, null, null},
                        {null, null, null},
                        {null, null, null},
                        {null, null, null}
                },
                new String [] {
                        "Mã địa điểm" ,"Tên địa điểm", "Địa chỉ", "Quốc gia"
                }
        ));
        tbldd.setPreferredSize(null);
        jScrollPane2.setViewportView(tbldd);

        pnltable.add(jScrollPane2, BorderLayout.CENTER);

        add(pnltable, BorderLayout.CENTER);
    }// </editor-fold>//GEN-END:initComponents

    private void addLocation(){
        addBtn = ButtonFactory.create("Thêm địa điểm", UIColors.ADD);
        addBtn.addActionListener(v -> {
            if (!requireManagePermission()) {
                JOptionPane.showMessageDialog(this, "Bạn không có quyền thêm địa điểm.");
                return;
            }

            LocationDialog ddd=new LocationDialog();
            ddd.setModal(true);
            ddd.setVisible(true);
            loadData();
        });
    }

    private void updateLocation(){
        editBtn = ButtonFactory.create("Sửa", UIColors.EDIT);
        editBtn.setEnabled(false);
        editBtn.addActionListener(v -> {
            if(!requireManagePermission()) {
                JOptionPane.showMessageDialog(this, "Bạn không có quyền sửa địa điểm.");
                return;
            }

            int row=tbldd.getSelectedRow();
            if(row!=-1){
                String maDiaDiem = tbldd.getValueAt(row, 0).toString().trim();
                LocationDTO dd =bus.timDiaDiemTheoMa(maDiaDiem);

                LocationDialog ddd=new LocationDialog(dd);
                ddd.setModal(true);
                ddd.setVisible(true);

                loadData();
            }
        });
    }

    private void deleteLocation(){
        deleteBtn = ButtonFactory.create("Xóa", UIColors.DELETE);
        deleteBtn.setEnabled(false);
        deleteBtn.addActionListener(v -> {
            if (!requireManagePermission()) {
                JOptionPane.showMessageDialog(this, "Bạn không có quyền xóa địa điểm.");
                return;
            }

            int row=tbldd.getSelectedRow();
            if(row != -1){
                String maDiaDiem =model.getValueAt(row, 0).toString();
                LocationDTO dd=bus.timDiaDiemTheoMa(maDiaDiem); if(dd==null){
                    JOptionPane.showMessageDialog(this, "Lỗi không tìm thấy");
                    return;
                }
                if(JOptionPane.showConfirmDialog(this, "Xóa địa điểm?","Xác nhận",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION){
                    LocationDeleteResult result = bus.xoaDiaDiem(dd);
                    switch (result) {
                        case DELETED ->
                                JOptionPane.showMessageDialog(this, "Xóa địa điểm thành công.");
                        case IN_USE ->
                                JOptionPane.showMessageDialog(this,
                                        "Không thể xóa địa điểm vì đang có tour sử dụng địa điểm này. "
                                                + "Vui lòng xử lý các tour liên quan trước.",
                                        "Không thể xóa địa điểm",
                                        JOptionPane.WARNING_MESSAGE);
                        case NOT_FOUND ->
                                JOptionPane.showMessageDialog(this,
                                        "Địa điểm không còn tồn tại hoặc đã được xóa.",
                                        "Không tìm thấy địa điểm",
                                        JOptionPane.WARNING_MESSAGE);
                        case FAILED ->
                                JOptionPane.showMessageDialog(this,
                                        "Xóa địa điểm thất bại do lỗi hệ thống.",
                                        "Lỗi",
                                        JOptionPane.ERROR_MESSAGE);
                    }
                    loadData();
                }
            }else{ // row == -1
                JOptionPane.showMessageDialog(this, "Vui lòng chọn địa điểm cần xóa");
            }
        });
    }

    private void refresh(){
        resetBtn = ButtonFactory.create("Làm mới", UIColors.REFRESH);
        resetBtn.addActionListener(v -> {
            txttendd.setText("");
            loadData();
        });
    }

    private void txtTenDdKeyReleased(KeyEvent evt) {
        loadData(txttendd.getText().trim());
    }

    private void cbTimItemStateChanged(ItemEvent evt) {
        if (evt.getStateChange() != ItemEvent.SELECTED) {
            return;
        }
        String chose=cbtim.getSelectedItem().toString().trim();
        if(chose.equals("Ngày thực hiện")){
            txttendd.setVisible(false);
            txtdate.setVisible(true);
        }
        else{
            txttendd.setVisible(true);
            txtdate.setVisible(false);
        }
        loadData(txttendd.getText().trim());
    }

    private void txtDatePropertyChange(PropertyChangeEvent evt) {
        // TODO add your handling code here:
        if ("date".equals(evt.getPropertyName())) {
            java.util.Date ngay = txtdate.getDate();
            if (ngay != null) {
                loadData(ngay);
            } else {
                loadData();
            }
        }
    }

    private boolean requireManagePermission() {
        return SessionManager.hasPermission(Permission.MANAGE_LOCATION);
    }
}