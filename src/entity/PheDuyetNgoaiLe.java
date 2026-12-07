package entity;

import java.time.LocalDateTime;
import java.util.Objects;

/** Yêu cầu phê duyệt bảo hành miễn thu hoặc ưu tiên xe quay lại. */
public class PheDuyetNgoaiLe {
    private String maPheDuyet;
    private PhieuTiepNhan phieuTiepNhan;
    private PhieuSuaChua phieuSuaChua;
    private String loaiNgoaiLe;
    private String lyDo;
    private String trangThai;
    private NhanVien nguoiDeNghi;
    private NhanVien nguoiDuyet;
    private LocalDateTime thoiDiemDeNghi;
    private LocalDateTime thoiDiemDuyet;

    public PheDuyetNgoaiLe() { }
    public PheDuyetNgoaiLe(String maPheDuyet, PhieuTiepNhan phieuTiepNhan, PhieuSuaChua phieuSuaChua,
            String loaiNgoaiLe, String lyDo, String trangThai, NhanVien nguoiDeNghi,
            NhanVien nguoiDuyet, LocalDateTime thoiDiemDeNghi, LocalDateTime thoiDiemDuyet) {
        setMaPheDuyet(maPheDuyet);
        setPhieuTiepNhan(phieuTiepNhan);
        setPhieuSuaChua(phieuSuaChua);
        setLoaiNgoaiLe(loaiNgoaiLe);
        setLyDo(lyDo);
        setTrangThai(trangThai);
        setNguoiDeNghi(nguoiDeNghi);
        setNguoiDuyet(nguoiDuyet);
        setThoiDiemDeNghi(thoiDiemDeNghi);
        setThoiDiemDuyet(thoiDiemDuyet);
    }
    public String getMaPheDuyet() {
        return maPheDuyet;
    }
    public void setMaPheDuyet(String v) {
        maPheDuyet = batBuoc(v, "Mã phê duyệt");
    }
    public PhieuTiepNhan getPhieuTiepNhan() {
        return phieuTiepNhan;
    }
    public void setPhieuTiepNhan(PhieuTiepNhan v) {
        if (v == null)
            throw new IllegalArgumentException("Phiếu tiếp nhận không được trống.");
        phieuTiepNhan = v;
    }
    public PhieuSuaChua getPhieuSuaChua() {
        return phieuSuaChua;
    }
    public void setPhieuSuaChua(PhieuSuaChua v) {
        phieuSuaChua = v;
    }
    public String getLoaiNgoaiLe() {
        return loaiNgoaiLe;
    }
    public void setLoaiNgoaiLe(String v) {
        loaiNgoaiLe = batBuoc(v, "Loại ngoại lệ");
    }
    public String getLyDo() {
        return lyDo;
    }
    public void setLyDo(String v) {
        lyDo = batBuoc(v, "Lý do");
    }
    public String getTrangThai() {
        return trangThai;
    }
    public void setTrangThai(String v) {
        trangThai = batBuoc(v, "Trạng thái");
    }
    public NhanVien getNguoiDeNghi() {
        return nguoiDeNghi;
    }
    public void setNguoiDeNghi(NhanVien v) {
        if (v == null)
            throw new IllegalArgumentException("Người đề nghị không được trống.");
        nguoiDeNghi = v;
    }
    public NhanVien getNguoiDuyet() {
        return nguoiDuyet;
    }
    public void setNguoiDuyet(NhanVien v) {
        nguoiDuyet = v;
    }
    public LocalDateTime getThoiDiemDeNghi() {
        return thoiDiemDeNghi;
    }
    public void setThoiDiemDeNghi(LocalDateTime v) {
        if (v == null)
            throw new IllegalArgumentException("Thời điểm đề nghị không được trống.");
        thoiDiemDeNghi = v;
    }
    public LocalDateTime getThoiDiemDuyet() {
        return thoiDiemDuyet;
    }
    public void setThoiDiemDuyet(LocalDateTime v) {
        thoiDiemDuyet = v;
    }
    @Override public boolean equals(Object o) {
        return this == o || o instanceof PheDuyetNgoaiLe && maPheDuyet != null && maPheDuyet.equals(((PheDuyetNgoaiLe) o).maPheDuyet);
    }
    @Override public int hashCode() {
        return Objects.hashCode(maPheDuyet);
    }
    private String batBuoc(String v, String f) {
        if (v == null || v.isBlank())
            throw new IllegalArgumentException(f + " không được để trống.");
        return v.trim();
    }
}