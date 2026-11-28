package org.toursalesmanager.enums;

public enum PromotionStatus {
    NOT_STARTED("Chưa bắt đầu"),
    ACTIVE("Đang áp dụng"),
    EXPIRED("Hết hạn"),
    CANCELLED("Đã hủy");

    private final String label;

    PromotionStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static PromotionStatus fromDatabase(String value) {
        if ("DA_HUY".equalsIgnoreCase(value)) {
            return CANCELLED;
        }
        return null;
    }
}
