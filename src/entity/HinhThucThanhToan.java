package entity;

public enum HinhThucThanhToan {
    TIEN_MAT("TIEN_MAT"),
    MIEN_THU("MIEN_THU");

    private final String maCSDLHienTai;

    HinhThucThanhToan(String maCSDLHienTai) {
        this.maCSDLHienTai = maCSDLHienTai;
    }

    public String getMaCSDL() {
        return maCSDLHienTai;
    }

    public static HinhThucThanhToan tuMaCSDL(String maCSDL) {
        if (maCSDL == null || maCSDL.isBlank()) {
            throw new IllegalArgumentException("Mã hình thức thanh toán không được để trống.");
        }

        String maChuanHoa = maCSDL.trim().toUpperCase();
        for (HinhThucThanhToan hinhThuc : values()) {
            if (hinhThuc.maCSDLHienTai.equals(maChuanHoa)) {
                return hinhThuc;
            }
        }
        throw new IllegalArgumentException("Hình thức thanh toán không hợp lệ: " + maCSDL);
    }
}