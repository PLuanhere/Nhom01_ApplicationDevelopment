package entity;

/** Snapshot một dòng giá; vật tư giữ dịch vụ sử dụng để cấp kho đúng hạng mục. */
public class ChiTietBaoGia {
    private String maChiTiet;
    private BaoGia baoGia;
    private final DichVu dichVu;
    private final PhuTung phuTung;
    private final String tenHangMuc;
    private final String donViTinh;
    private final double soLuong;
    private final long donGia;
    private boolean daChon;

    public ChiTietBaoGia(String ma, BaoGia baoGia, DichVu dichVu, PhuTung phuTung,
                         String ten, String donVi, double soLuong, long donGia, boolean daChon) {
        if ((dichVu == null && phuTung == null) || ten == null || ten.isBlank() || donVi == null || donVi.isBlank()) {
            throw new IllegalArgumentException("Cần dịch vụ, tên và đơn vị của hạng mục.");
        }
        if (!Double.isFinite(soLuong) || soLuong <= 0 || soLuong > 99999999.99
                || Math.abs(soLuong * 100 - Math.rint(soLuong * 100)) > 0.00001
                || (!"lít".equals(donVi) && soLuong % 1 != 0) || donGia < 0
                || !Double.isFinite(soLuong * donGia) || soLuong * donGia >= Long.MAX_VALUE) {
            throw new IllegalArgumentException("Số lượng phải dương, tối đa 2 số lẻ (chỉ lít được lẻ); giá không âm.");
        }
        maChiTiet = ma;
        this.baoGia = baoGia;
        this.dichVu = dichVu;
        this.phuTung = phuTung;
        tenHangMuc = ten;
        donViTinh = donVi;
        this.soLuong = soLuong;
        this.donGia = donGia;
        this.daChon = daChon;
    }

    public String getMaChiTiet() {
        return maChiTiet;
    }
    public void setMaChiTiet(String ma) {
        maChiTiet = ma;
    }
    public BaoGia getBaoGia() {
        return baoGia;
    }
    public void setBaoGia(BaoGia gia) {
        baoGia = gia;
    }
    public DichVu getDichVu() {
        return dichVu;
    }
    public PhuTung getPhuTung() {
        return phuTung;
    }
    public String getLoai() {
        return phuTung == null ? "DICH_VU" : "PHU_TUNG";
    }
    public String getTenHangMuc() {
        return tenHangMuc;
    }
    public String getDonViTinh() {
        return donViTinh;
    }
    public double getSoLuong() {
        return soLuong;
    }
    public long getDonGia() {
        return donGia;
    }
    public long getThanhTien() {
        return Math.round(soLuong * donGia);
    }
    public boolean isDaChon() {
        return daChon;
    }
    public void setDaChon(boolean chon) {
        daChon = chon;
    }
}
