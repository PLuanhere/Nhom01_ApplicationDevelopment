package ui.component;

import connectDB.ConnectDB;
import dao.ThongBaoDAO;
import dao.DanhSachPhieuKiemTraDAO.BoLoc;
import ui.screen.kiemtra.DanhSachPhieuKiemTraPanel;
import ui.screen.kiemtra.BaoGiaPanel;
import ui.dialog.HuongDanDialog;
import ui.dialog.GioiThieuDialog;
import ui.screen.kiemtra.NghiemThuXePanel;
import ui.screen.kiemtra.TongQuanKiemTraPanel;
import ui.screen.kiemtra.TongQuanKiemTraPanel.DichDenKpi;
import ui.screen.letan.BanGiaoXePanel;
import ui.screen.letan.HoaDonPanel;
import ui.dialog.letan.InPhieuTiepNhanDialog;
import ui.screen.quanly.DichVuPanel;
import ui.screen.quanly.KhoVatTuPanel;
import ui.screen.quanly.NhanVienPanel;
import ui.screen.quanly.TongQuanXuongPanel;
import ui.screen.quanly.XeQuayLaiNgoaiLePanel;
import ui.screen.quanly.XeTrongXuongPanel;
import ui.screen.quanly.BaoCaoThongKePanel;
import ui.screen.suachua.ViecCuaToiPanel;
import ui.screen.suachua.SuaLaiHangMucPanel;
import ui.screen.suachua.LichSuLamViecPanel;
import ui.screen.suachua.ThucHienHangMucPanel;
import ui.screen.letan.PhieuTiepNhanPanel;
import ui.screen.letan.TrangChuLeTanPanel;
import ui.screen.letan.HoSoLeTanPanel;
import ui.screen.letan.ChiTietHoSoLeTanPanel;
import ui.screen.letan.KhachHangXePanel;
import entity.HoSoLeTan;
import entity.Xe;
import entity.TaiKhoan;
import entity.ThongBao;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import session.SessionNguoiDung;

/**
 * Cua so chinh Desktop chuan Figma Trang 6 (mo toan man hinh MAXIMIZED_BOTH sau dang nhap).
 * - Nhan vien Fulltime (khong chia ca).
 * - Dong bo cham do chinh xac tren Topbar va tung muc Sidebar bang ket noi doc ngan han tren luong nen.
 */
public class MainFrame extends JFrame {

    private static final long serialVersionUID = 1L;
    private static final int CHU_KY_THONG_BAO_MS = 8000;

    private final transient TaiKhoan taiKhoan;
    private final transient ThongBaoDAO thongBaoDAO = new ThongBaoDAO();
    private final transient AtomicBoolean dangCapNhatNen = new AtomicBoolean(false);
    // Chỉ truy cập trên EDT; không làm mất yêu cầu sau khi vừa đánh dấu đã đọc.
    private boolean choCapNhatThongBaoNen;

    private final SidebarPanel sidebarPanel;
    private final TopbarPanel topbarPanel;
    private final StatusBarPanel statusBarPanel;
    private final CardLayout cardLayout;
    private final JPanel pnlNoiDung;

    private final transient Map<String, String> mapTenManHinh = new LinkedHashMap<>();
    private final Timer timerThongBao;
    private TongQuanKiemTraPanel tongQuanKiemTraPanel;
    private DanhSachPhieuKiemTraPanel danhSachPhieuKiemTraPanel;
    private BaoGiaPanel baoGiaPanel;
    private NghiemThuXePanel nghiemThuXePanel;
    private TongQuanXuongPanel tongQuanXuongPanel;
    private XeTrongXuongPanel xeTrongXuongPanel;
    private BanGiaoXePanel banGiaoXePanel;
    private HoaDonPanel hoaDonPanel;
    private NhanVienPanel nhanVienPanel;
    private DichVuPanel dichVuPanel;
    private KhoVatTuPanel khoVatTuPanel;
    private BaoCaoThongKePanel baoCaoThongKePanel;
    private PhieuTiepNhanPanel phieuTiepNhanPanel;
    private TrangChuLeTanPanel trangChuLeTanPanel;
    private HoSoLeTanPanel hoSoLeTanPanel;
    private ChiTietHoSoLeTanPanel chiTietHoSoLeTanPanel;
    private KhachHangXePanel khachHangXePanel;
    private XeQuayLaiNgoaiLePanel xeQuayLaiNgoaiLePanel;
    private ViecCuaToiPanel viecCuaToiPanel;
    private ThucHienHangMucPanel thucHienHangMucPanel;
    private SuaLaiHangMucPanel suaLaiHangMucPanel;
    private LichSuLamViecPanel lichSuLamViecPanel;

    public MainFrame(TaiKhoan taiKhoan) {
        this.taiKhoan = taiKhoan;

        setTitle("Garage Ô tô Đức Dũng — " + taiKhoan.getTenVaiTroHienThi() + " · " + taiKhoan.getHoTen());
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(1440, 900);
        setMinimumSize(new Dimension(1280, 768));
        setLocationRelativeTo(null);
        setExtendedState(getExtendedState() | JFrame.MAXIMIZED_BOTH);
        ThemeFlatLaf.apDungThanhTieuDeToi(this);

        cardLayout = new CardLayout();
        pnlNoiDung = new JPanel(cardLayout);
        pnlNoiDung.setBackground(ThemeFlatLaf.MAU_NEN_THE);
        pnlNoiDung.setDoubleBuffered(true);

        List<SidebarPanel.MucMenu> menu = khoiTaoMenuChuanFigma(taiKhoan.getVaiTro());

        sidebarPanel = new SidebarPanel(
                layTieuDeNhomVaiTro(taiKhoan.getVaiTro()),
                menu,
                new SidebarPanel.SuKienSidebar() {
                    @Override
                    public void khiChonMenu(String maManHinh) {
                        chuyenManHinh(maManHinh);
                    }

                    @Override
                    public void khiMoHuongDan() {
                        moHuongDanF1();
                    }

                    @Override
                    public void khiMoGioiThieu() {
                        moGioiThieuAbout();
                    }
                }
        );

        topbarPanel = new TopbarPanel(taiKhoan, new TopbarPanel.SuKienTopbar() {
            @Override
            public void khiBamThongBao(JPanel nutThongBao) {
                moPopoverThongBao(nutThongBao);
            }

            @Override
            public void khiBamTaiKhoan(JPanel nutTaiKhoan) {
                moPopoverTaiKhoan(nutTaiKhoan);
            }
        });

        statusBarPanel = new StatusBarPanel(taiKhoan);

        JPanel pnlPhai = new JPanel(new BorderLayout());
        pnlPhai.add(topbarPanel, BorderLayout.NORTH);
        pnlPhai.add(pnlNoiDung, BorderLayout.CENTER);

        JPanel pnlGiua = new JPanel(new BorderLayout());
        pnlGiua.add(sidebarPanel, BorderLayout.WEST);
        pnlGiua.add(pnlPhai, BorderLayout.CENTER);

        JPanel pnlGoc = new JPanel(new BorderLayout());
        pnlGoc.add(pnlGiua, BorderLayout.CENTER);
        pnlGoc.add(statusBarPanel, BorderLayout.SOUTH);
        setContentPane(pnlGoc);

        caiDatPhimTat();

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (canChoLuuNghiepVu()) {
                    return;
                }
                int chon = JOptionPane.showConfirmDialog(
                        MainFrame.this,
                        "Bạn có chắc chắn muốn thoát ứng dụng Garage Ô tô Đức Dũng?",
                        "Xác nhận thoát",
                        JOptionPane.YES_NO_OPTION
                );
                if (chon == JOptionPane.YES_OPTION) {
                    timerThongBao.stop();
                    ConnectDB.getInstance().dongKetNoiKhiThoat();
                    dispose();
                    System.exit(0);
                }
            }
        });

        if (!menu.isEmpty()) {
            chuyenManHinh(menu.get(0).getMaManHinh());
        }

        timerThongBao = new Timer(CHU_KY_THONG_BAO_MS, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                lamMoiThongBaoVaTrangThaiSql();
                if (tongQuanKiemTraPanel != null && tongQuanKiemTraPanel.isShowing()) {
                    tongQuanKiemTraPanel.lamMoi();
                }
                if (trangChuLeTanPanel != null && trangChuLeTanPanel.isShowing()) {
                    trangChuLeTanPanel.lamMoi();
                }
                if (viecCuaToiPanel != null && viecCuaToiPanel.isShowing()) {
                    viecCuaToiPanel.lamMoi();
                }
                if (tongQuanXuongPanel != null && tongQuanXuongPanel.isShowing()) {
                    tongQuanXuongPanel.lamMoiNen();
                }
            }
        });
        timerThongBao.start();
        lamMoiThongBaoVaTrangThaiSql();
    }

    @Override
    public void setVisible(boolean b) {
        super.setVisible(b);
        if (b) {
            SwingUtilities.invokeLater(new Runnable() {
                @Override
                public void run() {
                    if ((getExtendedState() & JFrame.MAXIMIZED_BOTH) != JFrame.MAXIMIZED_BOTH) {
                        setExtendedState(getExtendedState() | JFrame.MAXIMIZED_BOTH);
                    }
                }
            });
        }
    }

    /**
     * Cac thanh vien goi ham nay de gan Panel nghiep vu that vao khung MainFrame.
     */
    public void dangKyManHinh(String maManHinh, JPanel panelThat) {
        pnlNoiDung.add(panelThat, maManHinh);
    }

    public void chuyenManHinh(String maManHinh) {
        chuyenManHinhNoiBo(maManHinh, null, null);
    }

    // Trả kết quả điều hướng để chỉ đánh dấu đã đọc khi người dùng đồng ý chuyển màn.
    private boolean chuyenManHinhNoiBo(String maManHinh, String maPhieuNghiemThu, BoLoc boLocKiemTra) {
        return chuyenManHinhNoiBo(maManHinh, maPhieuNghiemThu, boLocKiemTra, false);
    }

    private boolean chuyenManHinhNoiBo(String maManHinh, String maPhieuNghiemThu,
                                       BoLoc boLocKiemTra, boolean boQuaLamMoiMacDinh) {
        if (phieuTiepNhanPanel != null && phieuTiepNhanPanel.isShowing() && phieuTiepNhanPanel.coDangLuu()) {
            sidebarPanel.chonMenu("LT_HO_SO");
            JOptionPane.showMessageDialog(this, "Đang lưu phiếu tiếp nhận. Vui lòng đợi hoàn tất trước khi chuyển mục.");
            return false;
        }
        if (baoGiaPanel != null && baoGiaPanel.isShowing() && !baoGiaPanel.coTheRoiMan()) {
            sidebarPanel.chonMenu("KT_BAO_GIA");
            return false;
        }
        if (thucHienHangMucPanel != null && thucHienHangMucPanel.isVisible() && !thucHienHangMucPanel.coTheRoiMan()) {
            sidebarPanel.chonMenu("SC_VIEC");
            return false;
        }
        if (suaLaiHangMucPanel != null && suaLaiHangMucPanel.isVisible() && !suaLaiHangMucPanel.coTheRoiMan()) {
            sidebarPanel.chonMenu("SC_VIEC");
            return false;
        }
        // Giữ dữ liệu chưa lưu trên màn kiểm tra khi chuyển mục.
        if (danhSachPhieuKiemTraPanel != null && !danhSachPhieuKiemTraPanel.coTheDoiMuc()) {
            sidebarPanel.chonMenu("KT_PHIEU");
            return false;
        }
        if (nghiemThuXePanel != null && nghiemThuXePanel.isVisible() && !nghiemThuXePanel.coTheDoiMuc()) {
            sidebarPanel.chonMenu("KT_NGHIEM_THU");
            return false;
        }
        if (xeQuayLaiNgoaiLePanel != null && xeQuayLaiNgoaiLePanel.isVisible()
                && !xeQuayLaiNgoaiLePanel.coTheRoiMan()) {
            sidebarPanel.chonMenu("QL_QUAY_LAI");
            return false;
        }
        cardLayout.show(pnlNoiDung, maManHinh);
        sidebarPanel.chonMenu(maManHinh);
        topbarPanel.capNhatBreadcrumb(mapTenManHinh.getOrDefault(maManHinh, maManHinh));
        if (boQuaLamMoiMacDinh) {
            return true;
        }
        if ("SC_VIEC".equals(maManHinh) && viecCuaToiPanel != null) {
            viecCuaToiPanel.lamMoi();
        } else if ("SC_LICH_SU".equals(maManHinh) && lichSuLamViecPanel != null) {
            lichSuLamViecPanel.lamMoi();
        }
        if ("LT_TONG_QUAN".equals(maManHinh) && trangChuLeTanPanel != null) {
            trangChuLeTanPanel.lamMoi();
        } else if ("LT_HO_SO".equals(maManHinh) && hoSoLeTanPanel != null) {
            hoSoLeTanPanel.lamMoi();
        } else if ("LT_KHACH_XE".equals(maManHinh) && khachHangXePanel != null) {
            khachHangXePanel.lamMoi();
        } else if ("KT_TONG_QUAN".equals(maManHinh) && tongQuanKiemTraPanel != null) {
            tongQuanKiemTraPanel.lamMoi();
        } else if ("KT_BAO_GIA".equals(maManHinh) && baoGiaPanel != null) {
            baoGiaPanel.lamMoi();
        } else if ("KT_PHIEU".equals(maManHinh) && danhSachPhieuKiemTraPanel != null) {
            if (boLocKiemTra == null) {
                danhSachPhieuKiemTraPanel.moDanhSach();
            } else {
                danhSachPhieuKiemTraPanel.moDanhSach(boLocKiemTra);
            }
        } else if ("KT_NGHIEM_THU".equals(maManHinh) && nghiemThuXePanel != null) {
            if (maPhieuNghiemThu == null || maPhieuNghiemThu.isBlank()) {
                nghiemThuXePanel.moDanhSach();
            } else {
                nghiemThuXePanel.moPhieu(maPhieuNghiemThu);
            }
        } else if ("LT_HOA_DON".equals(maManHinh) && hoaDonPanel != null) {
            hoaDonPanel.moDanhSach();
        } else if ("LT_BAN_GIAO".equals(maManHinh) && banGiaoXePanel != null) {
            banGiaoXePanel.moDanhSach();
        } else if ("QL_TONG_QUAN".equals(maManHinh) && tongQuanXuongPanel != null) {
            tongQuanXuongPanel.lamMoi();
        } else if ("QL_XE_XUONG".equals(maManHinh) && xeTrongXuongPanel != null) {
            xeTrongXuongPanel.lamMoi();
        } else if ("QL_NHAN_VIEN".equals(maManHinh) && nhanVienPanel != null) {
            nhanVienPanel.lamMoi();
        } else if ("QL_DICH_VU".equals(maManHinh) && dichVuPanel != null) {
            dichVuPanel.lamMoi();
        } else if ("QL_KHO".equals(maManHinh) && khoVatTuPanel != null) {
            khoVatTuPanel.lamMoi();
        } else if ("QL_QUAY_LAI".equals(maManHinh) && xeQuayLaiNgoaiLePanel != null) {
            xeQuayLaiNgoaiLePanel.lamMoi();
        } else if ("QL_THONG_KE".equals(maManHinh) && baoCaoThongKePanel != null) {
            baoCaoThongKePanel.lamMoi();
        }
        return true;
    }

    // Mở màn con 03.2 và giữ mục Tổng quan sửa chữa được chọn trên sidebar.
    private void moThucHienHangMuc(String maChiTiet) {
        cardLayout.show(pnlNoiDung, "SC_THUC_HIEN");
        sidebarPanel.chonMenu("SC_VIEC");
        thucHienHangMucPanel.moHangMuc(maChiTiet);
    }

    // Mở 03.3 từ đúng hạng mục 03.1 hoặc từ thông báo nghiệm thu chưa đạt.
    private void moSuaLaiHangMuc(String maChiTiet) {
        cardLayout.show(pnlNoiDung, "SC_SUA_LAI");
        sidebarPanel.chonMenu("SC_VIEC");
        suaLaiHangMucPanel.moHangMuc(maChiTiet);
    }

    // Trở về danh sách và đồng bộ chấm đỏ sau khi báo hoàn tất.
    private void quayLaiDanhSachSuaChua() {
        if (chuyenManHinhNoiBo("SC_VIEC", null, null)) {
            lamMoiThongBaoVaTrangThaiSql();
        }
    }

    // Từ thông báo chờ nghiệm thu, mở đúng phiếu thay vì chỉ mở hàng chờ.
    private boolean moManHinhTuThongBao(ThongBao thongBao) {
        if (thongBao == null || thongBao.getNguoiNhan() == null
                || !taiKhoan.getNhanVien().getMaNhanVien().equals(thongBao.getNguoiNhan().getMaNhanVien())) {
            return false;
        }
        String maManHinh = anhXaManHinhTuThongBao(thongBao);
        String maPhieu = "KT_NGHIEM_THU".equals(maManHinh) ? thongBao.getMaLienKet() : null;
        boolean coDichQuanLy = ("KT_BAO_GIA".equals(maManHinh) && ("BAO_GIA".equals(thongBao.getLoai()) || "PHAT_SINH".equals(thongBao.getLoai())))
                || ("QL_KHO".equals(maManHinh) && "KHO".equals(thongBao.getLoai()))
                || ("QL_QUAY_LAI".equals(maManHinh) && thongBao.getMaLienKet() != null && !thongBao.getMaLienKet().isBlank())
                || ("QL_XE_XUONG".equals(maManHinh) && "SUA_CHUA".equals(thongBao.getLoai()))
                || "LE_TAN".equals(taiKhoan.getVaiTro());
        boolean daChuyen = chuyenManHinhNoiBo(maManHinh, maPhieu, null, coDichQuanLy);
        if (daChuyen && "LT_HOA_DON".equals(maManHinh) && hoaDonPanel != null) {
            hoaDonPanel.moTuThongBao(thongBao.getMaLienKet());
        } else if (daChuyen && "LT_HO_SO".equals(maManHinh) && hoSoLeTanPanel != null) {
            hoSoLeTanPanel.moTuThongBao(thongBao.getMaLienKet());
        }
        if (daChuyen && "KT_BAO_GIA".equals(maManHinh) && "PHAT_SINH".equals(thongBao.getLoai()) && baoGiaPanel != null) {
            return baoGiaPanel.moPhatSinh(thongBao.getMaLienKet());
        }
        if (daChuyen && "KT_BAO_GIA".equals(maManHinh) && "BAO_GIA".equals(thongBao.getLoai()) && baoGiaPanel != null) {
            return baoGiaPanel.moTuThongBao(thongBao.getMaLienKet());
        }
        if (daChuyen && "SC_VIEC".equals(maManHinh) && viecCuaToiPanel != null
                && thongBao.getMaLienKet() != null && !thongBao.getMaLienKet().isBlank()) {
            if ("NGHIEM_THU".equals(thongBao.getLoai())) {
                moSuaLaiHangMuc(thongBao.getMaLienKet());
            } else {
                viecCuaToiPanel.moHangMuc(thongBao.getMaLienKet());
            }
        } else if (daChuyen && "QL_KHO".equals(maManHinh) && "KHO".equals(thongBao.getLoai())
                && khoVatTuPanel != null) {
            khoVatTuPanel.moTabSapHetHang();
        } else if (daChuyen && "QL_QUAY_LAI".equals(maManHinh) && xeQuayLaiNgoaiLePanel != null
                && thongBao.getMaLienKet() != null && !thongBao.getMaLienKet().isBlank()) {
            xeQuayLaiNgoaiLePanel.moHoSoTheoMa(thongBao.getMaLienKet());
        } else if (daChuyen && "QL_XE_XUONG".equals(maManHinh) && xeTrongXuongPanel != null
                && "SUA_CHUA".equals(thongBao.getLoai())) {
            xeTrongXuongPanel.moTabTreHen();
        }
        return daChuyen;
    }

    // Từ Tổng quan, hai thẻ kiểm tra mở thẳng đúng tab thay vì giữ tab cũ.
    private void moDichDenKpi(DichDenKpi dichDen) {
        switch (dichDen) {
            case CHO_KIEM_TRA -> chuyenManHinhNoiBo("KT_PHIEU", null, BoLoc.CHO_KIEM_TRA);
            case TRE_HAN -> chuyenManHinhNoiBo("KT_PHIEU", null, BoLoc.TRE_HAN);
            case BAO_GIA -> chuyenManHinh("KT_BAO_GIA");
            case NGHIEM_THU -> chuyenManHinh("KT_NGHIEM_THU");
        }
    }

    public void lamMoiThongBaoVaTrangThaiSql() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::lamMoiThongBaoVaTrangThaiSql);
            return;
        }
        if (taiKhoan == null) {
            return;
        }
        if (!dangCapNhatNen.compareAndSet(false, true)) {
            choCapNhatThongBaoNen = true;
            return;
        }
        Thread luong = new Thread(new Runnable() {
            @Override
            public void run() {
                boolean daKetNoi = false;
                Map<String, Integer> demTheoLoai = Collections.emptyMap();
                try {
                    daKetNoi = ConnectDB.getInstance().kiemTraKetNoi();
                    if (daKetNoi) {
                        demTheoLoai = "LE_TAN".equals(taiKhoan.getVaiTro())
                                ? thongBaoDAO.demChuaDocTheoManHinhLeTan(taiKhoan.getNhanVien().getMaNhanVien())
                                : thongBaoDAO.demChuaDocTheoLoai(taiKhoan.getNhanVien().getMaNhanVien());
                    }
                } catch (SQLException ex) {
                    daKetNoi = false;
                }

                final boolean ketQuaSql = daKetNoi;
                final Map<String, Integer> mapDem = demTheoLoai;
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        dangCapNhatNen.set(false);
                        if (!isDisplayable()) {
                            choCapNhatThongBaoNen = false;
                            return;
                        }
                        if (choCapNhatThongBaoNen) {
                            choCapNhatThongBaoNen = false;
                            lamMoiThongBaoVaTrangThaiSql();
                            return; // Bỏ kết quả có thể đã cũ trước thao tác đánh dấu đã đọc.
                        }
                        statusBarPanel.capNhatTrangThaiSql(ketQuaSql, taiKhoan);
                        if (ketQuaSql) {
                            capNhatChamDoTheoVaiTro(mapDem);
                        }
                    }
                });
            }
        }, "garage-poll-thongbao");
        luong.setDaemon(true);
        luong.start();
    }

    private void capNhatChamDoTheoVaiTro(Map<String, Integer> mapDem) {
        int tong = 0;
        for (Integer val : mapDem.values()) {
            tong += val;
        }
        topbarPanel.capNhatSoThongBao(tong);

        String vaiTro = taiKhoan.getVaiTro();
        if ("LE_TAN".equals(vaiTro)) {
            int hoSo = layDem(mapDem, "LT_HO_SO");
            int hoaDon = layDem(mapDem, "LT_HOA_DON");
            sidebarPanel.capNhatChamDo("LT_HO_SO", hoSo);
            sidebarPanel.capNhatChamDo("LT_HOA_DON", hoaDon);
        } else if ("NHAN_VIEN_KIEM_TRA".equals(vaiTro)) {
            sidebarPanel.capNhatChamDo("KT_PHIEU", layDem(mapDem, "KIEM_TRA"));
            sidebarPanel.capNhatChamDo("KT_BAO_GIA", layDem(mapDem, "BAO_GIA") + layDem(mapDem, "PHAT_SINH"));
            sidebarPanel.capNhatChamDo("KT_NGHIEM_THU", layDem(mapDem, "NGHIEM_THU"));
        } else if ("NHAN_VIEN_SUA_CHUA".equals(vaiTro)) {
            sidebarPanel.capNhatChamDo("SC_VIEC", tong);
        } else {
            sidebarPanel.capNhatChamDo("QL_XE_XUONG", layDem(mapDem, "SUA_CHUA") + layDem(mapDem, "HANG_CHO"));
            sidebarPanel.capNhatChamDo("QL_KHO", layDem(mapDem, "KHO"));
            sidebarPanel.capNhatChamDo("QL_QUAY_LAI", layDem(mapDem, "NGOAI_LE"));
        }
    }

    private int layDem(Map<String, Integer> mapDem, String loai) {
        Integer so = mapDem.get(loai);
        return so == null ? 0 : so;
    }

    private String anhXaManHinhTuThongBao(ThongBao thongBao) {
        String loai = thongBao.getLoai();
        String maLienKet = thongBao.getMaLienKet();
        String vaiTro = taiKhoan.getVaiTro();
        if ("LE_TAN".equals(vaiTro)) {
            if ("NGOAI_LE".equals(loai) && maLienKet != null && maLienKet.startsWith("PTN-")) {
                return "LT_HO_SO";
            }
            if ("THANH_TOAN".equals(loai) || "NGOAI_LE".equals(loai)) {
                return "LT_HOA_DON";
            }
            return "LT_HO_SO";
        }
        if ("NHAN_VIEN_KIEM_TRA".equals(vaiTro)) {
            if ("NGHIEM_THU".equals(loai)) {
                return "KT_NGHIEM_THU";
            }
            if ("BAO_GIA".equals(loai) || "PHAT_SINH".equals(loai)) {
                return "KT_BAO_GIA";
            }
            return "KT_PHIEU";
        }
        if ("NHAN_VIEN_SUA_CHUA".equals(vaiTro)) {
            return "SC_VIEC";
        }
        if ("KHO".equals(loai)) {
            return "QL_KHO";
        }
        if ("NGOAI_LE".equals(loai)) {
            return "QL_QUAY_LAI";
        }
        return "QL_XE_XUONG";
    }

    private void caiDatPhimTat() {
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_F1, 0), "moHuongDanF1");
        getRootPane().getActionMap().put("moHuongDanF1", new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                moHuongDanF1();
            }
        });

        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0), "lamMoiManHinhF5");
        getRootPane().getActionMap().put("lamMoiManHinhF5", new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                lamMoiThongBaoVaTrangThaiSql();
                if (tongQuanXuongPanel != null && tongQuanXuongPanel.isShowing()) {
                    tongQuanXuongPanel.lamMoi();
                } else if (xeTrongXuongPanel != null && xeTrongXuongPanel.isShowing()) {
                    xeTrongXuongPanel.lamMoi();
                } else if (nhanVienPanel != null && nhanVienPanel.isShowing()) {
                    nhanVienPanel.lamMoi();
                } else if (dichVuPanel != null && dichVuPanel.isShowing()) {
                    dichVuPanel.lamMoi();
                } else if (khoVatTuPanel != null && khoVatTuPanel.isShowing()) {
                    khoVatTuPanel.lamMoi();
                } else if (xeQuayLaiNgoaiLePanel != null && xeQuayLaiNgoaiLePanel.isShowing()) {
                    xeQuayLaiNgoaiLePanel.lamMoiTheoNguCanh();
                } else if (baoCaoThongKePanel != null && baoCaoThongKePanel.isShowing()) {
                    baoCaoThongKePanel.lamMoi();
                } else if (trangChuLeTanPanel != null && trangChuLeTanPanel.isShowing()) {
                    trangChuLeTanPanel.lamMoi();
                } else if (hoSoLeTanPanel != null && hoSoLeTanPanel.isShowing()) {
                    hoSoLeTanPanel.lamMoi();
                } else if (khachHangXePanel != null && khachHangXePanel.isShowing()) {
                    khachHangXePanel.lamMoi();
                } else if (hoaDonPanel != null && hoaDonPanel.isShowing()) {
                    hoaDonPanel.moDanhSach();
                } else if (banGiaoXePanel != null && banGiaoXePanel.isShowing()) {
                    banGiaoXePanel.moDanhSach();
                } else if (tongQuanKiemTraPanel != null && tongQuanKiemTraPanel.isShowing()) {
                    tongQuanKiemTraPanel.lamMoi();
                } else if (baoGiaPanel != null && baoGiaPanel.isShowing()) {
                    baoGiaPanel.lamMoi();
                } else if (viecCuaToiPanel != null && viecCuaToiPanel.isShowing()) {
                    viecCuaToiPanel.lamMoi();
                } else if (lichSuLamViecPanel != null && lichSuLamViecPanel.isShowing()) {
                    lichSuLamViecPanel.lamMoi();
                }
            }
        });

        // Phim tat Ctrl+N rieng cho Le tan
        if ("LE_TAN".equals(taiKhoan.getVaiTro())) {
            getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                    .put(KeyStroke.getKeyStroke(KeyEvent.VK_N, InputEvent.CTRL_DOWN_MASK), "tiepNhanMoiCtrlN");
            getRootPane().getActionMap().put("tiepNhanMoiCtrlN", new AbstractAction() {
                private static final long serialVersionUID = 1L;

                @Override
                public void actionPerformed(ActionEvent e) {
                    moTiepNhanMoi();
                }
            });
        }
    }

    private void moPopoverThongBao(final JPanel nutThongBao) {
        Thread luong = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final List<ThongBao> ds = thongBaoDAO.layDanhSachGanDay(taiKhoan.getNhanVien().getMaNhanVien());
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            if (!isDisplayable()) {
                                return;
                            }
                            ThongBaoPopover popover = new ThongBaoPopover(
                                    taiKhoan.getHoTen(),
                                    ds,
                                    new ThongBaoPopover.SuKienThongBao() {
                                        @Override
                                        public void khiChonThongBao(final ThongBao tb) {
                                            moVaDanhDauThongBao(tb);
                                        }

                                        @Override
                                        public void khiDanhDauTatCaDaDoc() {
                                            danhDauThongBaoTrenLuongNen(null, true);
                                        }
                                    }
                            );
                            popover.show(
                                    nutThongBao,
                                    nutThongBao.getWidth() - ThongBaoPopover.CHIEU_RONG_POPOVER,
                                    nutThongBao.getHeight() + 6
                            );
                        }
                    });
                } catch (final SQLException ex) {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            JOptionPane.showMessageDialog(MainFrame.this,
                                    "Không tải được thông báo: " + ex.getMessage(),
                                    "Lỗi", JOptionPane.ERROR_MESSAGE);
                        }
                    });
                }
            }
        }, "garage-load-popover");
        luong.setDaemon(true);
        luong.start();
    }

    private void danhDauThongBaoTrenLuongNen(final String maThongBao, final boolean tatCa) {
        Thread luong = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    if (tatCa) {
                        thongBaoDAO.danhDauTatCaDaDoc(taiKhoan.getNhanVien().getMaNhanVien());
                    } else if (maThongBao != null) {
                        thongBaoDAO.danhDauDaDoc(maThongBao, taiKhoan.getNhanVien().getMaNhanVien());
                    }
                    lamMoiThongBaoVaTrangThaiSql();
                    SwingUtilities.invokeLater(() -> {
                        if (isDisplayable() && trangChuLeTanPanel != null) {
                            trangChuLeTanPanel.lamMoiThongBao();
                        }
                    });
                } catch (final SQLException ex) {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            JOptionPane.showMessageDialog(MainFrame.this,
                                    "Lỗi cập nhật thông báo: " + ex.getMessage());
                        }
                    });
                }
            }
        }, "garage-mark-read");
        luong.setDaemon(true);
        luong.start();
    }

    // Dashboard và chuông dùng chung: chỉ đánh dấu khi đã chuyển được tới màn xử lý.
    private void moVaDanhDauThongBao(ThongBao thongBao) {
        moThongBaoVaDanhDau(thongBao);
    }

    private void moPopoverTaiKhoan(JPanel nutTaiKhoan) {
        TaiKhoanPopover popover = new TaiKhoanPopover(taiKhoan, new TaiKhoanPopover.SuKienTaiKhoan() {
            @Override
            public void khiMoHoSoDoiMatKhau() {
                DoiMatKhauDialog dialog = new DoiMatKhauDialog(MainFrame.this, taiKhoan, false);
                dialog.setVisible(true);
            }

            @Override
            public void khiDangXuat() {
                xuLyDangXuat();
            }
        });
        popover.show(nutTaiKhoan, nutTaiKhoan.getWidth() - 255, nutTaiKhoan.getHeight() + 6);
    }

    private void xuLyDangXuat() {
        if (canChoLuuNghiepVu()) {
            return;
        }
        int chon = JOptionPane.showConfirmDialog(
                this,
                "Bạn muốn đăng xuất khỏi tài khoản " + taiKhoan.getTenDangNhap() + "?",
                "Đăng xuất tài khoản",
                JOptionPane.YES_NO_OPTION
        );
        if (chon == JOptionPane.YES_OPTION) {
            timerThongBao.stop();
            SessionNguoiDung.dangXuat();
            new DangNhapFrame().setVisible(true);
            dispose();
        }
    }

    private void moHuongDanF1() {
        new HuongDanDialog(this, taiKhoan.getVaiTro()).setVisible(true);
    }

    private boolean canChoLuuNghiepVu() {
        if (phieuTiepNhanPanel != null && phieuTiepNhanPanel.coDangLuu()
                || baoGiaPanel != null && baoGiaPanel.coDangLuu()) {
            JOptionPane.showMessageDialog(this, "Đang lưu dữ liệu. Vui lòng đợi hoàn tất trước khi thoát hoặc đăng xuất.");
            return true;
        }
        return false;
    }

    private void moThongBaoVaDanhDau(ThongBao tb) {
        boolean laBaoGia = "KT_BAO_GIA".equals(anhXaManHinhTuThongBao(tb));
        if (laBaoGia && ("BAO_GIA".equals(tb.getLoai()) || "PHAT_SINH".equals(tb.getLoai()))) {
            if (!chuyenManHinhNoiBo("KT_BAO_GIA", null, null, true) || baoGiaPanel == null) {
                return;
            }
            java.util.function.Consumer<Boolean> khiMoXong = daMo -> {
                if (daMo && !tb.isDaDoc() && isDisplayable()
                        && SessionNguoiDung.getTaiKhoanHienTai() == taiKhoan) {
                    danhDauThongBaoTrenLuongNen(tb.getMaThongBao(), false);
                }
            };
            if ("PHAT_SINH".equals(tb.getLoai())) {
                baoGiaPanel.moPhatSinh(tb.getMaLienKet(), khiMoXong);
            } else {
                baoGiaPanel.moTuThongBao(tb.getMaLienKet(), khiMoXong);
            }
        } else if (moManHinhTuThongBao(tb) && !tb.isDaDoc()) {
            danhDauThongBaoTrenLuongNen(tb.getMaThongBao(), false);
        }
    }

    private void moGioiThieuAbout() {
        new GioiThieuDialog(this).setVisible(true);
    }

    private void moBaoGiaTheoPhieu(String maPhieu) {
        if (chuyenManHinhNoiBo("KT_BAO_GIA", null, null, true) && baoGiaPanel != null) {
            baoGiaPanel.moTheoPhieu(maPhieu);
        }
    }

    private String layTieuDeNhomVaiTro(String vaiTro) {
        if ("LE_TAN".equals(vaiTro)) {
            mapTenManHinh.put("LT_TIEP_NHAN", "Tiếp nhận xe");
            phieuTiepNhanPanel = new PhieuTiepNhanPanel(
                    () -> chuyenManHinh("LT_HO_SO"), this::sauKhiLuuTiepNhan);
            dangKyManHinh("LT_TIEP_NHAN", phieuTiepNhanPanel);
            mapTenManHinh.put("LT_CHI_TIET", "Chi tiết hồ sơ");
            chiTietHoSoLeTanPanel = new ChiTietHoSoLeTanPanel(
                    () -> chuyenManHinh("LT_HO_SO"), h -> moTiepNhanTuXe(h.getPhieu().getXe(), h.getPhieu()));
            dangKyManHinh("LT_CHI_TIET", chiTietHoSoLeTanPanel);
            chiTietHoSoLeTanPanel.datSuKienInPhieu(this::moPhieuTiepNhan);
            return "LỄ TÂN";
        }
        if ("NHAN_VIEN_KIEM_TRA".equals(vaiTro)) {
            return "NHÂN VIÊN KIỂM TRA";
        }
        if ("NHAN_VIEN_SUA_CHUA".equals(vaiTro)) {
            return "NHÂN VIÊN SỬA CHỮA";
        }
        return "QUẢN LÝ XƯỞNG";
    }

    private List<SidebarPanel.MucMenu> khoiTaoMenuChuanFigma(String vaiTro) {
        List<SidebarPanel.MucMenu> ds = new ArrayList<>();

        if ("LE_TAN".equals(vaiTro)) {
            themMuc(ds, "LT_TONG_QUAN", "Tổng quan", "01.1",
                    "Tổng quan quầy Lễ tân",
                    "Xử lý ngay các việc có chấm đỏ và thẻ quá giờ hẹn.",
                    "+ Tiếp nhận xe mới (Ctrl+N)", "Hoàng",
                    "Mở hồ sơ vừa nghiệm thu đạt để lập hóa đơn hoặc bấm '+ Tiếp nhận xe mới' khi có khách đến quầy.", true);
            themMuc(ds, "LT_HO_SO", "Hồ sơ tiếp nhận", "01.4",
                    "Danh sách hồ sơ tiếp nhận",
                    "Bấm tab có số đếm để chuyển nhanh từng giai đoạn. Gõ trực tiếp vào ô tìm kiếm để lọc tức thì.",
                    "+ Tiếp nhận xe mới (Ctrl+N)", "Hoàng",
                    "Theo dõi toàn bộ hồ sơ, hàng chờ kiểm tra và chi tiết tiến độ sửa chữa (10 dòng/trang).", false);
            themMuc(ds, "LT_KHACH_XE", "Khách hàng & xe", "01.6",
                    "Quản lý Khách hàng & Xe",
                    "Tra cứu lịch sử sửa chữa theo biển số và tiếp nhận xe quay lại bảo hành.",
                    "+ Thêm khách hàng", "Hoàng",
                    "Chọn một khách hàng để xem danh sách xe, lịch sử sửa và nút tiếp nhận quay lại.", false);
            themMuc(ds, "LT_HOA_DON", "Hóa đơn", "01.7–01.8",
                    "Hóa đơn",
                    "Tách rõ phiếu sửa chữa chờ lập hóa đơn và các hóa đơn đã phát hành để thanh toán hoặc xem/in.",
                    "Lập hóa đơn mới", "Vũ",
                    "Tab Chờ lập hóa đơn gồm phiếu đã nghiệm thu; tab Hóa đơn đã lập dùng để thanh toán và tra cứu.", false);
            themMuc(ds, "LT_BAN_GIAO", "Bàn giao xe", "01.10",
                    "Bàn giao xe cho khách hàng",
                    "Ghi hiện trạng lúc giao, tài sản đã trả; hỗ trợ miễn thu 0 đ và sửa thêm tạo hóa đơn bổ sung.",
                    "Xác nhận bàn giao", "Vũ",
                    "Kiểm tra điều kiện đã thu đủ hoặc miễn thu 0 đ trước khi bàn giao chìa khóa cho khách.", false);
        } else if ("NHAN_VIEN_KIEM_TRA".equals(vaiTro)) {
            themMuc(ds, "KT_TONG_QUAN", "Tổng quan", "02.1",
                    "Tổng quan công việc · " + taiKhoan.getHoTen(),
                    "Chỉ hiển thị hồ sơ bạn phụ trách. Chấm đỏ trên Topbar & Sidebar báo chính xác số phiếu mới cần xử lý.",
                    "", "Hậu",
                    "Mở phiếu kiểm tra mới có chấm đỏ hoặc vào mục Nghiệm thu xe vừa sửa xong.", true);
            themMuc(ds, "KT_PHIEU", "Phiếu kiểm tra", "02.2–02.3",
                    "Danh sách & Kiểm tra xe đa hạng mục",
                    "Kiểm tra bắt buộc theo yêu cầu khách và kiểm tra tổng thể; lọc nhanh các mục chưa kiểm tra.",
                    "Bắt đầu kiểm tra", "Hậu",
                    "Hoàn tất kết quả kiểm tra để chuyển sang lập báo giá có hình ảnh cho khách.", false);
            themMuc(ds, "KT_BAO_GIA", "Báo giá", "02.4–02.5",
                    "Lập & Chốt báo giá có hình ảnh",
                    "Chọn phụ tùng/nhớt/nước làm mát có ảnh + gợi ý RCM, duyệt 1 phần/toàn phần và tự động phân thợ.",
                    "+ Lập báo giá mới", "Hoàng",
                    "Sau khi khách tick chọn duyệt hạng mục, bấm Chốt báo giá để hệ thống tự động phân công thợ.", false);
            themMuc(ds, "KT_NGHIEM_THU", "Nghiệm thu xe", "02.6–02.7",
                    "Nghiệm thu đa hạng mục & Xe quay lại",
                    "Đánh giá Đạt / Chưa đạt trên từng hạng mục; chỉ trả lại đúng mục chưa đạt cho thợ sửa lại.",
                    "Mở nghiệm thu", "Hậu",
                    "Khi 100% hạng mục Đạt, hồ sơ sẽ tự động chuyển về Lễ tân để lập hóa đơn.", false);
        } else if ("NHAN_VIEN_SUA_CHUA".equals(vaiTro)) {
            themMuc(ds, "SC_VIEC", "Tổng quan", "03.1–03.3",
                    "Tổng quan sửa chữa · " + taiKhoan.getHoTen(),
                    "Chỉ hiển thị các hạng mục khách đã duyệt. Ưu tiên xử lý mục Sửa lại (đỏ) và Việc mới (chấm đỏ).",
                    "Cập nhật tiến độ", "Hậu",
                    "Bấm Bắt đầu sửa để ghi vật tư thực dùng/hoàn kho số lẻ (VD 3,5 lít) hoặc báo hư hỏng phát sinh.", false);
            themMuc(ds, "SC_LICH_SU", "Lịch sử làm việc", "03.4",
                    "Lịch sử hạng mục đã hoàn thành",
                    "Tra cứu các hạng mục đã sửa xong và kết quả nghiệm thu theo thời gian.",
                    "", "Hậu",
                    "Dùng bộ lọc thời gian để đối chiếu khối lượng công việc đã thực hiện trong tuần/tháng.", false);
        } else {
            themMuc(ds, "QL_TONG_QUAN", "Tổng quan", "04.1",
                    "Tổng quan vận hành xưởng",
                    "Theo dõi tức thì xe đang xử lý, xe trễ hẹn (màu đỏ), vật tư sắp hết (màu cam) và doanh thu thực thu.",
                    "", "Luân",
                    "Bấm vào các thẻ có chữ cảnh báo đỏ/cam để xử lý xe trễ hẹn và vật tư thiếu.", true);
            themMuc(ds, "QL_XE_XUONG", "Xe trong xưởng", "04.2",
                    "Theo dõi xe trong xưởng & trễ hẹn",
                    "Giám sát toàn bộ xe đang tiếp nhận, kiểm tra, sửa chữa và cảnh báo quá giờ hẹn giao.",
                    "", "Luân",
                    "Lọc nhanh xe quá giờ hẹn để điều phối ưu tiên kịp thời.", false);
            themMuc(ds, "QL_NHAN_VIEN", "Nhân viên & kỹ năng", "04.3",
                    "Quản lý Nhân viên & Kỹ năng chuyên môn",
                    "Quản lý nhân viên Fulltime, gán kỹ năng chuyên môn cho thợ và tài khoản đăng nhập.",
                    "+ Thêm nhân viên", "Luân",
                    "Cập nhật đúng kỹ năng và trạng thái đang làm để thuật toán tự phân công chọn đúng thợ phù hợp.", false);
            themMuc(ds, "QL_DICH_VU", "Dịch vụ & bảng giá", "04.4",
                    "Danh mục Dịch vụ & Bảng giá",
                    "Thiết lập đơn giá công, kỹ năng yêu cầu và thời gian dự kiến hoàn thành từng dịch vụ.",
                    "+ Thêm dịch vụ", "Luân",
                    "Đơn giá mới chỉ áp dụng cho báo giá mới, không ảnh hưởng hóa đơn đã chốt.", false);
            themMuc(ds, "QL_KHO", "Kho vật tư", "04.5–04.6",
                    "Kho vật tư có hình ảnh & Nhật ký kho",
                    "Theo dõi tồn thực tế vs tồn khả dụng, cảnh báo sắp hết hàng và lịch sử Nhập/Cấp/Hoàn.",
                    "+ Nhập kho mới", "Luân",
                    "Ưu tiên nhập bổ sung các mặt hàng có nhãn Cam dưới mức tối thiểu.", false);
            themMuc(ds, "QL_QUAY_LAI", "Xe quay lại", "04.7",
                    "Xe quay lại & Duyệt ngoại lệ",
                    "Xem hồ sơ xe quay lại sau sửa chữa và phê duyệt bảo hành miễn thu 0 đ.",
                    "Duyệt ngoại lệ", "Luân",
                    "Đối chiếu biên bản kiểm tra lại trước khi phê duyệt miễn thu 0 đ cho Lễ tân bàn giao.", false);
            themMuc(ds, "QL_THONG_KE", "Báo cáo thống kê", "04.8",
                    "Thống kê doanh thu & Báo cáo đã lưu",
                    "Thống kê doanh thu theo ngày/tháng, xem tiêu chí, kết luận và lưu bản chụp báo cáo.",
                    "Lưu bản chụp báo cáo", "Vũ",
                    "Chọn kỳ nhanh (Hôm nay / 7 ngày / Tháng này) để xem biểu đồ và danh sách giao dịch chi tiết.", false);
        }

        return ds;
    }

    private void themMuc(List<SidebarPanel.MucMenu> ds, String ma, String tenMenu, String maFigma,
                         String tieuDeTrang, String moTa, String nutChinh, String phuTrach,
                         String goiY, boolean laTongQuan) {
        ds.add(new SidebarPanel.MucMenu(ma, tenMenu));
        mapTenManHinh.put(ma, tenMenu);
        // Gắn màn nghiệp vụ của nhóm kiểm tra vào bộ khung chung.
        if ("KT_TONG_QUAN".equals(ma)) {
            tongQuanKiemTraPanel = new TongQuanKiemTraPanel(taiKhoan, this::moManHinhTuThongBao,
                    this::moDichDenKpi, this::lamMoiThongBaoVaTrangThaiSql);
            dangKyManHinh(ma, tongQuanKiemTraPanel);
        } else if ("KT_PHIEU".equals(ma)) {
            danhSachPhieuKiemTraPanel = new DanhSachPhieuKiemTraPanel(taiKhoan, this::lamMoiThongBaoVaTrangThaiSql,
                    this::moBaoGiaTheoPhieu, ten -> topbarPanel.capNhatBreadcrumb(ten));
            dangKyManHinh(ma, danhSachPhieuKiemTraPanel);
        } else if ("KT_NGHIEM_THU".equals(ma)) {
            nghiemThuXePanel = new NghiemThuXePanel(ten -> topbarPanel.capNhatBreadcrumb(ten),
                    this::lamMoiThongBaoVaTrangThaiSql);
            dangKyManHinh(ma, nghiemThuXePanel);
        } else if ("LT_HOA_DON".equals(ma)) {
            hoaDonPanel = new HoaDonPanel(this::lamMoiThongBaoVaTrangThaiSql);
            dangKyManHinh(ma, hoaDonPanel);
        } else if ("LT_BAN_GIAO".equals(ma)) {
            banGiaoXePanel = new BanGiaoXePanel(this::lamMoiThongBaoVaTrangThaiSql);
            dangKyManHinh(ma, banGiaoXePanel);
        } else if ("KT_BAO_GIA".equals(ma)) {
            baoGiaPanel = new BaoGiaPanel(this::lamMoiThongBaoVaTrangThaiSql);
            dangKyManHinh(ma, baoGiaPanel);
        } else if ("LT_TONG_QUAN".equals(ma)) {
            trangChuLeTanPanel = new TrangChuLeTanPanel(this::moTiepNhanMoi,
                    tt -> {
                        if (chuyenManHinhNoiBo("LT_HO_SO", null, null, true)) {
                            hoSoLeTanPanel.moToanBo(tt);
                        }
                    },
                    this::moChiTietLeTan, () -> chuyenManHinh("LT_KHACH_XE"),
                    taiKhoan, this::moVaDanhDauThongBao, this::lamMoiThongBaoVaTrangThaiSql);
            dangKyManHinh(ma, trangChuLeTanPanel);
        } else if ("LT_HO_SO".equals(ma)) {
            hoSoLeTanPanel = new HoSoLeTanPanel(this::moTiepNhanMoi, this::moChiTietLeTan);
            hoSoLeTanPanel.datSuKienInPhieu(this::moPhieuTiepNhan);
            dangKyManHinh(ma, hoSoLeTanPanel);
        } else if ("LT_KHACH_XE".equals(ma)) {
            khachHangXePanel = new KhachHangXePanel(x -> {
                if (chuyenManHinhNoiBo("LT_HO_SO", null, null, true)) {
                    hoSoLeTanPanel.moLichSu(x.getMaXe(), x.getBienSo());
                }
            }, x -> moTiepNhanTuXe(x, null));
            dangKyManHinh(ma, khachHangXePanel);
        } else if ("QL_TONG_QUAN".equals(ma)) {
            tongQuanXuongPanel = new TongQuanXuongPanel(new TongQuanXuongPanel.SuKienDieuHuong() {
                @Override
                public void khiMoXeTrongXuong(boolean chiTreHen) {
                    if (chuyenManHinhNoiBo("QL_XE_XUONG", null, null, true) && xeTrongXuongPanel != null) {
                        if (chiTreHen) {
                            xeTrongXuongPanel.moTabTreHen();
                        } else {
                            xeTrongXuongPanel.moTabTatCa();
                        }
                    }
                }

                @Override
                public void khiMoKhoSapHet() {
                    if (chuyenManHinhNoiBo("QL_KHO", null, null, true) && khoVatTuPanel != null) {
                        khoVatTuPanel.moTabSapHetHang();
                    }
                }

                @Override
                public void khiMoDuyetNgoaiLe(String maUuTien) {
                    boolean moChiTiet = maUuTien != null && !maUuTien.isBlank();
                    if (chuyenManHinhNoiBo("QL_QUAY_LAI", null, null, moChiTiet) && xeQuayLaiNgoaiLePanel != null) {
                        if (moChiTiet) {
                            xeQuayLaiNgoaiLePanel.moHoSoTheoMa(maUuTien);
                        }
                    }
                }

                @Override
                public void khiMoThongKeDoanhThu() {
                    chuyenManHinh("QL_THONG_KE");
                }

                @Override
                public void khiMoNhanVien() {
                    chuyenManHinh("QL_NHAN_VIEN");
                }
            });
            dangKyManHinh(ma, tongQuanXuongPanel);
        } else if ("QL_XE_XUONG".equals(ma)) {
            xeTrongXuongPanel = new XeTrongXuongPanel();
            dangKyManHinh(ma, xeTrongXuongPanel);
        } else if ("QL_NHAN_VIEN".equals(ma)) {
            nhanVienPanel = new NhanVienPanel();
            dangKyManHinh(ma, nhanVienPanel);
        } else if ("QL_DICH_VU".equals(ma)) {
            dichVuPanel = new DichVuPanel();
            dangKyManHinh(ma, dichVuPanel);
        } else if ("QL_KHO".equals(ma)) {
            khoVatTuPanel = new KhoVatTuPanel(this::lamMoiThongBaoVaTrangThaiSql);
            dangKyManHinh(ma, khoVatTuPanel);
        } else if ("QL_QUAY_LAI".equals(ma)) {
            xeQuayLaiNgoaiLePanel = new XeQuayLaiNgoaiLePanel(this::lamMoiThongBaoVaTrangThaiSql);
            dangKyManHinh(ma, xeQuayLaiNgoaiLePanel);
        } else if ("QL_THONG_KE".equals(ma)) {
            baoCaoThongKePanel = new BaoCaoThongKePanel();
            dangKyManHinh(ma, baoCaoThongKePanel);
        } else if ("SC_VIEC".equals(ma)) {
            viecCuaToiPanel = new ViecCuaToiPanel(taiKhoan, this::lamMoiThongBaoVaTrangThaiSql,
                    this::moThucHienHangMuc, this::moSuaLaiHangMuc);
            dangKyManHinh(ma, viecCuaToiPanel);
            thucHienHangMucPanel = new ThucHienHangMucPanel(this::quayLaiDanhSachSuaChua,
                    ten -> topbarPanel.capNhatBreadcrumb(ten));
            dangKyManHinh("SC_THUC_HIEN", thucHienHangMucPanel);
            suaLaiHangMucPanel = new SuaLaiHangMucPanel(this::quayLaiDanhSachSuaChua,
                    ten -> topbarPanel.capNhatBreadcrumb(ten));
            dangKyManHinh("SC_SUA_LAI", suaLaiHangMucPanel);
        } else if ("SC_LICH_SU".equals(ma)) {
            lichSuLamViecPanel = new LichSuLamViecPanel(taiKhoan);
            dangKyManHinh(ma, lichSuLamViecPanel);
        } else {
            Runnable tiepNhan = "LT_TONG_QUAN".equals(ma) || "LT_HO_SO".equals(ma)
                    ? () -> chuyenManHinh("LT_TIEP_NHAN") : null;
            pnlNoiDung.add(new KhungChoManHinhPanel(maFigma, tieuDeTrang, moTa, nutChinh,
                    phuTrach, goiY, laTongQuan, tiepNhan), ma);
        }
    }

    private void moPhieuTiepNhan(HoSoLeTan hoSo, javax.swing.JButton nutTai) {
        InPhieuTiepNhanDialog.mo(this, hoSo.getPhieu().getMaPhieu(), nutTai);
    }

    private void sauKhiLuuTiepNhan(entity.PhieuTiepNhan phieu) {
        lamMoiThongBaoVaTrangThaiSql();
        if (chuyenManHinhNoiBo("LT_HO_SO", null, null, true)) {
            hoSoLeTanPanel.moPhieuVuaTaoVaIn(phieu.getMaPhieu());
        }
    }

    private void moChiTietLeTan(HoSoLeTan hoSo) {
        chuyenManHinh("LT_CHI_TIET");
        sidebarPanel.chonMenu("LT_HO_SO");
        chiTietHoSoLeTanPanel.moHoSo(hoSo.getPhieu().getMaPhieu());
    }

    private void moTiepNhanMoi() {
        if (phieuTiepNhanPanel == null || phieuTiepNhanPanel.moTiepNhanMoi()) {
            chuyenManHinh("LT_TIEP_NHAN");
        }
    }

    private void moTiepNhanTuXe(Xe xe, entity.PhieuTiepNhan goc) {
        if (phieuTiepNhanPanel.moTiepNhan(xe, goc)) {
            chuyenManHinh("LT_TIEP_NHAN");
        }
    }
}
