package session;

import entity.TaiKhoan;

/**
 * Luu thong tin tai khoan va vai tro cua nguoi dung dang dang nhap.
 */
public class SessionNguoiDung {

    private static TaiKhoan taiKhoanHienTai;

    private SessionNguoiDung() {
    }

    public static void dangNhap(TaiKhoan taiKhoan) {
        taiKhoanHienTai = taiKhoan;
    }

    public static void dangXuat() {
        taiKhoanHienTai = null;
    }

    public static TaiKhoan getTaiKhoanHienTai() {
        return taiKhoanHienTai;
    }

    public static boolean daDangNhap() {
        return taiKhoanHienTai != null;
    }

    public static String getMaNhanVien() {
        return taiKhoanHienTai == null ? "" : taiKhoanHienTai.getNhanVien().getMaNhanVien();
    }

    public static String getVaiTro() {
        return taiKhoanHienTai == null ? "" : taiKhoanHienTai.getVaiTro();
    }
}
