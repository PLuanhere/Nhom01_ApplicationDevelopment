package ui.dialog.quanly;

import com.formdev.flatlaf.FlatClientProperties;
import dao.PhieuNhapKhoDAO;
import entity.ChiTietNhapKho;
import entity.NhanVien;
import entity.PhieuNhapKho;
import entity.PhuTung;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import session.SessionNguoiDung;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import utils.BieuTuongUtil;
import utils.DinhDangUtil;

/** Dialog lập phiếu nhập kho nhiều vật tư. */
public class NhapKhoDialog extends JDialog {

    private static final long serialVersionUID = 1L;
    private static final int SO_GOI_Y_TOI_DA = 8;

    private final transient PhieuNhapKhoDAO phieuNhapKhoDAO;
    private final transient List<PhuTung> danhSachVatTu;
    private final transient List<DongNhapVatTu> danhSachDong = new ArrayList<>();

    private final JTextField txtNhaCungCap;
    private final JTextField txtMaPhieuTuSinh;
    private final JTextField txtSoChungTu;
    private final JTextField txtGhiChu;

    private final JTextField txtTimNhanhVatTu;
    private final JPopupMenu pmnGoiYVatTu;
    private final JButton btnThemDong;
    private final DanhSachDongPanel pnlDanhSachDong;
    private final JScrollPane scrDong;
    private final JLabel lblTongMatHang;
    private final JLabel lblTongGiaTri;
    private final JButton btnHuy;
    private final JButton btnXacNhan;

    private boolean daNhapThanhCong;
    private boolean daChinhSuaDuLieu;
    private boolean dangKhoiTao = true;

    /** Khởi tạo dialog nhập kho nhiều vật tư. */
    public NhapKhoDialog(Frame owner, PhieuNhapKhoDAO phieuNhapKhoDAO,
                         List<PhuTung> danhSachVatTu, PhuTung vatTuUuTien) {
        super(owner, vatTuUuTien == null
                ? "Nhập kho vật tư"
                : "Nhập kho vật tư · " + vatTuUuTien.getMaPhuTung(), true);
        this.phieuNhapKhoDAO = phieuNhapKhoDAO;
        this.danhSachVatTu = danhSachVatTu == null ? new ArrayList<>() : new ArrayList<>(danhSachVatTu);
        if (vatTuUuTien != null && !coTrongDanhSach(vatTuUuTien.getMaPhuTung())) {
            this.danhSachVatTu.add(0, vatTuUuTien);
        }

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setResizable(true);
        getRootPane().putClientProperty("JRootPane.titleBarBackground", ThemeFlatLaf.MAU_TITLE_BAR);
        getRootPane().putClientProperty("JRootPane.titleBarForeground", ThemeFlatLaf.MAU_SIDEBAR_CHU);

        JPanel pnlGoc = new JPanel(new BorderLayout());
        pnlGoc.setBackground(Color.WHITE);

        JPanel pnlThan = new JPanel(new BorderLayout(0, 14));
        pnlThan.setBackground(Color.WHITE);
        pnlThan.setBorder(BorderFactory.createEmptyBorder(16, 20, 14, 20));

        txtNhaCungCap = ThemeFlatLaf.taoOThongTin("Ví dụ: Công ty Phụ tùng Minh Phát", 24);
        txtMaPhieuTuSinh = ThemeFlatLaf.taoOThongTin("", 16);
        txtMaPhieuTuSinh.setText("PNK-xxxx (Tự sinh)");
        txtMaPhieuTuSinh.setEditable(false);
        txtMaPhieuTuSinh.setBackground(ThemeFlatLaf.MAU_NEN_CHI_DOC);

        txtSoChungTu = ThemeFlatLaf.taoOThongTin("Ví dụ: HDN-2026-0215", 16);
        txtGhiChu = ThemeFlatLaf.taoOThongTin("Ghi chú nhập bổ sung kho chính...", 24);

        DocumentListener theoDoiThayDoiPhieu = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                danhDauDaChinhSua();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                danhDauDaChinhSua();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                danhDauDaChinhSua();
            }
        };
        txtNhaCungCap.getDocument().addDocumentListener(theoDoiThayDoiPhieu);
        txtSoChungTu.getDocument().addDocumentListener(theoDoiThayDoiPhieu);
        txtGhiChu.getDocument().addDocumentListener(theoDoiThayDoiPhieu);

        pnlThan.add(taoThongTinPhieu(), BorderLayout.NORTH);

        // Khu vuc danh sach nhieu dong vat tu + tim nhanh + nut "+" them dong
        TheBoGocPanel pnlKhungDong = new TheBoGocPanel(new BorderLayout(0, 8), 8,
                ThemeFlatLaf.MAU_NEN_THE_MOI, ThemeFlatLaf.MAU_VIEN);
        pnlKhungDong.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JPanel pnlTieuDeDong = new JPanel(new BorderLayout(10, 0));
        pnlTieuDeDong.setOpaque(false);

        JLabel lblDanhSach = new JLabel("Danh sách vật tư nhập kho *");
        lblDanhSach.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        lblDanhSach.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);

        JPanel pnlTacVuDong = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlTacVuDong.setOpaque(false);

        txtTimNhanhVatTu = ThemeFlatLaf.taoOTimKiem("Gõ mã hoặc tên để thêm nhanh...", 22);
        txtTimNhanhVatTu.setPreferredSize(new Dimension(255, 32));
        pmnGoiYVatTu = new JPopupMenu();
        pmnGoiYVatTu.setFocusable(false);
        ganSuKienTimNhanhVatTu();

        btnThemDong = new JButton("+ Thêm dòng");
        btnThemDong.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        btnThemDong.setBackground(ThemeFlatLaf.MAU_CHINH_NHE);
        btnThemDong.setForeground(ThemeFlatLaf.MAU_CHINH);
        btnThemDong.setFocusPainted(false);
        btnThemDong.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnThemDong.putClientProperty(FlatClientProperties.STYLE,
                "arc: 8; margin: 5,12,5,12; borderColor: #9CD8BC; hoverBackground: #D5EFE2");
        btnThemDong.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                PhuTung chuaChon = timVatTuChuaChon();
                if (chuaChon == null) {
                    JOptionPane.showMessageDialog(
                            NhapKhoDialog.this,
                            "Tất cả vật tư đang sử dụng trong kho đều đã có trong phiếu nhập.",
                            "Đã đủ vật tư",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                    return;
                }
                themDongVatTu(chuaChon, true);
            }
        });

        pnlTacVuDong.add(txtTimNhanhVatTu);
        pnlTacVuDong.add(btnThemDong);

        pnlTieuDeDong.add(lblDanhSach, BorderLayout.WEST);
        pnlTieuDeDong.add(pnlTacVuDong, BorderLayout.EAST);

        pnlDanhSachDong = new DanhSachDongPanel();
        pnlDanhSachDong.setBackground(Color.WHITE);

        // Dat tieu de cot lam ColumnHeaderView cua JScrollPane de luon khop 100% be rong khi co thanh cuon.
        scrDong = new JScrollPane(pnlDanhSachDong);
        scrDong.setColumnHeaderView(taoTieuDeCotDong());
        scrDong.setBorder(BorderFactory.createLineBorder(ThemeFlatLaf.MAU_VIEN, 1));
        scrDong.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrDong.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrDong.getViewport().setBackground(Color.WHITE);
        scrDong.getVerticalScrollBar().setUnitIncrement(16);
        scrDong.setPreferredSize(new Dimension(850, 235));

        JPanel pnlTongKet = new JPanel(new BorderLayout(10, 0));
        pnlTongKet.setOpaque(false);
        pnlTongKet.setBorder(BorderFactory.createEmptyBorder(4, 2, 0, 2));

        lblTongMatHang = new JLabel("Tổng số mặt hàng: 0");
        lblTongMatHang.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblTongMatHang.setForeground(ThemeFlatLaf.MAU_CHU_PHU);

        lblTongGiaTri = new JLabel("Tổng giá trị nhập: 0 đ");
        lblTongGiaTri.setFont(ThemeFlatLaf.FONT_TIEU_DE_VUA);
        lblTongGiaTri.setForeground(ThemeFlatLaf.MAU_CHINH);

        pnlTongKet.add(lblTongMatHang, BorderLayout.WEST);
        pnlTongKet.add(lblTongGiaTri, BorderLayout.EAST);

        pnlKhungDong.add(pnlTieuDeDong, BorderLayout.NORTH);
        pnlKhungDong.add(scrDong, BorderLayout.CENTER);
        pnlKhungDong.add(pnlTongKet, BorderLayout.SOUTH);

        pnlThan.add(pnlKhungDong, BorderLayout.CENTER);
        pnlGoc.add(pnlThan, BorderLayout.CENTER);

        // Chan dialog: nut phu (Huy) ben trai, nut chinh (Xac nhan) ben phai
        JPanel pnlChan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        pnlChan.setBackground(ThemeFlatLaf.MAU_NEN_APP);
        pnlChan.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, ThemeFlatLaf.MAU_VIEN));

        btnHuy = ThemeFlatLaf.taoNutPhu("Hủy");
        btnXacNhan = ThemeFlatLaf.taoNutChinh("Xác nhận nhập kho");

        btnHuy.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                xuLyDongDialog();
            }
        });
        btnXacNhan.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                xuLyXacNhanNhapKho();
            }
        });

        pnlChan.add(btnHuy);
        pnlChan.add(btnXacNhan);
        pnlGoc.add(pnlChan, BorderLayout.SOUTH);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                xuLyDongDialog();
            }
        });

        setContentPane(pnlGoc);
        themDongVatTu(vatTuUuTien != null ? vatTuUuTien : (this.danhSachVatTu.isEmpty() ? null : this.danhSachVatTu.get(0)),
                false);
        dangKhoiTao = false;
        daChinhSuaDuLieu = false;
        caiDatPhimTat();

        pack();
        setMinimumSize(new Dimension(890, 540));
        setLocationRelativeTo(owner);
    }

    public boolean isDaNhapThanhCong() {
        return daNhapThanhCong;
    }

    private void danhDauDaChinhSua() {
        if (!dangKhoiTao) {
            daChinhSuaDuLieu = true;
        }
    }

    private void xuLyDongDialog() {
        if (daChinhSuaDuLieu && !daNhapThanhCong) {
            int chon = JOptionPane.showConfirmDialog(
                    this,
                    "Phiếu nhập kho đang soạn chưa được lưu. Bạn có chắc chắn muốn đóng?",
                    "Xác nhận hủy phiếu nhập",
                    JOptionPane.YES_NO_OPTION
            );
            if (chon != JOptionPane.YES_OPTION) {
                return;
            }
        }
        dispose();
    }

    private void ganSuKienTimNhanhVatTu() {
        txtTimNhanhVatTu.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                hienThiGoiYVatTu();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                hienThiGoiYVatTu();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                hienThiGoiYVatTu();
            }
        });

        txtTimNhanhVatTu.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                List<PhuTung> khop = timVatTuTheoTuKhoa(txtTimNhanhVatTu.getText());
                if (!khop.isEmpty()) {
                    chonVatTuTuTimNhanh(khop.get(0));
                }
            }
        });

        txtTimNhanhVatTu.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        pmnGoiYVatTu.setVisible(false);
                    }
                });
            }
        });
    }

    private List<PhuTung> timVatTuTheoTuKhoa(String raw) {
        List<PhuTung> ketQua = new ArrayList<>();
        String tuKhoa = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
        if (tuKhoa.isEmpty()) {
            return ketQua;
        }
        for (PhuTung pt : danhSachVatTu) {
            String ma = pt.getMaPhuTung().toLowerCase(Locale.ROOT);
            String ten = pt.getTenPhuTung().toLowerCase(Locale.ROOT);
            String hang = pt.getHangSanXuat().toLowerCase(Locale.ROOT);
            if (ma.contains(tuKhoa) || ten.contains(tuKhoa) || hang.contains(tuKhoa)) {
                ketQua.add(pt);
                if (ketQua.size() >= SO_GOI_Y_TOI_DA) {
                    break;
                }
            }
        }
        return ketQua;
    }

    private void hienThiGoiYVatTu() {
        pmnGoiYVatTu.removeAll();
        List<PhuTung> khop = timVatTuTheoTuKhoa(txtTimNhanhVatTu.getText());
        if (khop.isEmpty()) {
            pmnGoiYVatTu.setVisible(false);
            return;
        }

        Set<String> maDaCo = layTapMaDaChon();
        for (final PhuTung pt : khop) {
            String nhan = pt.getMaPhuTung() + " · " + pt.getTenPhuTung()
                    + " (Tồn KD: " + DinhDangUtil.dinhDangSoLuong(pt.getTonKhaDung()) + " " + pt.getDonViTinh() + ")";
            if (maDaCo.contains(pt.getMaPhuTung())) {
                nhan = nhan + " [Đã có]";
            }
            JMenuItem item = new JMenuItem(nhan);
            item.setFont(ThemeFlatLaf.FONT_CHU_NHO);
            item.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    chonVatTuTuTimNhanh(pt);
                }
            });
            pmnGoiYVatTu.add(item);
        }

        pmnGoiYVatTu.pack();
        pmnGoiYVatTu.show(txtTimNhanhVatTu, 0, txtTimNhanhVatTu.getHeight() + 2);
    }

    private void chonVatTuTuTimNhanh(PhuTung pt) {
        pmnGoiYVatTu.setVisible(false);
        txtTimNhanhVatTu.setText("");

        // Neu vat tu da ton tai trong phieu, cuon va focus ngay vao o So luong dong do thay vi tao dong trung.
        for (DongNhapVatTu dong : danhSachDong) {
            PhuTung chon = dong.layVatTu();
            if (chon != null && chon.getMaPhuTung().equals(pt.getMaPhuTung())) {
                cuonVaFocusDong(dong);
                return;
            }
        }
        themDongVatTu(pt, true);
    }

    private Set<String> layTapMaDaChon() {
        Set<String> tap = new HashSet<>();
        for (DongNhapVatTu dong : danhSachDong) {
            PhuTung pt = dong.layVatTu();
            if (pt != null) {
                tap.add(pt.getMaPhuTung());
            }
        }
        return tap;
    }

    private boolean coTrongDanhSach(String maPT) {
        for (PhuTung pt : danhSachVatTu) {
            if (pt.getMaPhuTung().equals(maPT)) {
                return true;
            }
        }
        return false;
    }

    private PhuTung timVatTuChuaChon() {
        Set<String> daCo = layTapMaDaChon();
        for (PhuTung pt : danhSachVatTu) {
            if (!daCo.contains(pt.getMaPhuTung())) {
                return pt;
            }
        }
        return null;
    }

    private JPanel taoThongTinPhieu() {
        JPanel pnlLuoi = new JPanel(new GridBagLayout());
        pnlLuoi.setOpaque(false);

        themTruong(pnlLuoi, 0, 0, "Nhà cung cấp *", txtNhaCungCap);
        themTruong(pnlLuoi, 1, 0, "Mã chứng từ nhập kho", txtMaPhieuTuSinh);
        themTruong(pnlLuoi, 0, 1, "Số hóa đơn / Chứng từ NCC", txtSoChungTu);
        themTruong(pnlLuoi, 1, 1, "Ghi chú nhập kho", txtGhiChu);
        return pnlLuoi;
    }

    private void themTruong(JPanel pnlCha, int cot, int dong, String nhan, JComponent oNhap) {
        JPanel pnlTruong = new JPanel(new BorderLayout(0, 5));
        pnlTruong.setOpaque(false);

        JLabel lbl = new JLabel(nhan);
        lbl.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lbl.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);

        oNhap.setPreferredSize(new Dimension(360, 34));
        pnlTruong.add(lbl, BorderLayout.NORTH);
        pnlTruong.add(oNhap, BorderLayout.CENTER);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = cot;
        gbc.gridy = dong;
        gbc.weightx = 0.5;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(0, cot == 0 ? 0 : 14, 8, 0);
        pnlCha.add(pnlTruong, gbc);
    }

    private JPanel taoTieuDeCotDong() {
        JPanel pnl = new JPanel(new GridBagLayout());
        pnl.setBackground(ThemeFlatLaf.MAU_NEN_CHI_DOC);
        pnl.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, ThemeFlatLaf.MAU_VIEN),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)
        ));

        themCotHeader(pnl, 0, 0.36, "VẬT TƯ CẦN NHẬP *", SwingConstants.LEFT);
        themCotHeader(pnl, 1, 0.16, "TỒN KHẢ DỤNG", SwingConstants.LEFT);
        themCotHeader(pnl, 2, 0.13, "SỐ LƯỢNG *", SwingConstants.RIGHT);
        themCotHeader(pnl, 3, 0.16, "ĐƠN GIÁ NHẬP *", SwingConstants.RIGHT);
        themCotHeader(pnl, 4, 0.14, "THÀNH TIỀN", SwingConstants.RIGHT);
        themCotHeader(pnl, 5, 0.05, "", SwingConstants.CENTER);
        return pnl;
    }

    private void themCotHeader(JPanel pnl, int cot, double trongSo, String nhan, int canLe) {
        JLabel lbl = new JLabel(nhan, canLe);
        lbl.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lbl.setForeground(ThemeFlatLaf.MAU_CHU_PHU);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = cot;
        gbc.gridy = 0;
        gbc.weightx = trongSo;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(0, cot == 0 ? 0 : 8, 0, 0);
        pnl.add(lbl, gbc);
    }

    private void themDongVatTu(PhuTung vatTuMacDinh, boolean cuonVaFocus) {
        final DongNhapVatTu dong = new DongNhapVatTu(vatTuMacDinh);
        danhSachDong.add(dong);
        danhDauDaChinhSua();
        dungLaiDanhSachDong();
        capNhatTongKet();
        if (cuonVaFocus) {
            cuonVaFocusDong(dong);
        }
    }

    private void cuonVaFocusDong(final DongNhapVatTu dong) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                Rectangle khung = dong.getBounds();
                if (khung.height > 0) {
                    pnlDanhSachDong.scrollRectToVisible(khung);
                }
                dong.txtSoLuong.requestFocusInWindow();
                dong.txtSoLuong.selectAll();
            }
        });
    }

    private void xoaDongVatTu(DongNhapVatTu dong) {
        if (danhSachDong.size() <= 1) {
            return;
        }
        danhSachDong.remove(dong);
        danhDauDaChinhSua();
        dungLaiDanhSachDong();
        capNhatTongKet();
    }

    private void dungLaiDanhSachDong() {
        pnlDanhSachDong.removeAll();
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTHWEST;

        boolean choXoa = danhSachDong.size() > 1;
        for (int i = 0; i < danhSachDong.size(); i++) {
            DongNhapVatTu dong = danhSachDong.get(i);
            dong.capNhatNutXoa(choXoa);
            gbc.gridy = i;
            gbc.insets = new Insets(0, 0, 0, 0);
            pnlDanhSachDong.add(dong, gbc);
        }

        gbc.gridy = danhSachDong.size();
        gbc.weighty = 1.0;
        gbc.fill = GridBagConstraints.BOTH;
        pnlDanhSachDong.add(Box.createGlue(), gbc);

        pnlDanhSachDong.revalidate();
        pnlDanhSachDong.repaint();
        capNhatTrangThaiNutThemDong();
    }

    private void capNhatTrangThaiNutThemDong() {
        boolean conVatTuChuaChon = timVatTuChuaChon() != null;
        btnThemDong.setEnabled(conVatTuChuaChon);
        btnThemDong.setToolTipText(conVatTuChuaChon
                ? "Thêm dòng vật tư mới vào phiếu nhập"
                : "Đã chọn đủ toàn bộ vật tư đang sử dụng trong kho");
    }

    private void capNhatTongKet() {
        long tongTien = 0;
        String loiTien = null;
        Map<String, Integer> demMa = new HashMap<>();
        for (DongNhapVatTu dong : danhSachDong) {
            try {
                tongTien = Math.addExact(tongTien, dong.tinhThanhTienTam());
            } catch (ArithmeticException ex) {
                loiTien = "Vượt giới hạn số tiền";
            } catch (IllegalArgumentException ex) {
                if (loiTien == null) { loiTien = "Kiểm tra số lượng / đơn giá"; }
            }
            PhuTung pt = dong.layVatTu();
            if (pt != null) {
                demMa.put(pt.getMaPhuTung(), demMa.getOrDefault(pt.getMaPhuTung(), 0) + 1);
            }
        }

        int soDongTrung = 0;
        for (DongNhapVatTu dong : danhSachDong) {
            PhuTung pt = dong.layVatTu();
            boolean biTrung = pt != null && demMa.getOrDefault(pt.getMaPhuTung(), 0) > 1;
            dong.datCanhBaoTrung(biTrung);
            if (biTrung) {
                soDongTrung++;
            }
        }

        if (soDongTrung > 0) {
            lblTongMatHang.setText("Tổng số mặt hàng: " + danhSachDong.size() + " · Có vật tư bị chọn trùng!");
            lblTongMatHang.setForeground(ThemeFlatLaf.MAU_DO_CHU);
        } else {
            lblTongMatHang.setText("Tổng số mặt hàng: " + danhSachDong.size());
            lblTongMatHang.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        }

        lblTongGiaTri.setText("Tổng giá trị nhập: "
                + (loiTien == null ? DinhDangUtil.dinhDangTien(tongTien) : loiTien));
        btnXacNhan.setText("Xác nhận nhập kho (" + danhSachDong.size() + " mặt hàng)");
        capNhatTrangThaiNutThemDong();
    }

    private void caiDatPhimTat() {
        getRootPane().setDefaultButton(btnXacNhan);
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "dongNhapKhoEsc");
        getRootPane().getActionMap().put("dongNhapKhoEsc", new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                if (pmnGoiYVatTu.isVisible()) {
                    pmnGoiYVatTu.setVisible(false);
                    return;
                }
                xuLyDongDialog();
            }
        });
    }

    private void xuLyXacNhanNhapKho() {
        String nhaCungCap = txtNhaCungCap.getText().trim().replaceAll("\\s+", " ");
        if (nhaCungCap.length() < 2 || nhaCungCap.length() > 200) {
            baoLoiVaFocus("Vui lòng nhập tên nhà cung cấp (từ 2 đến 200 ký tự).", txtNhaCungCap);
            return;
        }

        if (danhSachDong.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Phiếu nhập phải có ít nhất 1 dòng vật tư.",
                    "Thiếu vật tư", JOptionPane.WARNING_MESSAGE);
            return;
        }

        final PhieuNhapKho phieu = new PhieuNhapKho();
        phieu.setNhaCungCap(nhaCungCap);
        phieu.setSoChungTu(txtSoChungTu.getText().trim());
        phieu.setGhiChu(txtGhiChu.getText().trim());
        NhanVien nguoiNhap = SessionNguoiDung.getTaiKhoanHienTai() != null
                ? SessionNguoiDung.getTaiKhoanHienTai().getNhanVien()
                : new NhanVien(SessionNguoiDung.getMaNhanVien(), "Quản lý");
        phieu.setNguoiNhap(nguoiNhap);

        List<ChiTietNhapKho> dsChiTiet = new ArrayList<>();
        Map<String, Integer> mapDongDaChon = new HashMap<>();
        List<String> dsCanhBaoGiaCao = new ArrayList<>();
        long tongTienNhap = 0;

        for (int i = 0; i < danhSachDong.size(); i++) {
            DongNhapVatTu dong = danhSachDong.get(i);
            int soDong = i + 1;
            PhuTung pt = dong.layVatTu();
            if (pt == null) {
                baoLoiVaFocus("Dòng " + soDong + ": Vui lòng chọn vật tư cần nhập.", dong.cmbVatTu);
                return;
            }
            Integer dongTrung = mapDongDaChon.putIfAbsent(pt.getMaPhuTung(), soDong);
            if (dongTrung != null) {
                baoLoiVaFocus("Vật tư " + pt.getMaPhuTung() + " bị chọn trùng ở dòng " + dongTrung
                        + " và dòng " + soDong + ". Vui lòng gộp số lượng hoặc chọn vật tư khác.", dong.cmbVatTu);
                return;
            }

            double soLuong;
            String rawSL = dong.txtSoLuong.getText().trim().replace(',', '.');
            try {
                soLuong = Double.parseDouble(rawSL);
            } catch (NumberFormatException ex) {
                baoLoiVaFocus("Dòng " + soDong + ": Số lượng nhập phải là số hợp lệ lớn hơn 0.", dong.txtSoLuong);
                return;
            }
            if (!Double.isFinite(soLuong) || soLuong <= 0) {
                baoLoiVaFocus("Dòng " + soDong + ": Số lượng nhập phải lớn hơn 0.", dong.txtSoLuong);
                return;
            }
            try {
                soLuong = entity.TinhTienVAT.soLuongPhanTram(soLuong) / 100.0;
            } catch (IllegalArgumentException ex) {
                baoLoiVaFocus("Dòng " + soDong + ": Số lượng nhập chỉ cho phép tối đa 2 chữ số thập phân.",
                        dong.txtSoLuong);
                return;
            }
            if (!"lít".equals(pt.getDonViTinh()) && Math.abs(soLuong - Math.rint(soLuong)) > 1e-6) {
                baoLoiVaFocus("Dòng " + soDong + ": Vật tư đơn vị \"" + pt.getDonViTinh()
                        + "\" chỉ chấp nhận số lượng nhập nguyên.", dong.txtSoLuong);
                return;
            }

            long donGiaNhap;
            try {
                String rawGia = dong.txtDonGia.getText();
                donGiaNhap = DinhDangUtil.docTien(rawGia);
            } catch (NumberFormatException ex) {
                baoLoiVaFocus("Dòng " + soDong + ": Đơn giá nhập phải là số nguyên không âm (VNĐ).", dong.txtDonGia);
                return;
            }
            if (donGiaNhap < 0) {
                baoLoiVaFocus("Dòng " + soDong + ": Đơn giá nhập không được âm.", dong.txtDonGia);
                return;
            }
            if (pt.getGiaBan() > 0 && donGiaNhap > pt.getGiaBan()) {
                dsCanhBaoGiaCao.add("• Dòng " + soDong + " (" + pt.getMaPhuTung() + "): Giá nhập "
                        + DinhDangUtil.dinhDangTien(donGiaNhap) + " > Giá bán "
                        + DinhDangUtil.dinhDangTien(pt.getGiaBan()));
            }

            try {
                tongTienNhap = Math.addExact(tongTienNhap, entity.TinhTienVAT.tienTruocThue(soLuong, donGiaNhap));
                dsChiTiet.add(new ChiTietNhapKho(phieu, pt, soLuong, donGiaNhap));
            } catch (ArithmeticException | IllegalArgumentException ex) {
                baoLoiVaFocus("Dòng " + soDong + ": Số lượng, tiền dòng hoặc tổng phiếu vượt giới hạn cho phép.", dong.txtSoLuong);
                return;
            }
        }

        phieu.setDanhSachChiTiet(dsChiTiet);

        if (!dsCanhBaoGiaCao.isEmpty()) {
            StringBuilder canhBao = new StringBuilder("Phát hiện đơn giá nhập cao hơn giá bán niêm yết:\n");
            for (String dongCB : dsCanhBaoGiaCao) {
                canhBao.append(dongCB).append('\n');
            }
            canhBao.append("\nVui lòng kiểm tra có gõ dư chữ số 0 không. Bạn vẫn muốn tiếp tục nhập kho?");
            int chon = JOptionPane.showConfirmDialog(
                    this,
                    canhBao.toString(),
                    "Cảnh báo đơn giá nhập",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE
            );
            if (chon != JOptionPane.YES_OPTION) {
                return;
            }
        }

        int xacNhan = JOptionPane.showConfirmDialog(
                this,
                "Xác nhận lập phiếu nhập kho gồm " + dsChiTiet.size() + " mặt hàng?\n"
                        + "Nhà cung cấp: " + nhaCungCap
                        + "\nTổng giá trị nhập: " + DinhDangUtil.dinhDangTien(tongTienNhap),
                "Xác nhận nhập kho",
                JOptionPane.YES_NO_OPTION
        );
        if (xacNhan != JOptionPane.YES_OPTION) {
            return;
        }

        datTrangThaiNut(false);
        Thread luong = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final String maPhieuMoi = phieuNhapKhoDAO.nhapKho(phieu);
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            daNhapThanhCong = true;
                            daChinhSuaDuLieu = false;
                            JOptionPane.showMessageDialog(
                                    NhapKhoDialog.this,
                                    "Đã lập phiếu nhập kho " + maPhieuMoi + " (" + dsChiTiet.size()
                                            + " mặt hàng) thành công.\n"
                                            + "Tồn kho và Nhật ký biến động kho đã được cập nhật đồng bộ.",
                                    "Nhập kho thành công",
                                    JOptionPane.INFORMATION_MESSAGE
                            );
                            dispose();
                        }
                    });
                } catch (final SQLException | RuntimeException ex) {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            JOptionPane.showMessageDialog(
                                    NhapKhoDialog.this,
                                    "Không thể nhập kho: " + ex.getMessage(),
                                    "Lỗi nhập kho",
                                    JOptionPane.ERROR_MESSAGE
                            );
                        }
                    });
                } finally {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            datTrangThaiNut(true);
                        }
                    });
                }
            }
        }, "garage-nhap-kho-multi");
        luong.setDaemon(true);
        luong.start();
    }

    private void datTrangThaiNut(boolean bat) {
        btnXacNhan.setEnabled(bat);
        btnHuy.setEnabled(bat);
        txtTimNhanhVatTu.setEnabled(bat);
        if (bat) {
            capNhatTrangThaiNutThemDong();
        } else {
            btnThemDong.setEnabled(false);
        }
    }

    private void baoLoiVaFocus(String thongBao, JComponent oLoi) {
        JOptionPane.showMessageDialog(this, thongBao, "Dữ liệu chưa hợp lệ", JOptionPane.WARNING_MESSAGE);
        oLoi.requestFocusInWindow();
        if (oLoi instanceof JTextField) {
            ((JTextField) oLoi).selectAll();
        }
    }

    private static String dinhDangTienKhongDonVi(long soTien) {
        return DinhDangUtil.dinhDangTien(soTien).replace(" đ", "");
    }

    private static String goiYSoLuongNhap(PhuTung pt) {
        if (pt == null) {
            return "1";
        }
        if (pt.getTonKhaDung() <= pt.getMucToiThieu()) {
            double mucTieu = Math.max(pt.getMucToiThieu() * 2.0, pt.getMucToiThieu() + 1.0);
            double canBu = Math.max(1.0, Math.ceil(mucTieu - pt.getTonKhaDung()));
            return DinhDangUtil.dinhDangSoLuong(canBu);
        }
        return "1";
    }

    private static class MucVatTu {
        final PhuTung phuTung;

        MucVatTu(PhuTung phuTung) {
            this.phuTung = phuTung;
        }

        @Override
        public String toString() {
            return phuTung.getMaPhuTung() + " · " + phuTung.getTenPhuTung()
                    + " (" + phuTung.getDonViTinh() + ")";
        }
    }

    /** Một dòng vật tư trong phiếu nhập kho. */
    private class DongNhapVatTu extends JPanel {
        private static final long serialVersionUID = 1L;

        final JComboBox<MucVatTu> cmbVatTu;
        final JLabel lblTonKhaDung;
        final JTextField txtSoLuong;
        final JTextField txtDonGia;
        final JLabel lblThanhTien;
        final JButton btnXoaDong;

        private boolean dangCapNhatNoiBo;

        DongNhapVatTu(PhuTung vatTuMacDinh) {
            super(new GridBagLayout());
            setBackground(Color.WHITE);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, ThemeFlatLaf.MAU_VIEN),
                    BorderFactory.createEmptyBorder(8, 10, 8, 10)
            ));

            cmbVatTu = new JComboBox<>();
            cmbVatTu.setFont(ThemeFlatLaf.FONT_CHU_NHO);
            cmbVatTu.setPreferredSize(new Dimension(260, 32));
            int chiSoChon = 0;
            for (int i = 0; i < danhSachVatTu.size(); i++) {
                PhuTung pt = danhSachVatTu.get(i);
                cmbVatTu.addItem(new MucVatTu(pt));
                if (vatTuMacDinh != null && pt.getMaPhuTung().equals(vatTuMacDinh.getMaPhuTung())) {
                    chiSoChon = i;
                }
            }
            if (cmbVatTu.getItemCount() > 0) {
                cmbVatTu.setSelectedIndex(chiSoChon);
            }

            lblTonKhaDung = new JLabel("", SwingConstants.LEFT);
            lblTonKhaDung.setFont(ThemeFlatLaf.FONT_CHU_NHO);
            lblTonKhaDung.setForeground(ThemeFlatLaf.MAU_CHU_PHU);

            txtSoLuong = ThemeFlatLaf.taoOThongTin("SL", 6);
            txtSoLuong.setHorizontalAlignment(SwingConstants.RIGHT);
            txtSoLuong.setPreferredSize(new Dimension(85, 32));

            txtDonGia = ThemeFlatLaf.taoOThongTin("VNĐ", 9);
            txtDonGia.setHorizontalAlignment(SwingConstants.RIGHT);
            txtDonGia.setPreferredSize(new Dimension(115, 32));
            txtDonGia.addFocusListener(new FocusAdapter() {
                @Override
                public void focusLost(FocusEvent e) {
                    dinhDangLaiDonGia();
                }
            });

            lblThanhTien = new JLabel("0 đ", SwingConstants.RIGHT);
            lblThanhTien.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
            lblThanhTien.setForeground(ThemeFlatLaf.MAU_CHINH);

            btnXoaDong = new JButton(BieuTuongUtil.iconDong(11, ThemeFlatLaf.MAU_DO_CHU));
            btnXoaDong.setToolTipText("Xóa dòng này");
            btnXoaDong.setFocusPainted(false);
            btnXoaDong.setBackground(ThemeFlatLaf.MAU_DO_NEN);
            btnXoaDong.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            btnXoaDong.setPreferredSize(new Dimension(30, 30));
            btnXoaDong.putClientProperty(FlatClientProperties.STYLE,
                    "arc: 8; margin: 2,4,2,4; borderColor: #FCA5A5; hoverBackground: #FECACA");
            btnXoaDong.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    xoaDongVatTu(DongNhapVatTu.this);
                }
            });

            themVaoLuoi(cmbVatTu, 0, 0.36);
            themVaoLuoi(lblTonKhaDung, 1, 0.16);
            themVaoLuoi(txtSoLuong, 2, 0.13);
            themVaoLuoi(txtDonGia, 3, 0.16);
            themVaoLuoi(lblThanhTien, 4, 0.14);

            GridBagConstraints gbcXoa = new GridBagConstraints();
            gbcXoa.gridx = 5;
            gbcXoa.gridy = 0;
            gbcXoa.weightx = 0.05;
            gbcXoa.insets = new Insets(0, 8, 0, 0);
            add(btnXoaDong, gbcXoa);

            cmbVatTu.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    danhDauDaChinhSua();
                    capNhatTheoVatTu();
                }
            });

            DocumentListener capNhatGia = new DocumentListener() {
                @Override
                public void insertUpdate(DocumentEvent e) {
                    if (!dangCapNhatNoiBo) {
                        danhDauDaChinhSua();
                    }
                    capNhatThanhTien();
                }

                @Override
                public void removeUpdate(DocumentEvent e) {
                    if (!dangCapNhatNoiBo) {
                        danhDauDaChinhSua();
                    }
                    capNhatThanhTien();
                }

                @Override
                public void changedUpdate(DocumentEvent e) {
                    if (!dangCapNhatNoiBo) {
                        danhDauDaChinhSua();
                    }
                    capNhatThanhTien();
                }
            };
            txtSoLuong.getDocument().addDocumentListener(capNhatGia);
            txtDonGia.getDocument().addDocumentListener(capNhatGia);

            capNhatTheoVatTu();
        }

        private void themVaoLuoi(JComponent comp, int cot, double trongSo) {
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.gridx = cot;
            gbc.gridy = 0;
            gbc.weightx = trongSo;
            gbc.fill = GridBagConstraints.HORIZONTAL;
            gbc.insets = new Insets(0, cot == 0 ? 0 : 8, 0, 0);
            add(comp, gbc);
        }

        void capNhatNutXoa(boolean bat) {
            btnXoaDong.setEnabled(bat);
            btnXoaDong.setVisible(bat);
        }

        void datCanhBaoTrung(boolean biTrung) {
            cmbVatTu.putClientProperty(FlatClientProperties.OUTLINE, biTrung ? "error" : null);
            cmbVatTu.setToolTipText(biTrung ? "Vật tư này đang bị chọn trùng với dòng khác" : null);
        }

        PhuTung layVatTu() {
            MucVatTu muc = (MucVatTu) cmbVatTu.getSelectedItem();
            return muc == null ? null : muc.phuTung;
        }

        private void capNhatTheoVatTu() {
            dangCapNhatNoiBo = true;
            try {
                PhuTung pt = layVatTu();
                if (pt == null) {
                    lblTonKhaDung.setText("—");
                    txtSoLuong.setText("1");
                    txtDonGia.setText("0");
                } else {
                    lblTonKhaDung.setText(DinhDangUtil.dinhDangSoLuong(pt.getTonKhaDung()) + " " + pt.getDonViTinh()
                            + " (TT " + DinhDangUtil.dinhDangSoLuong(pt.getSoLuongTon()) + ")");
                    lblTonKhaDung.setForeground(pt.getTonKhaDung() <= pt.getMucToiThieu()
                            ? ThemeFlatLaf.MAU_CAM_CHU
                            : ThemeFlatLaf.MAU_CHU_PHU);
                    txtSoLuong.setText(goiYSoLuongNhap(pt));
                    txtDonGia.setText(dinhDangTienKhongDonVi(pt.getGiaNhap()));
                }
            } finally {
                dangCapNhatNoiBo = false;
            }
            capNhatThanhTien();
        }

        private void dinhDangLaiDonGia() {
            long gia;
            try {
                gia = DinhDangUtil.docTien(txtDonGia.getText());
            } catch (NumberFormatException ex) {
                return;
            }
            dangCapNhatNoiBo = true;
            try {
                txtDonGia.setText(dinhDangTienKhongDonVi(gia));
            } finally {
                dangCapNhatNoiBo = false;
            }
        }

        private void capNhatThanhTien() {
            try {
                lblThanhTien.setText(DinhDangUtil.dinhDangTien(tinhThanhTienTam()));
            } catch (ArithmeticException ex) {
                lblThanhTien.setText("Vượt giới hạn tiền");
            } catch (IllegalArgumentException ex) {
                lblThanhTien.setText("Kiểm tra SL / giá");
            }
            capNhatTongKet();
        }

        long tinhThanhTienTam() {
            String rawSL = txtSoLuong.getText().trim().replace(',', '.');
            if (!rawSL.matches("[0-9]+(\\.[0-9]{1,2})?")) {
                throw new IllegalArgumentException("Số lượng nhập không hợp lệ.");
            }
            double sl = Double.parseDouble(rawSL);
            long gia = DinhDangUtil.docTien(txtDonGia.getText());
            return entity.TinhTienVAT.tienTruocThue(sl, gia);
        }
    }

    private static class DanhSachDongPanel extends JPanel implements Scrollable {
        private static final long serialVersionUID = 1L;

        DanhSachDongPanel() {
            super(new GridBagLayout());
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 64;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
}
