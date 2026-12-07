package utils;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** Tiện ích sinh mã tuần tự bên trong JDBC Transaction hiện tại. */
public final class SinhMaUtil {

    private SinhMaUtil() {
    }

    public static String sinhMaMoi(Connection conn, String tenBang, String tenCotMa,
                                   String tienTo, int doDaiSo) throws SQLException {
        if (conn == null) {
            throw new IllegalArgumentException("Kết nối không được để trống.");
        }
        if (!laDinhDanhSqlHopLe(tenBang) || !laDinhDanhSqlHopLe(tenCotMa)) {
            throw new IllegalArgumentException("Tên bảng hoặc tên cột mã không hợp lệ.");
        }
        if (tienTo == null || tienTo.isBlank() || doDaiSo <= 0 || doDaiSo > 12) {
            throw new IllegalArgumentException("Tiền tố hoặc độ dài phần số không hợp lệ.");
        }

        String sql = "SELECT MAX(TRY_CONVERT(BIGINT, SUBSTRING(" + tenCotMa + ", ?, ?))) "
                + "FROM dbo." + tenBang + " WITH (UPDLOCK, HOLDLOCK) "
                + "WHERE " + tenCotMa + " LIKE ? AND LEN(" + tenCotMa + ") = ?";
        long soTiepTheo = 1;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tienTo.length() + 1);
            ps.setInt(2, doDaiSo);
            ps.setString(3, tienTo + "%");
            ps.setInt(4, tienTo.length() + doDaiSo);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    long soLonNhat = rs.getLong(1);
                    if (!rs.wasNull()) {
                        soTiepTheo = soLonNhat + 1;
                    }
                }
            }
        }
        long gioiHan = 1;
        for (int i = 0; i < doDaiSo; i++) {
            gioiHan *= 10;
        }
        if (soTiepTheo >= gioiHan) {
            throw new SQLException("Đã vượt giới hạn mã cho tiền tố " + tienTo + ".");
        }
        return tienTo + String.format("%0" + doDaiSo + "d", soTiepTheo);
    }

    private static boolean laDinhDanhSqlHopLe(String giaTri) {
        return giaTri != null && giaTri.matches("[A-Za-z][A-Za-z0-9_]*");
    }
}