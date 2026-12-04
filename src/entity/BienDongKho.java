package entity;

import java.time.LocalDateTime;
import java.util.Objects;

/** Thực thể Nhật ký biến động kho. */
public class BienDongKho {

    private String maBienDong;
    private PhuTung phuTung;
    private String loaiBienDong;
    private double soLuongThayDoi;
    private double tonTruoc;
    private double tonSau;
    private String maChungTu;
    private NhanVien nguoiThucHien;
    private LocalDateTime thoiDiem;
    private String lyDo;

    public BienDongKho() {
    }

    public BienDongKho(String maBienDong, PhuTung phuTung, String loaiBienDong, double soLuongThayDoi,
                       double tonTruoc, double tonSau, String maChungTu, NhanVien nguoiThucHien,
                       LocalDateTime thoiDiem, String lyDo) {
        setMaBienDong(maBienDong);
        setPhuTung(phuTung);
        setLoaiBienDong(loaiBienDong);
        setSoLuongThayDoi(soLuongThayDoi);
        setTonTruoc(tonTruoc);
        setTonSau(tonSau);
        setMaChungTu(maChungTu);
        setNguoiThucHien(nguoiThucHien);
        setThoiDiem(thoiDiem);
        setLyDo(lyDo);
    }

    public String getMaBienDong() {
        return maBienDong;
    }

    public void setMaBienDong(String maBienDong) {
        this.maBienDong = batBuoc(maBienDong, "Mã biến động");
    }

    public PhuTung getPhuTung() {
        return phuTung;
    }

    public void setPhuTung(PhuTung phuTung) {
        if (phuTung == null) {
            throw new IllegalArgumentException("Phụ tùng biến động kho không được để trống.");
        }
        this.phuTung = phuTung;
    }

    public String getLoaiBienDong() {
        return loaiBienDong;
    }

    public void setLoaiBienDong(String loaiBienDong) {
        this.loaiBienDong = batBuoc(loaiBienDong, "Loại biến động");
    }

    public double getSoLuongThayDoi() {
        return soLuongThayDoi;
    }

    public void setSoLuongThayDoi(double soLuongThayDoi) {
        if (!Double.isFinite(soLuongThayDoi)) {
            throw new IllegalArgumentException("Số lượng thay đổi không hợp lệ.");
        }
        this.soLuongThayDoi = soLuongThayDoi;
    }

    public double getTonTruoc() {
        return tonTruoc;
    }

    public void setTonTruoc(double tonTruoc) {
        if (!Double.isFinite(tonTruoc) || tonTruoc < 0) {
            throw new IllegalArgumentException("Tồn trước không được âm.");
        }
        this.tonTruoc = tonTruoc;
    }

    public double getTonSau() {
        return tonSau;
    }

    public void setTonSau(double tonSau) {
        if (!Double.isFinite(tonSau) || tonSau < 0) {
            throw new IllegalArgumentException("Tồn sau không được âm.");
        }
        this.tonSau = tonSau;
    }

    public String getMaChungTu() {
        return maChungTu;
    }

    public void setMaChungTu(String maChungTu) {
        this.maChungTu = batBuoc(maChungTu, "Mã chứng từ");
    }

    public NhanVien getNguoiThucHien() {
        return nguoiThucHien;
    }

    public void setNguoiThucHien(NhanVien nguoiThucHien) {
        if (nguoiThucHien == null) {
            throw new IllegalArgumentException("Người thực hiện không được để trống.");
        }
        this.nguoiThucHien = nguoiThucHien;
    }

    public LocalDateTime getThoiDiem() {
        return thoiDiem;
    }

    public void setThoiDiem(LocalDateTime thoiDiem) {
        this.thoiDiem = thoiDiem;
    }

    public String getLyDo() {
        return lyDo;
    }

    public void setLyDo(String lyDo) {
        this.lyDo = lyDo == null ? "" : lyDo.trim();
    }

    public String getTenLoaiHienThi() {
        if ("NHAP_KHO".equals(loaiBienDong)) {
            return "Nhập kho";
        }
        if ("CAP_SUA_CHUA".equals(loaiBienDong)) {
            return "Cấp sửa chữa";
        }
        return "Hoàn về kho";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof BienDongKho)) {
            return false;
        }
        BienDongKho other = (BienDongKho) o;
        return maBienDong != null && maBienDong.equals(other.maBienDong);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(maBienDong);
    }

    private String batBuoc(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " không được để trống.");
        }
        return value.trim();
    }
}
