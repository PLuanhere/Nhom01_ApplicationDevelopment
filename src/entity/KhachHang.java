package entity;

// Thông tin khách hàng liên kết với phiếu tiếp nhận.
public class KhachHang {
    private final String maKhachHang;
    private final String hoTen;
    private final String soDienThoai;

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
}
