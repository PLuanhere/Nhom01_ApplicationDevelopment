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
    /** Phần trăm x 1000: 8.25% = 8250. */
    private final long thueSuatVAT;
    private boolean daChon;

    public ChiTietBaoGia(String ma, BaoGia baoGia, DichVu dichVu, PhuTung phuTung,
                         String ten, String donVi, double soLuong, long donGia, boolean daChon) {
        this(ma, baoGia, dichVu, phuTung, ten, donVi, soLuong, donGia, daChon, 0L);
    }

    public ChiTietBaoGia(String ma, BaoGia baoGia, DichVu dichVu, PhuTung phuTung,
                         String ten, String donVi, double soLuong, long donGia, boolean daChon,
                         long thueSuatVAT) {
        if ((dichVu == null && phuTung == null) || ten == null || ten.isBlank() || donVi == null || donVi.isBlank()) {
            throw new IllegalArgumentException("Cần dịch vụ, tên và đơn vị của hạng mục.");
        }
        long luong = TinhTienVAT.soLuongPhanTram(soLuong);
        if (luong <= 0 || (!"lít".equals(donVi) && luong % 100 != 0) || donGia < 0) {
            throw new IllegalArgumentException("Số lượng phải dương, tối đa 2 số lẻ (chỉ lít được lẻ); giá không âm.");
        }
        maChiTiet = ma;
        this.baoGia = baoGia;
        this.dichVu = dichVu;
        this.phuTung = phuTung;
        tenHangMuc = ten;
        donViTinh = donVi;
        this.soLuong = luong / 100.0;
        this.donGia = donGia;
        this.daChon = daChon;
        this.thueSuatVAT = TinhTienVAT.kiemTraThueSuat(thueSuatVAT);
        TinhTienVAT.tongTien(soLuong, donGia, this.thueSuatVAT);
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

    public long getThueSuatVAT() {
        return thueSuatVAT;
    }

    public long getTienTruocThue() {
        return TinhTienVAT.tienTruocThue(soLuong, donGia);
    }

    public long getTienVAT() {
        return TinhTienVAT.tienVAT(soLuong, donGia, thueSuatVAT);
    }

    public long getThanhTien() {
        return TinhTienVAT.tongTien(soLuong, donGia, thueSuatVAT);
    }

    public boolean isDaChon() {
        return daChon;
    }

    public void setDaChon(boolean chon) {
        daChon = chon;
    }
}
