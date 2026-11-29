package org.toursalesmanager.dao;
import org.toursalesmanager.dto.InvoiceDTO;

import java.math.BigDecimal;
import java.sql.*;
import java.util.*;
import java.time.LocalDate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class InvoiceDAO {
    public ArrayList<InvoiceDTO> getDsHoaDon(){
        return getDsHoaDon(false);
    }

    public ArrayList<InvoiceDTO> getDsHoaDon(boolean includeHidden){
        ArrayList<InvoiceDTO> list= new ArrayList<>();

        String sql = "SELECT * FROM HoaDon" + (includeHidden ? "" : " WHERE isDeleted = FALSE");

        try(Connection conn= MyConnection.getConnection();
            PreparedStatement ps=conn.prepareStatement(sql);
            ResultSet rs=ps.executeQuery()){
            while(rs.next()){
                InvoiceDTO hd=maptoHd(rs);
                list.add(hd);
            }
        }catch(SQLException e){
            e.printStackTrace();
        }
        return list;
    }

    public InvoiceDAO() {
    }

    public InvoiceDTO getInvoiceById(String mahd){
        String sql="SELECT * FROM HOADON where mahd=?";
        try(Connection conn= MyConnection.getConnection();
            PreparedStatement ps=conn.prepareStatement(sql)){
            ps.setString(1, mahd);
            ResultSet rs=ps.executeQuery();
            if(rs.next()){
                return maptoHd(rs);
            }
        }catch(SQLException e){
            e.printStackTrace();
        }
        return null;
    }

    public boolean hideInvoice(String idInvoice) {
        String sql = "UPDATE hoadon SET isDeleted = TRUE WHERE mahd = ? AND isDeleted = FALSE";
        return updateHiddenStatus(sql, idInvoice);
    }

    public boolean restoreInvoice(String idInvoice) {
        String sql = "UPDATE hoadon SET isDeleted = FALSE WHERE mahd = ? AND isDeleted = TRUE";
        return updateHiddenStatus(sql, idInvoice);
    }

    private boolean updateHiddenStatus(String sql, String idInvoice) {
        try (Connection conn = MyConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idInvoice);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new IllegalStateException("Không thể cập nhật trạng thái ẩn của hóa đơn.", e);
        }
    }

    public String getNextInvoiceId() {
        String sql = "SELECT mahd FROM hoadon";
        Pattern idPattern = Pattern.compile("^HD([0-9]+)$", Pattern.CASE_INSENSITIVE);
        long maxSequence = 0;
        int sequenceWidth = 3;

        try (Connection conn = MyConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Matcher matcher = idPattern.matcher(rs.getString("mahd"));
                if (matcher.matches()) {
                    long sequence = Long.parseLong(matcher.group(1));
                    maxSequence = Math.max(maxSequence, sequence);
                    sequenceWidth = Math.max(sequenceWidth, matcher.group(1).length());
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Không thể tạo mã hóa đơn tiếp theo", e);
        }

        long nextSequence = Math.addExact(maxSequence, 1);
        return String.format(
                Locale.ROOT,
                "HD%0" + sequenceWidth + "d",
                nextSequence
        );
    }

    public InvoiceDTO maptoHd(ResultSet rs) throws SQLException{
        String mahd=rs.getString("MaHD");
        String makhtour = rs.getString("MaKHTour");
        String makhdi = rs.getString("MaKHangDat");
        BigDecimal tongtien =rs.getBigDecimal("TongTien");
        String manv=rs.getString("MaNV");
        LocalDate ngay =LocalDate.parse(rs.getDate("ngay").toString());
        int soluong=rs.getInt("soluong");
        String makm=rs.getString("makm");
        boolean hidden = rs.getBoolean("isDeleted");

        return new InvoiceDTO(mahd, makhtour, makhdi, manv,ngay,soluong, makm, tongtien, hidden);
    }

    public boolean addInvoice(InvoiceDTO hd) {
        if(getInvoiceById(hd.getIdInvoice()) != null) {
            return false;
        }

        String sqlhd = "Insert into hoadon(mahd,makhtour,makhangdat,manv, ngay,soluong, makm, tongtien) values(?,?,?,?,?,?,?,?)";
        Connection conn = null;

        try {
            conn = MyConnection.getConnection();

            try (PreparedStatement ps = conn.prepareStatement(sqlhd)) {
                ps.setString(1, hd.getIdInvoice());
                ps.setString(2, hd.getIdTourPlan());
                ps.setString(3, hd.getIdCustomer());
                ps.setString(4, hd.getIdStaff());
                ps.setDate(5, java.sql.Date.valueOf(hd.getDate()));
                ps.setInt(6, hd.getTickets());
                ps.setString(7, hd.getIdPromotion());
                ps.setBigDecimal(8, hd.getCostTotal());

                int rowAffected = ps.executeUpdate();
                return rowAffected > 0;
            }

        } catch (SQLException ex) {
            ex.printStackTrace();
        } finally {
            if (conn != null) {
                try {
                    conn.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
        }
        return false;
    }

    public boolean deleteInvoice(InvoiceDTO hd){
        return hd != null && hideInvoice(hd.getIdInvoice());
    }

    public ArrayList<InvoiceDTO> advanceFinding(String column, String key, boolean includeHidden){
        ArrayList<InvoiceDTO> ds = new ArrayList<>();
        String sql = "SELECT * FROM Hoadon WHERE " + column + " LIKE ?"
                + (includeHidden ? "" : " AND isDeleted = FALSE");

        try(Connection conn= MyConnection.getConnection();
            PreparedStatement ps=conn.prepareStatement(sql)){
            ps.setString(1, "%"+key+"%");
            ResultSet rs=ps.executeQuery();

            while(rs.next()){
                ds.add(maptoHd(rs));
            }
        }catch(SQLException e){
            e.printStackTrace();
        }
        return ds;
    }

    public boolean updateInvoice(InvoiceDTO hd){
        String sqlhd ="Update hoadon set makhtour=?,makhangdat=?,manv=?,ngay=?,soluong=?, makm=?,tongtien=? "
                + "where mahd=? AND isDeleted = FALSE";

        try(Connection conn= MyConnection.getConnection();
            PreparedStatement ps = conn.prepareStatement(sqlhd)){
            ps.setString(1, hd.getIdTourPlan());
            ps.setString(2, hd.getIdCustomer());
            ps.setString(3, hd.getIdStaff());
            ps.setDate(4, java.sql.Date.valueOf(hd.getDate()));
            ps.setInt(5, hd.getTickets());
            ps.setString(6, hd.getIdPromotion());
            ps.setBigDecimal(7, hd.getCostTotal());
            ps.setString(8, hd.getIdInvoice());
            return ps.executeUpdate()>0;
        }catch(SQLException e){
            e.printStackTrace();
        }
        return false;
    }

    public float getPrice(String makht){
        float gia=0;
        String sql ="Select t.dongia from kehoachtour k join tour t on k.matour = t.matour where k.makhtour=?";
        try(Connection conn= MyConnection.getConnection();
            PreparedStatement ps=conn.prepareStatement(sql)){
            ps.setString(1, makht);
            ResultSet rs=ps.executeQuery();
            if(rs.next()){
                gia=rs.getFloat("Dongia");
            }}
        catch(SQLException e){
            e.printStackTrace();
        }
        return gia;
    }

    public ArrayList<InvoiceDTO> advanceFinding(String column, String key){
        return advanceFinding(column, key, false);
    }

    public ArrayList<InvoiceDTO> getHdtheoNgay(java.util.Date ngay, boolean includeHidden){
        ArrayList<InvoiceDTO> ds =new ArrayList<>();
        String sql ="Select * from Hoadon where ngay=?"
                + (includeHidden ? "" : " AND isDeleted = FALSE");

        try(Connection conn= MyConnection.getConnection();
            PreparedStatement ps=conn.prepareStatement(sql)){
            ps.setDate(1, new java.sql.Date(ngay.getTime()));
            ResultSet rs=ps.executeQuery();

            while(rs.next()){
                InvoiceDTO hd=maptoHd(rs);
                ds.add(hd);
            }
        }catch(SQLException e){
            e.printStackTrace();
        }
        return ds;
    }

    public ArrayList<InvoiceDTO> getHdtheoNgay(java.util.Date ngay){
        return getHdtheoNgay(ngay, false);
    }

    public int getTongChiDuKien(LocalDate tungay, LocalDate denngay){
        int tongchi=0;
        String sql ="Select sum(tongchidukien)as tong from kehoachtour where makhtour in ("+"select distinct makhtour from hoadon where ngay between ? and ?)";
        try(Connection conn= MyConnection.getConnection();
            PreparedStatement ps=conn.prepareStatement(sql)){

            ps.setDate(1, java.sql.Date.valueOf(tungay));
            ps.setDate(2, java.sql.Date.valueOf(denngay));
            ResultSet rs=ps.executeQuery();
            if(rs.next()){
                tongchi=rs.getInt("tong");
            }
        }catch (SQLException ex) {
            ex.printStackTrace();
        }
        return tongchi;
    }

    public int getTongThu(LocalDate tungay, LocalDate denngay){
        int tong=0;
        String sql ="Select sum(tongtien) as tong from hoadon where ngay between ? and ?";
        try(Connection conn= MyConnection.getConnection();
            PreparedStatement ps=conn.prepareStatement(sql)){
            ps.setDate(1, java.sql.Date.valueOf(tungay));
            ps.setDate(2, java.sql.Date.valueOf(denngay));
            ResultSet rs =ps.executeQuery();
            if(rs.next()){
                tong=rs.getInt("tong");
            }
        }catch (SQLException ex) {
            ex.printStackTrace();
        }
        return tong;
    }

    public int[] getTongThuTungThang(int nam){
        int[] tongtien=new int[12];
        String sql ="Select month(ngay) as thang, sum(tongtien) as tong from hoadon where year(ngay)=? group by month(ngay)";
        try(Connection conn = MyConnection.getConnection();
            PreparedStatement ps=conn.prepareStatement(sql)){
            ps.setInt(1, nam);
            ResultSet rs =ps.executeQuery();
            while(rs.next()){
                int thang=rs.getInt("thang");
                int tong=rs.getInt("tong");
                if(thang>=1 && thang<=12){
                    tongtien[thang-1]=tong;
                }
            }
        }catch (SQLException ex) {
            ex.printStackTrace();
        }
        return tongtien;
    }

    public int [] getTongChiTungThang(int nam) {
        int[] tongtien = new int[12];
        String sql = "Select month(h.ngay) as thang, sum(distinct k.tongchi) as tong from hoadon h join kehoachtour k"
                + " on k.makhtour=h.makhtour where year(h.ngay)=? group by month(h.ngay)";
        try (Connection conn = MyConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, nam);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                int thang = rs.getInt("thang");
                int tong = rs.getInt("tong");
                if (thang >= 1 && thang <= 12) {
                    tongtien[thang - 1] = tong;
                }
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return tongtien;
    }
}