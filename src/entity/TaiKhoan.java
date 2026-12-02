package entity;

public class TaiKhoan {

    private NhanVien nhanVien;
    private String tenDangNhap;
    private String vaiTro;
    private String matKhauBam;
    private String muoiSalt;
    private boolean buocDoiMatKhau;
    private boolean hoatDong;

    public TaiKhoan() {
    }

    public TaiKhoan(NhanVien nhanVien, String tenDangNhap, String vaiTro,
                    String matKhauBam, String muoiSalt, boolean buocDoiMatKhau, boolean hoatDong) {
        this.nhanVien = nhanVien;
        this.tenDangNhap = tenDangNhap;
        this.vaiTro = vaiTro;
        this.matKhauBam = matKhauBam;
        this.muoiSalt = muoiSalt;
        this.buocDoiMatKhau = buocDoiMatKhau;
        this.hoatDong = hoatDong;
    }

    public NhanVien getNhanVien() {
        return nhanVien;
    }

    public void setNhanVien(NhanVien nhanVien) {
        this.nhanVien = nhanVien;
    }

    public String getTenDangNhap() {
        return tenDangNhap;
    }

    public void setTenDangNhap(String tenDangNhap) {
        this.tenDangNhap = tenDangNhap;
    }

    public String getHoTen() {
        return nhanVien == null ? "" : nhanVien.getHoTen();
    }

    public String getVaiTro() {
        return vaiTro;
    }

    public void setVaiTro(String vaiTro) {
        this.vaiTro = vaiTro;
    }

    public String getMatKhauBam() {
        return matKhauBam;
    }

    public void setMatKhauBam(String matKhauBam) {
        this.matKhauBam = matKhauBam;
    }

    public String getMuoiSalt() {
        return muoiSalt;
    }

    public void setMuoiSalt(String muoiSalt) {
        this.muoiSalt = muoiSalt;
    }

    public boolean isBuocDoiMatKhau() {
        return buocDoiMatKhau;
    }

    public void setBuocDoiMatKhau(boolean buocDoiMatKhau) {
        this.buocDoiMatKhau = buocDoiMatKhau;
    }

    public boolean isHoatDong() {
        return hoatDong;
    }

    public void setHoatDong(boolean hoatDong) {
        this.hoatDong = hoatDong;
    }

    public String getTenVaiTroHienThi() {
        if ("QUAN_LY".equals(vaiTro)) {
            return "Quản lý";
        }
        if ("LE_TAN".equals(vaiTro)) {
            return "Lễ tân";
        }
        if ("NHAN_VIEN_KIEM_TRA".equals(vaiTro)) {
            return "Nhân viên kiểm tra";
        }
        if ("NHAN_VIEN_SUA_CHUA".equals(vaiTro)) {
            return "Nhân viên sửa chữa";
        }
        return vaiTro == null ? "" : vaiTro;
    }
}
