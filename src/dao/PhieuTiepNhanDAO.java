package dao;

import connectDB.ConnectDB;
import entity.NhanVien;
import entity.PhieuTiepNhan;
import entity.Xe;
import session.SessionNguoiDung;
import utils.SinhMaUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Lưu phiếu và quyết định phân công trong cùng giao dịch SQL. */
public class PhieuTiepNhanDAO {
    private static final int PHUT_KIEM_TRA_DU_KIEN = 30;

    public PhieuTiepNhan luu(Xe xe, long km, String tinhTrang, String taiSan, String yeuCau,
                            boolean khachXacNhan) throws SQLException {
        return luu(xe, km, tinhTrang, taiSan, yeuCau, khachXacNhan, null);
    }

    public PhieuTiepNhan luu(Xe xe, long km, String tinhTrang, String taiSan, String yeuCau,
                            boolean khachXacNhan, PhieuTiepNhan phieuGoc) throws SQLException {
        KhachHangDAO.kiemTraQuyen();
        if (xe == null) {
            throw new IllegalArgumentException("Chưa chọn xe tiếp nhận.");
        }
        if (km < 0) {
            throw new IllegalArgumentException("Số kilomet hiện tại không được âm.");
        }
        if (tinhTrang == null || tinhTrang.isBlank()) {
            throw new IllegalArgumentException("Chưa nhập hiện trạng xe. Hãy chọn không ghi nhận hư hỏng ngoại thất hoặc mô tả cụ thể hư hỏng.");
        }
        if (yeuCau == null || yeuCau.isBlank()) {
            throw new IllegalArgumentException("Chưa nhập yêu cầu của khách.");
        }
        if (tinhTrang.trim().length() > 1000) {
            throw new IllegalArgumentException("Hiện trạng xe tối đa 1000 ký tự.");
        }
        if (taiSan == null || taiSan.trim().length() > 1000) {
            throw new IllegalArgumentException("Tài sản gửi kèm tối đa 1000 ký tự; có thể để trống nếu không có.");
        }
        if (yeuCau.trim().length() > 2000) {
            throw new IllegalArgumentException("Yêu cầu của khách tối đa 2000 ký tự.");
        }
        if (!khachXacNhan) {
            throw new IllegalArgumentException("Khách chưa xác nhận thông tin tiếp nhận.");
        }
        synchronized (ConnectDB.KHOA_GIAO_DICH) {
            Connection c = ConnectDB.getInstance().getConnection();
            boolean tuDong = c.getAutoCommit();
            c.setAutoCommit(false);
            try {
                if (phieuGoc != null) {
                    kiemTraPhieuGoc(c, xe, phieuGoc);
                }
                kiemTraXe(c, xe, phieuGoc);
                List<NhanVien> nhanVien = layNguoiKiemTra(c);
                if (nhanVien.isEmpty()) {
                    throw new IllegalStateException("Chưa có nhân viên kiểm tra đang làm và tài khoản hoạt động. Liên hệ quản lý.");
                }
                LocalDateTime bayGio = LocalDateTime.now();
                List<LocalDateTime> lichRanh = new ArrayList<>();
                boolean coNguoiRanh = false;
                for (NhanVien nv : nhanVien) {
                    LocalDateTime mocRanh = duKienRanh(c, nv.getMaNhanVien(), bayGio);
                    lichRanh.add(mocRanh);
                    if (!mocRanh.isAfter(bayGio)) {
                        coNguoiRanh = true;
                    }
                }
                if (!coNguoiRanh) {
                    tinhThemHangCho(c, lichRanh);
                }
                int viTri = chonRanhSomNhat(lichRanh);
                NhanVien nguoiNhan = nhanVien.get(viTri);
                LocalDateTime somNhat = lichRanh.get(viTri);
                boolean cho = !coNguoiRanh && somNhat.isAfter(bayGio);
                String ma = SinhMaUtil.sinhMaMoi(c, "PhieuTiepNhan", "MaPhieu", "PTN-", 4);
                String trangThai = cho ? "HANG_CHO" : "DA_PHAN_CONG";
                String sql = "INSERT dbo.PhieuTiepNhan(MaPhieu,MaKH,MaXe,SoKm,ThoiGianNhan,TinhTrangBanDau,"
                        + "TaiSanGuiKem,YeuCauKhachHang,NguoiTiepNhan,MaNhanVienKiemTra,TrangThaiPhanCongKT,"
                        + "ThoiDiemDuKienKT,LoaiTiepNhan,MaPhieuGoc) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setString(1, ma);
                    ps.setString(2, xe.getKhachHang().getMaKhachHang());
                    ps.setString(3, xe.getMaXe());
                    ps.setLong(4, km);
                    ps.setTimestamp(5, Timestamp.valueOf(bayGio));
                    ps.setNString(6, tinhTrang.trim());
                    ps.setNString(7, taiSan.trim());
                    ps.setNString(8, yeuCau.trim());
                    ps.setString(9, SessionNguoiDung.getMaNhanVien());
                    // Phiếu chờ chưa giao cho ai; KiemTraXeDAO sẽ giao FIFO cho người vừa rảnh.
                    ps.setString(10, cho ? null : nguoiNhan.getMaNhanVien());
                    ps.setString(11, trangThai);
                    ps.setTimestamp(12, Timestamp.valueOf(somNhat));
                    ps.setString(13, phieuGoc == null ? "MOI" : "QUAY_LAI");
                    ps.setString(14, phieuGoc == null ? null : phieuGoc.getMaPhieu());
                    ps.executeUpdate();
                }
                ThongBaoDAO thongBaoDAO = new ThongBaoDAO();
                thongBaoDAO.taoThongBao(c, cho ? SessionNguoiDung.getMaNhanVien() : nguoiNhan.getMaNhanVien(),
                        cho ? "Xe đang chờ kiểm tra" : "Phiếu kiểm tra mới " + ma,
                        xe.getBienSo() + (cho ? " được xếp hàng chờ kiểm tra." : " đã được phân công cho bạn."),
                        cho ? "HANG_CHO" : "KIEM_TRA", ma);
                if (cho) {
                    thongBaoHangChoQuanLy(c, thongBaoDAO, ma, xe.getBienSo());
                }
                c.commit();
                return new PhieuTiepNhan(ma, xe, km, tinhTrang.trim(), taiSan.trim(), yeuCau.trim(), bayGio,
                        cho ? null : nguoiNhan, trangThai, somNhat, phieuGoc);
            } catch (SQLException | RuntimeException ex) {
                c.rollback();
                throw ex;
            }
            finally {
                c.setAutoCommit(tuDong);
            }
        }
    }

    private void kiemTraXe(Connection c, Xe xe, PhieuTiepNhan goc) throws SQLException {
        String sql = "SELECT x.MaXe FROM dbo.Xe x WITH(UPDLOCK,HOLDLOCK) JOIN dbo.KhachHang k "
                + "ON k.MaKH=x.MaKH WHERE x.MaXe=? AND x.MaKH=? AND x.HoatDong=1 AND k.HoatDong=1";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, xe.getMaXe());
            ps.setString(2, xe.getKhachHang().getMaKhachHang());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException("Xe/khách không còn hoạt động hoặc không cùng chủ.");
                }
            }
        }
        try (PreparedStatement ps = c.prepareStatement("SELECT MaPhieu FROM dbo.PhieuTiepNhan WITH(UPDLOCK,HOLDLOCK) "
                + "WHERE MaXe=? AND TrangThaiHoSo NOT IN ('DA_BAN_GIAO','DA_HUY')")) {
            ps.setString(1, xe.getMaXe());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    throw new IllegalStateException("Xe còn hồ sơ đang xử lý: " + rs.getString(1));
                }
            }
        }
    }

    private void kiemTraPhieuGoc(Connection c, Xe xe, PhieuTiepNhan goc) throws SQLException {
        String sql = "SELECT p.MaPhieu FROM dbo.PhieuTiepNhan p WITH(UPDLOCK,HOLDLOCK) WHERE p.MaPhieu=? "
                + "AND p.MaXe=? AND p.TrangThaiHoSo='DA_BAN_GIAO'";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, goc.getMaPhieu());
            ps.setString(2, xe.getMaXe());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException("Chỉ tiếp nhận xe quay lại sau khi hồ sơ gốc đã bàn giao xe.");
                }
            }
        }
    }

    private void thongBaoHangChoQuanLy(Connection c, ThongBaoDAO thongBaoDAO,
                                       String maPhieu, String bienSo) throws SQLException {
        List<String> dsQL = new ArrayList<>();
        String sql = "SELECT t.MaNhanVien FROM dbo.TaiKhoan t "
                + "JOIN dbo.NhanVien n ON n.MaNhanVien = t.MaNhanVien "
                + "WHERE t.VaiTro = 'QUAN_LY' AND t.HoatDong = 1 AND n.TrangThai = 'DANG_LAM'";
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                dsQL.add(rs.getString(1));
            }
        }
        for (String maQL : dsQL) {
            thongBaoDAO.taoThongBao(c, maQL, "Xe vào hàng chờ kiểm tra · " + maPhieu,
                    "Xe " + bienSo + " (" + maPhieu + ") đang xếp hàng chờ NV kiểm tra.",
                    "HANG_CHO", maPhieu);
        }
    }

    private List<NhanVien> layNguoiKiemTra(Connection c) throws SQLException {
        List<NhanVien> ds = new ArrayList<>();
        String sql = "SELECT n.MaNhanVien,n.HoTen FROM dbo.NhanVien n WITH(UPDLOCK,HOLDLOCK) "
                + "JOIN dbo.TaiKhoan t WITH(UPDLOCK,HOLDLOCK) ON t.MaNhanVien=n.MaNhanVien "
                + "WHERE n.TrangThai='DANG_LAM' AND t.HoatDong=1 AND t.VaiTro='NHAN_VIEN_KIEM_TRA' "
                + "ORDER BY n.MaNhanVien";
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ds.add(new NhanVien(rs.getString(1), rs.getString(2)));
            }
        }
        return ds;
    }

    /** Ước lượng theo các phiếu chưa kiểm tra; mỗi lượt dự kiến 30 phút, không phải giờ hẹn cam kết. */
    private LocalDateTime duKienRanh(Connection c, String maNV, LocalDateTime bayGio) throws SQLException {
        LocalDateTime luc = bayGio;
        String sql = "SELECT ThoiDiemDuKienKT FROM dbo.PhieuTiepNhan WITH(UPDLOCK,HOLDLOCK) "
                + "WHERE MaNhanVienKiemTra=? AND TrangThaiPhanCongKT IN ('DA_PHAN_CONG','DANG_KIEM_TRA') "
                + "AND TrangThaiHoSo IN ('CHO_KIEM_TRA','DANG_KIEM_TRA') ORDER BY ThoiGianNhan,MaPhieu";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, maNV);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp duKien = rs.getTimestamp(1);
                    if (duKien != null && duKien.toLocalDateTime().isAfter(luc)) {
                        luc = duKien.toLocalDateTime();
                    }
                    luc = luc.plusMinutes(PHUT_KIEM_TRA_DU_KIEN);
                }
            }
        }
        return luc;
    }

    private void tinhThemHangCho(Connection c, List<LocalDateTime> lichRanh) throws SQLException {
        String sql = "SELECT MaPhieu FROM dbo.PhieuTiepNhan WITH(UPDLOCK,HOLDLOCK) "
                + "WHERE TrangThaiPhanCongKT='HANG_CHO' AND TrangThaiHoSo='CHO_KIEM_TRA' "
                + "ORDER BY ThoiGianNhan,MaPhieu";
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int viTri = chonRanhSomNhat(lichRanh);
                lichRanh.set(viTri, lichRanh.get(viTri).plusMinutes(PHUT_KIEM_TRA_DU_KIEN));
            }
        }
    }

    private int chonRanhSomNhat(List<LocalDateTime> lichRanh) {
        int chon = 0;
        for (int i = 1; i < lichRanh.size(); i++) {
            if (lichRanh.get(i).isBefore(lichRanh.get(chon))) {
                chon = i;
            }
        }
        return chon;
    }
}
