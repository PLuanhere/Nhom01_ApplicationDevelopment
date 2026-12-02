package entity;

import java.time.LocalDateTime;

public class GiaoDichThanhToan {

    private String maGiaoDich;
    private String maHoaDon;
    private HinhThucThanhToan hinhThuc;
    private long soTienPhaiThu;
    private long soTienKhachDua;
    private String noiDungChuyenKhoan;
    private String maThamChieuGateway;
    private TrangThaiGiaoDich trangThai;
    private String nguoiThucHien;
    private LocalDateTime thoiDiemThanhToan;

    public GiaoDichThanhToan() {
    }

    public GiaoDichThanhToan(String maGiaoDich, String maHoaDon, HinhThucThanhToan hinhThuc, long soTienPhaiThu,
                             long soTienKhachDua, String noiDungChuyenKhoan, String maThamChieuGateway,
                             TrangThaiGiaoDich trangThai, String nguoiThucHien, LocalDateTime thoiDiemThanhToan) {
        this.maGiaoDich = batBuocCoNoiDung(maGiaoDich, "Mã giao dịch");
        this.maHoaDon = batBuocCoNoiDung(maHoaDon, "Mã hóa đơn");
        this.hinhThuc = batBuocCoHinhThuc(hinhThuc);
        this.soTienPhaiThu = kiemTraTienKhongAm(soTienPhaiThu, "Số tiền phải thu");
        this.soTienKhachDua = kiemTraTienKhongAm(soTienKhachDua, "Số tiền khách đưa");
        this.noiDungChuyenKhoan = chuanHoaChuoi(noiDungChuyenKhoan);
        this.maThamChieuGateway = chuanHoaChuoi(maThamChieuGateway);
        this.trangThai = batBuocCoTrangThai(trangThai);
        this.nguoiThucHien = batBuocCoNoiDung(nguoiThucHien, "Người thực hiện");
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

    public String getMaHoaDon() {
        return maHoaDon;
    }

    public void setMaHoaDon(String maHoaDon) {
        kiemTraChoPhepChinhSua();
        this.maHoaDon = batBuocCoNoiDung(maHoaDon, "Mã hóa đơn");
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

    public String getNguoiThucHien() {
        return nguoiThucHien;
    }

    public void setNguoiThucHien(String nguoiThucHien) {
        kiemTraChoPhepChinhSua();
        this.nguoiThucHien = batBuocCoNoiDung(nguoiThucHien, "Người thực hiện");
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

}