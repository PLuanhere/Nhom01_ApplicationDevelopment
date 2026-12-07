package dao;

import entity.TinhTienVAT;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Types;

/** Đọc VAT fixed-point; từ chối NULL và schema phần trăm DECIMAL cũ. */
final class DocThueSuatVAT {
    private DocThueSuatVAT() {
    }

    static long doc(ResultSet rs, String cot) throws SQLException {
        return doc(rs, rs.findColumn(cot));
    }

    static long doc(ResultSet rs, int cot) throws SQLException {
        ResultSetMetaData metadata = rs.getMetaData();
        if (metadata == null || metadata.getColumnType(cot) != Types.BIGINT) {
            throw new SQLException("Schema VAT không tương thích: cần BIGINT lưu phần trăm × 1000. "
                    + "Vui lòng áp dụng migration VAT trước khi sử dụng.");
        }
        long vat = rs.getLong(cot);
        if (rs.wasNull()) {
            throw new SQLException("Thuế suất VAT nguồn bị NULL; không tự mặc định VAT 0%.");
        }
        try {
            return TinhTienVAT.kiemTraThueSuat(vat);
        } catch (IllegalArgumentException ex) {
            throw new SQLException("Thuế suất VAT nguồn không hợp lệ (BIGINT phần trăm × 1000).", ex);
        }
    }
}