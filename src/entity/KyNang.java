package entity;

import java.util.Objects;

/** Kỹ năng chuyên môn dùng để phân công dịch vụ và nhân viên. */
public class KyNang {
    private String maKyNang;
    private String tenKyNang;
    private String moTa;

    public KyNang() { }
    public KyNang(String maKyNang, String tenKyNang, String moTa) {
        setMaKyNang(maKyNang);
        setTenKyNang(tenKyNang);
        setMoTa(moTa);
    }
    public String getMaKyNang() {
        return maKyNang;
    }
    public void setMaKyNang(String value) {
        maKyNang = batBuoc(value, "Mã kỹ năng");
    }
    public String getTenKyNang() {
        return tenKyNang;
    }
    public void setTenKyNang(String value) {
        tenKyNang = batBuoc(value, "Tên kỹ năng");
    }
    public String getMoTa() {
        return moTa;
    }
    public void setMoTa(String value) {
        moTa = value == null ? "" : value.trim();
    }
    @Override public boolean equals(Object o) {
        return this == o || o instanceof KyNang && maKyNang != null && maKyNang.equals(((KyNang) o).maKyNang);
    }
    @Override public int hashCode() {
        return Objects.hashCode(maKyNang);
    }
    private String batBuoc(String value, String field) {
        if (value == null || value.isBlank())
            throw new IllegalArgumentException(field + " không được để trống.");
        return value.trim();
    }
}