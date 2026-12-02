package entity;

public class ChiTietHoaDon {

    private String maChiTietHD;
    private String maHoaDon;
    private LoaiDongHoaDon loaiDong;
    private String tenHangMuc;
    private String donViTinh;
    private double soLuong;
    private long donGia;

    public ChiTietHoaDon() {
    }

    public ChiTietHoaDon(String maChiTietHD, String maHoaDon, LoaiDongHoaDon loaiDong, String tenHangMuc,
                        String donViTinh, double soLuong, long donGia) {
        setMaChiTietHD(maChiTietHD);
        setMaHoaDon(maHoaDon);
        setLoaiDong(loaiDong);
        setTenHangMuc(tenHangMuc);
        setDonViTinh(donViTinh);
        setSoLuong(soLuong);
        setDonGia(donGia);
    }

    public String getMaChiTietHD() {
        return maChiTietHD;
    }

    public void setMaChiTietHD(String maChiTietHD) {
        this.maChiTietHD = batBuocCoNoiDung(maChiTietHD, "Mã chi tiết hóa đơn");
    }

    public String getMaHoaDon() {
        return maHoaDon;
    }

    public void setMaHoaDon(String maHoaDon) {
        this.maHoaDon = batBuocCoNoiDung(maHoaDon, "Mã hóa đơn");
    }

    public LoaiDongHoaDon getLoaiDong() {
        return loaiDong;
    }

    public void setLoaiDong(LoaiDongHoaDon loaiDong) {
        if (loaiDong == null) {
            throw new IllegalArgumentException("Loại dòng hóa đơn không được để trống.");
        }
        this.loaiDong = loaiDong;
    }

    public String getTenHangMuc() {
        return tenHangMuc;
    }

    public void setTenHangMuc(String tenHangMuc) {
        this.tenHangMuc = batBuocCoNoiDung(tenHangMuc, "Tên hạng mục");
    }

    public String getDonViTinh() {
        return donViTinh;
    }

    public void setDonViTinh(String donViTinh) {
        this.donViTinh = batBuocCoNoiDung(donViTinh, "Đơn vị tính");
    }

    public double getSoLuong() {
        return soLuong;
    }

    public void setSoLuong(double soLuong) {
        if (!Double.isFinite(soLuong) || soLuong <= 0) {
            throw new IllegalArgumentException("Số lượng phải là số hữu hạn lớn hơn 0.");
        }
        this.soLuong = soLuong;
    }

    public long getDonGia() {
        return donGia;
    }

    public void setDonGia(long donGia) {
        if (donGia < 0) {
            throw new IllegalArgumentException("Đơn giá không được âm.");
        }
        this.donGia = donGia;
    }

    public long getThanhTien() {
        return Math.round(soLuong * donGia);
    }

    private String batBuocCoNoiDung(String giaTri, String tenTruong) {
        if (giaTri == null || giaTri.isBlank()) {
            throw new IllegalArgumentException(tenTruong + " không được để trống.");
        }
        return giaTri.trim();
    }
}