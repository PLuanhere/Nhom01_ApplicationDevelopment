package entity;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;

// Phiếu tiếp nhận cùng khách hàng và xe, dùng trong danh sách kiểm tra.
public class PhieuTiepNhan {
    private final String maPhieu;
    private final KhachHang khachHang;
    private final Xe xe;
    private final String yeuCauKhachHang;
    private final LocalDateTime thoiGianNhan;
    private final LocalDateTime gioHen;
    private final PhieuTiepNhan phieuGoc;
    private final boolean xeQuayLai;
    private final boolean daKiemTra;
    private final boolean phieuMoi;
    private NhanVien nhanVienKiemTra;
    private String trangThaiPhanCong = "";
    private long soKm;
    private String tinhTrangBanDau = "";
    private String taiSanGuiKem = "";

    public PhieuTiepNhan(String ma, Xe xe, long km, String tinhTrang, String taiSan, String yeuCau,
                          LocalDateTime lucNhan, NhanVien kiemTra, String phanCong, LocalDateTime duKien) {
        this(ma, xe, km, tinhTrang, taiSan, yeuCau, lucNhan, kiemTra, phanCong, duKien, null);
    }

    public PhieuTiepNhan(String ma, Xe xe, long km, String tinhTrang, String taiSan, String yeuCau,
                          LocalDateTime lucNhan, NhanVien kiemTra, String phanCong, LocalDateTime duKien,
                          PhieuTiepNhan goc) {
        this(ma, xe.getKhachHang(), xe, yeuCau, lucNhan, duKien, goc, goc != null, false, true);
        soKm = km;
        tinhTrangBanDau = tinhTrang;
        taiSanGuiKem = taiSan;
        nhanVienKiemTra = kiemTra;
        trangThaiPhanCong = phanCong;
    }

    public NhanVien getNhanVienKiemTra() {
        return nhanVienKiemTra;
    }
    public String getTrangThaiPhanCong() {
        return trangThaiPhanCong;
    }
    public long getSoKm() {
        return soKm;
    }
    public String getTinhTrangBanDau() {
        return tinhTrangBanDau;
    }
    public String getTaiSanGuiKem() {
        return taiSanGuiKem;
    }

    public PhieuTiepNhan(String maPhieu, KhachHang khachHang, Xe xe, String yeuCauKhachHang,
                          LocalDateTime thoiGianNhan, LocalDateTime gioHen, PhieuTiepNhan phieuGoc,
                         boolean xeQuayLai, boolean daKiemTra, boolean phieuMoi) {
        this.maPhieu = maPhieu;
        this.khachHang = khachHang;
        this.xe = xe;
        this.yeuCauKhachHang = yeuCauKhachHang;
        this.thoiGianNhan = thoiGianNhan;
        this.gioHen = gioHen;
        this.phieuGoc = phieuGoc;
        this.xeQuayLai = xeQuayLai;
        this.daKiemTra = daKiemTra;
        this.phieuMoi = phieuMoi;
    }

    public String getMaPhieu() {
        return maPhieu;
    }
    public KhachHang getKhachHang() {
        return khachHang;
    }
    public Xe getXe() {
        return xe;
    }
    public String getYeuCauKhachHang() {
        return yeuCauKhachHang;
    }
    public LocalDateTime getThoiGianNhan() {
        return thoiGianNhan;
    }
    public LocalDateTime getGioHen() {
        return gioHen;
    }
    public PhieuTiepNhan getPhieuGoc() {
        return phieuGoc;
    }
    public boolean isXeQuayLai() {
        return xeQuayLai;
    }
    public boolean isDaKiemTra() {
        return daKiemTra;
    }
    public boolean isPhieuMoi() {
        return phieuMoi;
    }

    // Tính số phút trễ từ giờ hẹn tại thời điểm hiển thị.
    public long tinhSoPhutTre(LocalDateTime hienTai) {
        if (daKiemTra || gioHen == null || !gioHen.isBefore(hienTai)) {
            return 0;
        }
        return Math.max(1, Duration.between(gioHen, hienTai).toMinutes());
    }

    @Override public boolean equals(Object o) {
        return this == o || o instanceof PhieuTiepNhan && maPhieu != null && maPhieu.equals(((PhieuTiepNhan) o).maPhieu);
    }
    @Override public int hashCode() {
        return Objects.hashCode(maPhieu);
    }
}
