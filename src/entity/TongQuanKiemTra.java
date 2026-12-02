package entity;

import java.util.List;

// Dữ liệu của màn tổng quan trong một lần tải.
public class TongQuanKiemTra {

    private final int soChoKiemTra;
    private final int soTreHan;
    private final int soChoChotGia;
    private final int soChoNghiemThu;
    private final int soDaKiemTra;
    private final int soDaDuyetGia;
    private final int soDaNghiemThu;
    private final String caLam;
    private final int soChuaDoc;
    private final List<ThongBao> danhSachThongBao;

    public TongQuanKiemTra(int soChoKiemTra, int soTreHan, int soChoChotGia, int soChoNghiemThu,
                           int soDaKiemTra, int soDaDuyetGia, int soDaNghiemThu, String caLam,
                           int soChuaDoc, List<ThongBao> danhSachThongBao) {
        this.soChoKiemTra = soChoKiemTra;
        this.soTreHan = soTreHan;
        this.soChoChotGia = soChoChotGia;
        this.soChoNghiemThu = soChoNghiemThu;
        this.soDaKiemTra = soDaKiemTra;
        this.soDaDuyetGia = soDaDuyetGia;
        this.soDaNghiemThu = soDaNghiemThu;
        this.caLam = caLam;
        this.soChuaDoc = soChuaDoc;
        this.danhSachThongBao = danhSachThongBao;
    }

    public int getSoChoKiemTra() {
        return soChoKiemTra;
    }
    public int getSoTreHan() {
        return soTreHan;
    }
    public int getSoChoChotGia() {
        return soChoChotGia;
    }
    public int getSoChoNghiemThu() {
        return soChoNghiemThu;
    }
    public int getSoDaKiemTra() {
        return soDaKiemTra;
    }
    public int getSoDaDuyetGia() {
        return soDaDuyetGia;
    }
    public int getSoDaNghiemThu() {
        return soDaNghiemThu;
    }
    public String getCaLam() {
        return caLam;
    }
    public int getSoChuaDoc() {
        return soChuaDoc;
    }
    public List<ThongBao> getDanhSachThongBao() {
        return danhSachThongBao;
    }
}
