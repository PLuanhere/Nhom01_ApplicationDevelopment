package ui.screen.kiemtra;

import dao.NghiemThuXeDAO;
import entity.PhieuNghiemThu;
import entity.PhieuSuaChua;
import entity.PhieuTiepNhan;
import ui.component.PhanTrangPanel;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import utils.DinhDangUtil;

import java.awt.BorderLayout;
import java.awt.Color;
import java.sql.SQLException;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

// Điều hướng giữa hàng chờ và chi tiết của màn 02.6.
public class NghiemThuXePanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private final NghiemThuXeDAO nghiemThuDAO = new NghiemThuXeDAO();
    private final PhanTrangPanel phanTrang = new PhanTrangPanel(0);
    private final Consumer<String> capNhatTieuDe;
    private final Runnable lamMoiThongBao;
    private ChiTietNghiemThuPanel chiTietPanel;
    private int trangHienTai = 1;
    private int lanTaiDuLieu;

    public NghiemThuXePanel(Consumer<String> capNhatTieuDe, Runnable lamMoiThongBao) {
        super(new BorderLayout());
        this.capNhatTieuDe = capNhatTieuDe;
        this.lamMoiThongBao = lamMoiThongBao;
        setBackground(Color.WHITE);
        phanTrang.datSuKienChuyenTrang(this::taiTrang);
    }

    // Mở hàng chờ của nhân viên kiểm tra.
    public void moDanhSach() {
        chiTietPanel = null;
        capNhatTieuDe.accept("Nghiệm thu xe");
        taiTrang(trangHienTai);
    }

    // Giữ bản đang nhập khi người dùng chuyển mục trong lúc lưu hoặc chưa xác nhận bỏ thay đổi.
    public boolean coTheDoiMuc() {
        return chiTietPanel == null || chiTietPanel.coTheRoiTrang();
    }

    // Mở trực tiếp phiếu từ hàng chờ hoặc thông báo nghiệm thu.
    public void moPhieu(String maPhieuSuaChua) {
        if (maPhieuSuaChua == null || maPhieuSuaChua.isBlank()) {
            return;
        }
        chiTietPanel = null;
        int lanTai = ++lanTaiDuLieu;
        chuyenNoiDung(taoNhan("Đang tải chi tiết nghiệm thu…", false));
        chayNen(() -> {
            try {
                PhieuNghiemThu phieu = nghiemThuDAO.layChiTiet(maPhieuSuaChua);
                SwingUtilities.invokeLater(() -> {
                    if (lanTai == lanTaiDuLieu) {
                        hienThiChiTiet(phieu);
                    }
                });
            } catch (SQLException loi) {
                baoLoiTai(lanTai, loi);
            }
        });
    }

    // Đọc một trang ngoài luồng vẽ và bỏ kết quả của yêu cầu tải cũ.
    private void taiTrang(int trang) {
        int lanTai = ++lanTaiDuLieu;
        chuyenNoiDung(taoNhan("Đang tải danh sách nghiệm thu…", false));
        chayNen(() -> {
            try {
                int tong = nghiemThuDAO.demPhieuCho();
                int soDong = PhanTrangPanel.SO_DONG_MOI_TRANG;
                int trangHopLe = Math.max(1, Math.min(trang, (tong + soDong - 1) / soDong));
                List<PhieuSuaChua> danhSach = nghiemThuDAO.layPhieuCho(trangHopLe, soDong);
                SwingUtilities.invokeLater(() -> {
                    if (lanTai == lanTaiDuLieu) {
                        trangHienTai = trangHopLe;
                        hienThiDanhSach(danhSach, tong);
                    }
                });
            } catch (SQLException loi) {
                baoLoiTai(lanTai, loi);
            }
        });
    }

    // Tạo danh sách điều hướng tới các phiếu chờ.
    private void hienThiDanhSach(List<PhieuSuaChua> danhSach, int tong) {
        JPanel trang = new JPanel(new BorderLayout(0, 12));
        trang.setBackground(Color.WHITE);
        trang.setBorder(BorderFactory.createEmptyBorder(15, 22, 15, 22));
        JPanel tieuDe = new JPanel();
        tieuDe.setOpaque(false);
        tieuDe.setLayout(new BoxLayout(tieuDe, BoxLayout.Y_AXIS));
        tieuDe.add(taoNhan("Danh sách xe chờ nghiệm thu", true));
        tieuDe.add(taoNhan("Chọn một phiếu đã sửa xong để đánh giá từng hạng mục.", false));
        trang.add(tieuDe, BorderLayout.NORTH);

        JPanel danhSachPanel = new JPanel();
        danhSachPanel.setOpaque(false);
        danhSachPanel.setLayout(new BoxLayout(danhSachPanel, BoxLayout.Y_AXIS));
        if (danhSach.isEmpty()) {
            danhSachPanel.add(taoNhan("Không có phiếu chờ nghiệm thu.", false));
        }
        for (PhieuSuaChua phieu : danhSach) {
            danhSachPanel.add(taoDongDanhSach(phieu));
        }
        phanTrang.capNhatDuLieu(trangHienTai, tong);
        TheBoGocPanel the = new TheBoGocPanel(new BorderLayout(0, 12), 7, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        the.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        the.add(danhSachPanel, BorderLayout.CENTER);
        the.add(phanTrang, BorderLayout.SOUTH);
        JPanel than = new JPanel(new BorderLayout());
        than.setOpaque(false);
        than.add(the, BorderLayout.NORTH);
        trang.add(than, BorderLayout.CENTER);
        chuyenNoiDung(trang);
    }

    // Hiển thị mã phiếu, xe, khách hàng và nút mở đúng hồ sơ.
    private JPanel taoDongDanhSach(PhieuSuaChua phieu) {
        PhieuTiepNhan tiepNhan = phieu.getPhieuTiepNhan();
        JPanel dong = new JPanel(new BorderLayout(12, 0));
        dong.setOpaque(false);
        dong.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, ThemeFlatLaf.MAU_VIEN),
                BorderFactory.createEmptyBorder(8, 0, 8, 0)));
        String tenXe = tiepNhan.getXe().ghepTenXe();
        JLabel nhan = taoNhan(phieu.getMaPhieuSC() + " · " + tiepNhan.getMaPhieu() + " · "
                + tiepNhan.getXe().getBienSo() + " · " + tenXe + " · " + tiepNhan.getKhachHang().getHoTen(), false);
        dong.add(nhan, BorderLayout.CENTER);
        JPanel hanVaNut = new JPanel(new BorderLayout(12, 0));
        hanVaNut.setOpaque(false);
        hanVaNut.add(taoNhan(DinhDangUtil.dinhDangNgayGio(phieu.getHanHoanThanh()), false), BorderLayout.WEST);
        JButton nutMo = ThemeFlatLaf.taoNutChinh("Mở nghiệm thu");
        nutMo.addActionListener(suKien -> moPhieu(phieu.getMaPhieuSC()));
        hanVaNut.add(nutMo, BorderLayout.EAST);
        dong.add(hanVaNut, BorderLayout.EAST);
        return dong;
    }

    // Gắn phiếu vừa tải vào chi tiết và cập nhật breadcrumb.
    private void hienThiChiTiet(PhieuNghiemThu phieu) {
        String maPhieu = phieu.getPhieuSuaChua().getPhieuTiepNhan().getMaPhieu();
        if (isShowing()) {
            capNhatTieuDe.accept("Nghiệm thu xe · " + maPhieu);
        }
        chiTietPanel = new ChiTietNghiemThuPanel(phieu, nghiemThuDAO, this::moDanhSach, () -> {
            moDanhSach();
            lamMoiThongBao.run();
        });
        chuyenNoiDung(chiTietPanel);
    }

    // Áp dụng nền trắng và cuộn dọc cho cả màn hàng chờ lẫn chi tiết.
    private void chuyenNoiDung(java.awt.Component noiDung) {
        removeAll();
        JPanel nen = new JPanel(new BorderLayout());
        nen.setBackground(Color.WHITE);
        nen.add(noiDung, BorderLayout.NORTH);
        JScrollPane cuon = new JScrollPane(nen, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        cuon.setBorder(BorderFactory.createEmptyBorder());
        cuon.getVerticalScrollBar().setUnitIncrement(16);
        add(cuon, BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    // Cho phép tải lại khi kết nối lỗi hoặc hồ sơ đã rời hàng chờ.
    private void baoLoiTai(int lanTai, SQLException loi) {
        SwingUtilities.invokeLater(() -> {
            if (lanTai != lanTaiDuLieu) {
                return;
            }
            JPanel the = new JPanel(new BorderLayout(12, 0));
            the.setOpaque(false);
            the.setBorder(BorderFactory.createEmptyBorder(15, 22, 15, 22));
            the.add(taoNhan("Không tải được dữ liệu nghiệm thu.", false), BorderLayout.CENTER);
            JButton nutTaiLai = ThemeFlatLaf.taoNutPhu("Về hàng chờ");
            nutTaiLai.addActionListener(suKien -> moDanhSach());
            the.add(nutTaiLai, BorderLayout.EAST);
            chuyenNoiDung(the);
            if (isShowing()) {
                JOptionPane.showMessageDialog(this, "Không tải được dữ liệu. " + loi.getMessage(),
                        "Nghiệm thu xe", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    // Tạo nhãn theo kiểu chữ dùng chung của ứng dụng.
    private JLabel taoNhan(String chu, boolean tieuDe) {
        JLabel nhan = new JLabel(chu);
        nhan.setFont(tieuDe ? ThemeFlatLaf.FONT_TIEU_DE_LON : ThemeFlatLaf.FONT_CHU_THUONG);
        nhan.setForeground(tieuDe ? ThemeFlatLaf.MAU_CHU_CHINH : ThemeFlatLaf.MAU_CHU_PHU);
        return nhan;
    }

    // Chạy JDBC trên luồng nền để không khóa thao tác Swing.
    private void chayNen(Runnable congViec) {
        Thread luong = new Thread(congViec, "hoi-du-lieu-nghiem-thu");
        luong.setDaemon(true);
        luong.start();
    }
}
