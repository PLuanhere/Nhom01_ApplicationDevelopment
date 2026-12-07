package entity;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Phiên bản báo giá được lập từ kết quả kiểm tra của một phiếu tiếp nhận.
 */
public class BaoGia {
    private String maBaoGia;
    private String maBaoGiaGoc;
    private int phienBan;
    private BaoCaoKiemTra baoCaoKiemTra;
    private PhieuTiepNhan phieuTiepNhan;
    private NhanVien nguoiLap;
    private int thoiGianDuKienPhut;
    private LocalDateTime ngayLap;
    private String trangThai;
    private LocalDateTime thoiDiemChot;
    private String ghiChuKhach;
    private final java.util.List<ChiTietBaoGia> chiTiet = new java.util.ArrayList<>();

    public java.util.List<ChiTietBaoGia> getChiTiet() {
        return java.util.List.copyOf(chiTiet);
    }

    public void themChiTiet(ChiTietBaoGia dong) {
        dong.setBaoGia(this);
        chiTiet.add(dong);
    }

    public long getTongTien() {
        long tong = 0;
        for (ChiTietBaoGia dong : chiTiet) {
            tong = Math.addExact(tong, dong.getThanhTien());
        }
        return tong;
    }

    public long getTongDaChon() {
        long tong = 0;
        for (ChiTietBaoGia dong : chiTiet) {
            if (dong.isDaChon()) {
                tong = Math.addExact(tong, dong.getThanhTien());
            }
        }
        return tong;
    }

    public long getTongTienTruocThue() {
        long tong = 0;
        for (ChiTietBaoGia dong : chiTiet) {
            tong = Math.addExact(tong, dong.getTienTruocThue());
        }
        return tong;
    }

    public long getTongTienVAT() {
        long tong = 0;
        for (ChiTietBaoGia dong : chiTiet) {
            tong = Math.addExact(tong, dong.getTienVAT());
        }
        return tong;
    }

    public long getTongTienTruocThueDaChon() {
        long tong = 0;
        for (ChiTietBaoGia dong : chiTiet) {
            if (dong.isDaChon()) {
                tong = Math.addExact(tong, dong.getTienTruocThue());
            }
        }
        return tong;
    }

    public long getTongTienVATDaChon() {
        long tong = 0;
        for (ChiTietBaoGia dong : chiTiet) {
            if (dong.isDaChon()) {
                tong = Math.addExact(tong, dong.getTienVAT());
            }
        }
        return tong;
    }

    public BaoGia() {
    }

    public BaoGia(String maBaoGia, String maBaoGiaGoc, int phienBan, BaoCaoKiemTra baoCaoKiemTra,
                  PhieuTiepNhan phieuTiepNhan, NhanVien nguoiLap, int thoiGianDuKienPhut,
                  LocalDateTime ngayLap, String trangThai, LocalDateTime thoiDiemChot, String ghiChuKhach) {
        setMaBaoGia(maBaoGia);
        setMaBaoGiaGoc(maBaoGiaGoc);
        setPhienBan(phienBan);
        setBaoCaoKiemTra(baoCaoKiemTra);
        setPhieuTiepNhan(phieuTiepNhan);
        setNguoiLap(nguoiLap);
        setThoiGianDuKienPhut(thoiGianDuKienPhut);
        setNgayLap(ngayLap);
        setTrangThai(trangThai);
        setThoiDiemChot(thoiDiemChot);
        setGhiChuKhach(ghiChuKhach);
    }

    public String getMaBaoGia() {
        return maBaoGia;
    }

    public void setMaBaoGia(String v) {
        maBaoGia = batBuoc(v, "Mã báo giá");
    }

    /**
     * Mã báo giá gốc dùng chung cho các phiên bản V1, V2... theo nghiệp vụ đã chốt.
     */
    public String getMaBaoGiaGoc() {
        return maBaoGiaGoc;
    }

    public void setMaBaoGiaGoc(String v) {
        maBaoGiaGoc = batBuoc(v, "Mã báo giá gốc");
    }

    public int getPhienBan() {
        return phienBan;
    }

    public void setPhienBan(int v) {
        if (v <= 0)
            throw new IllegalArgumentException("Phiên bản phải lớn hơn 0.");
        phienBan = v;
    }

    public BaoCaoKiemTra getBaoCaoKiemTra() {
        return baoCaoKiemTra;
    }

    public void setBaoCaoKiemTra(BaoCaoKiemTra v) {
        if (v == null)
            throw new IllegalArgumentException("Báo cáo kiểm tra không được trống.");
        baoCaoKiemTra = v;
    }

    public PhieuTiepNhan getPhieuTiepNhan() {
        return phieuTiepNhan;
    }

    public void setPhieuTiepNhan(PhieuTiepNhan v) {
        if (v == null || v.getMaPhieu() == null)
            throw new IllegalArgumentException("Phiếu tiếp nhận không hợp lệ.");
        phieuTiepNhan = v;
    }

    public NhanVien getNguoiLap() {
        return nguoiLap;
    }

    public void setNguoiLap(NhanVien v) {
        if (v == null || v.getMaNhanVien() == null)
            throw new IllegalArgumentException("Người lập không hợp lệ.");
        nguoiLap = v;
    }

    public int getThoiGianDuKienPhut() {
        return thoiGianDuKienPhut;
    }

    public void setThoiGianDuKienPhut(int v) {
        if (v < 0)
            throw new IllegalArgumentException("Thời gian dự kiến không được âm.");
        thoiGianDuKienPhut = v;
    }

    public LocalDateTime getNgayLap() {
        return ngayLap;
    }

    public void setNgayLap(LocalDateTime v) {
        if (v == null)
            throw new IllegalArgumentException("Ngày lập không được trống.");
        ngayLap = v;
    }

    public String getTrangThai() {
        return trangThai;
    }

    public void setTrangThai(String v) {
        trangThai = batBuoc(v, "Trạng thái");
    }

    public LocalDateTime getThoiDiemChot() {
        return thoiDiemChot;
    }

    public void setThoiDiemChot(LocalDateTime v) {
        thoiDiemChot = v;
    }

    public String getGhiChuKhach() {
        return ghiChuKhach;
    }

    public void setGhiChuKhach(String v) {
        ghiChuKhach = v == null ? "" : v.trim();
    }

    @Override
    public boolean equals(Object o) {
        return this == o || o instanceof BaoGia && maBaoGia != null && maBaoGia.equals(((BaoGia) o).maBaoGia);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(maBaoGia);
    }

    private String batBuoc(String v, String f) {
        if (v == null || v.isBlank())
            throw new IllegalArgumentException(f + " không được để trống.");
        return v.trim();
    }
}
