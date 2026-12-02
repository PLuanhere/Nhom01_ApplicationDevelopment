package entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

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
    private String nguoiLap;
    private LocalDateTime thoiDiemLap;

    public BaoCaoLuu() {
    }

    public BaoCaoLuu(String maBaoCao, String tieuDe, LocalDate tuNgay, LocalDate denNgay,
                     long tongDoanhThu, long doanhThuTienMat, long doanhThuChuyenKhoan, int soHoaDon,
                     int soXeHoanThanh, String duLieuChiTiet, String nguoiLap,
                     LocalDateTime thoiDiemLap) {
        this.maBaoCao = maBaoCao;
        this.tieuDe = tieuDe;
        this.tuNgay = tuNgay;
        this.denNgay = denNgay;
        this.tongDoanhThu = tongDoanhThu;
        this.doanhThuTienMat = doanhThuTienMat;
        this.doanhThuChuyenKhoan = doanhThuChuyenKhoan;
        this.soHoaDon = soHoaDon;
        this.soXeHoanThanh = soXeHoanThanh;
        this.duLieuChiTiet = duLieuChiTiet;
        this.nguoiLap = nguoiLap;
        this.thoiDiemLap = thoiDiemLap;
    }

    public String getMaBaoCao() {
        return maBaoCao;
    }

    public void setMaBaoCao(String maBaoCao) {
        this.maBaoCao = maBaoCao;
    }

    public String getTieuDe() {
        return tieuDe;
    }

    public void setTieuDe(String tieuDe) {
        this.tieuDe = tieuDe;
    }

    public LocalDate getTuNgay() {
        return tuNgay;
    }

    public void setTuNgay(LocalDate tuNgay) {
        this.tuNgay = tuNgay;
    }

    public LocalDate getDenNgay() {
        return denNgay;
    }

    public void setDenNgay(LocalDate denNgay) {
        this.denNgay = denNgay;
    }

    public long getTongDoanhThu() {
        return tongDoanhThu;
    }

    public void setTongDoanhThu(long tongDoanhThu) {
        this.tongDoanhThu = tongDoanhThu;
    }

    public long getDoanhThuTienMat() {
        return doanhThuTienMat;
    }

    public void setDoanhThuTienMat(long doanhThuTienMat) {
        this.doanhThuTienMat = doanhThuTienMat;
    }

    public long getDoanhThuChuyenKhoan() {
        return doanhThuChuyenKhoan;
    }

    public void setDoanhThuChuyenKhoan(long doanhThuChuyenKhoan) {
        this.doanhThuChuyenKhoan = doanhThuChuyenKhoan;
    }

    public int getSoHoaDon() {
        return soHoaDon;
    }

    public void setSoHoaDon(int soHoaDon) {
        this.soHoaDon = soHoaDon;
    }

    public int getSoXeHoanThanh() {
        return soXeHoanThanh;
    }

    public void setSoXeHoanThanh(int soXeHoanThanh) {
        this.soXeHoanThanh = soXeHoanThanh;
    }

    public String getDuLieuChiTiet() {
        return duLieuChiTiet;
    }

    public void setDuLieuChiTiet(String duLieuChiTiet) {
        this.duLieuChiTiet = duLieuChiTiet;
    }

    public String getNguoiLap() {
        return nguoiLap;
    }

    public void setNguoiLap(String nguoiLap) {
        this.nguoiLap = nguoiLap;
    }

    public LocalDateTime getThoiDiemLap() {
        return thoiDiemLap;
    }

    public void setThoiDiemLap(LocalDateTime thoiDiemLap) {
        this.thoiDiemLap = thoiDiemLap;
    }
}