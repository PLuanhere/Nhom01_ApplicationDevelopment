package entity;

public enum LoaiDongHoaDon {
    CONG_SUA_CHUA,
    PHU_TUNG,
    PHAT_SINH;

    public static LoaiDongHoaDon tuMaCSDL(String maCSDL) {
        if (maCSDL == null || maCSDL.isBlank()) {
            throw new IllegalArgumentException("Mã loại dòng hóa đơn không được để trống.");
        }
        try {
            return valueOf(maCSDL.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Mã loại dòng hóa đơn không hợp lệ: " + maCSDL, ex);
        }
    }

    public String getMaCSDL() {
        return name();
    }
}