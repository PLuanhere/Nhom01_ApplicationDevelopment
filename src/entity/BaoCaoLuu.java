package entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Bản chụp báo cáo doanh thu đã lưu để có thể mở lại đúng dữ liệu tại thời điểm lập.
 */
public class BaoCaoLuu {

    private String maBaoCao;
    private String tieuDe;
    private LocalDate tuNgay;
    private LocalDate denNgay;
    private long tongDoanhThu;
    private long doanhThuTienMat;
    private long doanhThuChuyenKhoan;
    private int soHoaDon;
    private int soXeHoanThanh;
    private String duLieuChiTiet;
    private NhanVien nguoiLap;
    private LocalDateTime thoiDiemLap;

    public BaoCaoLuu() {
    }

    public BaoCaoLuu(String maBaoCao, String tieuDe, LocalDate tuNgay, LocalDate denNgay,
                     long tongDoanhThu, long doanhThuTienMat, long doanhThuChuyenKhoan, int soHoaDon,
                     int soXeHoanThanh, String duLieuChiTiet, NhanVien nguoiLap,
                     LocalDateTime thoiDiemLap) {
        setMaBaoCao(maBaoCao); setTieuDe(tieuDe); setTuNgay(tuNgay); setDenNgay(denNgay);
        setTongDoanhThu(tongDoanhThu); setDoanhThuTienMat(doanhThuTienMat);
        setDoanhThuChuyenKhoan(doanhThuChuyenKhoan); setSoHoaDon(soHoaDon);
        setSoXeHoanThanh(soXeHoanThanh); setDuLieuChiTiet(duLieuChiTiet);
        setNguoiLap(nguoiLap); setThoiDiemLap(thoiDiemLap);
    }

    public String getMaBaoCao() {
        return maBaoCao;
    }

    public void setMaBaoCao(String maBaoCao) {
        this.maBaoCao = batBuoc(maBaoCao, "Mã báo cáo");
    }

    public String getTieuDe() {
        return tieuDe;
    }

    public void setTieuDe(String tieuDe) {
        this.tieuDe = batBuoc(tieuDe, "Tiêu đề");
    }

    public LocalDate getTuNgay() {
        return tuNgay;
    }

    public void setTuNgay(LocalDate tuNgay) {
        if (tuNgay == null) throw new IllegalArgumentException("Từ ngày không được trống."); this.tuNgay = tuNgay;
    }

    public LocalDate getDenNgay() {
        return denNgay;
    }

    public void setDenNgay(LocalDate denNgay) {
        if (denNgay == null || tuNgay != null && denNgay.isBefore(tuNgay)) throw new IllegalArgumentException("Khoảng ngày báo cáo không hợp lệ."); this.denNgay = denNgay;
    }

    public long getTongDoanhThu() {
        return tongDoanhThu;
    }

    public void setTongDoanhThu(long tongDoanhThu) {
        this.tongDoanhThu = tienKhongAm(tongDoanhThu);
    }

    public long getDoanhThuTienMat() {
        return doanhThuTienMat;
    }

    public void setDoanhThuTienMat(long doanhThuTienMat) {
        this.doanhThuTienMat = tienKhongAm(doanhThuTienMat);
    }

    public long getDoanhThuChuyenKhoan() {
        return doanhThuChuyenKhoan;
    }

    public void setDoanhThuChuyenKhoan(long doanhThuChuyenKhoan) {
        this.doanhThuChuyenKhoan = tienKhongAm(doanhThuChuyenKhoan);
    }

    public int getSoHoaDon() {
        return soHoaDon;
    }

    public void setSoHoaDon(int soHoaDon) {
        if (soHoaDon < 0) throw new IllegalArgumentException("Số hóa đơn không được âm."); this.soHoaDon = soHoaDon;
    }

    public int getSoXeHoanThanh() {
        return soXeHoanThanh;
    }

    public void setSoXeHoanThanh(int soXeHoanThanh) {
        if (soXeHoanThanh < 0) throw new IllegalArgumentException("Số xe hoàn thành không được âm."); this.soXeHoanThanh = soXeHoanThanh;
    }

    public String getDuLieuChiTiet() {
        return duLieuChiTiet;
    }

    public void setDuLieuChiTiet(String duLieuChiTiet) {
        this.duLieuChiTiet = duLieuChiTiet == null ? "" : duLieuChiTiet;
    }

    public NhanVien getNguoiLap() {
        return nguoiLap;
    }

    public void setNguoiLap(NhanVien nguoiLap) {
        if (nguoiLap == null) throw new IllegalArgumentException("Người lập không được trống."); this.nguoiLap = nguoiLap;
    }

    public LocalDateTime getThoiDiemLap() {
        return thoiDiemLap;
    }

    public void setThoiDiemLap(LocalDateTime thoiDiemLap) {
        if (thoiDiemLap == null) throw new IllegalArgumentException("Thời điểm lập không được trống."); this.thoiDiemLap = thoiDiemLap;
    }

    @Override
    public boolean equals(Object doiTuong) {
        if (this == doiTuong) {
            return true;
        }
        if (!(doiTuong instanceof BaoCaoLuu)) {
            return false;
        }
        BaoCaoLuu baoCaoKhac = (BaoCaoLuu) doiTuong;
        return maBaoCao != null && maBaoCao.equals(baoCaoKhac.maBaoCao);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(maBaoCao);
    }

    private String batBuoc(String value, String field) { if (value == null || value.isBlank()) throw new IllegalArgumentException(field + " không được để trống."); return value.trim(); }
    private long tienKhongAm(long value) { if (value < 0) throw new IllegalArgumentException("Doanh thu không được âm."); return value; }
}