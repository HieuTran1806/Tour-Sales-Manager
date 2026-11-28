package org.toursalesmanager.dto;

import lombok.*;
import lombok.experimental.FieldDefaults;
import org.toursalesmanager.enums.PromotionStatus;

import java.time.LocalDate;

@NoArgsConstructor
@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PromotionDTO {
    String idPromotion;
    String promotionName;
    LocalDate startDate;
    LocalDate endDate;
    boolean hinhThucKM;
    float discount;
    String note;
    String statusCode;

    public PromotionDTO(String idPromotion, String promotionName, LocalDate startDate, LocalDate endDate,
                        boolean hinhThucKM, float discount, String note) {
        this(idPromotion, promotionName, startDate, endDate, hinhThucKM, discount, note, null);
    }

    public PromotionDTO(String idPromotion, String promotionName, LocalDate startDate, LocalDate endDate,
                        boolean hinhThucKM, float discount, String note, String statusCode) {
        this.idPromotion = idPromotion;
        this.promotionName = promotionName;
        this.startDate = startDate;
        this.endDate = endDate;
        this.hinhThucKM = hinhThucKM;
        this.discount = discount;
        this.note = note;
        this.statusCode = statusCode;
    }

    public String getStatus() {
        if ("DA_HUY".equalsIgnoreCase(statusCode)) {
            return PromotionStatus.CANCELLED.getLabel();
        }

        LocalDate today = LocalDate.now();
        if (today.isBefore(startDate)) {
            return PromotionStatus.NOT_STARTED.getLabel();
        }
        if (today.isAfter(endDate)) {
            return PromotionStatus.EXPIRED.getLabel();
        }
        return PromotionStatus.ACTIVE.getLabel();
    }

    @Override
    public String toString(){
        return idPromotion + " - Giảm" + discount + "%";
    }
}
