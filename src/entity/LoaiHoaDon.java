package entity;

public enum LoaiHoaDon {
    CHINH,
    BO_SUNG,
    MIEN_THU;

    public static LoaiHoaDon tuMaCSDL(String maCSDL) {
        if (maCSDL == null || maCSDL.isBlank()) {
            throw new IllegalArgumentException("Mã loại hóa đơn không được để trống.");
        }
        try {
            return valueOf(maCSDL.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Mã loại hóa đơn không hợp lệ: " + maCSDL, ex);
        }
    }

    public String getMaCSDL() {
        return name();
    }
}