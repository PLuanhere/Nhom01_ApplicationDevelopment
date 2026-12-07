package entity;

import java.time.LocalDate;
import java.time.Period;
import java.util.Objects;

/** Nhân viên làm việc tại garage. */
public class NhanVien {
    private String maNhanVien;
    private String hoTen;
    private LocalDate ngaySinh;
    private String soDienThoai;
    private String gioiTinh;
    private String diaChi;
    private int soNamKinhNghiem;
    private String boPhan;
    private String trangThai;

    public NhanVien() {
    }

    /** Projection tối thiểu khi truy vấn chỉ cần định danh và tên nhân viên. */
    public NhanVien(String maNhanVien, String hoTen) {
        setMaNhanVien(maNhanVien);
        setHoTen(hoTen);
    }

    public NhanVien(String maNhanVien, String hoTen, LocalDate ngaySinh, String soDienThoai,
                    String gioiTinh, String diaChi, int soNamKinhNghiem, String boPhan, String trangThai) {
        setMaNhanVien(maNhanVien);
        setHoTen(hoTen);
        setNgaySinh(ngaySinh);
        setSoDienThoai(soDienThoai);
        setGioiTinh(gioiTinh);
        setDiaChi(diaChi);
        setSoNamKinhNghiem(soNamKinhNghiem);
        setBoPhan(boPhan);
        setTrangThai(trangThai);
    }

    public String getMaNhanVien() {
        return maNhanVien;
    }
    public void setMaNhanVien(String maNhanVien) {
        this.maNhanVien = batBuoc(maNhanVien, "Mã nhân viên");
    }
    public String getHoTen() {
        return hoTen;
    }
    public void setHoTen(String hoTen) {
        this.hoTen = batBuoc(hoTen, "Họ tên");
    }
    public LocalDate getNgaySinh() {
        return ngaySinh;
    }
    public void setNgaySinh(LocalDate ngaySinh) {
        if (ngaySinh == null || Period.between(ngaySinh, LocalDate.now()).getYears() < 18) {
            throw new IllegalArgumentException("Nhân viên phải đủ 18 tuổi.");
        }
        this.ngaySinh = ngaySinh;
    }
    public String getSoDienThoai() {
        return soDienThoai;
    }
    public void setSoDienThoai(String soDienThoai) {
        this.soDienThoai = batBuoc(soDienThoai, "Số điện thoại");
    }
    public String getGioiTinh() {
        return gioiTinh;
    }
    public void setGioiTinh(String gioiTinh) {
        this.gioiTinh = batBuoc(gioiTinh, "Giới tính");
    }
    public String getDiaChi() {
        return diaChi;
    }
    public void setDiaChi(String diaChi) {
        this.diaChi = diaChi == null ? "" : diaChi.trim();
    }
    public int getSoNamKinhNghiem() {
        return soNamKinhNghiem;
    }
    public void setSoNamKinhNghiem(int soNamKinhNghiem) {
        if (soNamKinhNghiem < 0)
            throw new IllegalArgumentException("Số năm kinh nghiệm không được âm.");
        this.soNamKinhNghiem = soNamKinhNghiem;
    }
    public String getBoPhan() {
        return boPhan;
    }
    public void setBoPhan(String boPhan) {
        this.boPhan = batBuoc(boPhan, "Bộ phận");
    }
    public String getTrangThai() {
        return trangThai;
    }
    public void setTrangThai(String trangThai) {
        this.trangThai = batBuoc(trangThai, "Trạng thái");
    }

    @Override public boolean equals(Object o) {
        if (this == o)
            return true;
        if (!(o instanceof NhanVien))
            return false;
        NhanVien other = (NhanVien) o;
        return maNhanVien != null && maNhanVien.equals(other.maNhanVien);
    }
    @Override public int hashCode() {
        return Objects.hashCode(maNhanVien);
    }

    private String batBuoc(String value, String field) {
        if (value == null || value.isBlank())
            throw new IllegalArgumentException(field + " không được để trống.");
        return value.trim();
    }
}