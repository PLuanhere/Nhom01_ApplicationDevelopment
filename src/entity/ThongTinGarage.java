package entity;

public class ThongTinGarage {

    private int maCauHinh;
    private String tenGarage;
    private String diaChi;
    private String soDienThoai;
    private String tenNganHang;
    private String soTaiKhoan;
    private String chuTaiKhoan;

    public ThongTinGarage() {
    }

    public ThongTinGarage(int maCauHinh, String tenGarage, String diaChi, String soDienThoai,
                          String tenNganHang, String soTaiKhoan, String chuTaiKhoan) {
        this.maCauHinh = maCauHinh;
        this.tenGarage = tenGarage;
        this.diaChi = diaChi;
        this.soDienThoai = soDienThoai;
        this.tenNganHang = tenNganHang;
        this.soTaiKhoan = soTaiKhoan;
        this.chuTaiKhoan = chuTaiKhoan;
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

    public String getTenNganHang() {
        return tenNganHang;
    }

    public void setTenNganHang(String tenNganHang) {
        this.tenNganHang = tenNganHang;
    }

    public String getSoTaiKhoan() {
        return soTaiKhoan;
    }

    public void setSoTaiKhoan(String soTaiKhoan) {
        this.soTaiKhoan = soTaiKhoan;
    }

    public String getChuTaiKhoan() {
        return chuTaiKhoan;
    }

    public void setChuTaiKhoan(String chuTaiKhoan) {
        this.chuTaiKhoan = chuTaiKhoan;
    }
}