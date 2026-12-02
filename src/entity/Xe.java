package entity;

import java.util.Objects;

// Xe được tiếp nhận vào gara.
public class Xe {
    private final String maXe;
    private final KhachHang khachHang;
    private final String bienSo;
    private final String hangXe;
    private final String model;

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

    // Ghép hãng và mẫu xe để trình bày trên một dòng.
    public String ghepTenXe() {
        return hangXe + " " + model;
    }

    @Override public boolean equals(Object o) { return this == o || o instanceof Xe && maXe != null && maXe.equals(((Xe) o).maXe); }
    @Override public int hashCode() { return Objects.hashCode(maXe); }
}
