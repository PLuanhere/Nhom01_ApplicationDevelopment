package ui.component;

import connectDB.ConnectDB;
import dao.TaiKhoanDAO;
import dao.ThongBaoDAO;
import ui.screen.kiemtra.TongQuanKiemTraPanel;
import ui.screen.kiemtra.DanhSachPhieuKiemTraPanel;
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
 * Cua so chinh Desktop 1440x900 chuan Figma Trang 6.
 * Toi uu do muot: Title Bar toi #0D1E1F, toan bo truy van SQL/Timer chay tren luong nen khong chan EDT.
 */
public class MainFrame extends JFrame {

    private static final long serialVersionUID = 1L;
    private static final int CHU_KY_THONG_BAO_MS = 8000;

    private final transient TaiKhoan taiKhoan;
    private final transient ThongBaoDAO thongBaoDAO = new ThongBaoDAO();
    private final transient TaiKhoanDAO taiKhoanDAO = new TaiKhoanDAO();
    private final transient AtomicBoolean dangCapNhatNen = new AtomicBoolean(false);

    private final SidebarPanel sidebarPanel;
    private final TopbarPanel topbarPanel;
    private final StatusBarPanel statusBarPanel;
    private final CardLayout cardLayout;
    private final JPanel pnlNoiDung;

    private final transient Map<String, String> mapTenManHinh = new LinkedHashMap<>();
    private final Timer timerThongBao;
    private String maMenuGanChamDo = "";
    // Panel nghiệp vụ của màn 02.1, chỉ tạo với vai trò nhân viên kiểm tra.
    private TongQuanKiemTraPanel tongQuanKiemTraPanel;
    private DanhSachPhieuKiemTraPanel danhSachPhieuKiemTraPanel;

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
        pnlNoiDung.setBackground(ThemeFlatLaf.MAU_NEN_APP);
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

        // Timer chay dinh ky goi luong nen -> UI luon muot khong bao gio khuc khich EDT
        timerThongBao = new Timer(CHU_KY_THONG_BAO_MS, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                lamMoiThongBaoVaTrangThaiSql();
                if (tongQuanKiemTraPanel != null && tongQuanKiemTraPanel.isShowing()) {
                    tongQuanKiemTraPanel.lamMoi();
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
        // Bảo vệ nội dung nhập ở 02.3 khi chuyển mục từ Sidebar hoặc thông báo.
        if (danhSachPhieuKiemTraPanel != null && !danhSachPhieuKiemTraPanel.coTheDoiMuc()) {
            sidebarPanel.chonMenu("KT_PHIEU");
            return;
        }
        cardLayout.show(pnlNoiDung, maManHinh);
        sidebarPanel.chonMenu(maManHinh);
        topbarPanel.capNhatBreadcrumb(mapTenManHinh.getOrDefault(maManHinh, maManHinh));
        topbarPanel.apDungKieuTongQuanKiemTra("KT_TONG_QUAN".equals(maManHinh) || "KT_PHIEU".equals(maManHinh));
        if ("KT_TONG_QUAN".equals(maManHinh) && tongQuanKiemTraPanel != null) {
            tongQuanKiemTraPanel.lamMoi();
        } else if ("KT_PHIEU".equals(maManHinh) && danhSachPhieuKiemTraPanel != null) {
            danhSachPhieuKiemTraPanel.moDanhSach();
        }
    }

    public void lamMoiThongBaoVaTrangThaiSql() {
        if (taiKhoan == null || !dangCapNhatNen.compareAndSet(false, true)) {
            return;
        }
        Thread luong = new Thread(new Runnable() {
            @Override
            public void run() {
                boolean daKetNoi = false;
                int soChuaDoc = 0;
                int soPhieuMoi = 0;
                int soNghiemThuMoi = 0;
                try {
                    daKetNoi = ConnectDB.getInstance().kiemTraKetNoi();
                    if (daKetNoi) {
                        soChuaDoc = thongBaoDAO.demChuaDoc(taiKhoan.getMaNhanVien());
                        if (tongQuanKiemTraPanel != null) {
                            soPhieuMoi = thongBaoDAO.demChuaDocTheoLoai(taiKhoan.getMaNhanVien(), "KIEM_TRA");
                            soNghiemThuMoi = thongBaoDAO.demChuaDocTheoLoai(taiKhoan.getMaNhanVien(), "NGHIEM_THU");
                        }
                    }
                } catch (SQLException ex) {
                    daKetNoi = false;
                } finally {
                    dangCapNhatNen.set(false);
                }

                final boolean ketQuaSql = daKetNoi;
                final int ketQuaDem = soChuaDoc;
                final int ketQuaPhieuMoi = soPhieuMoi;
                final int ketQuaNghiemThu = soNghiemThuMoi;
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        if (!isDisplayable()) {
                            return;
                        }
                        statusBarPanel.capNhatTrangThaiSql(ketQuaSql, taiKhoan);
                        if (ketQuaSql) {
                            topbarPanel.capNhatSoThongBao(ketQuaDem);
                            // Tổng trên Topbar, số thông báo theo nghiệp vụ trên Sidebar.
                            if (tongQuanKiemTraPanel != null) {
                                sidebarPanel.capNhatChamDo("KT_PHIEU", ketQuaPhieuMoi);
                                sidebarPanel.capNhatChamDo("KT_NGHIEM_THU", ketQuaNghiemThu);
                            } else if (!maMenuGanChamDo.isEmpty()) {
                                sidebarPanel.capNhatChamDo(maMenuGanChamDo, ketQuaDem);
                            }
                        }
                    }
                });
            }
        }, "garage-poll-thongbao");
        luong.setDaemon(true);
        luong.start();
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
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_K, InputEvent.CTRL_DOWN_MASK), "timNhanhCtrlK");
        getRootPane().getActionMap().put("timNhanhCtrlK", new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                if (danhSachPhieuKiemTraPanel != null && danhSachPhieuKiemTraPanel.isShowing()) {
                    danhSachPhieuKiemTraPanel.focusTimKiem();
                } else {
                    topbarPanel.focusTimNhanh();
                }
            }
        });
    }

    private void moPopoverThongBao(final JPanel nutThongBao) {
        Thread luong = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final List<ThongBao> ds = thongBaoDAO.layDanhSachChuaDoc(taiKhoan.getMaNhanVien());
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
                                            danhDauThongBaoTrenLuongNen(tb.getMaThongBao(), false);
                                        }

                                        @Override
                                        public void khiDanhDauTatCaDaDoc() {
                                            danhDauThongBaoTrenLuongNen(null, true);
                                        }
                                    }
                            );
                            popover.show(nutThongBao, nutThongBao.getWidth() - 460, nutThongBao.getHeight() + 6);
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
                        thongBaoDAO.danhDauTatCaDaDoc(taiKhoan.getMaNhanVien());
                    } else if (maThongBao != null) {
                        thongBaoDAO.danhDauDaDoc(maThongBao);
                    }
                    lamMoiThongBaoVaTrangThaiSql();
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

    private void moPopoverTaiKhoan(JPanel nutTaiKhoan) {
        TaiKhoanPopover popover = new TaiKhoanPopover(taiKhoan, new TaiKhoanPopover.SuKienTaiKhoan() {
            @Override
            public void khiMoHoSoDoiMatKhau() {
                JOptionPane.showMessageDialog(MainFrame.this,
                        "Màn hình Hồ sơ & Đổi mật khẩu (Figma 00.4 — Phụ trách: Luân).",
                        "Hồ sơ & Đổi mật khẩu", JOptionPane.INFORMATION_MESSAGE);
            }

            @Override
            public void khiChuyenVaiTroDemo(String tenDangNhapDemo) {
                chuyenNhanhVaiTroDemo(tenDangNhapDemo);
            }

            @Override
            public void khiDangXuat() {
                xuLyDangXuat();
            }
        });
        popover.show(nutTaiKhoan, nutTaiKhoan.getWidth() - 270, nutTaiKhoan.getHeight() + 6);
    }

    private void chuyenNhanhVaiTroDemo(final String tenDangNhapDemo) {
        Thread luong = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final TaiKhoan tkMoi = taiKhoanDAO.dangNhap(tenDangNhapDemo, "Garage@2026!");
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            if (tkMoi == null) {
                                JOptionPane.showMessageDialog(MainFrame.this,
                                        "Không tìm thấy tài khoản demo: " + tenDangNhapDemo);
                                return;
                            }
                            timerThongBao.stop();
                            SessionNguoiDung.dangNhap(tkMoi);
                            new MainFrame(tkMoi).setVisible(true);
                            dispose();
                        }
                    });
                } catch (final SQLException ex) {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            JOptionPane.showMessageDialog(MainFrame.this,
                                    "Lỗi chuyển vai trò demo: " + ex.getMessage(),
                                    "Lỗi SQL", JOptionPane.ERROR_MESSAGE);
                        }
                    });
                }
            }
        }, "garage-switch-role");
        luong.setDaemon(true);
        luong.start();
    }

    private void xuLyDangXuat() {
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
        JOptionPane.showMessageDialog(
                this,
                "QUY TRÌNH 6 BƯỚC GARAGE Ô TÔ ĐỨC DŨNG (F1 · Figma 00.5):\n"
                        + "1. Lễ tân tiếp nhận xe -> Tự động phân NV kiểm tra (hoặc xếp hàng chờ).\n"
                        + "2. NV Kiểm tra kiểm tra đa hạng mục -> Lập & chốt báo giá có hình ảnh.\n"
                        + "3. Hệ thống tự động phân công thợ theo kỹ năng & ca làm (hoặc hàng chờ xong sớm nhất).\n"
                        + "4. NV Sửa chữa thực hiện -> Ghi vật tư thực dùng & hoàn kho số lẻ / Báo phát sinh.\n"
                        + "5. NV Kiểm tra nghiệm thu từng hạng mục (chỉ trả lại đúng mục chưa đạt).\n"
                        + "6. Lễ tân lập hóa đơn bất biến -> Tiền mặt đủ 100% / VietQR tự xác nhận -> Bàn giao xe.",
                "Hướng dẫn sử dụng (F1)",
                JOptionPane.INFORMATION_MESSAGE
        );
    }

    private void moGioiThieuAbout() {
        JOptionPane.showMessageDialog(
                this,
                "GARAGE Ô TÔ ĐỨC DŨNG — HỆ THỐNG QUẢN LÝ XƯỞNG SỬA CHỮA\n"
                        + "Thiết kế chuẩn Figma Trang 6 · Java 17 · Swing FlatLaf · SQL Server\n"
                        + "Nhóm 01 (IUH): Phan Hoàng Luân (Leader), Chung Ngô Minh Hoàng, Nguyễn Trung Hậu, Nguyễn Minh Vũ.",
                "Giới thiệu phần mềm (About)",
                JOptionPane.INFORMATION_MESSAGE
        );
    }

    private String layTieuDeNhomVaiTro(String vaiTro) {
        if ("LE_TAN".equals(vaiTro)) {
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
            maMenuGanChamDo = "LT_HO_SO";
            themMuc(ds, "LT_TONG_QUAN", "Tổng quan", "01.1",
                    "Tổng quan quầy Lễ tân",
                    "Xử lý ngay các việc có chấm đỏ và thẻ quá giờ hẹn.",
                    "+ Tiếp nhận xe mới (Ctrl+N)", "Hoàng",
                    "Mở hồ sơ vừa nghiệm thu đạt để lập hóa đơn hoặc bấm '+ Tiếp nhận xe mới' khi có khách đến quầy.", true);
            themMuc(ds, "LT_HO_SO", "Hồ sơ sửa chữa", "01.4",
                    "Danh sách hồ sơ sửa chữa",
                    "Bấm tab có số đếm để chuyển nhanh từng giai đoạn. Gõ trực tiếp vào ô tìm kiếm để lọc tức thì.",
                    "+ Tiếp nhận xe mới (Ctrl+N)", "Hoàng",
                    "Theo dõi toàn bộ hồ sơ, hàng chờ kiểm tra và chi tiết tiến độ sửa chữa (10 dòng/trang).", false);
            themMuc(ds, "LT_KHACH_XE", "Khách hàng & xe", "01.6",
                    "Quản lý Khách hàng & Xe",
                    "Tra cứu lịch sử sửa chữa theo biển số và tiếp nhận xe quay lại bảo hành.",
                    "+ Thêm khách hàng", "Hoàng",
                    "Chọn một khách hàng để xem danh sách xe, lịch sử sửa và nút tiếp nhận quay lại.", false);
            themMuc(ds, "LT_HOA_DON", "Hóa đơn & thanh toán", "01.7–01.9",
                    "Lập hóa đơn bất biến & Thanh toán",
                    "Hóa đơn chỉ đọc sau khi lập; Tiền mặt thu đủ 100%, VietQR khóa cứng số tiền tự xác nhận.",
                    "Lập hóa đơn mới", "Vũ",
                    "Chọn lệnh đã nghiệm thu đạt để đối chiếu chi phí thực tế, lập hóa đơn và thu tiền.", false);
            themMuc(ds, "LT_BAN_GIAO", "Bàn giao xe", "01.10",
                    "Bàn giao xe cho khách hàng",
                    "Ghi hiện trạng lúc giao, tài sản đã trả; hỗ trợ miễn thu 0 đ và sửa thêm tạo hóa đơn bổ sung.",
                    "Xác nhận bàn giao", "Vũ",
                    "Kiểm tra điều kiện đã thu đủ hoặc miễn thu 0 đ trước khi bàn giao chìa khóa cho khách.", false);
        } else if ("NHAN_VIEN_KIEM_TRA".equals(vaiTro)) {
            maMenuGanChamDo = "KT_PHIEU";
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
            maMenuGanChamDo = "SC_VIEC";
            themMuc(ds, "SC_VIEC", "Việc của tôi", "03.1–03.3",
                    "Danh sách hạng mục được phân công · " + taiKhoan.getHoTen(),
                    "Chỉ hiển thị các hạng mục khách đã duyệt. Ưu tiên xử lý mục Sửa lại (đỏ) và Việc mới (chấm đỏ).",
                    "Cập nhật tiến độ", "Hậu",
                    "Bấm Bắt đầu sửa để ghi vật tư thực dùng/hoàn kho số lẻ (VD 3,5 lít) hoặc báo hư hỏng phát sinh.", true);
            themMuc(ds, "SC_LICH_SU", "Lịch sử làm việc", "03.4",
                    "Lịch sử hạng mục đã hoàn thành",
                    "Tra cứu các hạng mục đã sửa xong và kết quả nghiệm thu theo thời gian.",
                    "", "Hậu",
                    "Dùng bộ lọc thời gian để đối chiếu khối lượng công việc đã thực hiện trong tuần/tháng.", false);
        } else {
            maMenuGanChamDo = "QL_KHO";
            themMuc(ds, "QL_TONG_QUAN", "Tổng quan", "04.1",
                    "Tổng quan vận hành xưởng",
                    "Theo dõi tức thì xe đang xử lý, xe trễ hẹn (màu đỏ), vật tư sắp hết (màu cam) và doanh thu thực thu.",
                    "", "Luân",
                    "Bấm vào các thẻ cảnh báo màu đỏ/cam để xử lý ngay xe trễ hẹn và nhập kho vật tư thiếu.", true);
            themMuc(ds, "QL_XE_XUONG", "Xe trong xưởng", "04.2",
                    "Theo dõi xe trong xưởng & trễ hẹn",
                    "Giám sát toàn bộ xe đang tiếp nhận, kiểm tra, sửa chữa và cảnh báo quá giờ hẹn giao.",
                    "", "Luân",
                    "Lọc nhanh xe quá giờ hẹn để điều phối ưu tiên kịp thời.", false);
            themMuc(ds, "QL_NHAN_VIEN", "Nhân viên & kỹ năng", "04.3",
                    "Quản lý Nhân viên, Kỹ năng & Ca làm",
                    "Gán kỹ năng chuyên môn cho thợ, xếp ca trực và quản lý tài khoản đăng nhập.",
                    "+ Thêm nhân viên", "Luân",
                    "Cập nhật đúng kỹ năng và ca trực để thuật toán tự phân công chọn đúng thợ phù hợp.", false);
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
                    "Tách rõ doanh thu Tiền mặt và VietQR, lọc nhanh theo kỳ, xem giao dịch và lưu bản chụp báo cáo.",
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
        // Gắn panel nghiệp vụ cho 02.1, các mục khác dùng cách đăng ký hiện có.
        if ("KT_TONG_QUAN".equals(ma)) {
            tongQuanKiemTraPanel = new TongQuanKiemTraPanel(taiKhoan, this::chuyenManHinh,
                    this::lamMoiThongBaoVaTrangThaiSql);
            dangKyManHinh(ma, tongQuanKiemTraPanel);
        } else if ("KT_PHIEU".equals(ma)) {
            // Gắn danh sách 02.2 vào mục Phiếu kiểm tra.
            danhSachPhieuKiemTraPanel = new DanhSachPhieuKiemTraPanel(taiKhoan, this::lamMoiThongBaoVaTrangThaiSql,
                    () -> chuyenManHinh("KT_BAO_GIA"), ten -> topbarPanel.capNhatBreadcrumb(ten));
            dangKyManHinh(ma, danhSachPhieuKiemTraPanel);
        } else {
            pnlNoiDung.add(new KhungChoManHinhPanel(maFigma, tieuDeTrang, moTa, nutChinh, phuTrach, goiY, laTongQuan), ma);
        }
    }
}
