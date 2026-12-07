package entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Thực thể Phiếu nhập kho. */
public class PhieuNhapKho {

    private String maPhieuNhap;
    private LocalDateTime ngayNhap;
    private String nhaCungCap;
    private String soChungTu;
    private NhanVien nguoiNhap;
    private String ghiChu;
    private List<ChiTietNhapKho> danhSachChiTiet = new ArrayList<>();

    public PhieuNhapKho() {
    }

    public PhieuNhapKho(String maPhieuNhap, LocalDateTime ngayNhap, String nhaCungCap, String soChungTu,
                        NhanVien nguoiNhap, String ghiChu, List<ChiTietNhapKho> danhSachChiTiet) {
        setMaPhieuNhap(maPhieuNhap);
        setNgayNhap(ngayNhap);
        setNhaCungCap(nhaCungCap);
        setSoChungTu(soChungTu);
        setNguoiNhap(nguoiNhap);
        setGhiChu(ghiChu);
        setDanhSachChiTiet(danhSachChiTiet);
    }

    public String getMaPhieuNhap() {
        return maPhieuNhap;
    }

    public void setMaPhieuNhap(String maPhieuNhap) {
        this.maPhieuNhap = batBuoc(maPhieuNhap, "Mã phiếu nhập");
    }

    public LocalDateTime getNgayNhap() {
        return ngayNhap;
    }

    public void setNgayNhap(LocalDateTime ngayNhap) {
        this.ngayNhap = ngayNhap;
    }

    public String getNhaCungCap() {
        return nhaCungCap;
    }

    public void setNhaCungCap(String nhaCungCap) {
        this.nhaCungCap = batBuoc(nhaCungCap, "Nhà cung cấp");
    }

    public String getSoChungTu() {
        return soChungTu;
    }

    public void setSoChungTu(String soChungTu) {
        this.soChungTu = soChungTu == null ? "" : soChungTu.trim();
    }

    public NhanVien getNguoiNhap() {
        return nguoiNhap;
    }

    public void setNguoiNhap(NhanVien nguoiNhap) {
        if (nguoiNhap == null) {
            throw new IllegalArgumentException("Người nhập kho không được để trống.");
        }
        this.nguoiNhap = nguoiNhap;
    }

    public String getGhiChu() {
        return ghiChu;
    }

    public void setGhiChu(String ghiChu) {
        this.ghiChu = ghiChu == null ? "" : ghiChu.trim();
    }

    public List<ChiTietNhapKho> getDanhSachChiTiet() {
        return Collections.unmodifiableList(danhSachChiTiet);
    }

    public void setDanhSachChiTiet(List<ChiTietNhapKho> danhSachChiTiet) {
        this.danhSachChiTiet = danhSachChiTiet == null
                ? new ArrayList<>()
                : new ArrayList<>(danhSachChiTiet);
    }

    /** Tính tổng tiền nhập từ danh sách chi tiết. */
    public long getTongTienNhap() {
        long tong = 0;
        for (ChiTietNhapKho ct : danhSachChiTiet) {
            tong = Math.addExact(tong, ct.getThanhTien());
        }
        return tong;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof PhieuNhapKho)) {
            return false;
        }
        PhieuNhapKho other = (PhieuNhapKho) o;
        return maPhieuNhap != null && maPhieuNhap.equals(other.maPhieuNhap);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(maPhieuNhap);
    }

    private String batBuoc(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " không được để trống.");
        }
        return value.trim();
    }
}
