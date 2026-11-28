package org.toursalesmanager.dao;

import org.toursalesmanager.dto.StaffDTO;
import org.toursalesmanager.enums.Role;
import org.toursalesmanager.gui.helper.PasswordUtil;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class StaffDAO {
    public ArrayList<StaffDTO> getAllStaffs() {
        ArrayList<StaffDTO> dsNV = new ArrayList<>();
        String sql = "SELECT * FROM NhanVien";

        try (Connection conn = MyConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                dsNV.add(mapToNhanVien(rs));
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return dsNV;
    }

    public String getNextStaffId() {
        String sql = "SELECT MaNV FROM NhanVien";
        Pattern idPattern = Pattern.compile("^NV([0-9]+)$", Pattern.CASE_INSENSITIVE);
        long maxSequence = 0;
        int sequenceWidth = 3;

        try (Connection conn = MyConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Matcher matcher = idPattern.matcher(rs.getString("MaNV"));
                if (matcher.matches()) {
                    long sequence = Long.parseLong(matcher.group(1));
                    maxSequence = Math.max(maxSequence, sequence);
                    sequenceWidth = Math.max(sequenceWidth, matcher.group(1).length());
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Không thể tạo mã nhân viên tiếp theo", e);
        }

        long nextSequence = Math.addExact(maxSequence, 1);
        return String.format(Locale.ROOT, "NV%0" + sequenceWidth + "d", nextSequence);
    }

    // initialPassword: mật khẩu ban đầu dạng rõ, được băm trước khi lưu
    public boolean addStaff(StaffDTO nv, Role role, String initialPassword) {
        if (nv == null || nv.getIdStaff() == null || nv.getIdStaff().isBlank()) {
            throw new IllegalArgumentException("Thông tin nhân viên không hợp lệ");
        }
        if (role == null || role == Role.CUSTOMER) {
            throw new IllegalArgumentException("Vai trò nhân viên không hợp lệ");
        }

        String staffSql = """
                INSERT INTO NhanVien (MaNV, Ho, Ten, DiaChi, SDT, NgaySinh)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        String accountSql = """
                INSERT INTO taikhoan
                    (username, password, role, status, idstaff, idcustomer)
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        try (Connection conn = MyConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement pstmt = conn.prepareStatement(staffSql)) {
                    pstmt.setString(1, nv.getIdStaff());
                    pstmt.setString(2, nv.getFirstName());
                    pstmt.setString(3, nv.getLastName());
                    pstmt.setString(4, nv.getAddress());
                    pstmt.setString(5, nv.getPhoneNumber());
                    if (nv.getDob() != null) {
                        pstmt.setDate(6, Date.valueOf(nv.getDob()));
                    } else {
                        pstmt.setNull(6, Types.DATE);
                    }

                    if (pstmt.executeUpdate() != 1) {
                        conn.rollback();
                        return false;
                    }
                }

                try (PreparedStatement pstmt = conn.prepareStatement(accountSql)) {
                    pstmt.setString(1, nv.getIdStaff());
                    pstmt.setString(2, PasswordUtil.hash(initialPassword));
                    pstmt.setString(3, role.name());
                    pstmt.setString(4, "ACTIVE");
                    pstmt.setString(5, nv.getIdStaff());
                    pstmt.setNull(6, Types.VARCHAR);

                    if (pstmt.executeUpdate() != 1) {
                        conn.rollback();
                        return false;
                    }
                }

                conn.commit();
                return true;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public StaffDTO findStaffById(String maNV) {
        String sql = """
                SELECT nv.*, tk.role
                FROM NhanVien nv
                LEFT JOIN taikhoan tk
                    ON tk.idstaff = nv.MaNV
                    OR (tk.idstaff IS NULL AND tk.username = nv.MaNV)
                WHERE nv.MaNV = ?
                """;

        try (Connection conn = MyConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, maNV);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    StaffDTO staff = mapToNhanVien(rs);
                    staff.setRole(parseNullableRole(rs.getString("role")));
                    return staff;
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public List<StaffDTO> findStaff(String searchType, String keyword) {
        List<StaffDTO> list = new ArrayList<>();

        String column = switch (searchType) {
            case "Mã nhân viên" -> "MaNV";
            case "Họ tên"       -> "HoTen";
            case "Số điện thoại" -> "SDT";
            default -> throw new IllegalArgumentException(
                    "Loại tìm kiếm không hợp lệ: " + searchType
            );
        };

        String sql = "SELECT * FROM NhanVien WHERE " + column + " LIKE ?";

        try (Connection con = MyConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, "%" + keyword.trim() + "%");

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapToNhanVien(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Không thể tìm kiếm nhân viên", e);
        }

        return list;
    }

    public boolean updateStaff(StaffDTO nv, Role role) {
        if (nv == null || nv.getIdStaff() == null || nv.getIdStaff().isBlank()) {
            throw new IllegalArgumentException("Thông tin nhân viên không hợp lệ");
        }
        if (role == null || role == Role.CUSTOMER) {
            throw new IllegalArgumentException("Vai trò nhân viên không hợp lệ");
        }

        String staffExistsSql = "SELECT 1 FROM NhanVien WHERE MaNV = ? FOR UPDATE";
        String accountExistsSql = """
                SELECT 1 FROM taikhoan
                WHERE idstaff = ? OR (idstaff IS NULL AND username = ?)
                FOR UPDATE
                """;
        String updateStaffSql = """
                UPDATE NhanVien
                SET Ho = ?, Ten = ?, DiaChi = ?, SDT = ?, NgaySinh = ?
                WHERE MaNV = ?
                """;
        String updateRoleSql = """
                UPDATE taikhoan SET role = ?
                WHERE idstaff = ? OR (idstaff IS NULL AND username = ?)
                """;

        try (Connection conn = MyConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (!recordExists(conn, staffExistsSql, nv.getIdStaff())
                        || !recordExists(conn, accountExistsSql, nv.getIdStaff(), nv.getIdStaff())) {
                    conn.rollback();
                    return false;
                }

                try (PreparedStatement pstmt = conn.prepareStatement(updateStaffSql)) {
                    pstmt.setString(1, nv.getFirstName());
                    pstmt.setString(2, nv.getLastName());
                    pstmt.setString(3, nv.getAddress());
                    pstmt.setString(4, nv.getPhoneNumber());
                    if (nv.getDob() != null) {
                        pstmt.setDate(5, Date.valueOf(nv.getDob()));
                    } else {
                        pstmt.setNull(5, Types.DATE);
                    }
                    pstmt.setString(6, nv.getIdStaff());
                    pstmt.executeUpdate();
                }

                try (PreparedStatement pstmt = conn.prepareStatement(updateRoleSql)) {
                    pstmt.setString(1, role.name());
                    pstmt.setString(2, nv.getIdStaff());
                    pstmt.setString(3, nv.getIdStaff());
                    pstmt.executeUpdate();
                }

                conn.commit();
                return true;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    private boolean recordExists(Connection conn, String sql, String... values)
            throws SQLException {
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) {
                pstmt.setString(i + 1, values[i]);
            }
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean recordExists(String idStaff)
            throws SQLException {
        String sql = "SELECT 1 FROM NhanVien WHERE MaNV = ?";
        try (Connection conn = MyConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, idStaff);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean deleteStaff(String maNV) {

        String sql = "DELETE FROM NhanVien WHERE MaNV = ?";

        try (Connection conn = MyConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, maNV);
            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    private StaffDTO mapToNhanVien(ResultSet rs) throws SQLException {
        String maNV = rs.getString("MaNV");
        String ho = rs.getString("Ho");
        String ten = rs.getString("Ten");
        String diaChi = rs.getString("DiaChi");
        String sdt = rs.getString("SDT");
        Date dob = rs.getDate("NgaySinh");
        LocalDate ngaySinh = dob == null ? null : dob.toLocalDate();

        return new StaffDTO(maNV, ho, ten, diaChi, sdt, ngaySinh);
    }

    public ArrayList<StaffDTO> getAllStaffWithRole() {
        ArrayList<StaffDTO> result =
                new ArrayList<>();

        String sql = """
            SELECT
                nv.MaNV,
                nv.Ho,
                nv.Ten,
                nv.DiaChi,
                nv.SDT,
                nv.NgaySinh,
                tk.role
            FROM NhanVien nv
            LEFT JOIN taikhoan tk
                ON tk.idstaff = nv.MaNV
                OR (tk.idstaff IS NULL AND tk.username = nv.MaNV)
            """;

        try (
                Connection conn =
                        MyConnection.getConnection();

                PreparedStatement pstmt =
                        conn.prepareStatement(sql);

                ResultSet rs =
                        pstmt.executeQuery()
        ) {
            while (rs.next()) {
                Date dobValue =
                        rs.getDate("NgaySinh");

                LocalDate dob = dobValue == null
                        ? null
                        : dobValue.toLocalDate();

                StaffDTO staff = new StaffDTO(
                        rs.getString("MaNV"),
                        rs.getString("Ho"),
                        rs.getString("Ten"),
                        rs.getString("DiaChi"),
                        rs.getString("SDT"),
                        dob
                );

                Role role = parseNullableRole(
                        rs.getString("role")
                );
                staff.setRole(role);

                result.add(staff);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return result;
    }

    private Role parseNullableRole(String value)
            throws SQLException {

        if (value == null || value.isBlank()) {
            return null;
        }

        try {
            return Role.valueOf(
                    value.trim().toUpperCase()
            );
        } catch (IllegalArgumentException e) {
            throw new SQLException(
                    "Role không hợp lệ: " + value,
                    e
            );
        }
    }
}