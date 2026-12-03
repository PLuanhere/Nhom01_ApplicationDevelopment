package entity;

// Dữ liệu của một dòng trong danh sách Việc của tôi.
public class HangMucDuocPhanCong {

    public enum Nhom {
        TAT_CA, VIEC_MOI, DANG_SUA, DANG_CHO, SUA_LAI
    }

    private final ChiTietSuaChua chiTiet;
    private final Nhom nhom;
    private final boolean chuaDoc;

    public HangMucDuocPhanCong(ChiTietSuaChua chiTiet, Nhom nhom, boolean chuaDoc) {
        this.chiTiet = chiTiet;
        this.nhom = nhom;
        this.chuaDoc = chuaDoc;
    }

    public ChiTietSuaChua getChiTiet() {
        return chiTiet;
    }

    public Nhom getNhom() {
        return nhom;
    }

    public boolean isChuaDoc() {
        return chuaDoc;
    }
}
