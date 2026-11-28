package org.toursalesmanager.bus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import org.toursalesmanager.dao.PromotionDAO;
import org.toursalesmanager.dao.PromotionalInvoiceDAO;
import org.toursalesmanager.dao.PromotionalTourDAO;
import org.toursalesmanager.dto.PromotionDTO;
import org.toursalesmanager.dto.PromotionalInvoiceDTO;
import org.toursalesmanager.dto.KMTourDTO;
import org.toursalesmanager.enums.Permission;
import org.toursalesmanager.login.SessionManager;

import java.util.*;

@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PromotionBUS {
    ArrayList<PromotionDTO> dsCTrinhKM;
    PromotionDAO dao;

    public PromotionBUS() {
        dao = new PromotionDAO();
        this.dsCTrinhKM = dao.getDsCTrinhKM();
    }

    public ArrayList<PromotionDTO> getAllPromotions(){
        return dao.getDsCTrinhKM();
    }

    public String getNextPromotionId() {
        if (!SessionManager.hasPermission(Permission.MANAGE_PROMOTION)) {
            throw new SecurityException("Bạn không có quyền thêm chương trình khuyến mãi.");
        }
        return dao.getNextPromotionId();
    }

    public boolean timCTrinhKM(PromotionDTO ct) {
        for (PromotionDTO c : dsCTrinhKM) {
            if (c.getIdPromotion().equals(ct.getIdPromotion())) {
                return true;
            }
        }
        return false;
    }

    public boolean themCTrinhKM(PromotionDTO ct) {
        if (!SessionManager.hasPermission(Permission.MANAGE_PROMOTION)) {
            throw new SecurityException(
                    "Bạn không có quyền thêm chương trình khuyến mãi."
            );
        }
        // Kiểm tra trùng mã
        if (dao.timCTrinhKM(ct.getIdPromotion()) != null) return false;

        boolean resultCha = dao.themCTrinhKM(ct);
        if (!resultCha) return false;

        boolean resultCon = false;
        try {
            if (ct instanceof KMTourDTO) {
                PromotionalTourDAO daoTour = new PromotionalTourDAO();
                resultCon = daoTour.themKMTour((KMTourDTO) ct);
            } else if (ct instanceof PromotionalInvoiceDTO) {
                PromotionalInvoiceDAO daoKmhd = new PromotionalInvoiceDAO();
                resultCon = daoKmhd.themKMHD((PromotionalInvoiceDTO) ct);
            } else {
                // Trường hợp chỉ có CTrinhKM (không có chi tiết)
                resultCon = true;
            }

            // Nếu thêm chi tiết thất bại (false), rollback thủ công
            if (!resultCon) {
                dao.xoaCTrinhKM(ct.getIdPromotion());
                return false;
            }
        } catch (Exception e) {
            // Có lỗi phát sinh (ví dụ SQLException), rollback
            dao.xoaCTrinhKM(ct.getIdPromotion());
            e.printStackTrace();
            return false;
        }

        // Cập nhật danh sách nội bộ
        dsCTrinhKM.add(ct);
        return true;
    }

    public PromotionDTO getFullCTrinhKM(String maKM) {
        PromotionDTO basic = dao.timCTrinhKM(maKM);
        if (basic == null) return null;
        PromotionDTO full;
        if (basic.isHinhThucKM()) {
            PromotionalInvoiceDAO daoHD = new PromotionalInvoiceDAO();
            full = daoHD.timKMHD(maKM);
        } else {
            PromotionalTourDAO daoTour = new PromotionalTourDAO();
            full = daoTour.timKMTour(maKM);
        }
        if (full != null) {
            full.setStatusCode(basic.getStatusCode());
        }
        return full;
    }

    public boolean huyCTrinhKM(String maKM) {
        if (!SessionManager.hasPermission(Permission.MANAGE_PROMOTION)) {
            throw new SecurityException("Bạn không có quyền hủy chương trình khuyến mãi.");
        }
        PromotionDTO ct = timCTrinhKM(maKM);
        if (ct == null || "DA_HUY".equalsIgnoreCase(ct.getStatusCode())) return false;

        boolean result = dao.huyCTrinhKM(maKM);
        if (result) {
            ct.setStatusCode("DA_HUY");
        }
        return result;
    }

    public boolean xoaCTrinhKM(String maKM) {
        if (!SessionManager.hasPermission(Permission.MANAGE_PROMOTION)) {
            throw new SecurityException(
                    "Bạn không có quyền xóa chương trình khuyến mãi."
            );
        }

        PromotionDTO ct = timCTrinhKM(maKM);
        if (ct == null) return false;

        boolean result = false;
        if (ct instanceof KMTourDTO) {
            PromotionalTourDAO daoTour = new PromotionalTourDAO();
            result = daoTour.xoaKMTour(maKM);
        } else if (ct instanceof PromotionalInvoiceDTO) {
            PromotionalInvoiceDAO daoKmhd = new PromotionalInvoiceDAO();
            result = daoKmhd.xoaKMHD(maKM);
        } else {
            result = dao.xoaCTrinhKM(maKM);
        }

        if (result) {
            dsCTrinhKM.remove(ct);
        }
        return result;
    }

    public boolean suaCTrinhKM(PromotionDTO ct) {
        if (!requireManagePermission()) {
            throw new SecurityException(
                    "Bạn không có quyền sửa chương trình khuyến mãi."
            );
        }

        boolean result = false;
        if (ct instanceof KMTourDTO) {
            PromotionalTourDAO daoTour = new PromotionalTourDAO();
            result = daoTour.suaKMTour((KMTourDTO) ct);
        } else if (ct instanceof PromotionalInvoiceDTO) {
            PromotionalInvoiceDAO daoKmhd = new PromotionalInvoiceDAO();
            result = daoKmhd.suaKMHD((PromotionalInvoiceDTO) ct);
        } else {
            result = dao.suaCTrinhKM(ct);
        }

        if (result) {
            // Cập nhật trong danh sách nội bộ
            for (int i = 0; i < dsCTrinhKM.size(); i++) {
                if (dsCTrinhKM.get(i).getIdPromotion().equals(ct.getIdPromotion())) {
                    dsCTrinhKM.set(i, ct);
                    break;
                }
            }
        }
        return result;
    }

    public PromotionDTO timCTrinhKM(String maKM) {
        for (PromotionDTO ct : dsCTrinhKM) {
            if (ct.getIdPromotion().equals(maKM)) {
                return ct;
            }
        }
        return null; // Không tìm thấy
    }

    public ArrayList<PromotionDTO> searchCTrinhKM(String loai, String keyword) {
        ArrayList<PromotionDTO> result = new ArrayList<>();
        for (PromotionDTO ct : dsCTrinhKM) {
            switch (loai) {
                case "Tất cả":
                    if (ct.getIdPromotion().toLowerCase().contains(keyword.toLowerCase())
                            || ct.getPromotionName().toLowerCase().contains(keyword.toLowerCase())) {
                        result.add(ct);
                    }
                    break;
                case "KMHD":
                    if (ct.isHinhThucKM() && (ct.getIdPromotion().toLowerCase().contains(keyword.toLowerCase())||ct.getPromotionName().toLowerCase().contains(keyword.toLowerCase()))) {
                        result.add(ct);
                    }
                    break;
                case "KMTour":
                    if (!ct.isHinhThucKM() && (ct.getIdPromotion().toLowerCase().contains(keyword.toLowerCase())||ct.getPromotionName().toLowerCase().contains(keyword.toLowerCase()))) {
                        result.add(ct);
                    }
                    break;
            }
        }
        return result;
    }

    private boolean requireManagePermission() {
        return SessionManager.hasPermission(Permission.MANAGE_PROMOTION);
    }

}