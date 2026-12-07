import connectDB.ConnectDB;
import dao.BanGiaoXeDAO;
import dao.BaoCaoDAO;
import dao.BaoGiaDAO;
import dao.DichVuDAO;
import dao.HoSoLeTanDAO;
import dao.HoaDonDAO;
import dao.KhachHangDAO;
import dao.NhanVienDAO;
import dao.PhatSinhDAO;
import dao.PhieuNhapKhoDAO;
import dao.PhuTungDAO;
import dao.TaiKhoanDAO;
import dao.ThanhToanDAO;
import dao.TongQuanXuongDAO;
import dao.TrangChuLeTanDAO;
import dao.ViecCuaToiDAO;
import entity.HangMucDuocPhanCong.Nhom;
import entity.TaiKhoan;
import entity.TinhTienVAT;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import session.SessionNguoiDung;
import utils.BanInHoaDon;

/** Opt-in integration on the configured database. No persistent DML/DDL or native printing. */
public final class SystemReadOnlyJdbcSmoke {
    private static int assertions;
    private static int passed;
    private static final List<String> failures = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        if (!List.of(args).contains("--read-only")) {
            throw new IllegalArgumentException("Opt in explicitly: SystemReadOnlyJdbcSmoke --read-only");
        }
        TaiKhoan previous = SessionNguoiDung.getTaiKhoanHienTai();
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            c.setNetworkTimeout(Runnable::run, 15000);
            Map<String, Long> before = counts(c);
            System.out.println("DB connected; sample counts=" + before);
            run("schema and SQL VAT smoke (table variables only)", () -> sqlSmoke(c));
            run("SQL/Java exact rounding: 2000 randomized lines", () -> sqlParity(c));
            run("persistent data integrity", () -> integrity(c));
            run("catalogue pagination and VAT JDBC mapping", () -> catalogue(c));
            run("sample account login and role mapping", () -> login(c));
            run("reception filters, pagination, every detail tab", () -> reception(c));
            run("invoice snapshots/payment read/print vector", () -> invoices(c));
            run("payment locking SELECT (rollback, no payment write)", () -> paymentLock(c));
            run("inspector quotes, suggestions and supplements", () -> inspector(c));
            run("mechanic work queues", () -> mechanics(c));
            run("report KPI and warehouse history", () -> reporting(c));
            run("no persistent row-count changes", () -> check(before.equals(counts(c)), "row counts changed"));
        } finally {
            SessionNguoiDung.dangNhap(previous);
            ConnectDB.getInstance().dongKetNoiKhiThoat();
        }
        System.out.println("RESULT SystemReadOnlyJdbcSmoke: " + passed + " groups PASS, "
                + failures.size() + " groups FAIL; " + assertions + " assertions; no persistent writes/physical print");
        if (!failures.isEmpty()) throw new AssertionError(String.join("\n", failures));
    }

    private static Map<String, Long> counts(Connection c) throws Exception {
        Map<String, Long> result = new LinkedHashMap<>();
        for (String table : List.of("KhachHang", "Xe", "PhieuTiepNhan", "BaoGia", "ChiTietBaoGia",
                "PhieuSuaChua", "ChiTietSuaChua", "DichVu", "PhuTung", "HoaDon", "ChiTietHoaDon",
                "GiaoDichThanhToan", "PhieuNhapKho", "ChiTietNhapKho", "BienDongKho", "ThongBao", "BanGiaoXe")) {
            result.put(table, scalar(c, "SELECT COUNT_BIG(*) FROM dbo." + table));
        }
        return result;
    }

    private static void sqlSmoke(Connection c) throws Exception {
        String sql = Files.readString(Path.of("database/tests/vat_snapshot_smoke.sql"));
        for (String batch : sql.split("(?im)^\\s*GO\\s*(?:--[^\\r\\n]*)?$")) {
            if (batch.isBlank()) continue;
            try (Statement s = c.createStatement()) {
                s.setQueryTimeout(20);
                boolean results = s.execute(batch);
                while (results || s.getUpdateCount() != -1) {
                    if (results) try (ResultSet ignored = s.getResultSet()) { /* consume by closing */ }
                    results = s.getMoreResults();
                }
            }
        }
        check(true, "SQL smoke completed including checked overflow");
    }

    private static void sqlParity(Connection c) throws Exception {
        Random r = new Random(8250);
        for (int batch = 0; batch < 20; batch++) {
            StringBuilder sql = new StringBuilder("SELECT d.Id,b.Base,v.Vat FROM (VALUES ");
            List<Long> bases = new ArrayList<>(), taxes = new ArrayList<>();
            for (int i = 0; i < 100; i++) {
                long quantity = 1 + r.nextInt(1000000);
                long price = Math.floorMod(r.nextLong(), 1000000000000L);
                long vat = r.nextInt(10001) * 10L;
                double qty = quantity / 100.0;
                if (i > 0) sql.append(',');
                sql.append('(').append(i).append(",CAST('").append(TinhTienVAT.dinhDangSoLuong(qty))
                        .append("' AS DECIMAL(10,2)),CAST(").append(price).append(" AS BIGINT),CAST(")
                        .append(vat).append(" AS BIGINT))");
                bases.add(TinhTienVAT.tienTruocThue(qty, price));
                taxes.add(TinhTienVAT.tienVAT(qty, price, vat));
            }
            sql.append(") d(Id,Qty,Price,Rate) CROSS APPLY (SELECT CAST(ROUND(d.Qty * CAST(d.Price AS DECIMAL(19,0)),0) AS DECIMAL(19,0)) AS Base) b ")
                    .append("CROSS APPLY (SELECT CAST(ROUND(b.Base * CAST(d.Rate AS DECIMAL(6,0)) / CAST(100000 AS DECIMAL(6,0)),0) AS DECIMAL(19,0)) AS Vat) v");
            try (Statement s = c.createStatement(); ResultSet rs = s.executeQuery(sql.toString())) {
                int rows = 0;
                while (rs.next()) {
                    int i = rs.getInt(1);
                    check(rs.getLong(2) == bases.get(i), "SQL/Java base parity");
                    check(rs.getLong(3) == taxes.get(i), "SQL/Java VAT parity");
                    rows++;
                }
                check(rows == 100, "parity batch lost rows");
            }
        }
    }

    private static void integrity(Connection c) throws Exception {
        for (String table : List.of("DichVu", "PhuTung", "ChiTietBaoGia", "ChiTietHoaDon")) {
            check(scalar(c, "SELECT COUNT_BIG(*) FROM dbo." + table
                    + " WHERE ThueSuatVAT IS NULL OR ThueSuatVAT<0 OR ThueSuatVAT>100000 OR ThueSuatVAT%10<>0") == 0,
                    table + " invalid rate");
        }
        check(scalar(c, "SELECT COUNT_BIG(*) FROM dbo.PhuTung WHERE SoLuongTon<0 OR SoLuongGiuCho<0 OR SoLuongGiuCho>SoLuongTon") == 0,
                "negative/overreserved stock");
        check(scalar(c, "SELECT COUNT_BIG(*) FROM dbo.BienDongKho WHERE TonSau<>TonTruoc+SoLuongThayDoi") == 0,
                "stock ledger arithmetic");
        check(scalar(c, "SELECT COUNT_BIG(*) FROM dbo.PhuTungSuDung WHERE SoLuongThucDung<0 OR SoLuongThucDung>SoLuongCap") == 0,
                "used quantity exceeds issued");
        check(scalar(c, "SELECT COUNT_BIG(*) FROM (SELECT MaHoaDon FROM dbo.GiaoDichThanhToan WHERE TrangThai='THANH_CONG' GROUP BY MaHoaDon HAVING COUNT(*)>1) q") == 0,
                "duplicate successful payments");
        check(scalar(c, "SELECT COUNT_BIG(*) FROM dbo.GiaoDichThanhToan gd JOIN dbo.vw_TongTienHoaDon v ON v.MaHoaDon=gd.MaHoaDon WHERE gd.TrangThai='THANH_CONG' AND gd.HinhThuc='TIEN_MAT' AND (gd.SoTienPhaiThu<>v.TongTien OR gd.TienThua<>gd.SoTienKhachDua-gd.SoTienPhaiThu)") == 0,
                "payment differs from snapshot or wrong change");
        check(scalar(c, "SELECT COUNT_BIG(*) FROM sys.foreign_keys WHERE is_disabled=1 OR is_not_trusted=1") == 0,
                "untrusted/disabled foreign key");
        check(scalar(c, "SELECT COUNT_BIG(*) FROM sys.check_constraints WHERE is_disabled=1 OR is_not_trusted=1") == 0,
                "untrusted/disabled CHECK");
    }

    private static void catalogue(Connection c) throws Exception {
        int count = new DichVuDAO().demDichVu("", "", "");
        int actual = 0;
        for (int page = 1; page <= Math.max(1, (count + 9) / 10); page++) {
            var rows = new DichVuDAO().layDanhSachPhanTrang("", "", "", page, 10);
            actual += rows.size();
            for (var row : rows) TinhTienVAT.kiemTraThueSuat(row.getThueSuatVAT());
        }
        check(actual == count && count == scalar(c, "SELECT COUNT_BIG(*) FROM dbo.DichVu"), "service pagination");
        int parts = new PhuTungDAO().demVatTu("", "", false, "");
        actual = 0;
        for (int page = 1; page <= Math.max(1, (parts + 9) / 10); page++) {
            var rows = new PhuTungDAO().layDanhSachPhanTrang("", "", false, "", page, 10);
            actual += rows.size();
            for (var row : rows) {
                TinhTienVAT.kiemTraThueSuat(row.getThueSuatVAT());
                check(row.getTonKhaDung() >= 0, "available stock");
            }
        }
        check(actual == parts && parts == scalar(c, "SELECT COUNT_BIG(*) FROM dbo.PhuTung"), "part pagination");
        check(new PhuTungDAO().taiTrangKho("", "", false, "", 1, 10).getTongKhopBoLoc() == parts, "stock header count");
    }

    private static void login(Connection c) throws Exception {
        for (String id : ids(c, "SELECT TenDangNhap FROM dbo.TaiKhoan WHERE HoatDong=1 ORDER BY TenDangNhap")) {
            TaiKhoan account = new TaiKhoanDAO().dangNhap(id, "123456");
            check(account != null && account.isHoatDong(), "sample login " + id);
        }
        check(new TaiKhoanDAO().dangNhap("NV001", "__wrong_smoke_password__") == null, "wrong password rejected");
    }

    private static void reception(Connection c) throws Exception {
        use("NV002");
        HoSoLeTanDAO dao = new HoSoLeTanDAO();
        check(dao.demBoLoc("", "", "") == scalar(c, "SELECT COUNT_BIG(*) FROM dbo.PhieuTiepNhan"), "reception count");
        dao.demTheoTrangThai("", "");
        new TrangChuLeTanDAO().laySoLieu();
        new TrangChuLeTanDAO().layGanDay();
        for (String state : HoSoLeTanDAO.TRANG_THAI) {
            dao.demBoLoc("", state, "");
            dao.layTrang("", state, "", 1);
        }
        for (String id : ids(c, "SELECT MaPhieu FROM dbo.PhieuTiepNhan")) {
            check(dao.timTheoMa(id) != null, "reception detail mapping");
            for (String tab : List.of("kiemtra", "baogia", "suachua", "hoadon", "bangiao")) {
                int total = dao.demChiTiet(id, tab);
                int rows = 0;
                for (int page = 1; page <= Math.max(1, (total + 9) / 10); page++) rows += dao.layChiTiet(id, tab, page).size();
                check(total == rows, "reception detail count " + tab);
            }
        }
        new BanGiaoXeDAO().layTrangChoBanGiao("", 1, BanGiaoXeDAO.SapXepBanGiao.MOI_NHAT);
        new BanGiaoXeDAO().layTrangDaBanGiao("", 1, BanGiaoXeDAO.SapXepBanGiao.MOI_NHAT);
    }

    private static void invoices(Connection c) throws Exception {
        use("NV002");
        HoaDonDAO dao = new HoaDonDAO();
        var garage = dao.layThongTinGarage();
        for (var state : HoaDonDAO.TrangThaiLocHoaDon.values()) {
            dao.layTrangHoaDonDaLap("", 1, HoaDonDAO.SapXepHoSo.MOI_NHAT, state);
        }
        dao.layTrangHoSoChoLap("", 1);
        for (String id : ids(c, "SELECT MaHoaDon FROM dbo.HoaDon")) {
            var invoice = dao.timHoaDonTheoMa(id);
            check(invoice != null, "invoice detail");
            long base = 0, tax = 0, total = 0;
            for (var row : invoice.chiTiet()) {
                base = Math.addExact(base, row.getTienTruocThue());
                tax = Math.addExact(tax, row.getTienVAT());
                total = Math.addExact(total, row.getThanhTien());
            }
            check(invoice.tongTien() == total && invoice.tongTienTruocThue() == base && invoice.tongTienVAT() == tax,
                    "invoice SQL/Java totals " + id);
            check(new ThanhToanDAO().layThongTinThanhToan(id).soTienPhaiThu() == total, "payment amount " + id);
            BanInHoaDon print = new BanInHoaDon(invoice, garage, false);
            Paper paper = new Paper(); paper.setSize(595, 842); paper.setImageableArea(36, 36, 523, 770);
            PageFormat format = new PageFormat(); format.setPaper(paper);
            BufferedImage image = new BufferedImage(595, 842, BufferedImage.TYPE_INT_RGB);
            Graphics2D graphics = image.createGraphics();
            try { check(print.print(graphics, format, 0) == Printable.PAGE_EXISTS, "live invoice vector render"); }
            finally { graphics.dispose(); }
        }
        for (String id : ids(c, "SELECT s.MaPhieuSC FROM dbo.PhieuSuaChua s WHERE s.TrangThai='DA_NGHIEM_THU' AND NOT EXISTS(SELECT 1 FROM dbo.HoaDon h WHERE h.MaPhieuSC=s.MaPhieuSC AND h.LoaiHoaDon IN ('CHINH','MIEN_THU'))")) {
            var rows = dao.layChiPhiThucTe(id);
            check(!rows.isEmpty(), "pending invoice preview has detail " + id);
            for (var row : rows) row.getThanhTien();
        }
    }

    private static void paymentLock(Connection c) throws Exception {
        use("NV002");
        Method lock = ThanhToanDAO.class.getDeclaredMethod("khoaVaLayThongTin", Connection.class, String.class, String.class);
        lock.setAccessible(true);
        List<String> pending = ids(c, "SELECT MaHoaDon FROM dbo.HoaDon WHERE TrangThai='CHO_THANH_TOAN'");
        try (Connection local = ConnectDB.getInstance().moKetNoiGiaoDich()) {
            local.setAutoCommit(false);
            try {
                if (pending.isEmpty()) {
                    String paid = ids(c, "SELECT TOP(1) MaHoaDon FROM dbo.HoaDon WHERE TrangThai='DA_THANH_TOAN'").get(0);
                    try {
                        lock.invoke(new ThanhToanDAO(), local, paid, "NV002");
                        throw new AssertionError("Paid invoice must reject repeated payment");
                    } catch (InvocationTargetException ex) {
                        check(ex.getCause() instanceof SQLException
                                && ex.getCause().getMessage().contains("không còn được phép thanh toán"),
                                "real locking SELECT rejects paid invoice");
                    }
                    System.out.println("NOT_RUN eligible unpaid payment: sample contains no CHO_THANH_TOAN invoice; paid guard SQL was executed, no payment inserted");
                }
                for (String id : pending) {
                    Object data = lock.invoke(new ThanhToanDAO(), local, id, "NV002");
                    check(data != null, "payment locking SQL executes " + id);
                }
            } finally { local.rollback(); }
        }
    }

    private static void inspector(Connection c) throws Exception {
        for (String inspector : ids(c, "SELECT MaNhanVien FROM dbo.TaiKhoan WHERE VaiTro='NHAN_VIEN_KIEM_TRA' AND HoatDong=1")) {
            use(inspector);
            BaoGiaDAO quotes = new BaoGiaDAO();
            int count = quotes.demBaoGia("");
            int actual = 0;
            for (int page = 1; page <= Math.max(1, (count + 9) / 10); page++) {
                for (var quote : quotes.timKiem("", page)) {
                    actual++;
                    long total = 0;
                    for (var line : quote.getChiTiet()) total = Math.addExact(total, line.getThanhTien());
                    check(quote.getTongTien() == total, "historical quote total");
                    check(quotes.timTheoMa(quote.getMaBaoGia()).getTongTien() == total, "quote reread snapshot");
                }
            }
            check(count == actual, "quote pagination");
            quotes.layDichVu(); quotes.layCanCu("", 1); quotes.demCanCu("");
            quotes.timVatTu("", "", "", false, "DV001", 1);
            PhatSinhDAO supplemental = new PhatSinhDAO();
            int proposals = supplemental.dem("");
            actual = 0;
            for (int page = 1; page <= Math.max(1, (proposals + 9) / 10); page++) {
                var rows = supplemental.danhSach("", page); actual += rows.size();
                for (var row : rows) check(supplemental.lay(row.maPhatSinh()).tongTien() == row.tongTien(), "supplement reload");
            }
            check(actual == proposals, "proposal pagination");
        }
    }

    private static void mechanics(Connection c) throws Exception {
        for (String id : ids(c, "SELECT MaNhanVien FROM dbo.TaiKhoan WHERE VaiTro='NHAN_VIEN_SUA_CHUA' AND HoatDong=1")) {
            use(id);
            for (Nhom group : Nhom.values()) check(new ViecCuaToiDAO().taiTrang(group, "", 1, 10) != null, "mechanic queue " + group);
        }
    }

    private static void reporting(Connection c) throws Exception {
        use("NV001");
        BaoCaoDAO reports = new BaoCaoDAO();
        LocalDate start = LocalDate.of(2020, 1, 1), end = LocalDate.of(2030, 12, 31);
        var kpi = reports.layKpi(start, end);
        long expected = scalar(c, "SELECT COALESCE(SUM(SoTienPhaiThu),0) FROM dbo.GiaoDichThanhToan WHERE TrangThai='THANH_CONG' AND HinhThuc='TIEN_MAT' AND ThoiDiemThanhToan>='20200101' AND ThoiDiemThanhToan<'20310101'");
        check(kpi.tongDoanhThu() == expected, "report cash KPI");
        long chart = 0;
        for (var day : reports.layDoanhThuTheoNgay(start, end)) chart = Math.addExact(chart, day.tienMat());
        check(chart == expected, "chart sum matches KPI");
        reports.layTrangBaoCaoDaLuu("", 1);
        new TongQuanXuongDAO().taiTongQuanXuong();
        new NhanVienDAO().layDanhSachPhanTrang("", "", "", 1, 10);
        PhieuNhapKhoDAO warehouse = new PhieuNhapKhoDAO();
        int total = warehouse.demBienDongKho("", "");
        int rows = 0;
        for (int page = 1; page <= Math.max(1, (total + 9) / 10); page++) rows += warehouse.layNhatKyKhoPhanTrang("", "", page, 10).size();
        check(rows == total, "warehouse history pagination");
        use("NV002");
        check(new KhachHangDAO().dem("") == scalar(c, "SELECT COUNT_BIG(*) FROM dbo.KhachHang"), "customer count");
        new KhachHangDAO().layTrang("", 1);
        new ThanhToanDAO().layTrangGiaoDich("", null, null, null, null, 1);
    }

    private static void use(String username) throws Exception {
        TaiKhoan account = new TaiKhoanDAO().dangNhap(username, "123456");
        check(account != null, "sample role login " + username);
        SessionNguoiDung.dangNhap(account);
    }

    private static long scalar(Connection c, String sql) throws Exception {
        try (Statement s = c.createStatement(); ResultSet rs = s.executeQuery(sql)) {
            check(rs.next(), "scalar row");
            return rs.getLong(1);
        }
    }

    private static List<String> ids(Connection c, String sql) throws Exception {
        List<String> ids = new ArrayList<>();
        try (Statement s = c.createStatement(); ResultSet rs = s.executeQuery(sql)) {
            while (rs.next()) ids.add(rs.getString(1));
        }
        return ids;
    }

    private interface Check { void execute() throws Exception; }

    private static void run(String name, Check action) {
        try { action.execute(); passed++; System.out.println("PASS " + name); }
        catch (Throwable error) {
            Throwable cause = error instanceof InvocationTargetException ? error.getCause() : error;
            failures.add(name + ": " + cause);
            System.out.println("FAIL " + name + ": " + cause);
            cause.printStackTrace();
        }
    }

    private static void check(boolean value, String message) {
        assertions++;
        if (!value) throw new AssertionError(message);
    }
}