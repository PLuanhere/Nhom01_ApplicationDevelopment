package entity;

import java.time.LocalDateTime;

public class BanGiaoXe {

    private String maBanGiao;
    private String maPhieuSC;
    private String maHoaDon;
    private String nguoiGiao;
    private String nguoiNhan;
    private String tinhTrangLucGiao;
    private String taiSanDaTra;
    private LocalDateTime thoiDiemGiao;
    private String ghiChu;

    public BanGiaoXe() {
    }

    public BanGiaoXe(String maBanGiao, String maPhieuSC, String maHoaDon, String nguoiGiao,
                     String nguoiNhan, String tinhTrangLucGiao, String taiSanDaTra,
                     LocalDateTime thoiDiemGiao, String ghiChu) {
        this.maBanGiao = maBanGiao;
        this.maPhieuSC = maPhieuSC;
        this.maHoaDon = maHoaDon;
        this.nguoiGiao = nguoiGiao;
        this.nguoiNhan = nguoiNhan;
        this.tinhTrangLucGiao = tinhTrangLucGiao;
        this.taiSanDaTra = taiSanDaTra;
        this.thoiDiemGiao = thoiDiemGiao;
        this.ghiChu = ghiChu;
    }

    public String getMaBanGiao() {
        return maBanGiao;
    }

    public void setMaBanGiao(String maBanGiao) {
        this.maBanGiao = maBanGiao;
    }

    public String getMaPhieuSC() {
        return maPhieuSC;
    }

    public void setMaPhieuSC(String maPhieuSC) {
        this.maPhieuSC = maPhieuSC;
    }

    public String getMaHoaDon() {
        return maHoaDon;
    }

    public void setMaHoaDon(String maHoaDon) {
        this.maHoaDon = maHoaDon;
    }

    public String getNguoiGiao() {
        return nguoiGiao;
    }

    public void setNguoiGiao(String nguoiGiao) {
        this.nguoiGiao = nguoiGiao;
    }

    public String getNguoiNhan() {
        return nguoiNhan;
    }

    public void setNguoiNhan(String nguoiNhan) {
        this.nguoiNhan = nguoiNhan;
    }

    public String getTinhTrangLucGiao() {
        return tinhTrangLucGiao;
    }

    public void setTinhTrangLucGiao(String tinhTrangLucGiao) {
        this.tinhTrangLucGiao = tinhTrangLucGiao;
    }

    public String getTaiSanDaTra() {
        return taiSanDaTra;
    }

    public void setTaiSanDaTra(String taiSanDaTra) {
        this.taiSanDaTra = taiSanDaTra;
    }

    public LocalDateTime getThoiDiemGiao() {
        return thoiDiemGiao;
    }

    public void setThoiDiemGiao(LocalDateTime thoiDiemGiao) {
        this.thoiDiemGiao = thoiDiemGiao;
    }

    public String getGhiChu() {
        return ghiChu;
    }

    public void setGhiChu(String ghiChu) {
        this.ghiChu = ghiChu;
    }
}