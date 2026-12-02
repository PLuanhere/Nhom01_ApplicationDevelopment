package entity;

public enum TrangThaiGiaoDich {
    CHO_XAC_NHAN,
    THANH_CONG,
    THAT_BAI;

    public static TrangThaiGiaoDich tuMaCSDL(String maCSDL) {
        if (maCSDL == null || maCSDL.isBlank()) {
            throw new IllegalArgumentException("Mã trạng thái giao dịch không được để trống.");
        }
        try {
            return valueOf(maCSDL.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Mã trạng thái giao dịch không hợp lệ: " + maCSDL, ex);
        }
    }

    public String getMaCSDL() {
        return name();
    }
}