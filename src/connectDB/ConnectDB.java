package connectDB;

import java.sql.Connection;
import java.sql.DriverManager;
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
        return DriverManager.getConnection(url, user, pass);
    }

    private String docBienMoiTruong(String tenBien, String giaTriMacDinh) {
        String giaTri = System.getenv(tenBien);
        if (giaTri == null || giaTri.trim().isEmpty()) {
            return giaTriMacDinh;
        }
        return giaTri.trim();
    }
}
