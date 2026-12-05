package ui.screen.kiemtra;

import com.formdev.flatlaf.FlatClientProperties;
import dao.ThongBaoDAO;
import dao.TongQuanKiemTraDAO;
import entity.TaiKhoan;
import entity.ThongBao;
import entity.TongQuanKiemTra;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.GridBagLayout;
import java.awt.GridBagConstraints;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.OverlayLayout;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import ui.component.NhanBoGocLabel;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import utils.BieuTuongUtil;

// Hiển thị màn 02.1 của nhân viên kiểm tra đang đăng nhập.
public class TongQuanKiemTraPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int SO_THONG_BAO_XEM_TRUOC = 3;
    private static final Color MAU_CHU = ThemeFlatLaf.MAU_CHU_CHINH;
    private static final Color MAU_PHU = ThemeFlatLaf.MAU_CHU_PHU;
    private static final Color MAU_VIEN = ThemeFlatLaf.MAU_VIEN;
    private static final Color MAU_DO = ThemeFlatLaf.MAU_DO_DAM;
    private static final Color MAU_VIEN_DO = ThemeFlatLaf.MAU_DO_VIEN;
    private static final Color MAU_XANH = ThemeFlatLaf.MAU_CHINH;
    private static final Color MAU_THONG_TIN = ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU;

    public enum DichDenKpi {
        CHO_KIEM_TRA, TRE_HAN, BAO_GIA, NGHIEM_THU
    }

    private final transient TaiKhoan taiKhoan;
    private final transient TongQuanKiemTraDAO tongQuanDAO = new TongQuanKiemTraDAO();
    private final transient ThongBaoDAO thongBaoDAO = new ThongBaoDAO();
    private final transient Consumer<ThongBao> moManHinh;
    private final transient Consumer<DichDenKpi> moDichDenKpi;
    private final transient Runnable lamMoiChamDo;

    // Các nhãn được cập nhật sau khi truy vấn SQL hoàn tất.
    private final JLabel lblChoKiemTra = taoNhan("—", 26, true, MAU_CHU);
    private final JLabel lblTreHan = taoNhan("—", 26, true, ThemeFlatLaf.MAU_DO_CHU);
    private final JLabel lblChoChotGia = taoNhan("—", 26, true, ThemeFlatLaf.MAU_CAM_CHU);
    private final JLabel lblChoNghiemThu = taoNhan("—", 26, true, MAU_XANH);
    private final JLabel lblGoiY = taoNhan("Đang tải dữ liệu tổng quan…", 11, false, MAU_THONG_TIN);
    private final JLabel lblDaKiemTra = taoNhan("—", 12, true, MAU_CHU);
    private final JLabel lblDaDuyetGia = taoNhan("—", 12, true, MAU_CHU);
    private final JLabel lblDaNghiemThu = taoNhan("—", 12, true, MAU_CHU);
    private final NhanBoGocLabel lblChuaDoc = taoNhanMau("", MAU_DO, 10, 10);
    private final JButton btnDanhDau = ThemeFlatLaf.taoNutPhu("Đánh dấu đã đọc tất cả");
    private final JButton btnXemTatCa = ThemeFlatLaf.taoNutPhu("Xem tất cả");
    private final JPanel pnlDanhSach = taoCot();
    private List<ThongBao> thongBaoHienTai = List.of();
    private int soThongBaoChuaDoc;
    private boolean xemTatCaThongBao;
    private boolean dangHienTatCaThongBao;
    private boolean dangTai;
    private boolean choDanhDauTatCa;

    public TongQuanKiemTraPanel(TaiKhoan taiKhoan, Consumer<ThongBao> moManHinh,
            Consumer<DichDenKpi> moDichDenKpi, Runnable lamMoiChamDo) {
        super(new BorderLayout());
        this.taiKhoan = taiKhoan;
        this.moManHinh = moManHinh;
        this.moDichDenKpi = moDichDenKpi;
        this.lamMoiChamDo = lamMoiChamDo;
        dungGiaoDien();
    }

    // Xếp tiêu đề, bốn KPI, banner và hai khối nội dung theo thứ tự trên Figma.
    private void dungGiaoDien() {
        JPanel noiDung = taoCot();
        noiDung.setOpaque(true);
        noiDung.setBackground(Color.WHITE);
        noiDung.setBorder(BorderFactory.createEmptyBorder(16, 22, 16, 22));

        JPanel tieuDe = taoCot();
        tieuDe.add(taoNhan("Tổng quan công việc · " + taiKhoan.getHoTen(), 19, true, MAU_CHU));
        tieuDe.add(Box.createVerticalStrut(2));
        tieuDe.add(taoNhan("Chỉ hiển thị hồ sơ bạn phụ trách. Chấm đỏ trên Topbar & Sidebar báo chính xác số phiếu mới cần xử lý.",
                12, false, MAU_PHU));
        themKhoi(noiDung, tieuDe, 12);

        JPanel kpi = new JPanel(new GridLayout(1, 4, 12, 0));
        kpi.setOpaque(false);
        kpi.add(taoTheKpi("Chờ kiểm tra", lblChoKiemTra, "Phiếu mới được phân công", Color.WHITE, MAU_VIEN, DichDenKpi.CHO_KIEM_TRA));
        kpi.add(taoTheKpi("Trễ hạn trả kết quả", lblTreHan, "Đã quá giờ hẹn — xử lý ngay!",
                ThemeFlatLaf.MAU_DO_NEN, MAU_VIEN_DO, DichDenKpi.TRE_HAN));
        kpi.add(taoTheKpi("Chờ khách chốt giá", lblChoChotGia, "Đã báo giá — chờ phản hồi",
                ThemeFlatLaf.MAU_CAM_NEN, ThemeFlatLaf.MAU_CAM_VIEN, DichDenKpi.BAO_GIA));
        kpi.add(taoTheKpi("Chờ nghiệm thu sau sửa", lblChoNghiemThu, "Thợ vừa báo hoàn tất",
                ThemeFlatLaf.MAU_CHINH_NHE, ThemeFlatLaf.MAU_CHINH_VIEN, DichDenKpi.NGHIEM_THU));
        themKhoi(noiDung, kpi, 12);

        TheBoGocPanel banner = new TheBoGocPanel(new BorderLayout(8, 0), 6,
                ThemeFlatLaf.MAU_XANH_HUONG_DAN_NEN, ThemeFlatLaf.MAU_XANH_HUONG_DAN_VIEN);
        banner.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        banner.add(new JLabel(BieuTuongUtil.iconThongTin(15, new Color(0x0284C7))), BorderLayout.WEST);
        banner.add(lblGoiY, BorderLayout.CENTER);
        themKhoi(noiDung, banner, 12);

        JPanel haiCot = new JPanel(new BorderLayout(16, 0)) {
            private static final long serialVersionUID = 1L;

            // Giữ chiều cao theo số thông báo đang hiển thị.
            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        haiCot.setOpaque(false);
        JPanel trai = new JPanel(new BorderLayout());
        trai.setOpaque(false);
        trai.add(taoKhoiThongBao(), BorderLayout.NORTH);
        haiCot.add(trai, BorderLayout.CENTER);
        haiCot.add(taoKhoiHieuSuat(), BorderLayout.EAST);
        haiCot.setAlignmentX(LEFT_ALIGNMENT);
        noiDung.add(haiCot);
        noiDung.add(Box.createVerticalGlue());

        JScrollPane cuon = new JScrollPane(noiDung);
        cuon.setBorder(BorderFactory.createEmptyBorder());
        cuon.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        cuon.getVerticalScrollBar().setUnitIncrement(16);
        add(cuon, BorderLayout.CENTER);
    }

    // Tạo một thẻ KPI với màu nền, viền và cỡ số theo thiết kế.
    private JPanel taoTheKpi(String ten, JLabel giaTri, String ghiChu, Color nen, Color vien,
            DichDenKpi dichDen) {
        TheBoGocPanel the = new TheBoGocPanel(null, 7, nen, vien);
        the.setLayout(new BoxLayout(the, BoxLayout.Y_AXIS));
        the.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        Color mauNhan = Color.WHITE.equals(nen) ? MAU_PHU : giaTri.getForeground();
        the.add(taoNhan(ten, 12, true, mauNhan));
        the.add(Box.createVerticalStrut(4));
        giaTri.setMaximumSize(new Dimension(Integer.MAX_VALUE, giaTri.getPreferredSize().height));
        the.add(giaTri);
        the.add(Box.createVerticalStrut(4));
        the.add(taoNhan(ghiChu, 11, false, mauNhan));

        // Nút phủ toàn thẻ để nhấp vào tiêu đề, số liệu hay khoảng trống đều mở danh sách.
        JButton nutMo = new JButton();
        nutMo.setContentAreaFilled(false);
        nutMo.setBorder(BorderFactory.createEmptyBorder());
        nutMo.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        nutMo.getAccessibleContext().setAccessibleName("Mở " + ten);
        nutMo.addActionListener(e -> moDichDenKpi.accept(dichDen));
        nutMo.getModel().addChangeListener(e -> capNhatVienKpi(the, nutMo, vien));
        nutMo.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent e) {
                capNhatVienKpi(the, nutMo, vien);
            }

            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                capNhatVienKpi(the, nutMo, vien);
            }
        });
        JPanel khung = new JPanel();
        khung.setOpaque(false);
        khung.setLayout(new OverlayLayout(khung));
        nutMo.setAlignmentX(Component.CENTER_ALIGNMENT);
        nutMo.setAlignmentY(Component.CENTER_ALIGNMENT);
        nutMo.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        the.setAlignmentX(Component.CENTER_ALIGNMENT);
        the.setAlignmentY(Component.CENTER_ALIGNMENT);
        khung.add(nutMo);
        khung.add(the);
        return khung;
    }

    // Hiện viền tương tác khi rê chuột hoặc dùng Tab để chọn thẻ.
    private void capNhatVienKpi(TheBoGocPanel the, JButton nutMo, Color vien) {
        the.setMauVienBoGoc(nutMo.isFocusOwner() || nutMo.getModel().isRollover() ? MAU_XANH : vien);
    }

    // Đặt số chưa đọc cạnh tiêu đề và nút đánh dấu ở mép phải.
    private JPanel taoKhoiThongBao() {
        TheBoGocPanel the = new TheBoGocPanel(new BorderLayout(0, 10), 7, Color.WHITE, MAU_VIEN);
        the.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        JPanel dau = new JPanel(new GridBagLayout());
        dau.setOpaque(false);

        // Căn cùng baseline, mép chữ tiêu đề thẳng với nội dung bên dưới.
        GridBagConstraints viTri = new GridBagConstraints();
        viTri.gridy = 0;
        viTri.anchor = GridBagConstraints.BASELINE_LEADING;
        dau.add(taoNhan("Thông báo mới & Dữ liệu vừa được phân công", 14, true, MAU_CHU), viTri);
        viTri.insets.left = 8;
        lblChuaDoc.setVisible(false);
        dau.add(lblChuaDoc, viTri);
        viTri.insets.left = 0;
        viTri.weightx = 1;
        viTri.fill = GridBagConstraints.HORIZONTAL;
        dau.add(Box.createHorizontalGlue(), viTri);

        cauHinhNut(btnDanhDau, false);
        btnDanhDau.setEnabled(false);
        btnDanhDau.addActionListener(e -> taiDuLieu(true));
        viTri.weightx = 0;
        viTri.fill = GridBagConstraints.NONE;
        viTri.insets.left = 12;
        dau.add(btnDanhDau, viTri);
        cauHinhNut(btnXemTatCa, false);
        btnXemTatCa.setVisible(false);
        btnXemTatCa.addActionListener(e -> doiCheDoThongBao());
        viTri.insets.left = 8;
        dau.add(btnXemTatCa, viTri);
        the.add(dau, BorderLayout.NORTH);
        the.add(pnlDanhSach, BorderLayout.CENTER);
        return the;
    }

    // Hiển thị số xe xử lý trong ngày và ca làm của nhân viên.
    private JPanel taoKhoiHieuSuat() {
        TheBoGocPanel the = new TheBoGocPanel(null, 7, Color.WHITE, MAU_VIEN);
        the.setLayout(new BoxLayout(the, BoxLayout.Y_AXIS));
        the.setPreferredSize(new Dimension(330, 240));
        the.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        themKhoi(the, taoNhan("Hiệu suất hôm nay", 13, true, MAU_CHU), 10);
        themKhoi(the, taoDongHieuSuat("Đã kiểm tra ban đầu", lblDaKiemTra), 10);
        themKhoi(the, taoDongHieuSuat("Báo giá khách đồng ý", lblDaDuyetGia), 10);
        themKhoi(the, taoDongHieuSuat("Đã nghiệm thu đạt", lblDaNghiemThu), 0);
        the.add(Box.createVerticalGlue());
        return the;
    }

    // Canh tên chỉ số bên trái và giá trị bên phải.
    private JPanel taoDongHieuSuat(String ten, JLabel giaTri) {
        JPanel dong = new JPanel(new BorderLayout(8, 0));
        dong.setOpaque(false);
        dong.add(taoNhan(ten, 12, false, MAU_PHU), BorderLayout.CENTER);
        dong.add(giaTri, BorderLayout.EAST);
        return dong;
    }

    // Làm mới khi mở màn và khi bộ hẹn giờ của MainFrame chạy.
    public void lamMoi() {
        taiDuLieu(false);
    }

    // Mở rộng theo yêu cầu, thu gọn ngay từ danh sách đang có.
    private void doiCheDoThongBao() {
        if (dangTai) {
            return;
        }
        xemTatCaThongBao = !xemTatCaThongBao;
        if (xemTatCaThongBao) {
            taiDuLieu(false);
        } else {
            hienDanhSachThongBao();
        }
    }

    // Truy vấn ở luồng nền và cập nhật các thành phần Swing trên EDT.
    private void taiDuLieu(boolean danhDauTatCa) {
        if (dangTai) {
            if (danhDauTatCa) {
                choDanhDauTatCa = true;
                btnDanhDau.setEnabled(false);
            }
            return;
        }
        dangTai = true;
        btnXemTatCa.setEnabled(false);
        boolean layTatCa = xemTatCaThongBao;
        if (danhDauTatCa) {
            btnDanhDau.setEnabled(false);
        }
        Thread luong = new Thread(() -> {
            try {
                if (danhDauTatCa) {
                    thongBaoDAO.danhDauTatCaDaDoc(taiKhoan.getNhanVien().getMaNhanVien());
                }
                TongQuanKiemTra duLieu = tongQuanDAO.layTongQuan(taiKhoan.getNhanVien().getMaNhanVien(), layTatCa);
                SwingUtilities.invokeLater(() -> {
                    dangTai = false;
                    hienDuLieu(duLieu);
                    if (danhDauTatCa) {
                        lamMoiChamDo.run();
                    }
                    xuLyDanhDauDangCho();
                });
            } catch (SQLException ex) {
                SwingUtilities.invokeLater(() -> {
                    dangTai = false;
                    lblGoiY.setText("Không cập nhật được tổng quan. Hệ thống sẽ thử lại.");
                    lblGoiY.setToolTipText(ex.getMessage());
                    btnDanhDau.setEnabled(lblChuaDoc.isVisible());
                    xemTatCaThongBao = dangHienTatCaThongBao;
                    btnXemTatCa.setEnabled(true);
                    xuLyDanhDauDangCho();
                });
            }
        }, "garage-tong-quan-kiem-tra");
        luong.setDaemon(true);
        luong.start();
    }

    // Tiếp nhận thao tác đánh dấu nếu người dùng bấm khi màn đang làm mới.
    private void xuLyDanhDauDangCho() {
        if (choDanhDauTatCa) {
            choDanhDauTatCa = false;
            taiDuLieu(true);
        }
    }

    // Điền số liệu SQL và tạo một dòng cho mỗi thông báo chưa đọc.
    private void hienDuLieu(TongQuanKiemTra duLieu) {
        lblChoKiemTra.setText(dinhDangSo(duLieu.getSoChoKiemTra()));
        lblTreHan.setText(dinhDangSo(duLieu.getSoTreHan()));
        lblChoChotGia.setText(dinhDangSo(duLieu.getSoChoChotGia()));
        lblChoNghiemThu.setText(dinhDangSo(duLieu.getSoChoNghiemThu()));
        lblDaKiemTra.setText(dinhDangSo(duLieu.getSoDaKiemTra()) + " xe");
        lblDaDuyetGia.setText(dinhDangSo(duLieu.getSoDaDuyetGia()) + " xe");
        lblDaNghiemThu.setText(dinhDangSo(duLieu.getSoDaNghiemThu()) + " xe");

        int soChuaDoc = duLieu.getSoChuaDoc();
        lblChuaDoc.setText(soChuaDoc + " chưa đọc");
        lblChuaDoc.setVisible(soChuaDoc > 0);
        btnDanhDau.setEnabled(soChuaDoc > 0);
        lblGoiY.setToolTipText(null);
        lblGoiY.setText(soChuaDoc > 0
                ? "Bước tiếp theo: Bạn có " + soChuaDoc + " thông báo mới. Mở phiếu kiểm tra hoặc nghiệm thu bên dưới."
                : "Bước tiếp theo: Mở Phiếu kiểm tra hoặc Nghiệm thu xe để xem công việc được giao.");
        soThongBaoChuaDoc = soChuaDoc;
        thongBaoHienTai = duLieu.getDanhSachThongBao();
        if (soChuaDoc <= SO_THONG_BAO_XEM_TRUOC && thongBaoHienTai.size() <= SO_THONG_BAO_XEM_TRUOC) {
            xemTatCaThongBao = false;
        }
        hienDanhSachThongBao();
    }

    private void hienDanhSachThongBao() {
        pnlDanhSach.removeAll();
        int soDong = xemTatCaThongBao ? thongBaoHienTai.size()
                : Math.min(SO_THONG_BAO_XEM_TRUOC, thongBaoHienTai.size());
        for (int i = 0; i < soDong; i++) {
            if (i > 0) {
                pnlDanhSach.add(Box.createVerticalStrut(10));
            }
            themKhoi(pnlDanhSach, taoDongThongBao(thongBaoHienTai.get(i)), 0);
        }
        if (soDong == 0) {
            themKhoi(pnlDanhSach, taoNhan("Bạn đã đọc hết thông báo.", 12, false, MAU_PHU), 0);
        }
        dangHienTatCaThongBao = xemTatCaThongBao;
        btnXemTatCa.setText(xemTatCaThongBao ? "Thu gọn" : "Xem tất cả");
        btnXemTatCa.setVisible(soThongBaoChuaDoc > SO_THONG_BAO_XEM_TRUOC || thongBaoHienTai.size() > SO_THONG_BAO_XEM_TRUOC);
        btnXemTatCa.setEnabled(!dangTai);
        revalidate();
        repaint();
    }

    // Tạo thẻ thông báo và mở mục tương ứng trong MainFrame.
    private JPanel taoDongThongBao(ThongBao thongBao) {
        String maMan = "KT_PHIEU";
        String nhan = "PHIẾU MỚI";
        String tenNut = "Mở kiểm tra ngay";
        Color mauNhan = MAU_DO;
        switch (thongBao.getLoai()) {
            case "NGHIEM_THU" -> {
                maMan = "KT_NGHIEM_THU";
                nhan = "CHỜ NGHIỆM THU";
                tenNut = "Mở nghiệm thu";
                mauNhan = MAU_XANH;
            }
            case "BAO_GIA", "PHAT_SINH" -> {
                maMan = "KT_BAO_GIA";
                nhan = "BÁO GIÁ";
                tenNut = "Mở báo giá";
                mauNhan = MAU_XANH;
            }
            case "KIEM_TRA", "TIEP_NHAN", "HANG_CHO" -> { }
            default -> {
                maMan = "";
                nhan = "THÔNG BÁO";
            }
        }

        TheBoGocPanel the = new TheBoGocPanel(new BorderLayout(12, 0), 6, ThemeFlatLaf.MAU_DO_THE_TB, MAU_VIEN_DO);
        the.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        JPanel chu = taoCot();
        JPanel dongDau = new JPanel(new BorderLayout(8, 0));
        dongDau.setOpaque(false);
        JPanel loaiTin = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        loaiTin.setOpaque(false);
        loaiTin.add(new JLabel(BieuTuongUtil.iconChamTron(9, MAU_DO)));
        loaiTin.add(taoNhanMau(nhan, mauNhan, 11, 4));
        dongDau.add(loaiTin, BorderLayout.WEST);
        JLabel tieuDe = taoNhan(thongBao.getTieuDe(), 12, true, MAU_CHU);
        tieuDe.setToolTipText(thongBao.getTieuDe());
        tieuDe.setPreferredSize(new Dimension(0, tieuDe.getPreferredSize().height));
        dongDau.add(tieuDe, BorderLayout.CENTER);
        themKhoi(chu, dongDau, 4);
        JLabel noiDung = taoNhan(thongBao.getNoiDung(), 11, false, MAU_PHU);
        noiDung.setToolTipText(thongBao.getNoiDung());
        noiDung.setPreferredSize(new Dimension(0, noiDung.getPreferredSize().height));
        themKhoi(chu, noiDung, 0);
        the.add(chu, BorderLayout.CENTER);

        if (!maMan.isEmpty()) {
            JButton nutMo = ThemeFlatLaf.taoNutChinh(tenNut);
            cauHinhNut(nutMo, true);
            nutMo.setToolTipText(thongBao.getMaLienKet());
            nutMo.addActionListener(e -> moManHinh.accept(thongBao));
            JPanel viTriNut = new JPanel(new GridBagLayout());
            viTriNut.setOpaque(false);
            viTriNut.add(nutMo);
            the.add(viTriNut, BorderLayout.EAST);
        }
        return the;
    }

    // Dùng nút FlatLaf sẵn có và đặt lại kích thước, font, bán kính theo Figma.
    private void cauHinhNut(JButton nut, boolean laNutChinh) {
        nut.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        nut.putClientProperty(FlatClientProperties.STYLE, laNutChinh
                ? "arc: 10; margin: 6,13,6,13; hoverBackground: #0D5242; pressedBackground: #093F33"
                : "arc: 10; margin: 6,13,6,13; borderColor: #D1DFDC; hoverBackground: #F2F5F4");
    }

    // Tạo cột Swing trong suốt dùng cho bố cục theo chiều dọc.
    private static JPanel taoCot() {
        JPanel cot = new JPanel();
        cot.setLayout(new BoxLayout(cot, BoxLayout.Y_AXIS));
        cot.setOpaque(false);
        return cot;
    }

    // Cho mỗi khối giãn ngang và giữ chiều cao vừa đủ nội dung.
    private static void themKhoi(JPanel cot, JComponent khoi, int khoangDuoi) {
        khoi.setAlignmentX(LEFT_ALIGNMENT);
        khoi.setMaximumSize(new Dimension(Integer.MAX_VALUE, khoi.getPreferredSize().height));
        cot.add(khoi);
        if (khoangDuoi > 0) {
            cot.add(Box.createVerticalStrut(khoangDuoi));
        }
    }

    // Tạo nhãn với kiểu chữ và màu được chỉ định.
    private static JLabel taoNhan(String noiDung, int coChu, boolean chuDam, Color mau) {
        JLabel nhan = new JLabel(noiDung);
        nhan.setFont(ThemeFlatLaf.FONT_CHU_THUONG.deriveFont(chuDam ? Font.BOLD : Font.PLAIN, (float) coChu));
        nhan.setForeground(mau);
        return nhan;
    }

    // Dùng nhãn bo góc của dự án cho chấm đếm và loại thông báo.
    private static NhanBoGocLabel taoNhanMau(String noiDung, Color nen, int coChu, int boGoc) {
        NhanBoGocLabel nhan = new NhanBoGocLabel(noiDung, boGoc, nen, Color.WHITE, null, 1, 6);
        nhan.setFont(ThemeFlatLaf.FONT_CHU_DAM.deriveFont((float) coChu));
        return nhan;
    }

    // Thêm số 0 trước giá trị một chữ số như mẫu Figma.
    private static String dinhDangSo(int giaTri) {
        return String.format(Locale.ROOT, "%02d", giaTri);
    }
}
