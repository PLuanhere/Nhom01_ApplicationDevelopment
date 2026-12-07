package entity;

import java.util.Objects;

/**
 * Dòng chi tiết hóa đơn lưu snapshot hạng mục tại thời điểm lập.
 *
 * <p>Chi tiết hóa đơn không giữ tham chiếu đến danh mục {@link DichVu} hoặc
 * {@link PhuTung}. Nhờ đó, việc đổi tên, đơn vị tính hoặc giá danh mục sau này
 * không làm thay đổi nội dung hóa đơn lịch sử.</p>
 */
public class ChiTietHoaDon {

    private String maChiTietHD;
    private HoaDon hoaDon;
    private LoaiDongHoaDon loaiDong;
    private String tenHangMuc;
    private String donViTinh;
    private double soLuong;
    private long donGia;
    /** Phần trăm x 1000: 8.25% = 8250. */
    private final long thueSuatVAT;

    public ChiTietHoaDon() {
        thueSuatVAT = 0L;
    }

    public ChiTietHoaDon(String maChiTietHD, HoaDon hoaDon, LoaiDongHoaDon loaiDong,
                         String tenHangMuc, String donViTinh, double soLuong, long donGia) {
        this(maChiTietHD, hoaDon, loaiDong, tenHangMuc, donViTinh, soLuong, donGia, 0L);
    }

    public ChiTietHoaDon(String maChiTietHD, HoaDon hoaDon, LoaiDongHoaDon loaiDong,
                         String tenHangMuc, String donViTinh, double soLuong, long donGia,
                         long thueSuatVAT) {
        setMaChiTietHD(maChiTietHD);
        setHoaDon(hoaDon);
        setLoaiDong(loaiDong);
        setTenHangMuc(tenHangMuc);
        setDonViTinh(donViTinh);
        setSoLuong(soLuong);
        setDonGia(donGia);
        this.thueSuatVAT = TinhTienVAT.kiemTraThueSuat(thueSuatVAT);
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
        long luong = TinhTienVAT.soLuongPhanTram(soLuong);
        if (luong <= 0) {
            throw new IllegalArgumentException("Số lượng phải lớn hơn 0.");
        }
        this.soLuong = luong / 100.0;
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

}
