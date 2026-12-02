package entity;

import java.util.Objects;

/**
 * Dòng chi tiết hóa đơn lưu snapshot tên hạng mục, đơn vị tính và đơn giá tại thời điểm lập.
 */
public class ChiTietHoaDon {

    private String maChiTietHD;
    private HoaDon hoaDon;
    private LoaiDongHoaDon loaiDong;
    private DichVu dichVu;
    private PhuTung phuTung;
    private String tenHangMuc;
    private String donViTinh;
    private double soLuong;
    private long donGia;

    public ChiTietHoaDon() {
    }

    public ChiTietHoaDon(String maChiTietHD, HoaDon hoaDon, LoaiDongHoaDon loaiDong,
                         DichVu dichVu, PhuTung phuTung, String tenHangMuc,
                        String donViTinh, double soLuong, long donGia) {
        setMaChiTietHD(maChiTietHD);
        setHoaDon(hoaDon);
        setLoaiDong(loaiDong);
        setDichVu(dichVu);
        setPhuTung(phuTung);
        setTenHangMuc(tenHangMuc);
        setDonViTinh(donViTinh);
        setSoLuong(soLuong);
        setDonGia(donGia);
        kiemTraNguonHangMuc();
    }

    public String getMaChiTietHD() {
        return maChiTietHD;
    }

    public void setMaChiTietHD(String maChiTietHD) {
        this.maChiTietHD = batBuocCoNoiDung(maChiTietHD, "Mã chi tiết hóa đơn");
    }

    public HoaDon getHoaDon() {
        return hoaDon;
    }

    public void setHoaDon(HoaDon hoaDon) {
        if (hoaDon == null || hoaDon.getMaHoaDon() == null || hoaDon.getMaHoaDon().isBlank()) {
            throw new IllegalArgumentException("Hóa đơn không hợp lệ.");
        }
        this.hoaDon = hoaDon;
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

    public DichVu getDichVu() { return dichVu; }
    public void setDichVu(DichVu dichVu) { this.dichVu = dichVu; }
    public PhuTung getPhuTung() { return phuTung; }
    public void setPhuTung(PhuTung phuTung) { this.phuTung = phuTung; }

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

    @Override
    public boolean equals(Object doiTuong) {
        if (this == doiTuong) {
            return true;
        }
        if (!(doiTuong instanceof ChiTietHoaDon)) {
            return false;
        }
        ChiTietHoaDon chiTietKhac = (ChiTietHoaDon) doiTuong;
        return maChiTietHD != null && maChiTietHD.equals(chiTietKhac.maChiTietHD);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(maChiTietHD);
    }

    private String batBuocCoNoiDung(String giaTri, String tenTruong) {
        if (giaTri == null || giaTri.isBlank()) {
            throw new IllegalArgumentException(tenTruong + " không được để trống.");
        }
        return giaTri.trim();
    }

    private void kiemTraNguonHangMuc() {
        if (loaiDong == null) return;
        if (loaiDong == LoaiDongHoaDon.CONG_SUA_CHUA && dichVu == null) {
            throw new IllegalArgumentException("Dòng công sửa chữa phải tham chiếu dịch vụ.");
        }
        if (loaiDong == LoaiDongHoaDon.PHU_TUNG && phuTung == null) {
            throw new IllegalArgumentException("Dòng phụ tùng phải tham chiếu phụ tùng.");
        }
        if (dichVu != null && phuTung != null) {
            throw new IllegalArgumentException("Một dòng hóa đơn không được đồng thời tham chiếu dịch vụ và phụ tùng.");
        }
    }
}