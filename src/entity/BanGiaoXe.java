package entity;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Thông tin xác nhận bàn giao xe cho khách hàng sau khi hoàn tất nghĩa vụ thanh toán.
 */
public class BanGiaoXe {

    private String maBanGiao;
    private PhieuSuaChua phieuSuaChua;
    private HoaDon hoaDon;
    private NhanVien nguoiGiao;
    private String nguoiNhan;
    private String soDienThoaiNguoiNhan;
    private String tinhTrangLucGiao;
    private String taiSanDaTra;
    private LocalDateTime thoiDiemGiao;
    private String ghiChu;

    public BanGiaoXe() {
    }

    public BanGiaoXe(String maBanGiao, PhieuSuaChua phieuSuaChua, HoaDon hoaDon, NhanVien nguoiGiao,
                     String nguoiNhan, String soDienThoaiNguoiNhan, String tinhTrangLucGiao, String taiSanDaTra,
                     LocalDateTime thoiDiemGiao, String ghiChu) {
        setMaBanGiao(maBanGiao);
        setPhieuSuaChua(phieuSuaChua);
        setHoaDon(hoaDon);
        setNguoiGiao(nguoiGiao);
        setNguoiNhan(nguoiNhan);
        setSoDienThoaiNguoiNhan(soDienThoaiNguoiNhan);
        setTinhTrangLucGiao(tinhTrangLucGiao);
        setTaiSanDaTra(taiSanDaTra);
        setThoiDiemGiao(thoiDiemGiao);
        setGhiChu(ghiChu);
        if (!hoaDon.getPhieuSuaChua().equals(phieuSuaChua)) {
            throw new IllegalArgumentException("Hóa đơn bàn giao phải thuộc đúng phiếu sửa chữa.");
        }
    }

    public String getMaBanGiao() {
        return maBanGiao;
    }

    public void setMaBanGiao(String maBanGiao) {
        this.maBanGiao = batBuoc(maBanGiao, "Mã bàn giao");
    }

    public PhieuSuaChua getPhieuSuaChua() {
        return phieuSuaChua;
    }

    public void setPhieuSuaChua(PhieuSuaChua phieuSuaChua) {
        if (phieuSuaChua == null)
            throw new IllegalArgumentException("Phiếu sửa chữa không được trống.");
        this.phieuSuaChua = phieuSuaChua;
    }

    public HoaDon getHoaDon() {
        return hoaDon;
    }

    public void setHoaDon(HoaDon hoaDon) {
        if (hoaDon == null)
            throw new IllegalArgumentException("Hóa đơn không được trống.");
        this.hoaDon = hoaDon;
    }

    public NhanVien getNguoiGiao() {
        return nguoiGiao;
    }

    public void setNguoiGiao(NhanVien nguoiGiao) {
        if (nguoiGiao == null)
            throw new IllegalArgumentException("Người giao không được trống.");
        this.nguoiGiao = nguoiGiao;
    }

    public String getNguoiNhan() {
        return nguoiNhan;
    }

    public void setNguoiNhan(String nguoiNhan) {
        this.nguoiNhan = batBuoc(nguoiNhan, "Người nhận");
    }

    public String getSoDienThoaiNguoiNhan() {
        return soDienThoaiNguoiNhan;
    }

    public void setSoDienThoaiNguoiNhan(String soDienThoaiNguoiNhan) {
        String soDienThoai = soDienThoaiNguoiNhan == null
                ? "" : soDienThoaiNguoiNhan.replaceAll("[\\s-]", "");
        if (!soDienThoai.matches("^0\\d{9}$")) {
            throw new IllegalArgumentException("Số điện thoại người nhận phải gồm 10 chữ số và bắt đầu bằng 0.");
        }
        this.soDienThoaiNguoiNhan = soDienThoai;
    }

    public String getTinhTrangLucGiao() {
        return tinhTrangLucGiao;
    }

    public void setTinhTrangLucGiao(String tinhTrangLucGiao) {
        this.tinhTrangLucGiao = tinhTrangLucGiao == null ? "" : tinhTrangLucGiao.trim();
    }

    public String getTaiSanDaTra() {
        return taiSanDaTra;
    }

    public void setTaiSanDaTra(String taiSanDaTra) {
        this.taiSanDaTra = taiSanDaTra == null ? "" : taiSanDaTra.trim();
    }

    public LocalDateTime getThoiDiemGiao() {
        return thoiDiemGiao;
    }

    public void setThoiDiemGiao(LocalDateTime thoiDiemGiao) {
        if (thoiDiemGiao == null)
            throw new IllegalArgumentException("Thời điểm giao không được trống.");
        this.thoiDiemGiao = thoiDiemGiao;
    }

    public String getGhiChu() {
        return ghiChu;
    }

    public void setGhiChu(String ghiChu) {
        this.ghiChu = ghiChu == null ? "" : ghiChu.trim();
    }

    @Override
    public boolean equals(Object doiTuong) {
        if (this == doiTuong) {
            return true;
        }
        if (!(doiTuong instanceof BanGiaoXe)) {
            return false;
        }
        BanGiaoXe banGiaoKhac = (BanGiaoXe) doiTuong;
        return maBanGiao != null && maBanGiao.equals(banGiaoKhac.maBanGiao);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(maBanGiao);
    }

    private String batBuoc(String value, String field) {
        if (value == null || value.isBlank())
            throw new IllegalArgumentException(field + " không được để trống.");
        return value.trim();
    }
}