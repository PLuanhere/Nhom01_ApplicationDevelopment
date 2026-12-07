package connectDB;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Quan ly ket noi JDBC den SQL Server QuanLiGarage theo hop dong chung:
 * 1. getConnection(): 1 Connection chinh (Singleton) cho nghiep vu & Transaction
 *    (boc synchronized(ConnectDB.KHOA_GIAO_DICH) khi chay Transaction, KHONG dong Connection nay trong DAO).
 * 2. moKetNoiDocNganHan(): mo 1 Connection doc rieng ngan han cho Timer cham do / kiem tra SQL nen
 *    (bat buoc dong ngay bang try-with-resources) de tuyet doi khong xung dot voi Transaction chinh.
 */
public class ConnectDB {

    public static final Object KHOA_GIAO_DICH = new Object();

    private static final String URL_MAC_DINH =
            "jdbc:sqlserver://localhost:1433;databaseName=QuanLiGarage;encrypt=true;trustServerCertificate=true;";
    private static final String USER_MAC_DINH = "sa";
    private static final String PASS_MAC_DINH = "sapassword";

    private static ConnectDB instance;
    private Connection connection;

    private ConnectDB() {
    }

    public static synchronized ConnectDB getInstance() {
        if (instance == null) {
            instance = new ConnectDB();
        }
        return instance;
    }

    public synchronized Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            connection = taoKetNoiMoi();
        }
        return connection;
    }

    /**
     * Mo ket noi doc ngan han doc lap danh cho luong nen (Timer thong bao, kiem tra ket noi SQL).
     * Nguoi goi bat buoc dong ket noi ngay trong khoi try-with-resources.
     */
    public Connection moKetNoiDocNganHan() throws SQLException {
        return taoKetNoiMoi();
    }

    // Mở kết nối riêng để giao dịch kiểm tra xe không dùng chung với giao diện.
    public Connection moKetNoiGiaoDich() throws SQLException {
        return taoKetNoiMoi();
    }

    public boolean kiemTraKetNoi() {
        try (Connection conn = moKetNoiDocNganHan()) {
            return conn != null && !conn.isClosed() && conn.isValid(2);
        } catch (SQLException ex) {
            return false;
        }
    }

    public synchronized void dongKetNoiKhiThoat() {
        if (connection != null) {
            try {
                if (!connection.isClosed()) {
                    connection.close();
                }
            } catch (SQLException ex) {
                System.err.println("Loi dong ket noi SQL Server: " + ex.getMessage());
            } finally {
                connection = null;
            }
        }
    }

    private Connection taoKetNoiMoi() throws SQLException {
        String url = docBienMoiTruong("GARAGE_DB_URL", URL_MAC_DINH);
        String user = docBienMoiTruong("GARAGE_DB_USER", USER_MAC_DINH);
        String pass = docBienMoiTruong("GARAGE_DB_PASSWORD", PASS_MAC_DINH);
        Connection moi = DriverManager.getConnection(url, user, pass);
        try {
            kiemTraKieuVAT(moi);
            return moi;
        } catch (SQLException ex) {
            try {
                moi.close();
            } catch (SQLException loiDong) {
                ex.addSuppressed(loiDong);
            }
            throw ex;
        }
    }

    /** Chặn bản ứng dụng long đọc nhầm DECIMAL phần trăm của DB chưa nâng cấp. */
    private static void kiemTraKieuVAT(Connection conn) throws SQLException {
        String sql = """
                SELECT COUNT_BIG(*) AS SoCotDung
                FROM sys.columns c
                JOIN sys.tables t ON t.object_id = c.object_id
                JOIN sys.schemas s ON s.schema_id = t.schema_id
                WHERE s.name = 'dbo' AND c.name = 'ThueSuatVAT'
                  AND t.name IN ('DichVu', 'PhuTung', 'ChiTietBaoGia', 'ChiTietHoaDon')
                  AND c.system_type_id = 127 AND c.is_nullable = 0
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            if (!rs.next() || rs.getLong("SoCotDung") != 4) {
                throw new SQLException("Cơ sở dữ liệu chưa đúng phiên bản VAT số nguyên (8.25% = 8250). "
                        + "Dừng ứng dụng, sao lưu DB và chạy migration VAT BIGINT trước khi sử dụng.");
            }
        }
    }

    private String docBienMoiTruong(String tenBien, String giaTriMacDinh) {
        String giaTri = System.getenv(tenBien);
        if (giaTri == null || giaTri.trim().isEmpty()) {
            return giaTriMacDinh;
        }
        return giaTri.trim();
    }
}
