/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package org.toursalesmanager.dao;
import org.toursalesmanager.dto.LocationDTO;
import org.toursalesmanager.enums.LocationDeleteResult;
import java.util.*;
import java.sql.*;
import java.util.Date;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.Locale;

public class LocationDAO {

    public ArrayList<LocationDTO> getAllLocations() {
        ArrayList<LocationDTO> ds =new ArrayList<>();

        String sql ="Select * from Diadiem";
        try(Connection conn= MyConnection.getConnection();
            PreparedStatement ps=conn.prepareStatement(sql)){
            ResultSet rs=ps.executeQuery();
            while(rs.next()){
                LocationDTO dd=maptoDiaDiem(rs);
                ds.add(dd);
            }
        }catch(SQLException e){
            e.printStackTrace();
        }
        return ds;
    }

    public LocationDTO maptoDiaDiem(ResultSet rs) throws SQLException{
        String madiadiem = rs.getString("MaDiaDiem");
        String tendd = rs.getString("TenDiaDiem");
        String diachi=rs.getString("DiaChi");
        String quocgia =rs.getString("QuocGia");

        return new LocationDTO(madiadiem,tendd,diachi,quocgia);
    }

    public String getNextLocationId() {
        String sql = "SELECT MaDiaDiem FROM DiaDiem";
        Pattern idPattern = Pattern.compile("^DD([0-9]+)$", Pattern.CASE_INSENSITIVE);
        long maxSequence = 0;
        int sequenceWidth = 2;

        try (Connection conn = MyConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Matcher matcher = idPattern.matcher(rs.getString("MaDiaDiem"));
                if (matcher.matches()) {
                    long sequence = Long.parseLong(matcher.group(1));
                    maxSequence = Math.max(maxSequence, sequence);
                    sequenceWidth = Math.max(sequenceWidth, matcher.group(1).length());
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Không thể tạo mã địa điểm tiếp theo", e);
        }

        long nextSequence = Math.addExact(maxSequence, 1);
        return String.format(Locale.ROOT, "DD%0" + sequenceWidth + "d", nextSequence);
    }

    public boolean themDiaDiem(LocationDTO dd){
        String sql = "Insert into DiaDiem(MaDiaDiem,TenDiaDiem,DiaChi,QuocGia) Values (?,?,?,?) ";

        try(Connection conn= MyConnection.getConnection();
            PreparedStatement ps=conn.prepareStatement(sql)){
            ps.setNString(1, dd.getIdLocation());
            ps.setNString(2,dd.getLocationName());
            ps.setNString(3,dd.getAddress());
            ps.setNString(4,dd.getNation());

            return ps.executeUpdate()>0;
        }catch(SQLException e){
            e.printStackTrace();
            return false;
        }
    }

    public LocationDeleteResult xoaDiaDiem(LocationDTO dd){
        String checkSql = "SELECT 1 FROM tour WHERE madiadiem = ? LIMIT 1";
        String deleteSql = "DELETE FROM DiaDiem WHERE MaDiaDiem = ?";

        try(Connection conn= MyConnection.getConnection()){
            try (PreparedStatement ps = conn.prepareStatement(checkSql)) {
                ps.setString(1, dd.getIdLocation());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return LocationDeleteResult.IN_USE;
                    }
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(deleteSql)) {
                ps.setString(1, dd.getIdLocation());
                return ps.executeUpdate() > 0
                        ? LocationDeleteResult.DELETED
                        : LocationDeleteResult.NOT_FOUND;
            }
        }catch(SQLException e){
            if (e.getSQLState() != null && e.getSQLState().startsWith("23")) {
                return LocationDeleteResult.IN_USE;
            }
            e.printStackTrace();
            return LocationDeleteResult.FAILED;
        }
    }

    public boolean suaDiaDiem(LocationDTO dd){
        String sql ="Update DiaDiem set tendiadiem=?, DiaChi=?,QuocGia=? where madiadiem=?";

        try(Connection conn= MyConnection.getConnection();
            PreparedStatement ps=conn.prepareStatement(sql)){
            ps.setNString(1, dd.getLocationName());
            ps.setNString(2,dd.getAddress());
            ps.setNString(3,dd.getNation());
            ps.setNString(4,dd.getIdLocation());
            return ps.executeUpdate()>0;
        }catch(SQLException e){
            e.printStackTrace();
        }
        return false;
    }

    public ArrayList<LocationDTO> getDstheongay(Date ngay){
        ArrayList<LocationDTO> dd=new ArrayList<>();
        String sql ="Select * from DiaDiem where ngaythuchien=?";
        try(Connection conn= MyConnection.getConnection();
            PreparedStatement ps=conn.prepareStatement(sql)){
            ps.setDate(1, new java.sql.Date(ngay.getTime()));
            ResultSet rs=ps.executeQuery();
            while(rs.next()){
                LocationDTO dddto=maptoDiaDiem(rs);
                dd.add(dddto);
            }
        }catch(SQLException e){
            return null;
        }
        return dd;
    }
    public ArrayList<LocationDTO> getDstheoDiaChi(String diachi){
        ArrayList<LocationDTO> ds=new ArrayList<>();
        String sql ="Select * from DiaDiem where diachi like";
        try(Connection conn = MyConnection.getConnection();
            PreparedStatement ps =conn.prepareStatement(sql)){
            ps.setString(1,"%"+diachi+"%");
            ResultSet rs=ps.executeQuery();
            while(rs.next()){
                LocationDTO dd=maptoDiaDiem(rs);
                ds.add(dd);
            }
        }catch (SQLException e){
            e.printStackTrace();
        }
        return ds;
    }

    public ArrayList<LocationDTO> getDstheoQuocGia(String diachi){
        ArrayList<LocationDTO> ds=new ArrayList<>();

        String sql="Select * from DiaDiem where quocgia like ?";

        try(Connection conn= MyConnection.getConnection();
            PreparedStatement ps= conn.prepareStatement(sql)){
            ps.setString(1,"%"+diachi+"%");
            ResultSet rs=ps.executeQuery();
            while(rs.next()){
                LocationDTO dd=maptoDiaDiem(rs);
                ds.add(dd);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return ds;
    }
}