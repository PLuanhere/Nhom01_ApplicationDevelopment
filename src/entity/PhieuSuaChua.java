package entity;

import java.time.LocalDateTime;
import java.util.Objects;

/** Phiếu điều phối và theo dõi quá trình sửa chữa. */
public class PhieuSuaChua {
    private String maPhieuSC;
    private PhieuTiepNhan phieuTiepNhan;
    private BaoGia baoGia;
    private LocalDateTime hanHoanThanh;
    private String trangThai;
    private LocalDateTime thoiDiemPhatHanh;
    private LocalDateTime thoiDiemHoanTat;

    public PhieuSuaChua() { }
    public PhieuSuaChua(String maPhieuSC, PhieuTiepNhan phieuTiepNhan, BaoGia baoGia,
                        LocalDateTime hanHoanThanh, String trangThai,
                        LocalDateTime thoiDiemPhatHanh, LocalDateTime thoiDiemHoanTat) {
        setMaPhieuSC(maPhieuSC);
        setPhieuTiepNhan(phieuTiepNhan);
        setBaoGia(baoGia);
        setHanHoanThanh(hanHoanThanh);
        setTrangThai(trangThai);
        setThoiDiemPhatHanh(thoiDiemPhatHanh);
        setThoiDiemHoanTat(thoiDiemHoanTat);
        if (!baoGia.getPhieuTiepNhan().equals(phieuTiepNhan)) {
            throw new IllegalArgumentException("Báo giá phải thuộc đúng phiếu tiếp nhận của phiếu sửa chữa.");
        }
    }
    public String getMaPhieuSC() {
        return maPhieuSC;
    }
    public void setMaPhieuSC(String v) {
        maPhieuSC = batBuoc(v, "Mã phiếu sửa chữa");
    }
    public PhieuTiepNhan getPhieuTiepNhan() {
        return phieuTiepNhan;
    }
    public void setPhieuTiepNhan(PhieuTiepNhan v) {
        if (v == null || v.getMaPhieu() == null)
            throw new IllegalArgumentException("Phiếu tiếp nhận không hợp lệ.");
        phieuTiepNhan = v;
    }
    public BaoGia getBaoGia() {
        return baoGia;
    }
    public void setBaoGia(BaoGia v) {
        if (v == null || v.getMaBaoGia() == null)
            throw new IllegalArgumentException("Báo giá không hợp lệ.");
        baoGia = v;
    }
    public LocalDateTime getHanHoanThanh() {
        return hanHoanThanh;
    }
    public void setHanHoanThanh(LocalDateTime v) {
        if (v == null)
            throw new IllegalArgumentException("Hạn hoàn thành không được trống.");
        hanHoanThanh = v;
    }
    public String getTrangThai() {
        return trangThai;
    }
    public void setTrangThai(String v) {
        trangThai = batBuoc(v, "Trạng thái");
    }
    public LocalDateTime getThoiDiemPhatHanh() {
        return thoiDiemPhatHanh;
    }
    public void setThoiDiemPhatHanh(LocalDateTime v) {
        if (v == null)
            throw new IllegalArgumentException("Thời điểm phát hành không được trống.");
        thoiDiemPhatHanh = v;
    }
    public LocalDateTime getThoiDiemHoanTat() {
        return thoiDiemHoanTat;
    }
    public void setThoiDiemHoanTat(LocalDateTime v) {
        thoiDiemHoanTat = v;
    }
    @Override public boolean equals(Object o) {
        return this == o || o instanceof PhieuSuaChua && maPhieuSC != null && maPhieuSC.equals(((PhieuSuaChua) o).maPhieuSC);
    }
    @Override public int hashCode() {
        return Objects.hashCode(maPhieuSC);
    }
    private String batBuoc(String v, String f) {
        if (v == null || v.isBlank())
            throw new IllegalArgumentException(f + " không được để trống.");
        return v.trim();
    }
}