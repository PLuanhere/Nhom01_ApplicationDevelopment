package entity;

import java.util.Objects;

// Xe được tiếp nhận vào gara.
public class Xe {
    private final String maXe;
    private final KhachHang khachHang;
    private final String bienSo;
    private final String hangXe;
    private final String model;
    private int namSX;
    private String mauXe = "";
    private String soKhung = "";
    private String soMay = "";

    public Xe(String maXe, KhachHang khachHang, String bienSo, String hangXe, String model) {
        this.maXe = maXe;
        this.khachHang = khachHang;
        this.bienSo = bienSo;
        this.hangXe = hangXe;
        this.model = model;
    }

    public String getMaXe() {
        return maXe;
    }
    public KhachHang getKhachHang() {
        return khachHang;
    }
    public String getBienSo() {
        return bienSo;
    }

    public Xe(String ma, KhachHang khach, String bien, String hang, String model,
              int nam, String mau, String khung, String may) {
        this(ma, khach, bien, hang, model);
        namSX = nam;
        mauXe = mau;
        soKhung = khung;
        soMay = may;
    }

    public String getHangXe() {
        return hangXe;
    }
    public String getModel() {
        return model;
    }
    public int getNamSX() {
        return namSX;
    }
    public String getMauXe() {
        return mauXe;
    }
    public String getSoKhung() {
        return soKhung;
    }
    public String getSoMay() {
        return soMay;
    }
    @Override public String toString() {
        return bienSo + " · " + ghepTenXe();
    }

    // Ghép hãng và mẫu xe để trình bày trên một dòng.
    public String ghepTenXe() {
        return hangXe + " " + model;
    }

    @Override public boolean equals(Object o) {
        return this == o || o instanceof Xe && maXe != null && maXe.equals(((Xe) o).maXe);
    }
    @Override public int hashCode() {
        return Objects.hashCode(maXe);
    }
}
