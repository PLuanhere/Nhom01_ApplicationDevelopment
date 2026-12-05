package entity;

import java.util.Objects;

/**
 * Cấu hình thông tin garage dùng khi hiển thị chứng từ.
 */
public class ThongTinGarage {

    private int maCauHinh;
    private String tenGarage;
    private String diaChi;
    private String soDienThoai;

    public ThongTinGarage() {
    }

    public ThongTinGarage(int maCauHinh, String tenGarage, String diaChi, String soDienThoai) {
        this.maCauHinh = maCauHinh;
        this.tenGarage = tenGarage;
        this.diaChi = diaChi;
        this.soDienThoai = soDienThoai;
    }

    public int getMaCauHinh() {
        return maCauHinh;
    }

    public void setMaCauHinh(int maCauHinh) {
        this.maCauHinh = maCauHinh;
    }

    public String getTenGarage() {
        return tenGarage;
    }

    public void setTenGarage(String tenGarage) {
        this.tenGarage = tenGarage;
    }

    public String getDiaChi() {
        return diaChi;
    }

    public void setDiaChi(String diaChi) {
        this.diaChi = diaChi;
    }

    public String getSoDienThoai() {
        return soDienThoai;
    }

    public void setSoDienThoai(String soDienThoai) {
        this.soDienThoai = soDienThoai;
    }

    @Override
    public boolean equals(Object doiTuong) {
        if (this == doiTuong) {
            return true;
        }
        if (!(doiTuong instanceof ThongTinGarage)) {
            return false;
        }
        ThongTinGarage thongTinKhac = (ThongTinGarage) doiTuong;
        return maCauHinh > 0 && maCauHinh == thongTinKhac.maCauHinh;
    }

    @Override
    public int hashCode() {
        return maCauHinh > 0 ? Objects.hash(maCauHinh) : 0;
    }
}