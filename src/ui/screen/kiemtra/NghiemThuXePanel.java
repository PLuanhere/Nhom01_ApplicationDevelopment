package ui.screen.kiemtra;

import com.formdev.flatlaf.FlatClientProperties;
import dao.NghiemThuXeDAO;
import dao.NghiemThuXeDAO.DongPhieuCho;
import entity.PhieuNghiemThu;
import entity.PhieuSuaChua;
import entity.PhieuTiepNhan;
import ui.component.PhanTrangPanel;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import ui.component.DongBangPanel;
import ui.component.BangTuyBienPanel;
import utils.DinhDangUtil;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.sql.SQLException;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

// Điều hướng giữa hàng chờ và chi tiết của màn 02.6.
public class NghiemThuXePanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final String[] TEN_COT = {
        "PHIẾU SỬA CHỮA / TIẾP NHẬN", "KHÁCH HÀNG", "XE / BIỂN SỐ", "BÁO XONG LÚC", "HẠNG MỤC CHỜ",
        "LƯỢT NGHIỆM THU", "THAO TÁC"
    };
    private static final double[] DO_RONG_COT = {21, 13, 16, 13, 10, 13, 14};
    private final NghiemThuXeDAO nghiemThuDAO = new NghiemThuXeDAO();
    private final PhanTrangPanel phanTrang = new PhanTrangPanel(0);
    private final JTextField txtTim = ThemeFlatLaf.taoOTimKiem("Tìm biển số hoặc mã phiếu...", 0);
    private final JButton btnLamMoi = ThemeFlatLaf.taoNutPhu("Làm mới");
    private final BangTuyBienPanel danhSachPanel = new BangTuyBienPanel(taoDauBang());
    private final JPanel manDanhSach;
    private final Timer henTimKiem;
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
        manDanhSach = taoManDanhSach();
        btnLamMoi.addActionListener(suKien -> taiTrang(trangHienTai));
        henTimKiem = new Timer(250, suKien -> taiTrang(1));
        henTimKiem.setRepeats(false);
        txtTim.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent suKien) {
                doiTuKhoa();
            }
            @Override public void removeUpdate(DocumentEvent suKien) {
                doiTuKhoa();
            }
            @Override public void changedUpdate(DocumentEvent suKien) {
                doiTuKhoa();
            }
        });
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
        henTimKiem.stop();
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

    // Đổi từ khóa thì về trang đầu và bỏ kết quả truy vấn cũ đang chạy.
    private void doiTuKhoa() {
        lanTaiDuLieu++;
        trangHienTai = 1;
        hienTrangThaiDanhSach("Đang tìm phiếu nghiệm thu…");
        henTimKiem.restart();
    }

    // Đọc một trang ngoài luồng vẽ và bỏ kết quả của yêu cầu tải cũ.
    private void taiTrang(int trang) {
        henTimKiem.stop();
        int lanTai = ++lanTaiDuLieu;
        String tuKhoa = txtTim.getText().strip();
        if (!SwingUtilities.isDescendingFrom(manDanhSach, this)) {
            chuyenNoiDung(manDanhSach);
        }
        btnLamMoi.setEnabled(false);
        hienTrangThaiDanhSach("Đang tải danh sách nghiệm thu…");
        chayNen(() -> {
            try {
                int tong = nghiemThuDAO.demPhieuCho(tuKhoa);
                int soDong = PhanTrangPanel.SO_DONG_MOI_TRANG;
                int trangHopLe = Math.max(1, Math.min(trang, (tong + soDong - 1) / soDong));
                List<DongPhieuCho> danhSach = nghiemThuDAO.layPhieuCho(trangHopLe, soDong, tuKhoa);
                SwingUtilities.invokeLater(() -> {
                    if (lanTai == lanTaiDuLieu) {
                        btnLamMoi.setEnabled(true);
                        trangHienTai = trangHopLe;
                        hienThiDanhSach(danhSach, tong, !tuKhoa.isEmpty());
                    }
                });
            } catch (SQLException loi) {
                SwingUtilities.invokeLater(() -> {
                    if (lanTai == lanTaiDuLieu) {
                        btnLamMoi.setEnabled(true);
                        hienTrangThaiDanhSach("Không tải được danh sách nghiệm thu. Vui lòng thử lại.");
                    }
                });
            }
        });
    }

    // Giữ nguyên ô tìm kiếm khi tải, đổi trang hoặc thay kết quả.
    private JPanel taoManDanhSach() {
        JPanel trang = new JPanel(new BorderLayout(0, 12));
        trang.setBackground(Color.WHITE);
        trang.setBorder(BorderFactory.createEmptyBorder(15, 22, 15, 22));
        JPanel tieuDe = new JPanel();
        tieuDe.setOpaque(false);
        tieuDe.setLayout(new BoxLayout(tieuDe, BoxLayout.Y_AXIS));
        tieuDe.add(taoNhan("Danh sách xe chờ nghiệm thu", true));
        tieuDe.add(taoNhan("Chọn một phiếu đã sửa xong để đánh giá từng hạng mục.", false));
        trang.add(tieuDe, BorderLayout.NORTH);

        JPanel thanhTim = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        thanhTim.setOpaque(false);
        txtTim.setPreferredSize(new Dimension(320, 34));
        txtTim.getAccessibleContext().setAccessibleName("Tìm biển số hoặc mã phiếu");
        thanhTim.add(txtTim);
        thanhTim.add(Box.createHorizontalStrut(8));
        btnLamMoi.putClientProperty(FlatClientProperties.MINIMUM_WIDTH, 108);
        thanhTim.add(btnLamMoi);
        TheBoGocPanel the = new TheBoGocPanel(new BorderLayout(0, 12), 7, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        the.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        the.add(thanhTim, BorderLayout.NORTH);
        danhSachPanel.setBorder(BorderFactory.createLineBorder(ThemeFlatLaf.MAU_VIEN));
        the.add(danhSachPanel, BorderLayout.CENTER);
        the.add(phanTrang, BorderLayout.SOUTH);
        trang.add(the, BorderLayout.CENTER);
        return trang;
    }

    // Chỉ thay các dòng kết quả để không mất con trỏ khi đang gõ.
    private void hienThiDanhSach(List<DongPhieuCho> danhSach, int tong, boolean coTuKhoa) {
        danhSachPanel.xoaDuLieu();
        if (danhSach.isEmpty()) {
            String thongBao = coTuKhoa ? "Không tìm thấy phiếu chờ nghiệm thu phù hợp."
                    : "Không có phiếu chờ nghiệm thu.";
            themDongThongTin(thongBao);
        }
        for (DongPhieuCho duLieu : danhSach) {
            danhSachPanel.themDong(taoDongDanhSach(duLieu));
        }
        danhSachPanel.capNhatHienThi();
        phanTrang.capNhatDuLieu(trangHienTai, tong);
        phanTrang.setVisible(true);
        manDanhSach.revalidate();
        manDanhSach.repaint();
    }

    // Giữ thanh tìm kiếm và tiêu đề cột khi hiển thị trạng thái tải hoặc lỗi.
    private void hienTrangThaiDanhSach(String chu) {
        phanTrang.setVisible(false);
        danhSachPanel.xoaDuLieu();
        themDongThongTin(chu);
        manDanhSach.revalidate();
        manDanhSach.repaint();
    }

    // Căn thông báo trống, tải hoặc lỗi giữa vùng nội dung, giữ nguyên tiêu đề cột.
    private void themDongThongTin(String chu) {
        danhSachPanel.hienThongTinGiua(chu);
    }

    // Vẽ hàng tiêu đề cố định ở ngoài vùng thay đổi dữ liệu.
    private DongBangPanel taoDauBang() {
        return DongBangPanel.taoDauBang(DO_RONG_COT, TEN_COT);
    }

    // Hiển thị mỗi thông tin dưới đúng tiêu đề cột của nó.
    private JPanel taoDongDanhSach(DongPhieuCho duLieu) {
        PhieuSuaChua phieu = duLieu.phieu();
        PhieuTiepNhan tiepNhan = phieu.getPhieuTiepNhan();
        DongBangPanel dong = new DongBangPanel(DO_RONG_COT, Color.WHITE, 52, false, true);
        String maPhieu = phieu.getMaPhieuSC() + " / " + tiepNhan.getMaPhieu();
        JLabel ma = taoNhan(maPhieu, false);
        ma.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        ma.setToolTipText(maPhieu);
        dong.themCot(ma, 0);
        String tenKhach = tiepNhan.getKhachHang().getHoTen();
        JLabel khach = taoNhan(tenKhach, false);
        khach.setToolTipText(tenKhach);
        dong.themCot(khach, 1);
        String tenXe = tiepNhan.getXe().getBienSo() + " · " + tiepNhan.getXe().ghepTenXe();
        JLabel xe = taoNhan(tenXe, false);
        xe.setToolTipText(tenXe);
        dong.themCot(xe, 2);
        dong.themCot(taoNhan(DinhDangUtil.dinhDangNgayGio(duLieu.lucBaoXong()), false), 3);
        dong.themCot(taoNhan(String.valueOf(duLieu.soHangMucCho()), false), 4);
        String luot = duLieu.soHangMucCho() == 0 ? "Chờ chốt hồ sơ" : "Nghiệm thu lần " + duLieu.luotNghiemThu();
        JLabel nhanLuot = taoNhan(luot, false);
        nhanLuot.setToolTipText(luot);
        dong.themCot(nhanLuot, 5);
        JButton nutMo = ThemeFlatLaf.taoNutChinh("Mở nghiệm thu");
        nutMo.addActionListener(suKien -> moPhieu(phieu.getMaPhieuSC()));
        dong.themCotGon(nutMo, 6);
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

    // Hàng chờ tự cuộn trong bảng; chi tiết giữ vùng cuộn toàn trang như trước.
    private void chuyenNoiDung(java.awt.Component noiDung) {
        removeAll();
        if (noiDung == manDanhSach) {
            add(manDanhSach, BorderLayout.CENTER);
            revalidate();
            repaint();
            return;
        }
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
