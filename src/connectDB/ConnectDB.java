package connectDB;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Quan ly 1 ket noi JDBC duy nhat (Singleton) den SQL Server QuanLiGarage.
 * Quy tac: Cac lop DAO chi dong PreparedStatement va ResultSet, KHONG dong Connection nay.
 */
public class ConnectDB {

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
            connection = moKetNoiGiaoDich();
        }
        return connection;
    }

    // Mở kết nối riêng để giao dịch lưu phiếu không dùng chung với luồng thông báo.
    public Connection moKetNoiGiaoDich() throws SQLException {
        String url = docBienMoiTruong("GARAGE_DB_URL", URL_MAC_DINH);
        String user = docBienMoiTruong("GARAGE_DB_USER", USER_MAC_DINH);
        String pass = docBienMoiTruong("GARAGE_DB_PASSWORD", PASS_MAC_DINH);
        return DriverManager.getConnection(url, user, pass);
    }

    public boolean kiemTraKetNoi() {
        try {
            Connection conn = getConnection();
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

    private String docBienMoiTruong(String tenBien, String giaTriMacDinh) {
        String giaTri = System.getenv(tenBien);
        if (giaTri == null || giaTri.trim().isEmpty()) {
            return giaTriMacDinh;
        }
        return giaTri.trim();
    }
}
