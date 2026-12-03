package ui.screen.kiemtra;

import com.formdev.flatlaf.FlatClientProperties;
import dao.NghiemThuXeDAO;
import entity.ChiTietSuaChua;
import entity.NhanVien;
import entity.PhieuNghiemThu;
import entity.PhieuNghiemThu.DongNghiemThu;
import entity.PhieuTiepNhan;
import session.SessionNguoiDung;
import ui.component.NhanBoGocLabel;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import utils.BieuTuongUtil;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.SwingConstants;
import javax.swing.text.View;

// Bố cục và thao tác nghiệm thu từng hạng mục của frame 02.6.
public class ChiTietNghiemThuPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final String DAT = NghiemThuXeDAO.DAT;
    private static final String CHUA_DAT = NghiemThuXeDAO.CHUA_DAT;
    private static final String CHUA_CHON = "CHUA_NGHIEM_THU";
    private static final Color MAU_DONG_CHUA_DAT = new Color(0xFFF5F5);
    private static final Color MAU_TIEU_DE_BANG = new Color(0xE8EFED);
    private static final int[] TI_LE_COT = {25, 21, 15, 39};

    private final PhieuNghiemThu phieu;
    private final NghiemThuXeDAO nghiemThuDAO;
    private final Runnable sauKhiLuu;
    private final JPanel bang = new JPanel(new GridBagLayout());
    private final JPanel oThongKe = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
    private final JButton nutLuu = ThemeFlatLaf.taoNutChinh("");
    private final JTextArea quyTacTra = taoVanBan("", ThemeFlatLaf.FONT_CHU_NHO, ThemeFlatLaf.MAU_CHU_CHINH);
    private final List<DongNhap> cacDong = new ArrayList<>();
    private boolean dangLuu;

    public ChiTietNghiemThuPanel(PhieuNghiemThu phieu, NghiemThuXeDAO nghiemThuDAO,
            Runnable quayLai, Runnable sauKhiLuu) {
        super(new BorderLayout());
        this.phieu = phieu;
        this.nghiemThuDAO = nghiemThuDAO;
        this.sauKhiLuu = sauKhiLuu;
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(15, 22, 15, 22));

        JPanel noiDung = taoCot();
        noiDung.add(taoTieuDe(quayLai));
        noiDung.add(Box.createVerticalStrut(12));
        noiDung.add(taoCacBuoc());
        noiDung.add(Box.createVerticalStrut(12));
        noiDung.add(taoThongTinXe());
        noiDung.add(Box.createVerticalStrut(12));
        noiDung.add(taoThanTrang());
        add(noiDung, BorderLayout.NORTH);
        capNhatTrangThai();
    }

    // Chặn việc rời màn trong khi lưu và xác nhận khi có dữ liệu chưa lưu.
    public boolean coTheRoiTrang() {
        if (dangLuu) {
            return false;
        }
        for (DongNhap dong : cacDong) {
            if (dong.daThayDoi()) {
                return JOptionPane.showConfirmDialog(this, "Bỏ các thay đổi nghiệm thu chưa lưu?",
                        "Nghiệm thu xe", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
            }
        }
        return true;
    }

    // Đặt nút quay lại, tiêu đề và bộ đếm trên cùng một trục.
    private JPanel taoTieuDe(Runnable quayLai) {
        JPanel hang = new JPanel(new BorderLayout(10, 0));
        hang.setOpaque(false);
        JButton nutQuayLai = ThemeFlatLaf.taoNutPhu("Quay lại");
        nutQuayLai.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        nutQuayLai.setForeground(ThemeFlatLaf.MAU_CHINH);
        nutQuayLai.setIcon(BieuTuongUtil.iconMuiTenTrai(13, ThemeFlatLaf.MAU_CHINH));
        nutQuayLai.setIconTextGap(4);
        nutQuayLai.putClientProperty(FlatClientProperties.STYLE, "arc: 10; margin: 5,8,5,10");
        nutQuayLai.addActionListener(suKien -> {
            if (coTheRoiTrang()) {
                quayLai.run();
            }
        });
        String maPhieu = phieu.getPhieuSuaChua().getPhieuTiepNhan().getMaPhieu();
        JLabel tieuDe = taoNhan("Nghiệm thu sau sửa chữa · " + maPhieu + " (Lần "
                + phieu.tinhLanNghiemThu() + ")", ThemeFlatLaf.FONT_TIEU_DE_LON, ThemeFlatLaf.MAU_CHU_CHINH);
        oThongKe.setOpaque(false);
        JPanel benPhai = new JPanel(new GridBagLayout());
        benPhai.setOpaque(false);
        benPhai.add(oThongKe);
        hang.add(nutQuayLai, BorderLayout.WEST);
        hang.add(tieuDe, BorderLayout.CENTER);
        hang.add(benPhai, BorderLayout.EAST);
        return hang;
    }

    // Căn giữa dọc và dàn đều khoảng trống giữa sáu bước theo Figma.
    private JPanel taoCacBuoc() {
        String[] cacBuoc = {"1 Tiếp nhận", "2 Kiểm tra & Báo giá", "3 Sửa chữa",
                "4 Nghiệm thu", "5 Hóa đơn & Thu tiền", "6 Bàn giao"};
        TheBoGocPanel thanh = taoThe(new BorderLayout(), 6, 12, 14, 12, 14);
        JPanel hang = new JPanel();
        hang.setOpaque(false);
        hang.setLayout(new BoxLayout(hang, BoxLayout.X_AXIS));
        for (int viTri = 0; viTri < cacBuoc.length; viTri++) {
            if (viTri > 0) {
                hang.add(Box.createHorizontalGlue());
            }
            Color nen = viTri == 3 ? ThemeFlatLaf.MAU_CHINH : ThemeFlatLaf.MAU_CHINH_NHE;
            Color chu = viTri == 3 ? Color.WHITE : ThemeFlatLaf.MAU_CHINH;
            JLabel nhan = viTri < 4 ? taoNhanBoGoc(cacBuoc[viTri], nen, chu, null, 3, 8)
                    : taoNhan(cacBuoc[viTri], ThemeFlatLaf.FONT_CHU_NHO, ThemeFlatLaf.MAU_CHU_PHU);
            hang.add(nhan);
        }
        thanh.add(hang);
        return thanh;
    }

    // Căn giữa biển số, cụm thông tin xe và nhãn trạng thái.
    private JPanel taoThongTinXe() {
        PhieuTiepNhan tiepNhan = phieu.getPhieuSuaChua().getPhieuTiepNhan();
        TheBoGocPanel the = taoThe(new BorderLayout(12, 0), 6, 9, 14, 9, 14);
        JPanel xe = taoCot();
        xe.add(taoNhan(tiepNhan.getXe().ghepTenXe() + " · " + tiepNhan.getKhachHang().getHoTen(),
                ThemeFlatLaf.FONT_TIEU_DE_VUA, ThemeFlatLaf.MAU_CHU_CHINH));
        xe.add(Box.createVerticalStrut(1));
        String moTa = " · Toàn bộ hạng mục đã báo xong — Đối chiếu từng dòng & vật tư thực dùng";
        xe.add(taoNhan(tiepNhan.getMaPhieu() + moTa, ThemeFlatLaf.FONT_CHU_NHO, ThemeFlatLaf.MAU_CHU_PHU));
        the.add(canGiua(taoNhanBoGoc(tiepNhan.getXe().getBienSo(), ThemeFlatLaf.MAU_NEN_CHI_DOC,
                ThemeFlatLaf.MAU_CHU_CHINH, ThemeFlatLaf.MAU_VIEN, 2, 8)), BorderLayout.WEST);
        the.add(xe, BorderLayout.CENTER);
        the.add(canGiua(taoNhanBoGoc("Đang nghiệm thu", ThemeFlatLaf.MAU_XANH_HUONG_DAN_NEN,
                ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU, ThemeFlatLaf.MAU_XANH_HUONG_DAN_VIEN, 2, 8)), BorderLayout.EAST);
        return the;
    }

    // Đặt bảng và thẻ quy tắc ngang hàng, canh mép trên.
    private JPanel taoThanTrang() {
        JPanel than = new JPanel(new BorderLayout(16, 0));
        than.setOpaque(false);
        JPanel trai = new JPanel(new BorderLayout());
        JPanel phai = new JPanel(new BorderLayout());
        trai.setOpaque(false);
        phai.setOpaque(false);
        trai.add(taoTheDanhGia(), BorderLayout.NORTH);
        phai.add(taoTheQuyTac(), BorderLayout.NORTH);
        than.add(trai, BorderLayout.CENTER);
        than.add(phai, BorderLayout.EAST);
        return than;
    }

    // Tạo thẻ đánh giá, bảng bốn cột và hàng lưu.
    private JPanel taoTheDanhGia() {
        TheBoGocPanel the = taoThe(new BorderLayout(0, 10), 7, 14, 14, 14, 14);
        the.add(taoNhan("Đánh giá Đạt / Chưa đạt theo từng dòng hạng mục (Phần Đạt giữ nguyên kết quả)",
                ThemeFlatLaf.FONT_TIEU_DE_VUA, ThemeFlatLaf.MAU_CHU_CHINH), BorderLayout.NORTH);

        TheBoGocPanel vienBang = taoThe(new BorderLayout(), 5, 1, 1, 1, 1);
        bang.setOpaque(false);
        String[] tieuDe = {"HẠNG MỤC & THỢ SỬA", "VẬT TƯ THỰC DÙNG", "KẾT QUẢ", "LÝ DO CHƯA ĐẠT (NẾU CÓ)"};
        for (int cot = 0; cot < tieuDe.length; cot++) {
            JLabel nhan = taoNhan(tieuDe[cot], ThemeFlatLaf.FONT_CHU_NHO_DAM.deriveFont(10f),
                    ThemeFlatLaf.MAU_CHU_PHU);
            themO(nhan, cot, 0, MAU_TIEU_DE_BANG, 8);
        }
        for (DongNghiemThu hangMuc : phieu.getDanhSachDong()) {
            DongNhap dong = new DongNhap(hangMuc);
            cacDong.add(dong);
            dong.themVaoBang(cacDong.size());
        }
        bang.addComponentListener(new ComponentAdapter() {
            // Tính lại chiều cao dòng theo chiều rộng cột khi đổi kích thước cửa sổ.
            @Override
            public void componentResized(ComponentEvent suKien) {
                capNhatChieuRongBang();
            }
        });
        vienBang.add(bang, BorderLayout.CENTER);
        the.add(vienBang, BorderLayout.CENTER);

        JPanel hangLuu = new JPanel(new BorderLayout(10, 0));
        hangLuu.setOpaque(false);
        hangLuu.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));
        int tong = cacDong.size();
        JTextArea loiNhac = taoVanBan("Chỉ khi " + tong + "/" + tong
                + " hạng mục Đạt, hồ sơ mới chuyển sang Lễ tân lập hóa đơn.",
                ThemeFlatLaf.FONT_CHU_NHO_DAM, ThemeFlatLaf.MAU_DO_CHU);
        datDoRongVanBan(loiNhac, 380);
        loiNhac.addComponentListener(new ComponentAdapter() {
            // Điều chỉnh chiều cao lời nhắc khi nút lưu dài hơn hoặc cửa sổ nhỏ lại.
            @Override
            public void componentResized(ComponentEvent suKien) {
                datDoRongVanBan(loiNhac, loiNhac.getWidth());
            }
        });
        JPanel oLoiNhac = new JPanel(new GridBagLayout());
        oLoiNhac.setOpaque(false);
        GridBagConstraints canLoiNhac = new GridBagConstraints();
        canLoiNhac.weightx = 1;
        canLoiNhac.fill = GridBagConstraints.HORIZONTAL;
        oLoiNhac.add(loiNhac, canLoiNhac);
        hangLuu.add(oLoiNhac, BorderLayout.CENTER);
        nutLuu.addActionListener(suKien -> luuKetQua());
        hangLuu.add(nutLuu, BorderLayout.EAST);
        the.add(hangLuu, BorderLayout.SOUTH);
        return the;
    }

    // Tạo thẻ thông tin bên phải với khối ngoại lệ màu vàng.
    private JPanel taoTheQuyTac() {
        TheBoGocPanel the = taoThe(new BorderLayout(), 7, 14, 14, 14, 14);
        the.setPreferredSize(new Dimension(330, 330));
        JPanel noiDung = taoCot();
        noiDung.add(taoNhan("Quy tắc nghiệm thu & Ngoại lệ", ThemeFlatLaf.FONT_TIEU_DE_VUA,
                ThemeFlatLaf.MAU_CHU_CHINH));
        noiDung.add(Box.createVerticalStrut(8));
        noiDung.add(quyTacTra);
        noiDung.add(Box.createVerticalStrut(8));
        JTextArea quyTacLuu = taoVanBan("• Khi tất cả hạng mục đạt → Tự bật chấm đỏ sang Lễ tân để lập hóa đơn.",
                ThemeFlatLaf.FONT_CHU_NHO, ThemeFlatLaf.MAU_CHU_CHINH);
        noiDung.add(quyTacLuu);
        noiDung.add(Box.createVerticalStrut(8));
        TheBoGocPanel canhBao = new TheBoGocPanel(new BorderLayout(8, 0), 6, ThemeFlatLaf.MAU_CAM_NEN,
                ThemeFlatLaf.MAU_CAM_VIEN);
        canhBao.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        JLabel icon = new JLabel(BieuTuongUtil.iconCanhBao(15, ThemeFlatLaf.MAU_CAM_CHU));
        canhBao.add(icon, BorderLayout.WEST);
        String ten = SessionNguoiDung.daDangNhap() ? SessionNguoiDung.getTaiKhoanHienTai().getHoTen() : "";
        JTextArea thongTin = taoVanBan("Ngoại lệ hàng chờ nghiệm thu: Nếu NV kiểm tra ban đầu"
                + (ten.isBlank() ? "" : " (" + ten + ")")
                + " đang bận khi thợ báo xong, xe tự giữ trong hàng chờ nghiệm thu của chính nhân viên đó.",
                ThemeFlatLaf.FONT_CHU_NHO, ThemeFlatLaf.MAU_CAM_CHU);
        canhBao.add(thongTin, BorderLayout.CENTER);
        canhBao.setAlignmentX(Component.LEFT_ALIGNMENT);
        noiDung.add(canhBao);
        the.add(noiDung, BorderLayout.NORTH);
        datDoRongVanBan(quyTacTra, 302);
        datDoRongVanBan(quyTacLuu, 302);
        datDoRongVanBan(thongTin, 255);
        return the;
    }

    // Thêm ô vào lưới chung để tiêu đề và các dòng luôn thẳng cột.
    private JPanel themO(JComponent noiDung, int cot, int dong, Color nen, int demDoc) {
        JPanel o = new JPanel(new GridBagLayout());
        o.setBackground(nen);
        o.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(dong == 0 ? 0 : 1, 0, 0, 0, ThemeFlatLaf.MAU_VIEN),
                BorderFactory.createEmptyBorder(demDoc, 10, demDoc, 6)));
        GridBagConstraints can = new GridBagConstraints();
        can.anchor = GridBagConstraints.WEST;
        can.fill = GridBagConstraints.HORIZONTAL;
        can.weightx = 1;
        o.add(noiDung, can);

        GridBagConstraints viTri = new GridBagConstraints();
        viTri.gridx = cot;
        viTri.gridy = dong;
        viTri.fill = GridBagConstraints.BOTH;
        viTri.weightx = TI_LE_COT[cot];
        bang.add(o, viTri);
        return o;
    }

    // Giữ tỷ lệ cột của bản thiết kế và cho nội dung dài tự xuống dòng.
    private void capNhatChieuRongBang() {
        int rong = bang.getWidth();
        if (rong <= 0) {
            return;
        }
        GridBagLayout boCuc = (GridBagLayout) bang.getLayout();
        int[] doRong = new int[TI_LE_COT.length];
        for (int cot = 0; cot < doRong.length; cot++) {
            doRong[cot] = rong * TI_LE_COT[cot] / 100;
        }
        int rongNutCanThem = Math.max(0, 118 - doRong[2]);
        doRong[2] += rongNutCanThem;
        doRong[3] -= rongNutCanThem;
        if (java.util.Arrays.equals(boCuc.columnWidths, doRong)) {
            return;
        }
        boCuc.columnWidths = doRong;
        for (DongNhap dong : cacDong) {
            dong.datChieuRong(doRong);
        }
        bang.revalidate();
    }

    // Tính bộ đếm, lời nhắc và nút lưu từ các lựa chọn hiện tại.
    private void capNhatTrangThai() {
        int dat = 0;
        int chuaDat = 0;
        Set<NhanVien> cacTho = new LinkedHashSet<>();
        for (DongNhap dong : cacDong) {
            if (DAT.equals(dong.ketQua)) {
                dat++;
            } else if (CHUA_DAT.equals(dong.ketQua)) {
                chuaDat++;
                if (dong.chiTiet.getThoThucHien() != null) {
                    cacTho.add(dong.chiTiet.getThoThucHien());
                }
            }
        }
        int tong = cacDong.size();
        int chuaChon = tong - dat - chuaDat;
        oThongKe.removeAll();
        String thongKe = dat + "/" + tong + " đạt";
        if (chuaDat > 0) {
            thongKe += " · " + chuaDat + " hạng mục chưa đạt";
        }
        if (chuaChon > 0) {
            thongKe += " · " + chuaChon + " chưa đánh giá";
        }
        oThongKe.add(taoNhanBoGoc(thongKe, chuaDat > 0 ? ThemeFlatLaf.MAU_DO_NEN : ThemeFlatLaf.MAU_CHINH_NHE,
                chuaDat > 0 ? ThemeFlatLaf.MAU_DO_CHU : ThemeFlatLaf.MAU_CHINH,
                chuaDat > 0 ? ThemeFlatLaf.MAU_DO_VIEN : ThemeFlatLaf.MAU_CHINH_VIEN, 2, 8));
        oThongKe.revalidate();
        oThongKe.repaint();

        String dichTra = cacTho.size() == 1 ? cacTho.iterator().next().getHoTen() : "thợ phụ trách";
        String nhanLuu = chuaDat == 0 ? "Lưu & Chuyển lập hóa đơn"
                : "Lưu & Trả " + chuaDat + " mục chưa đạt về " + dichTra;
        nutLuu.setText(nhanLuu);
        nutLuu.setEnabled(!dangLuu && tong > 0 && chuaChon == 0);
        nutLuu.setBackground(chuaDat > 0 ? ThemeFlatLaf.MAU_CAM_DAM : ThemeFlatLaf.MAU_CHINH);
        nutLuu.putClientProperty(FlatClientProperties.STYLE, chuaDat > 0
                ? "arc: 10; margin: 7,13,7,13; hoverBackground: #B45309; pressedBackground: #92400E"
                : "arc: 10; margin: 7,13,7,13; hoverBackground: #0D5242; pressedBackground: #093F33");
        quyTacTra.setText("• " + dat + " mục Đạt được chốt giữ nguyên; "
                + (chuaDat > 0
                ? chuaDat + " mục Chưa đạt sẽ trở về danh sách “Sửa lại” (chấm đỏ) của " + dichTra + "."
                : "chỉ mục Chưa đạt mới trở về danh sách “Sửa lại” (chấm đỏ) của thợ phụ trách."));
        datDoRongVanBan(quyTacTra, 302);
    }

    // Chụp dữ liệu trên EDT, sau đó lưu JDBC trên luồng nền.
    private void luuKetQua() {
        Map<ChiTietSuaChua, String> ketQua = new LinkedHashMap<>();
        for (DongNhap dong : cacDong) {
            if (dong.daChot) {
                continue;
            }
            String lyDo = dong.oLyDo.getText().trim();
            if (CHUA_DAT.equals(dong.ketQua) && (lyDo.isBlank() || lyDo.length() > 1000)) {
                JOptionPane.showMessageDialog(this, "Nhập lý do từ 1 đến 1.000 ký tự cho “"
                        + dong.chiTiet.getTenHangMuc() + "”.", "Nghiệm thu xe", JOptionPane.WARNING_MESSAGE);
                dong.oLyDo.requestFocusInWindow();
                return;
            }
            ketQua.put(dong.chiTiet, CHUA_DAT.equals(dong.ketQua) ? lyDo : null);
        }
        datDangLuu(true);
        Thread luong = new Thread(() -> {
            try {
                nghiemThuDAO.luuKetQua(phieu, ketQua);
                SwingUtilities.invokeLater(sauKhiLuu);
            } catch (SQLException loi) {
                SwingUtilities.invokeLater(() -> {
                    datDangLuu(false);
                    JOptionPane.showMessageDialog(this, "Không lưu được nghiệm thu. " + loi.getMessage(),
                            "Nghiệm thu xe", JOptionPane.ERROR_MESSAGE);
                });
            }
        }, "luu-nghiem-thu");
        luong.setDaemon(true);
        luong.start();
    }

    // Khóa nhập trong khi giao dịch đang chạy.
    private void datDangLuu(boolean trangThai) {
        dangLuu = trangThai;
        for (DongNhap dong : cacDong) {
            dong.capNhatMau();
        }
        capNhatTrangThai();
    }

    // Tạo cột xếp dọc với nền trong suốt.
    private static JPanel taoCot() {
        JPanel cot = new JPanel();
        cot.setOpaque(false);
        cot.setLayout(new BoxLayout(cot, BoxLayout.Y_AXIS));
        return cot;
    }

    // Tạo thẻ trắng viền mảnh theo thành phần dùng chung.
    private TheBoGocPanel taoThe(java.awt.LayoutManager boCuc, int goc, int tren, int trai, int duoi, int phai) {
        TheBoGocPanel the = new TheBoGocPanel(boCuc, goc, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        the.setBorder(BorderFactory.createEmptyBorder(tren, trai, duoi, phai));
        return the;
    }

    // Bọc nhãn để chiều cao của cả thẻ không kéo giãn nền nhãn.
    private JPanel canGiua(JComponent noiDung) {
        JPanel o = new JPanel(new GridBagLayout());
        o.setOpaque(false);
        o.add(noiDung);
        return o;
    }

    // Tạo nhãn một dòng với chữ và màu theo thiết kế.
    private JLabel taoNhan(String noiDung, Font font, Color mau) {
        JLabel nhan = new JLabel(noiDung);
        nhan.setFont(font);
        nhan.setForeground(mau);
        return nhan;
    }

    // Tạo nhãn trạng thái vừa nội dung và có padding rõ ràng.
    private JLabel taoNhanBoGoc(String chu, Color nen, Color mauChu, Color vien, int demDoc, int demNgang) {
        NhanBoGocLabel nhan = new NhanBoGocLabel(chu, 4, nen, mauChu, vien, demDoc, demNgang);
        nhan.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        return nhan;
    }

    // Tạo văn bản xuống dòng theo từ, dùng chung cho mô tả và nội dung trong ô.
    private static JTextArea taoVanBan(String noiDung, Font font, Color mau) {
        JTextArea vanBan = new JTextArea(noiDung);
        vanBan.setLineWrap(true);
        vanBan.setWrapStyleWord(true);
        vanBan.setEditable(false);
        vanBan.setFocusable(false);
        vanBan.setOpaque(false);
        vanBan.setFont(font);
        vanBan.setForeground(mau);
        vanBan.setBorder(BorderFactory.createEmptyBorder());
        vanBan.setAlignmentX(Component.LEFT_ALIGNMENT);
        return vanBan;
    }

    // Tính chiều cao theo font, bề rộng thực tế và số dòng sau khi ngắt chữ.
    private static void datDoRongVanBan(JTextArea vanBan, int rong) {
        Insets dem = vanBan.getInsets();
        View hienThi = vanBan.getUI().getRootView(vanBan);
        hienThi.setSize(Math.max(1, rong - dem.left - dem.right), Integer.MAX_VALUE);
        int cao = (int) Math.ceil(hienThi.getPreferredSpan(View.Y_AXIS)) + dem.top + dem.bottom;
        vanBan.setPreferredSize(new Dimension(0, cao));
        vanBan.setMinimumSize(new Dimension(0, cao));
    }

    // Giữ các điều khiển và bản nháp của một hạng mục trong thời gian mở phiếu.
    private class DongNhap {
        private final ChiTietSuaChua chiTiet;
        private final boolean daChot;
        private final JTextArea tenHangMuc;
        private final JTextArea vatTu;
        private final JTextArea oLyDo;
        private final JButton nutKetQua = new JButton() {
            private static final long serialVersionUID = 1L;
            // Giữ icon kết quả bên trái và mũi tên mở menu bên phải.
            @Override
            protected void paintComponent(Graphics net) {
                super.paintComponent(net);
                if (!daChot) {
                    Icon muiTen = BieuTuongUtil.iconMuiTenXuong(8, getForeground());
                    muiTen.paintIcon(this, net, getWidth() - 14, (getHeight() - muiTen.getIconHeight()) / 2);
                }
            }
        };
        private final JPanel[] cacO = new JPanel[4];
        private final String ketQuaBanDau;
        private String ketQua;
        private int rongLyDo = 160;

        DongNhap(DongNghiemThu dong) {
            chiTiet = dong.getChiTiet();
            daChot = DAT.equals(chiTiet.getKetQuaNghiemThu());
            // Mục vừa sửa lại cần được đánh giá mới trước khi lưu lượt này.
            ketQuaBanDau = daChot ? DAT : CHUA_CHON;
            ketQua = ketQuaBanDau;
            NhanVien tho = chiTiet.getThoThucHien();
            String tenTho = tho == null ? "Chưa phân công" : tho.getHoTen();
            tenHangMuc = taoVanBan(chiTiet.getTenHangMuc() + " · " + tenTho,
                    ThemeFlatLaf.FONT_CHU_NHO_DAM, ThemeFlatLaf.MAU_CHU_CHINH);
            vatTu = taoVanBan(dong.getMoTaVatTu(), ThemeFlatLaf.FONT_CHU_NHO, ThemeFlatLaf.MAU_CHU_PHU);
            oLyDo = taoVanBan("", ThemeFlatLaf.FONT_CHU_NHO_DAM, ThemeFlatLaf.MAU_DO_CHU);
            oLyDo.addFocusListener(new FocusAdapter() {
                // Chỉ hiện caret và viền focus khi đang nhập.
                @Override
                public void focusGained(FocusEvent suKien) {
                    capNhatVienLyDo();
                }

                @Override
                public void focusLost(FocusEvent suKien) {
                    capNhatVienLyDo();
                }
            });
            oLyDo.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
                // Đo lại ô lý do mỗi khi nội dung thay đổi.
                @Override
                public void insertUpdate(javax.swing.event.DocumentEvent suKien) {
                    capNhatVienLyDo();
                }

                @Override
                public void removeUpdate(javax.swing.event.DocumentEvent suKien) {
                    capNhatVienLyDo();
                }

                @Override
                public void changedUpdate(javax.swing.event.DocumentEvent suKien) {
                    capNhatVienLyDo();
                }
            });
        }

        // Tạo các ô của dòng, với nút chọn vừa bằng chiều dài nhãn.
        private void themVaoBang(int viTri) {
            cacO[0] = themO(tenHangMuc, 0, viTri, Color.WHITE, 9);
            cacO[1] = themO(vatTu, 1, viTri, Color.WHITE, 9);
            JPanel oNut = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            oNut.setOpaque(false);
            nutKetQua.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
            nutKetQua.setBorderPainted(false);
            nutKetQua.setMargin(new Insets(2, 8, 2, daChot ? 8 : 21));
            nutKetQua.setIconTextGap(4);
            nutKetQua.setHorizontalTextPosition(SwingConstants.RIGHT);
            nutKetQua.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            nutKetQua.addActionListener(suKien -> moLuaChon());
            oNut.add(nutKetQua);
            cacO[2] = themO(oNut, 2, viTri, Color.WHITE, 9);
            cacO[3] = themO(oLyDo, 3, viTri, Color.WHITE, 9);
            datChieuRong(new int[]{180, 150, 108, 230});
            capNhatMau();
        }

        // Mở hai lựa chọn với icon và màu riêng, giữ điều hướng bằng bàn phím của Swing.
        private void moLuaChon() {
            JPopupMenu menu = new JPopupMenu();
            menu.setBackground(Color.WHITE);
            menu.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(ThemeFlatLaf.MAU_VIEN),
                    BorderFactory.createEmptyBorder(3, 3, 3, 3)));
            menu.add(taoLuaChon("Đạt", DAT, ThemeFlatLaf.MAU_CHINH, "#E2F3EB", "#116653"));
            menu.add(taoLuaChon("Chưa đạt", CHUA_DAT, ThemeFlatLaf.MAU_DO_CHU, "#FEE2E2", "#991B1B"));
            Dimension kichThuoc = menu.getPreferredSize();
            menu.setPopupSize(Math.max(nutKetQua.getWidth(), kichThuoc.width), kichThuoc.height);
            menu.show(nutKetQua, 0, nutKetQua.getHeight() + 3);
        }

        // Áp dụng kiểu FlatLaf cho riêng từng dòng menu nghiệm thu.
        private JMenuItem taoLuaChon(String nhan, String giaTri, Color mauChu, String nenChon, String chuChon) {
            Icon icon = DAT.equals(giaTri) ? BieuTuongUtil.iconDauTich(12, mauChu)
                    : BieuTuongUtil.iconDong(12, mauChu);
            JMenuItem muc = new JMenuItem(nhan, icon);
            muc.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
            muc.setForeground(mauChu);
            muc.setIconTextGap(6);
            muc.setMargin(new Insets(6, 9, 6, 9));
            muc.putClientProperty(FlatClientProperties.STYLE,
                    "selectionBackground: " + nenChon + "; selectionForeground: " + chuChon);
            muc.addActionListener(suKien -> chonKetQua(giaTri));
            return muc;
        }

        // Đổi màu hàng và bật ô lý do ngay khi chọn Chưa đạt.
        private void chonKetQua(String luaChon) {
            ketQua = luaChon;
            if (DAT.equals(ketQua)) {
                oLyDo.setText("");
            }
            capNhatMau();
            if (CHUA_DAT.equals(ketQua)) {
                SwingUtilities.invokeLater(oLyDo::requestFocusInWindow);
            }
            capNhatTrangThai();
        }

        // Hiển thị trạng thái bằng nhãn nhỏ và phân biệt mục đã chốt.
        private void capNhatMau() {
            boolean dat = DAT.equals(ketQua);
            boolean chuaDat = CHUA_DAT.equals(ketQua);
            for (JPanel o : cacO) {
                o.setBackground(chuaDat ? MAU_DONG_CHUA_DAT : Color.WHITE);
            }
            nutKetQua.setText(dat ? "Đạt" : chuaDat ? "Chưa đạt" : "Chọn kết quả");
            nutKetQua.setBackground(dat ? ThemeFlatLaf.MAU_CHINH_NHE
                    : chuaDat ? ThemeFlatLaf.MAU_DO_DAM : ThemeFlatLaf.MAU_NEN_CHI_DOC);
            Color mauChu = dat ? ThemeFlatLaf.MAU_CHINH : chuaDat ? Color.WHITE : ThemeFlatLaf.MAU_CHU_PHU;
            nutKetQua.setForeground(mauChu);
            nutKetQua.putClientProperty(FlatClientProperties.STYLE,
                    "arc: 8; disabledText: #116653; disabledBackground: #E2F3EB");
            nutKetQua.setIcon(dat ? BieuTuongUtil.iconDauTich(12, mauChu)
                    : chuaDat ? BieuTuongUtil.iconDong(12, mauChu) : null);
            nutKetQua.setDisabledIcon(nutKetQua.getIcon());
            nutKetQua.setEnabled(!daChot && !dangLuu);
            nutKetQua.setToolTipText(daChot ? "Đã chốt Đạt ở lượt trước" : "Chọn kết quả nghiệm thu");
            oLyDo.setEditable(chuaDat && !dangLuu);
            oLyDo.setFocusable(oLyDo.isEditable());
            oLyDo.setToolTipText(chuaDat ? "Nhập lý do chưa đạt" : null);
            oLyDo.setVisible(chuaDat);
            capNhatVienLyDo();
        }

        // Cho biết vùng nhập kể cả khi chưa có ký tự nào.
        private void capNhatVienLyDo() {
            boolean dangNhap = oLyDo.hasFocus();
            Color mauVien = dangNhap ? ThemeFlatLaf.MAU_DO_CHU : ThemeFlatLaf.MAU_DO_VIEN;
            if (dangNhap || oLyDo.getText().isBlank()) {
                oLyDo.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(mauVien, 1, true),
                        BorderFactory.createEmptyBorder(3, 5, 3, 5)));
            } else {
                oLyDo.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
            }
            henDoLyDo();
        }

        // Dời phép đo ra sau sự kiện chỉnh sửa tài liệu Swing.
        private void henDoLyDo() {
            SwingUtilities.invokeLater(() -> {
                datDoRongVanBan(oLyDo, rongLyDo);
                bang.revalidate();
            });
        }

        // Tính lại số dòng theo bề rộng của các cột.
        private void datChieuRong(int[] rong) {
            datDoRongVanBan(tenHangMuc, rong[0] - 16);
            datDoRongVanBan(vatTu, rong[1] - 16);
            rongLyDo = rong[3] - 16;
            datDoRongVanBan(oLyDo, rongLyDo);
        }

        // Xác định bản nháp đã khác lần tải gần nhất.
        private boolean daThayDoi() {
            return !ketQua.equals(ketQuaBanDau) || !oLyDo.getText().isBlank();
        }
    }

}
