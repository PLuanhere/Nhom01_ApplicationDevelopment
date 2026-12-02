package entity;

public enum TrangThaiHoaDon {
    CHO_THANH_TOAN,
    DA_THANH_TOAN,
    MIEN_THU_0D;

    public static TrangThaiHoaDon tuMaCSDL(String maCSDL) {
        if (maCSDL == null || maCSDL.isBlank()) {
            throw new IllegalArgumentException("Mã trạng thái hóa đơn không được để trống.");
        }
        try {
            return valueOf(maCSDL.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Mã trạng thái hóa đơn không hợp lệ: " + maCSDL, ex);
        }
    }

    public String getMaCSDL() {
        return name();
    }
}