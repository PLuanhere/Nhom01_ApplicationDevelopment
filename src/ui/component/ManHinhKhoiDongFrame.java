package ui.component;

import connectDB.ConnectDB;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.RoundRectangle2D;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/** Màn hình khởi động ứng dụng chuẩn Figma Trang 6 (00.2 · Splash Screen). */
public class ManHinhKhoiDongFrame extends JFrame {

    private static final long serialVersionUID = 1L;
    private static final Color MAU_NEN_THE_SPLASH = new Color(26, 54, 55);
    private static final Color MAU_VIEN_THE_SPLASH = new Color(46, 82, 83);
    private static final Color MAU_TRACK_TIEN_TRINH = new Color(13, 32, 33);

    private final ThanhTienTrinhPanel pnlThanhTienTrinh;
    private final JLabel lblBuocTai;
    private final JLabel lblPhanTram;
    private final JLabel lblChamSql;
    private final JLabel lblTrangThaiSql;
    private final Timer timerTienTrinh;

    private volatile boolean daKiemTraSql;
    private volatile boolean sqlSanSang;
    private boolean daDongTruoc;
    private int phanTramHienTai;
    private int demChoHoanTat;

    /** Khởi tạo màn hình khởi động và tự kiểm tra kết nối SQL Server trên luồng nền. */
    public ManHinhKhoiDongFrame() {
        setTitle("Khởi động — Garage Ô tô Đức Dũng");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(1280, 780);
        setMinimumSize(new Dimension(1024, 640));
        setLocationRelativeTo(null);
        ThemeFlatLaf.apDungThanhTieuDeToi(this);

        JPanel pnlGoc = new JPanel(new BorderLayout());
        pnlGoc.setBackground(ThemeFlatLaf.MAU_SIDEBAR);

        // Vùng giữa căn tâm chứa thẻ bo góc logo và thanh tiến trình
        JPanel pnlGiua = new JPanel(new GridBagLayout());
        pnlGiua.setBackground(ThemeFlatLaf.MAU_SIDEBAR);

        TheBoGocPanel pnlThe = new TheBoGocPanel(new BorderLayout(), 14, MAU_NEN_THE_SPLASH, MAU_VIEN_THE_SPLASH);
        pnlThe.setBorder(BorderFactory.createEmptyBorder(44, 56, 40, 56));
        pnlThe.setPreferredSize(new Dimension(560, 352));

        JPanel pnlNoiDungThe = new JPanel();
        pnlNoiDungThe.setLayout(new BoxLayout(pnlNoiDungThe, BoxLayout.Y_AXIS));
        pnlNoiDungThe.setOpaque(false);

        // Logo DD xanh chanh
        JPanel pnlLogo = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        pnlLogo.setOpaque(false);
        pnlLogo.setAlignmentX(CENTER_ALIGNMENT);
        NhanBoGocLabel lblLogo = new NhanBoGocLabel("DD", 12,
                ThemeFlatLaf.MAU_LOGO_LIME, ThemeFlatLaf.MAU_SIDEBAR, null, 14, 18);
        lblLogo.setFont(new Font(ThemeFlatLaf.TEN_FONT, Font.BOLD, 24));
        pnlLogo.add(lblLogo);

        JLabel lblTenHeThong = new JLabel("GARAGE Ô TÔ ĐỨC DŨNG", SwingConstants.CENTER);
        lblTenHeThong.setFont(new Font(ThemeFlatLaf.TEN_FONT, Font.BOLD, 26));
        lblTenHeThong.setForeground(Color.WHITE);
        lblTenHeThong.setAlignmentX(CENTER_ALIGNMENT);

        JLabel lblMoTaHeThong = new JLabel("Hệ thống Quản lý Dịch vụ Sửa chữa Ô tô · Java Swing Desktop",
                SwingConstants.CENTER);
        lblMoTaHeThong.setFont(new Font(ThemeFlatLaf.TEN_FONT, Font.PLAIN, 13));
        lblMoTaHeThong.setForeground(ThemeFlatLaf.MAU_SIDEBAR_CHU);
        lblMoTaHeThong.setAlignmentX(CENTER_ALIGNMENT);

        pnlThanhTienTrinh = new ThanhTienTrinhPanel();
        pnlThanhTienTrinh.setPreferredSize(new Dimension(448, 8));
        pnlThanhTienTrinh.setMaximumSize(new Dimension(448, 8));
        pnlThanhTienTrinh.setAlignmentX(CENTER_ALIGNMENT);

        JPanel pnlThongTinTai = new JPanel(new BorderLayout(10, 0));
        pnlThongTinTai.setOpaque(false);
        pnlThongTinTai.setMaximumSize(new Dimension(448, 22));
        pnlThongTinTai.setAlignmentX(CENTER_ALIGNMENT);

        lblBuocTai = new JLabel("Đang khởi tạo giao diện FlatLaf...");
        lblBuocTai.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        lblBuocTai.setForeground(ThemeFlatLaf.MAU_SIDEBAR_CHU);

        lblPhanTram = new JLabel("0%", SwingConstants.RIGHT);
        lblPhanTram.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        lblPhanTram.setForeground(ThemeFlatLaf.MAU_LOGO_LIME);

        pnlThongTinTai.add(lblBuocTai, BorderLayout.CENTER);
        pnlThongTinTai.add(lblPhanTram, BorderLayout.EAST);

        JLabel lblChanThe = new JLabel("Java 17 · Swing FlatLaf · Microsoft SQL Server  |  Nhóm 01 — IUH",
                SwingConstants.CENTER);
        lblChanThe.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblChanThe.setForeground(ThemeFlatLaf.MAU_SIDEBAR_PHU);
        lblChanThe.setAlignmentX(CENTER_ALIGNMENT);

        pnlNoiDungThe.add(pnlLogo);
        pnlNoiDungThe.add(Box.createVerticalStrut(20));
        pnlNoiDungThe.add(lblTenHeThong);
        pnlNoiDungThe.add(Box.createVerticalStrut(6));
        pnlNoiDungThe.add(lblMoTaHeThong);
        pnlNoiDungThe.add(Box.createVerticalStrut(28));
        pnlNoiDungThe.add(pnlThanhTienTrinh);
        pnlNoiDungThe.add(Box.createVerticalStrut(10));
        pnlNoiDungThe.add(pnlThongTinTai);
        pnlNoiDungThe.add(Box.createVerticalStrut(26));
        pnlNoiDungThe.add(lblChanThe);
        pnlThe.add(pnlNoiDungThe, BorderLayout.CENTER);

        pnlGiua.add(pnlThe);
        pnlGoc.add(pnlGiua, BorderLayout.CENTER);

        // Thanh trạng thái dưới cùng đồng bộ StatusBarPanel
        JPanel pnlStatusBar = new JPanel(new BorderLayout(12, 0));
        pnlStatusBar.setBackground(ThemeFlatLaf.MAU_STATUS_BAR);
        pnlStatusBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, ThemeFlatLaf.MAU_VIEN),
                BorderFactory.createEmptyBorder(6, 16, 6, 16)
        ));

        JPanel pnlTraiStatus = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        pnlTraiStatus.setOpaque(false);

        lblChamSql = new JLabel("●");
        lblChamSql.setFont(new Font(ThemeFlatLaf.TEN_FONT, Font.PLAIN, 11));
        lblChamSql.setForeground(ThemeFlatLaf.MAU_CHINH);

        lblTrangThaiSql = new JLabel("Đang kết nối Microsoft SQL Server (JDBC)...");
        lblTrangThaiSql.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblTrangThaiSql.setForeground(ThemeFlatLaf.MAU_CHU_PHU);

        pnlTraiStatus.add(lblChamSql);
        pnlTraiStatus.add(lblTrangThaiSql);

        JLabel lblPhimTat = new JLabel("Khởi động hệ thống · Phiên bản Desktop");
        lblPhimTat.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblPhimTat.setForeground(ThemeFlatLaf.MAU_CHU_PHU);

        pnlStatusBar.add(pnlTraiStatus, BorderLayout.WEST);
        pnlStatusBar.add(lblPhimTat, BorderLayout.EAST);
        pnlGoc.add(pnlStatusBar, BorderLayout.SOUTH);

        setContentPane(pnlGoc);

        timerTienTrinh = new Timer(25, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                capNhatTienTrinh();
            }
        });

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                daDongTruoc = true;
                timerTienTrinh.stop();
                ConnectDB.getInstance().dongKetNoiKhiThoat();
                System.exit(0);
            }
        });
    }

    /** Bắt đầu chạy tiến trình khởi động, kiểm tra SQL trên luồng nền rồi mở màn Đăng nhập. */
    public void batDauKhoiDong() {
        setVisible(true);
        timerTienTrinh.start();

        Thread luongKiemTra = new Thread(new Runnable() {
            @Override
            public void run() {
                final boolean ketNoiOk = ConnectDB.getInstance().kiemTraKetNoi();
                sqlSanSang = ketNoiOk;
                daKiemTraSql = true;
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        if (daDongTruoc) {
                            return;
                        }
                        if (ketNoiOk) {
                            lblChamSql.setForeground(ThemeFlatLaf.MAU_CHINH);
                            lblTrangThaiSql.setText("SQL Server: Đã kết nối (QuanLiGarage)");
                        } else {
                            lblChamSql.setForeground(ThemeFlatLaf.MAU_DO_DAM);
                            lblTrangThaiSql.setText("SQL Server: Chưa kết nối — vui lòng kiểm tra dịch vụ SQL");
                        }
                    }
                });
            }
        }, "garage-splash-init");
        luongKiemTra.setDaemon(true);
        luongKiemTra.start();
    }

    private void capNhatTienTrinh() {
        if (daDongTruoc) {
            timerTienTrinh.stop();
            return;
        }
        if (phanTramHienTai < 100) {
            int buocTang = 2;
            if (!daKiemTraSql && phanTramHienTai >= 82) {
                buocTang = 0;
            }
            phanTramHienTai = Math.min(100, phanTramHienTai + buocTang);
            pnlThanhTienTrinh.setPhanTram(phanTramHienTai);
            lblPhanTram.setText(phanTramHienTai + "%");

            if (phanTramHienTai < 30) {
                lblBuocTai.setText("Đang khởi tạo giao diện FlatLaf và tài nguyên...");
            } else if (phanTramHienTai < 62) {
                lblBuocTai.setText("Đang kiểm tra kết nối Microsoft SQL Server...");
            } else if (phanTramHienTai < 95) {
                lblBuocTai.setText("Đang tải danh mục dịch vụ, tồn kho và hàng chờ công việc...");
            } else {
                lblBuocTai.setText(sqlSanSang
                        ? "Sẵn sàng! Đang mở màn hình đăng nhập..."
                        : "Hoàn tất khởi tạo — mở màn hình đăng nhập...");
            }
            return;
        }

        // Dừng nhẹ ở 100% khoảng 200ms để người dùng thấy hoàn tất trước khi chuyển màn
        demChoHoanTat++;
        if (demChoHoanTat >= 8) {
            timerTienTrinh.stop();
            moManHinhDangNhap();
        }
    }

    private void moManHinhDangNhap() {
        if (daDongTruoc) {
            return;
        }
        int trangThaiCuaSo = getExtendedState();
        DangNhapFrame dangNhap = new DangNhapFrame();
        if ((trangThaiCuaSo & JFrame.MAXIMIZED_BOTH) == JFrame.MAXIMIZED_BOTH) {
            dangNhap.setExtendedState(trangThaiCuaSo);
        } else {
            dangNhap.setLocation(getLocation());
            dangNhap.setSize(getSize());
        }
        dangNhap.setVisible(true);
        dispose();
    }

    /** Thanh tiến trình bo tròn vẽ bằng Graphics2D theo tông Xanh thông & Xanh chanh Figma 00.2. */
    private static class ThanhTienTrinhPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private int phanTram;

        ThanhTienTrinhPanel() {
            setOpaque(false);
        }

        void setPhanTram(int giaTri) {
            this.phanTram = Math.max(0, Math.min(100, giaTri));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                double arc = h;
                g2.setColor(MAU_TRACK_TIEN_TRINH);
                g2.fill(new RoundRectangle2D.Double(0, 0, w, h, arc, arc));
                if (phanTram > 0) {
                    double fillW = Math.max(h, w * (phanTram / 100.0));
                    g2.setColor(ThemeFlatLaf.MAU_LOGO_LIME);
                    g2.fill(new RoundRectangle2D.Double(0, 0, Math.min(w, fillW), h, arc, arc));
                }
            } finally {
                g2.dispose();
            }
        }
    }
}
