package entity;

import java.util.Objects;

// Thông tin khách hàng liên kết với phiếu tiếp nhận.
public class KhachHang {
    private final String maKhachHang;
    private final String hoTen;
    private final String soDienThoai;
    private String diaChi = "";
    private String email = "";
    private String ghiChu = "";

    public KhachHang(String maKhachHang, String hoTen, String soDienThoai) {
        this.maKhachHang = maKhachHang;
        this.hoTen = hoTen;
        this.soDienThoai = soDienThoai;
    }

    public String getMaKhachHang() {
        return maKhachHang;
    }
    public String getHoTen() {
        return hoTen;
    }
    public String getSoDienThoai() {
        return soDienThoai;
    }

    public KhachHang(String ma, String ten, String so, String diaChi, String email, String ghiChu) {
        this(ma, ten, so);
        this.diaChi = diaChi;
        this.email = email;
        this.ghiChu = ghiChu;
    }

    public String getDiaChi() {
        return diaChi;
    }
    public String getEmail() {
        return email;
    }
    public String getGhiChu() {
        return ghiChu;
    }

    @Override public String toString() {
        return maKhachHang + " · " + hoTen + " · " + soDienThoai;
    }

    @Override public boolean equals(Object o) {
        return this == o || o instanceof KhachHang && maKhachHang != null && maKhachHang.equals(((KhachHang) o).maKhachHang);
    }
    @Override public int hashCode() {
        return Objects.hashCode(maKhachHang);
    }
}
