package entity;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Giao dịch thanh toán của hóa đơn, hỗ trợ tiền mặt, chuyển khoản và miễn thu 0 đồng.
 */
public class GiaoDichThanhToan {

    private String maGiaoDich;
    private HoaDon hoaDon;
    private HinhThucThanhToan hinhThuc;
    private long soTienPhaiThu;
    private long soTienKhachDua;
    private String noiDungChuyenKhoan;
    private String maThamChieuGateway;
    private TrangThaiGiaoDich trangThai;
    private NhanVien nguoiThucHien;
    private LocalDateTime thoiDiemThanhToan;

    public GiaoDichThanhToan() {
    }

    public GiaoDichThanhToan(String maGiaoDich, HoaDon hoaDon, HinhThucThanhToan hinhThuc, long soTienPhaiThu,
                             long soTienKhachDua, String noiDungChuyenKhoan, String maThamChieuGateway,
                             TrangThaiGiaoDich trangThai, NhanVien nguoiThucHien, LocalDateTime thoiDiemThanhToan) {
        this.maGiaoDich = batBuocCoNoiDung(maGiaoDich, "Mã giao dịch");
        this.hoaDon = batBuocCoHoaDon(hoaDon);
        this.hinhThuc = batBuocCoHinhThuc(hinhThuc);
        this.soTienPhaiThu = kiemTraTienKhongAm(soTienPhaiThu, "Số tiền phải thu");
        this.soTienKhachDua = kiemTraTienKhongAm(soTienKhachDua, "Số tiền khách đưa");
        this.noiDungChuyenKhoan = chuanHoaChuoi(noiDungChuyenKhoan);
        this.maThamChieuGateway = chuanHoaChuoi(maThamChieuGateway);
        this.trangThai = batBuocCoTrangThai(trangThai);
        this.nguoiThucHien = batBuocCoNhanVien(nguoiThucHien);
        if (thoiDiemThanhToan == null) {
            throw new IllegalArgumentException("Thời điểm thanh toán không được để trống.");
        }
        this.thoiDiemThanhToan = thoiDiemThanhToan;
        kiemTraDuLieuTheoHinhThuc();
    }

    public String getMaGiaoDich() {
        return maGiaoDich;
    }

    public void setMaGiaoDich(String maGiaoDich) {
        kiemTraChoPhepChinhSua();
        this.maGiaoDich = batBuocCoNoiDung(maGiaoDich, "Mã giao dịch");
    }

    public HoaDon getHoaDon() {
        return hoaDon;
    }

    public void setHoaDon(HoaDon hoaDon) {
        kiemTraChoPhepChinhSua();
        this.hoaDon = batBuocCoHoaDon(hoaDon);
    }

    public HinhThucThanhToan getHinhThuc() {
        return hinhThuc;
    }

    public void setHinhThuc(HinhThucThanhToan hinhThuc) {
        kiemTraChoPhepChinhSua();
        this.hinhThuc = batBuocCoHinhThuc(hinhThuc);
    }

    public long getSoTienPhaiThu() {
        return soTienPhaiThu;
    }

    public void setSoTienPhaiThu(long soTienPhaiThu) {
        kiemTraChoPhepChinhSua();
        this.soTienPhaiThu = kiemTraTienKhongAm(soTienPhaiThu, "Số tiền phải thu");
    }

    public long getSoTienKhachDua() {
        return soTienKhachDua;
    }

    public void setSoTienKhachDua(long soTienKhachDua) {
        kiemTraChoPhepChinhSua();
        this.soTienKhachDua = kiemTraTienKhongAm(soTienKhachDua, "Số tiền khách đưa");
    }

    public long getTienThua() {
        if (hinhThuc != HinhThucThanhToan.TIEN_MAT || soTienKhachDua < soTienPhaiThu) {
            return 0;
        }
        return soTienKhachDua - soTienPhaiThu;
    }

    public String getNoiDungChuyenKhoan() {
        return noiDungChuyenKhoan;
    }

    public void setNoiDungChuyenKhoan(String noiDungChuyenKhoan) {
        kiemTraChoPhepChinhSua();
        this.noiDungChuyenKhoan = chuanHoaChuoi(noiDungChuyenKhoan);
    }

    public String getMaThamChieuGateway() {
        return maThamChieuGateway;
    }

    public void setMaThamChieuGateway(String maThamChieuGateway) {
        kiemTraChoPhepChinhSua();
        this.maThamChieuGateway = chuanHoaChuoi(maThamChieuGateway);
    }

    public TrangThaiGiaoDich getTrangThai() {
        return trangThai;
    }

    public void danhDauThanhCong() {
        if (trangThai != TrangThaiGiaoDich.CHO_XAC_NHAN) {
            throw new IllegalStateException("Chỉ giao dịch chờ xác nhận mới được đánh dấu thành công.");
        }
        kiemTraDuLieuTheoHinhThuc();
        trangThai = TrangThaiGiaoDich.THANH_CONG;
    }

    public void danhDauThatBai() {
        if (trangThai != TrangThaiGiaoDich.CHO_XAC_NHAN) {
            throw new IllegalStateException("Chỉ giao dịch chờ xác nhận mới được đánh dấu thất bại.");
        }
        trangThai = TrangThaiGiaoDich.THAT_BAI;
    }

    public NhanVien getNguoiThucHien() {
        return nguoiThucHien;
    }

    public void setNguoiThucHien(NhanVien nguoiThucHien) {
        kiemTraChoPhepChinhSua();
        this.nguoiThucHien = batBuocCoNhanVien(nguoiThucHien);
    }

    public LocalDateTime getThoiDiemThanhToan() {
        return thoiDiemThanhToan;
    }

    public void setThoiDiemThanhToan(LocalDateTime thoiDiemThanhToan) {
        kiemTraChoPhepChinhSua();
        if (thoiDiemThanhToan == null) {
            throw new IllegalArgumentException("Thời điểm thanh toán không được để trống.");
        }
        this.thoiDiemThanhToan = thoiDiemThanhToan;
    }

    @Override
    public boolean equals(Object doiTuong) {
        if (this == doiTuong) {
            return true;
        }
        if (!(doiTuong instanceof GiaoDichThanhToan)) {
            return false;
        }
        GiaoDichThanhToan giaoDichKhac = (GiaoDichThanhToan) doiTuong;
        return maGiaoDich != null && maGiaoDich.equals(giaoDichKhac.maGiaoDich);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(maGiaoDich);
    }

    private void kiemTraDuLieuTheoHinhThuc() {
        if (hinhThuc == HinhThucThanhToan.TIEN_MAT
                && soTienKhachDua < soTienPhaiThu) {
            throw new IllegalArgumentException("Tiền khách đưa phải đủ số tiền cần thu.");
        }
        if (hinhThuc == HinhThucThanhToan.MIEN_THU
                && (soTienPhaiThu != 0 || soTienKhachDua != 0)) {
            throw new IllegalArgumentException("Giao dịch miễn thu phải có giá trị 0 đồng.");
        }
    }

    private void kiemTraChoPhepChinhSua() {
        if (trangThai == TrangThaiGiaoDich.THANH_CONG
                || trangThai == TrangThaiGiaoDich.THAT_BAI) {
            throw new IllegalStateException("Không được sửa giao dịch đã kết thúc.");
        }
    }

    private String batBuocCoNoiDung(String giaTri, String tenTruong) {
        if (giaTri == null || giaTri.isBlank()) {
            throw new IllegalArgumentException(tenTruong + " không được để trống.");
        }
        return giaTri.trim();
    }

    private String chuanHoaChuoi(String giaTri) {
        return giaTri == null ? "" : giaTri.trim();
    }

    private long kiemTraTienKhongAm(long giaTri, String tenTruong) {
        if (giaTri < 0) {
            throw new IllegalArgumentException(tenTruong + " không được âm.");
        }
        return giaTri;
    }

    private HinhThucThanhToan batBuocCoHinhThuc(HinhThucThanhToan giaTri) {
        if (giaTri == null) {
            throw new IllegalArgumentException("Hình thức thanh toán không được để trống.");
        }
        return giaTri;
    }

    private TrangThaiGiaoDich batBuocCoTrangThai(TrangThaiGiaoDich giaTri) {
        if (giaTri == null) {
            throw new IllegalArgumentException("Trạng thái giao dịch không được để trống.");
        }
        return giaTri;
    }

    private HoaDon batBuocCoHoaDon(HoaDon giaTri) {
        if (giaTri == null || giaTri.getMaHoaDon() == null || giaTri.getMaHoaDon().isBlank()) {
            throw new IllegalArgumentException("Hóa đơn không hợp lệ.");
        }
        return giaTri;
    }

    private NhanVien batBuocCoNhanVien(NhanVien giaTri) {
        if (giaTri == null || giaTri.getMaNhanVien() == null || giaTri.getMaNhanVien().isBlank()) {
            throw new IllegalArgumentException("Người thực hiện không hợp lệ.");
        }
        return giaTri;
    }

}