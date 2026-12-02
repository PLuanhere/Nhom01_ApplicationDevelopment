package utils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

/**
 * Bam va xac minh mat khau bang SHA-256 + Salt (Core Java, khong can thu vien ngoai).
 * Mat khau mac dinh cua Garage khi cap moi / dat lai tai khoan: "123456".
 */
public class MatKhauUtil {

    public static final String MAT_KHAU_MAC_DINH = "123456";
    public static final int DO_DAI_TOI_THIEU = 6;

    private static final char[] KY_TU_HEX = "0123456789abcdef".toCharArray();

    private MatKhauUtil() {
    }

    public static String taoMuoiSalt() {
        byte[] bytes = new byte[16];
        new SecureRandom().nextBytes(bytes);
        return chuyenSangHex(bytes);
    }

    public static String bamMatKhau(String matKhauGoc, String muoiSalt) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            String duLieu = muoiSalt + ":" + matKhauGoc;
            byte[] ketQua = md.digest(duLieu.getBytes(StandardCharsets.UTF_8));
            return chuyenSangHex(ketQua);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("Khong ho tro thuat toan SHA-256", ex);
        }
    }

    public static boolean kiemTraMatKhau(String matKhauNhap, String muoiSalt, String matKhauBamLuu) {
        if (matKhauNhap == null || muoiSalt == null || matKhauBamLuu == null) {
            return false;
        }
        String bamThu = bamMatKhau(matKhauNhap, muoiSalt);
        return MessageDigest.isEqual(
                bamThu.getBytes(StandardCharsets.UTF_8),
                matKhauBamLuu.trim().toLowerCase().getBytes(StandardCharsets.UTF_8)
        );
    }

    private static String chuyenSangHex(byte[] bytes) {
        char[] ketQua = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            int giaTri = bytes[i] & 0xFF;
            ketQua[i * 2] = KY_TU_HEX[giaTri >>> 4];
            ketQua[i * 2 + 1] = KY_TU_HEX[giaTri & 0x0F];
        }
        return new String(ketQua);
    }
}
