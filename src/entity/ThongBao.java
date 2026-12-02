package entity;

import java.time.LocalDateTime;

public class ThongBao {

    private String maThongBao;
    private NhanVien nguoiNhan;
    private String tieuDe;
    private String noiDung;
    private String loai;
    private String maLienKet;
    private boolean daDoc;
    private LocalDateTime thoiDiemTao;

    public ThongBao() {
    }

    public ThongBao(String maThongBao, NhanVien nguoiNhan, String tieuDe, String noiDung,
                    String loai, String maLienKet, boolean daDoc, LocalDateTime thoiDiemTao) {
        this.maThongBao = maThongBao;
        this.nguoiNhan = nguoiNhan;
        this.tieuDe = tieuDe;
        this.noiDung = noiDung;
        this.loai = loai;
        this.maLienKet = maLienKet;
        this.daDoc = daDoc;
        this.thoiDiemTao = thoiDiemTao;
    }

    public String getMaThongBao() {
        return maThongBao;
    }

    public void setMaThongBao(String maThongBao) {
        this.maThongBao = maThongBao;
    }

    public NhanVien getNguoiNhan() {
        return nguoiNhan;
    }

    public void setNguoiNhan(NhanVien nguoiNhan) {
        this.nguoiNhan = nguoiNhan;
    }

    public String getTieuDe() {
        return tieuDe;
    }

    public void setTieuDe(String tieuDe) {
        this.tieuDe = tieuDe;
    }

    public String getNoiDung() {
        return noiDung;
    }

    public void setNoiDung(String noiDung) {
        this.noiDung = noiDung;
    }

    public String getLoai() {
        return loai;
    }

    public void setLoai(String loai) {
        this.loai = loai;
    }

    public String getMaLienKet() {
        return maLienKet;
    }

    public void setMaLienKet(String maLienKet) {
        this.maLienKet = maLienKet;
    }

    public boolean isDaDoc() {
        return daDoc;
    }

    public void setDaDoc(boolean daDoc) {
        this.daDoc = daDoc;
    }

    public LocalDateTime getThoiDiemTao() {
        return thoiDiemTao;
    }

    public void setThoiDiemTao(LocalDateTime thoiDiemTao) {
        this.thoiDiemTao = thoiDiemTao;
    }
}
