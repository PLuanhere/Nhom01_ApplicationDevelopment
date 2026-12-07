package entity;

import java.util.Objects;

/** Phụ tùng hoặc vật tư trong kho garage. */
public class PhuTung {
    private String maPhuTung;
    private String tenPhuTung;
    private String loaiSanPham;
    private String hangSanXuat;
    private String donViTinh;
    private long giaNhap;
    private long giaBan;
    private double soLuongTon;
    private double soLuongGiuCho;
    private double mucToiThieu;
    private String duongDanAnh;
    private boolean hoatDong;
    /** Phần trăm x 1000: 8.25% = 8250. */
    private long thueSuatVAT = 0L;

    public PhuTung() { }
    public PhuTung(String maPhuTung, String tenPhuTung, String loaiSanPham, String hangSanXuat,
                   String donViTinh, long giaNhap, long giaBan, double soLuongTon,
                   double soLuongGiuCho, double mucToiThieu, String duongDanAnh, boolean hoatDong) {
        setMaPhuTung(maPhuTung);
        setTenPhuTung(tenPhuTung);
        setLoaiSanPham(loaiSanPham);
        setHangSanXuat(hangSanXuat);
        setDonViTinh(donViTinh);
        setGiaNhap(giaNhap);
        setGiaBan(giaBan);
        setSoLuongTon(soLuongTon);
        setSoLuongGiuCho(soLuongGiuCho);
        setMucToiThieu(mucToiThieu);
        setDuongDanAnh(duongDanAnh);
        setHoatDong(hoatDong);
    }
    public String getMaPhuTung() {
        return maPhuTung;
    }
    public void setMaPhuTung(String v) {
        maPhuTung = batBuoc(v, "Mã phụ tùng");
    }
    public String getTenPhuTung() {
        return tenPhuTung;
    }
    public void setTenPhuTung(String v) {
        tenPhuTung = batBuoc(v, "Tên phụ tùng");
    }
    public String getLoaiSanPham() {
        return loaiSanPham;
    }
    public void setLoaiSanPham(String v) {
        loaiSanPham = batBuoc(v, "Loại sản phẩm");
    }
    public String getHangSanXuat() {
        return hangSanXuat;
    }
    public void setHangSanXuat(String v) {
        hangSanXuat = v == null ? "" : v.trim();
    }
    public String getDonViTinh() {
        return donViTinh;
    }
    public void setDonViTinh(String v) {
        donViTinh = batBuoc(v, "Đơn vị tính");
    }
    public long getGiaNhap() {
        return giaNhap;
    }
    public void setGiaNhap(long v) {
        giaNhap = tienKhongAm(v);
    }
    public long getGiaBan() {
        return giaBan;
    }
    public void setGiaBan(long v) {
        giaBan = tienKhongAm(v);
    }
    public double getSoLuongTon() {
        return soLuongTon;
    }
    public void setSoLuongTon(double v) {
        soLuongTon = soLuongKhongAm(v);
    }
    public double getSoLuongGiuCho() {
        return soLuongGiuCho;
    }
    public void setSoLuongGiuCho(double v) {
        soLuongGiuCho = soLuongKhongAm(v);
    }
    public double getMucToiThieu() {
        return mucToiThieu;
    }
    public void setMucToiThieu(double v) {
        mucToiThieu = soLuongKhongAm(v);
    }
    public double getTonKhaDung() {
        long conLai = TinhTienVAT.soLuongPhanTram(soLuongTon) - TinhTienVAT.soLuongPhanTram(soLuongGiuCho);
        return Math.max(0, conLai) / 100.0;
    }
    public String getDuongDanAnh() {
        return duongDanAnh;
    }
    public void setDuongDanAnh(String v) {
        duongDanAnh = v == null ? "" : v.trim();
    }
    public boolean isHoatDong() {
        return hoatDong;
    }
    public void setHoatDong(boolean v) {
        hoatDong = v;
    }
    public long getThueSuatVAT() {
        return thueSuatVAT;
    }
    public void setThueSuatVAT(long v) {
        thueSuatVAT = TinhTienVAT.kiemTraThueSuat(v);
    }
    @Override public boolean equals(Object o) {
        return this == o || o instanceof PhuTung && maPhuTung != null && maPhuTung.equals(((PhuTung) o).maPhuTung);
    }
    @Override public int hashCode() {
        return Objects.hashCode(maPhuTung);
    }
    private String batBuoc(String v, String f) {
        if (v == null || v.isBlank())
            throw new IllegalArgumentException(f + " không được để trống.");
        return v.trim();
    }
    private long tienKhongAm(long v) {
        if (v < 0)
            throw new IllegalArgumentException("Giá trị tiền không được âm.");
        return v;
    }
    private double soLuongKhongAm(double v) {
        return TinhTienVAT.soLuongPhanTram(v) / 100.0;
    }
    public PhuTung(String maPhuTung, String tenPhuTung, String loaiSanPham, String hangSanXuat,
                   String donViTinh, long giaNhap, long giaBan, double soLuongTon,
                   double soLuongGiuCho, double mucToiThieu, String duongDanAnh, boolean hoatDong,
                   long thueSuatVAT) {
        this(maPhuTung, tenPhuTung, loaiSanPham, hangSanXuat, donViTinh, giaNhap, giaBan,
                soLuongTon, soLuongGiuCho, mucToiThieu, duongDanAnh, hoatDong);
        setThueSuatVAT(thueSuatVAT);
    }
}
