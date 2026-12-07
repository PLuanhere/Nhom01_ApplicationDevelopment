package ui.dialog.quanly;

import dao.PhuTungDAO;
import entity.PhuTung;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.SQLException;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import session.SessionNguoiDung;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import utils.BieuTuongUtil;
import utils.DinhDangUtil;
import utils.HinhAnhUtil;

/** Dialog thêm mới hoặc chỉnh sửa thông tin vật tư kho. */
public class PhuTungDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private final transient PhuTungDAO phuTungDAO;
    private final transient PhuTung phuTungChinhSua;

    private final JLabel lblAnhXemTruoc;
    private final JLabel lblDuongDanAnh;
    private final JButton btnChonAnh;
    private final JButton btnAnhMacDinh;

    private final JTextField txtTenPhuTung;
    private final JComboBox<String> cmbLoaiSanPham;
    private final JTextField txtHangSanXuat;
    private final JComboBox<String> cmbDonViTinh;
    private final JTextField txtMucToiThieu;
    private final JTextField txtGiaNhap;
    private final JTextField txtGiaBan;
    private final JTextField txtThueSuatVAT;
    private final JTextField txtTonChiDoc;
    private final JComboBox<String> cmbHieuLuc;

    private final JButton btnHuy;
    private final JButton btnLuu;

    private transient File tepAnhMoiChon;
    private String duongDanAnhHienTai;
    private boolean daLuuThanhCong;
    private boolean muonNhapKhoNgay;
    private transient PhuTung vatTuVuaThem;
    private boolean daChinhSuaDuLieu;
    private boolean dangKhoiTao = true;

    /** Khởi tạo dialog thêm hoặc sửa vật tư. */
    public PhuTungDialog(Frame owner, PhuTungDAO phuTungDAO, PhuTung phuTungChinhSua) {
        super(owner, phuTungChinhSua == null
                ? "Thêm vật tư / phụ tùng mới"
                : "Chi tiết & Chỉnh sửa vật tư · " + phuTungChinhSua.getMaPhuTung(), true);
        this.phuTungDAO = phuTungDAO;
        this.phuTungChinhSua = phuTungChinhSua;
        this.duongDanAnhHienTai = phuTungChinhSua == null
                ? HinhAnhUtil.ANH_MAC_DINH
                : phuTungChinhSua.getDuongDanAnh();

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setResizable(false);
        getRootPane().putClientProperty("JRootPane.titleBarBackground", ThemeFlatLaf.MAU_TITLE_BAR);
        getRootPane().putClientProperty("JRootPane.titleBarForeground", ThemeFlatLaf.MAU_SIDEBAR_CHU);

        JPanel pnlGoc = new JPanel(new BorderLayout());
        pnlGoc.setBackground(Color.WHITE);

        JPanel pnlThan = new JPanel();
        pnlThan.setLayout(new BoxLayout(pnlThan, BoxLayout.Y_AXIS));
        pnlThan.setBackground(Color.WHITE);
        pnlThan.setBorder(BorderFactory.createEmptyBorder(16, 20, 14, 20));

        // Khu vuc hinh anh san pham
        lblAnhXemTruoc = new JLabel();
        lblAnhXemTruoc.setPreferredSize(new Dimension(88, 88));
        lblAnhXemTruoc.setHorizontalAlignment(SwingConstants.CENTER);
        lblAnhXemTruoc.setBorder(BorderFactory.createLineBorder(ThemeFlatLaf.MAU_VIEN, 1));
        lblAnhXemTruoc.setOpaque(true);
        lblAnhXemTruoc.setBackground(ThemeFlatLaf.MAU_NEN_APP);

        lblDuongDanAnh = new JLabel(duongDanAnhHienTai);
        lblDuongDanAnh.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblDuongDanAnh.setForeground(ThemeFlatLaf.MAU_CHU_PHU);

        btnChonAnh = ThemeFlatLaf.taoNutPhu("Chọn ảnh (.png, .jpg)...");
        btnChonAnh.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        btnChonAnh.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                xuLyChonAnh();
            }
        });

        btnAnhMacDinh = ThemeFlatLaf.taoNutPhu("Ảnh mặc định");
        btnAnhMacDinh.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        btnAnhMacDinh.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tepAnhMoiChon = null;
                duongDanAnhHienTai = HinhAnhUtil.ANH_MAC_DINH;
                danhDauDaChinhSua();
                capNhatXemTruocAnh();
            }
        });

        txtTenPhuTung = ThemeFlatLaf.taoOThongTin("Ví dụ: Dầu nhớt Castrol Magnatec 5W-30", 32);
        cmbLoaiSanPham = new JComboBox<>(new String[] {
                "Phụ tùng", "Dầu nhớt", "Nước làm mát", "Vật tư tiêu hao"
        });
        cmbLoaiSanPham.setFont(ThemeFlatLaf.FONT_CHU_THUONG);

        txtHangSanXuat = ThemeFlatLaf.taoOThongTin("Ví dụ: Bosch, Castrol, Toyota...", 20);
        cmbDonViTinh = new JComboBox<>(new String[] {"cái", "bộ", "lít", "chai"});
        cmbDonViTinh.setFont(ThemeFlatLaf.FONT_CHU_THUONG);

        txtMucToiThieu = ThemeFlatLaf.taoOThongTin("Ví dụ: 5 (lít cho phép lẻ)", 16);
        txtGiaNhap = ThemeFlatLaf.taoOThongTin("VNĐ (VD: 150.000)", 16);
        txtGiaBan = ThemeFlatLaf.taoOThongTin("VNĐ (VD: 220.000)", 16);
        txtGiaBan.setToolTipText("Giá bán niêm yết chưa VAT (VNĐ).");
        txtThueSuatVAT = ThemeFlatLaf.taoOThongTin("Nhập thuế suất, kể cả 0 nếu không tính VAT", 16);
        txtThueSuatVAT.setHorizontalAlignment(JTextField.RIGHT);
        txtThueSuatVAT.setToolTipText("Bắt buộc nhập từ 0 đến 100; tối đa 2 số thập phân, dùng dấu . hoặc ,.");
        ganDinhDangTienKhiRoiO(txtGiaNhap);
        ganDinhDangTienKhiRoiO(txtGiaBan);

        txtTonChiDoc = ThemeFlatLaf.taoOThongTin("", 20);
        txtTonChiDoc.setEditable(false);
        txtTonChiDoc.setBackground(ThemeFlatLaf.MAU_NEN_CHI_DOC);

        cmbHieuLuc = new JComboBox<>(new String[] {"Đang sử dụng", "Ngừng sử dụng"});
        cmbHieuLuc.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        if (phuTungChinhSua == null) {
            cmbHieuLuc.setEnabled(false);
        }

        pnlThan.add(taoKhuVucAnh());
        pnlThan.add(Box.createVerticalStrut(12));
        pnlThan.add(taoLuoiForm());
        pnlThan.add(Box.createVerticalStrut(10));
        pnlThan.add(taoBannerGhiChu());

        pnlGoc.add(pnlThan, BorderLayout.CENTER);

        JPanel pnlChan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        pnlChan.setBackground(ThemeFlatLaf.MAU_NEN_APP);
        pnlChan.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, ThemeFlatLaf.MAU_VIEN));

        btnHuy = ThemeFlatLaf.taoNutPhu("Hủy");
        btnLuu = ThemeFlatLaf.taoNutChinh(phuTungChinhSua == null ? "Lưu vật tư mới" : "Lưu thay đổi");
        btnLuu.setEnabled(SessionNguoiDung.daDangNhap() && "QUAN_LY".equals(SessionNguoiDung.getVaiTro()));

        btnHuy.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                xuLyDongDialog();
            }
        });
        btnLuu.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                xuLyLuu();
            }
        });

        pnlChan.add(btnHuy);
        pnlChan.add(btnLuu);
        pnlGoc.add(pnlChan, BorderLayout.SOUTH);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                xuLyDongDialog();
            }
        });

        setContentPane(pnlGoc);
        dienDuLieuBanDau();
        capNhatXemTruocAnh();
        ganTheoDoiThayDoi();
        dangKhoiTao = false;
        daChinhSuaDuLieu = false;
        caiDatPhimTat();

        pack();
        setMinimumSize(new Dimension(620, getPreferredSize().height));
        setLocationRelativeTo(owner);
    }

    public boolean isDaLuuThanhCong() {
        return daLuuThanhCong;
    }

    public boolean isMuonNhapKhoNgay() {
        return muonNhapKhoNgay;
    }

    public PhuTung getVatTuVuaThem() {
        return vatTuVuaThem;
    }

    private void danhDauDaChinhSua() {
        if (!dangKhoiTao) {
            daChinhSuaDuLieu = true;
        }
    }

    private void ganTheoDoiThayDoi() {
        DocumentListener dl = new DocumentListener() {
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
        txtTenPhuTung.getDocument().addDocumentListener(dl);
        txtHangSanXuat.getDocument().addDocumentListener(dl);
        txtMucToiThieu.getDocument().addDocumentListener(dl);
        txtGiaNhap.getDocument().addDocumentListener(dl);
        txtGiaBan.getDocument().addDocumentListener(dl);
        txtThueSuatVAT.getDocument().addDocumentListener(dl);

        ActionListener al = new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                danhDauDaChinhSua();
            }
        };
        cmbLoaiSanPham.addActionListener(al);
        cmbDonViTinh.addActionListener(al);
        cmbHieuLuc.addActionListener(al);
    }

    private void ganDinhDangTienKhiRoiO(final JTextField txt) {
        txt.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                long gia;
                try {
                    gia = DinhDangUtil.docTien(txt.getText());
                } catch (NumberFormatException ex) {
                    return;
                }
                boolean trangThaiCu = dangKhoiTao;
                dangKhoiTao = true;
                try {
                    txt.setText(dinhDangTienKhongDonVi(gia));
                } finally {
                    dangKhoiTao = trangThaiCu;
                }
            }
        });
    }

    private static String dinhDangTienKhongDonVi(long soTien) {
        return DinhDangUtil.dinhDangTien(soTien).replace(" đ", "");
    }

    private void xuLyDongDialog() {
        if (daChinhSuaDuLieu && !daLuuThanhCong) {
            int chon = JOptionPane.showConfirmDialog(
                    this,
                    "Thông tin vật tư đang chỉnh sửa chưa được lưu. Bạn có chắc chắn muốn đóng?",
                    "Xác nhận đóng",
                    JOptionPane.YES_NO_OPTION
            );
            if (chon != JOptionPane.YES_OPTION) {
                return;
            }
        }
        dispose();
    }

    private TheBoGocPanel taoKhuVucAnh() {
        TheBoGocPanel pnlAnh = new TheBoGocPanel(new BorderLayout(14, 0), 8,
                ThemeFlatLaf.MAU_NEN_THE_MOI, ThemeFlatLaf.MAU_VIEN);
        pnlAnh.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        pnlAnh.setAlignmentX(LEFT_ALIGNMENT);

        pnlAnh.add(lblAnhXemTruoc, BorderLayout.WEST);

        JPanel pnlThongTinAnh = new JPanel();
        pnlThongTinAnh.setLayout(new BoxLayout(pnlThongTinAnh, BoxLayout.Y_AXIS));
        pnlThongTinAnh.setOpaque(false);

        JLabel lblTieuDeAnh = new JLabel("Hình ảnh sản phẩm (Hiển thị trên Kho & Báo giá có ảnh)");
        lblTieuDeAnh.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblTieuDeAnh.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        lblTieuDeAnh.setAlignmentX(LEFT_ALIGNMENT);

        lblDuongDanAnh.setAlignmentX(LEFT_ALIGNMENT);

        JPanel pnlNutAnh = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        pnlNutAnh.setOpaque(false);
        pnlNutAnh.setAlignmentX(LEFT_ALIGNMENT);
        pnlNutAnh.add(btnChonAnh);
        pnlNutAnh.add(btnAnhMacDinh);

        pnlThongTinAnh.add(lblTieuDeAnh);
        pnlThongTinAnh.add(Box.createVerticalStrut(4));
        pnlThongTinAnh.add(lblDuongDanAnh);
        pnlThongTinAnh.add(Box.createVerticalStrut(8));
        pnlThongTinAnh.add(pnlNutAnh);

        pnlAnh.add(pnlThongTinAnh, BorderLayout.CENTER);
        return pnlAnh;
    }

    private JPanel taoLuoiForm() {
        JPanel pnlLuoi = new JPanel(new GridBagLayout());
        pnlLuoi.setOpaque(false);
        pnlLuoi.setAlignmentX(LEFT_ALIGNMENT);

        themTruong(pnlLuoi, 0, 0, 2, "Tên vật tư / phụ tùng *", txtTenPhuTung);
        themTruong(pnlLuoi, 0, 1, 1, "Loại sản phẩm *", cmbLoaiSanPham);
        themTruong(pnlLuoi, 1, 1, 1, "Hãng sản xuất", txtHangSanXuat);
        themTruong(pnlLuoi, 0, 2, 1, "Đơn vị tính *", cmbDonViTinh);
        themTruong(pnlLuoi, 1, 2, 1, "Mức tối thiểu cảnh báo *", txtMucToiThieu);
        themTruong(pnlLuoi, 0, 3, 1, "Giá nhập tham chiếu (VNĐ) *", txtGiaNhap);
        themTruong(pnlLuoi, 1, 3, 1, "Giá bán chưa VAT (VNĐ) *", txtGiaBan);
        themTruong(pnlLuoi, 0, 4, 2, "VAT (%) *", txtThueSuatVAT);

        if (phuTungChinhSua != null) {
            themTruong(pnlLuoi, 0, 5, 1, "Tồn hiện tại (Chỉ đọc · đổi qua Nhập kho)", txtTonChiDoc);
            themTruong(pnlLuoi, 1, 5, 1, "Hiệu lực sử dụng", cmbHieuLuc);
        }

        return pnlLuoi;
    }

    private void themTruong(JPanel pnlCha, int cot, int dong, int soCotChiem, String nhan, JComponent oNhap) {
        JPanel pnlTruong = new JPanel(new BorderLayout(0, 5));
        pnlTruong.setOpaque(false);

        JLabel lbl = new JLabel(nhan);
        lbl.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lbl.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);

        oNhap.setPreferredSize(new Dimension(soCotChiem == 2 ? 560 : 272, 34));
        pnlTruong.add(lbl, BorderLayout.NORTH);
        pnlTruong.add(oNhap, BorderLayout.CENTER);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = cot;
        gbc.gridy = dong;
        gbc.gridwidth = soCotChiem;
        gbc.weightx = soCotChiem == 2 ? 1.0 : 0.5;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(0, cot == 0 ? 0 : 14, 10, 0);
        pnlCha.add(pnlTruong, gbc);
    }

    private TheBoGocPanel taoBannerGhiChu() {
        TheBoGocPanel pnlBanner = new TheBoGocPanel(new BorderLayout(8, 0), 8,
                ThemeFlatLaf.MAU_XANH_HUONG_DAN_NEN, ThemeFlatLaf.MAU_XANH_HUONG_DAN_VIEN);
        pnlBanner.setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));
        pnlBanner.setAlignmentX(LEFT_ALIGNMENT);

        String noiDung = phuTungChinhSua == null
                ? "<html>Vật tư mới có tồn kho ban đầu = <b>0</b>. Sau khi lưu, bạn có thể chọn mở ngay "
                  + "<b>Nhập kho (05.6)</b> để bổ sung tồn kho. Ảnh chọn sẽ tự sao chép vào "
                  + "<code>resources/images/phutung/</code>.</html>"
                : "<html>Chỉ sửa được thông tin danh mục, giá và hình ảnh tại đây. Mọi thay đổi số lượng tồn kho "
                  + "đều đi qua <b>Nhập kho</b>, <b>Cấp sửa chữa</b> hoặc <b>Hoàn kho</b>.</html>";
        JLabel lbl = new JLabel(noiDung);
        lbl.setIcon(BieuTuongUtil.iconThongTin(15, ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU));
        lbl.setIconTextGap(8);
        lbl.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lbl.setForeground(ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU);
        pnlBanner.add(lbl, BorderLayout.CENTER);
        return pnlBanner;
    }

    private void dienDuLieuBanDau() {
        if (phuTungChinhSua == null) {
            txtMucToiThieu.setText("5");
            return;
        }
        txtTenPhuTung.setText(phuTungChinhSua.getTenPhuTung());
        cmbLoaiSanPham.setSelectedItem(phuTungChinhSua.getLoaiSanPham());
        txtHangSanXuat.setText(phuTungChinhSua.getHangSanXuat());
        cmbDonViTinh.setSelectedItem(phuTungChinhSua.getDonViTinh());
        txtMucToiThieu.setText(DinhDangUtil.dinhDangSoLuong(phuTungChinhSua.getMucToiThieu()));
        txtGiaNhap.setText(dinhDangTienKhongDonVi(phuTungChinhSua.getGiaNhap()));
        txtGiaBan.setText(dinhDangTienKhongDonVi(phuTungChinhSua.getGiaBan()));
        txtThueSuatVAT.setText(entity.TinhTienVAT.dinhDangThueSuat(phuTungChinhSua.getThueSuatVAT()));
        txtTonChiDoc.setText("Khả dụng: " + DinhDangUtil.dinhDangSoLuong(phuTungChinhSua.getTonKhaDung())
                + " " + phuTungChinhSua.getDonViTinh()
                + " (Thực tế " + DinhDangUtil.dinhDangSoLuong(phuTungChinhSua.getSoLuongTon())
                + " · Giữ " + DinhDangUtil.dinhDangSoLuong(phuTungChinhSua.getSoLuongGiuCho()) + ")");
        cmbHieuLuc.setSelectedIndex(phuTungChinhSua.isHoatDong() ? 0 : 1);
    }

    private void xuLyChonAnh() {
        JFileChooser fchAnh = new JFileChooser();
        fchAnh.setDialogTitle("Chọn hình ảnh vật tư (.png, .jpg, .jpeg)");
        fchAnh.setAcceptAllFileFilterUsed(false);
        fchAnh.setFileFilter(new FileNameExtensionFilter("Hình ảnh (*.png, *.jpg, *.jpeg)", "png", "jpg", "jpeg"));
        int kq = fchAnh.showOpenDialog(this);
        if (kq == JFileChooser.APPROVE_OPTION) {
            File tep = fchAnh.getSelectedFile();
            if (tep != null && tep.isFile()) {
                tepAnhMoiChon = tep;
                danhDauDaChinhSua();
                capNhatXemTruocAnh();
            }
        }
    }

    private void capNhatXemTruocAnh() {
        if (tepAnhMoiChon != null) {
            lblAnhXemTruoc.setIcon(HinhAnhUtil.taiAnhThuPhong(tepAnhMoiChon.getAbsolutePath(), 80, 80));
            lblDuongDanAnh.setText("Ảnh mới chọn: " + tepAnhMoiChon.getName() + " (sẽ tự copy khi lưu)");
        } else {
            lblAnhXemTruoc.setIcon(HinhAnhUtil.taiAnhThuPhong(duongDanAnhHienTai, 80, 80));
            lblDuongDanAnh.setText("Đường dẫn: " + duongDanAnhHienTai);
        }
    }

    private void caiDatPhimTat() {
        getRootPane().setDefaultButton(btnLuu);
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "dongPhuTungEsc");
        getRootPane().getActionMap().put("dongPhuTungEsc", new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                xuLyDongDialog();
            }
        });
    }

    private void xuLyLuu() {
        if (!SessionNguoiDung.daDangNhap() || !"QUAN_LY".equals(SessionNguoiDung.getVaiTro())) {
            baoLoiVaFocus("Chỉ tài khoản Quản lý mới được cập nhật vật tư và VAT.", txtThueSuatVAT);
            return;
        }
        if (!btnLuu.isEnabled()) {
            return;
        }
        String ten = txtTenPhuTung.getText().trim().replaceAll("\\s+", " ");
        if (ten.length() < 2 || ten.length() > 200) {
            baoLoiVaFocus("Tên vật tư phải từ 2 đến 200 ký tự.", txtTenPhuTung);
            return;
        }

        String loai = String.valueOf(cmbLoaiSanPham.getSelectedItem());
        String hang = txtHangSanXuat.getText().trim();
        String donVi = String.valueOf(cmbDonViTinh.getSelectedItem());

        double mucToiThieu;
        try {
            String rawMuc = txtMucToiThieu.getText().trim().replace(',', '.');
            mucToiThieu = Double.parseDouble(rawMuc);
        } catch (NumberFormatException ex) {
            baoLoiVaFocus("Mức tối thiểu phải là số không âm hợp lệ.", txtMucToiThieu);
            return;
        }
        if (!Double.isFinite(mucToiThieu) || mucToiThieu < 0) {
            baoLoiVaFocus("Mức tối thiểu không được âm.", txtMucToiThieu);
            return;
        }
        if (Math.abs(mucToiThieu * 100.0 - Math.rint(mucToiThieu * 100.0)) > 1e-6) {
            baoLoiVaFocus("Mức tối thiểu chỉ cho phép tối đa 2 chữ số thập phân.", txtMucToiThieu);
            return;
        }
        mucToiThieu = Math.round(mucToiThieu * 100.0) / 100.0;
        if (!"lít".equals(donVi) && Math.abs(mucToiThieu - Math.rint(mucToiThieu)) > 1e-6) {
            baoLoiVaFocus("Đơn vị \"" + donVi + "\" yêu cầu mức tối thiểu là số nguyên.", txtMucToiThieu);
            return;
        }

        long giaNhap = docTien(txtGiaNhap, "Giá nhập");
        if (giaNhap < 0) {
            return;
        }
        long giaBan = docTien(txtGiaBan, "Giá bán");
        if (giaBan < 0) {
            return;
        }
        long thueSuatVAT;
        try {
            thueSuatVAT = docThueSuatVAT(txtThueSuatVAT.getText());
        } catch (IllegalArgumentException ex) {
            baoLoiVaFocus(ex.getMessage(), txtThueSuatVAT);
            return;
        }
        if (giaBan < giaNhap) {
            int chon = JOptionPane.showConfirmDialog(
                    this,
                    "Giá bán (" + DinhDangUtil.dinhDangTien(giaBan) + ") đang thấp hơn giá nhập ("
                            + DinhDangUtil.dinhDangTien(giaNhap) + "). Bạn vẫn muốn lưu?",
                    "Cảnh báo giá bán",
                    JOptionPane.YES_NO_OPTION
            );
            if (chon != JOptionPane.YES_OPTION) {
                txtGiaBan.requestFocusInWindow();
                return;
            }
        }

        boolean hoatDong = phuTungChinhSua == null || cmbHieuLuc.getSelectedIndex() == 0;
        if (phuTungChinhSua != null && phuTungChinhSua.isHoatDong() && !hoatDong) {
            int chon = JOptionPane.showConfirmDialog(
                    this,
                    "Ngừng sử dụng vật tư \"" + ten + "\"?\n"
                            + "Vật tư sẽ không hiển thị ở báo giá/nhập kho mới nhưng lịch sử cũ vẫn giữ nguyên.",
                    "Xác nhận ngừng sử dụng vật tư",
                    JOptionPane.YES_NO_OPTION
            );
            if (chon != JOptionPane.YES_OPTION) {
                return;
            }
        }

        final PhuTung pt = new PhuTung();
        if (phuTungChinhSua != null) {
            pt.setMaPhuTung(phuTungChinhSua.getMaPhuTung());
        }
        pt.setTenPhuTung(ten);
        pt.setLoaiSanPham(loai);
        pt.setHangSanXuat(hang);
        pt.setDonViTinh(donVi);
        pt.setGiaNhap(giaNhap);
        pt.setGiaBan(giaBan);
        pt.setThueSuatVAT(thueSuatVAT);
        pt.setMucToiThieu(mucToiThieu);
        pt.setHoatDong(hoatDong);

        btnLuu.setEnabled(false);
        btnHuy.setEnabled(false);
        btnChonAnh.setEnabled(false);
        btnAnhMacDinh.setEnabled(false);

        Thread luong = new Thread(new Runnable() {
            @Override
            public void run() {
                String duongDanAnhVuaSaoChep = null;
                try {
                    String duongDanLuu = duongDanAnhHienTai;
                    if (tepAnhMoiChon != null) {
                        String tienToAnh = phuTungChinhSua == null ? "pt" : phuTungChinhSua.getMaPhuTung();
                        duongDanLuu = HinhAnhUtil.saoChepAnhPhuTung(tepAnhMoiChon, tienToAnh);
                        duongDanAnhVuaSaoChep = duongDanLuu;
                    }
                    pt.setDuongDanAnh(duongDanLuu);

                    if (phuTungChinhSua == null) {
                        final String maMoi = phuTungDAO.themPhuTung(pt);
                        pt.setMaPhuTung(maMoi);
                        SwingUtilities.invokeLater(new Runnable() {
                            @Override
                            public void run() {
                                daLuuThanhCong = true;
                                daChinhSuaDuLieu = false;
                                vatTuVuaThem = pt;
                                int chon = JOptionPane.showConfirmDialog(
                                        PhuTungDialog.this,
                                        "Đã thêm vật tư mới " + maMoi + " thành công (Tồn ban đầu = 0).\n"
                                                + "Bạn có muốn mở Nhập kho ngay cho vật tư này không?",
                                        "Thêm vật tư thành công",
                                        JOptionPane.YES_NO_OPTION,
                                        JOptionPane.INFORMATION_MESSAGE
                                );
                                muonNhapKhoNgay = (chon == JOptionPane.YES_OPTION);
                                dispose();
                            }
                        });
                    } else {
                        phuTungDAO.capNhatPhuTung(pt);
                        SwingUtilities.invokeLater(new Runnable() {
                            @Override
                            public void run() {
                                daLuuThanhCong = true;
                                daChinhSuaDuLieu = false;
                                JOptionPane.showMessageDialog(
                                        PhuTungDialog.this,
                                        "Đã cập nhật vật tư " + pt.getMaPhuTung() + " thành công.",
                                        "Cập nhật thành công",
                                        JOptionPane.INFORMATION_MESSAGE
                                );
                                dispose();
                            }
                        });
                    }
                } catch (final IOException | SQLException ex) {
                    // Don dep file anh vua copy neu luu DB that bai, tranh sinh file rac tren o dia.
                    xoaAnhRacNeuCo(duongDanAnhVuaSaoChep);
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            JOptionPane.showMessageDialog(
                                    PhuTungDialog.this,
                                    ex.getMessage(),
                                    "Không thể lưu vật tư",
                                    JOptionPane.ERROR_MESSAGE
                            );
                        }
                    });
                } finally {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            btnLuu.setEnabled(SessionNguoiDung.daDangNhap()
                                    && "QUAN_LY".equals(SessionNguoiDung.getVaiTro()));
                            btnHuy.setEnabled(true);
                            btnChonAnh.setEnabled(true);
                            btnAnhMacDinh.setEnabled(true);
                        }
                    });
                }
            }
        }, "garage-save-phutung");
        luong.setDaemon(true);
        luong.start();
    }

    private void xoaAnhRacNeuCo(String duongDanTuongDoi) {
        if (duongDanTuongDoi == null || duongDanTuongDoi.equals(HinhAnhUtil.ANH_MAC_DINH)) {
            return;
        }
        try {
            Path p = Paths.get(duongDanTuongDoi);
            Files.deleteIfExists(p);
        } catch (IOException ex) {
            System.err.println("Khong the xoa tep anh tam " + duongDanTuongDoi + ": " + ex.getMessage());
        }
    }

    private long docTien(JTextField txt, String tenTruong) {
        String raw = txt.getText();
        try {
            long giaTri = DinhDangUtil.docTien(raw);
            if (giaTri < 0) {
                baoLoiVaFocus(tenTruong + " không được âm.", txt);
                return -1;
            }
            return giaTri;
        } catch (NumberFormatException ex) {
            baoLoiVaFocus(tenTruong + " phải là số nguyên không âm (VNĐ).", txt);
            return -1;
        }
    }

    /** Đọc chính xác phần trăm VAT; không làm tròn hay tự chọn mức thuế. */
    static long docThueSuatVAT(String giaTri) {
        return entity.TinhTienVAT.docThueSuat(giaTri);
    }

    private void baoLoiVaFocus(String thongBao, JComponent oLoi) {
        JOptionPane.showMessageDialog(this, thongBao, "Dữ liệu chưa hợp lệ", JOptionPane.WARNING_MESSAGE);
        oLoi.requestFocusInWindow();
        if (oLoi instanceof JTextField) {
            ((JTextField) oLoi).selectAll();
        }
    }
}
