package ui.dialog.quanly;

import dao.DichVuDAO;
import entity.DichVu;
import entity.KyNang;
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
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import session.SessionNguoiDung;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import utils.BieuTuongUtil;
import utils.DinhDangUtil;

/** Dialog thêm mới hoặc chỉnh sửa dịch vụ và đơn giá. */
public class DichVuDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private final transient DichVuDAO dichVuDAO;
    private final transient DichVu dichVuChinhSua;

    private final JTextField txtTenDichVu;
    private final JComboBox<String> cmbNhomDichVu;
    private final JComboBox<MucKyNang> cmbKyNang;
    private final JComboBox<String> cmbDonViTinh;
    private final JTextField txtDonGia;
    private final JTextField txtThueSuatVAT;
    private final JSpinner spnThoiGianPhut;
    private final JComboBox<String> cmbHieuLuc;
    private final JTextArea txaMoTa;
    private final JButton btnHuy;
    private final JButton btnLuu;

    private boolean daLuuThanhCong;
    private boolean daChinhSuaDuLieu;
    private boolean dangKhoiTao = true;

    /** Khởi tạo dialog thêm hoặc sửa dịch vụ. */
    public DichVuDialog(Frame owner, DichVuDAO dichVuDAO, DichVu dichVuChinhSua, List<KyNang> danhMucKyNang) {
        this(owner, dichVuDAO, dichVuChinhSua, danhMucKyNang, null);
    }

    /** Khởi tạo dialog thêm hoặc sửa dịch vụ có gợi ý nhóm dịch vụ. */
    public DichVuDialog(Frame owner, DichVuDAO dichVuDAO, DichVu dichVuChinhSua,
                        List<KyNang> danhMucKyNang, List<String> danhSachNhomDichVu) {
        super(owner, dichVuChinhSua == null
                ? "Thêm dịch vụ mới"
                : "Chỉnh sửa dịch vụ · " + dichVuChinhSua.getMaDichVu(), true);
        this.dichVuDAO = dichVuDAO;
        this.dichVuChinhSua = dichVuChinhSua;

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

        txtTenDichVu = ThemeFlatLaf.taoOThongTin("Ví dụ: Công thay má phanh trước", 32);

        Set<String> tapNhom = new LinkedHashSet<>();
        if (danhSachNhomDichVu != null) {
            for (String nhom : danhSachNhomDichVu) {
                if (nhom != null && !nhom.trim().isEmpty()) {
                    tapNhom.add(nhom.trim());
                }
            }
        }
        if (tapNhom.isEmpty()) {
            tapNhom.add("Bảo dưỡng định kỳ");
            tapNhom.add("Gầm & Phanh");
            tapNhom.add("Động cơ");
            tapNhom.add("Điện & Điều hòa");
            tapNhom.add("Đồng & Sơn");
        }
        if (dichVuChinhSua != null && dichVuChinhSua.getNhomDichVu() != null
                && !dichVuChinhSua.getNhomDichVu().trim().isEmpty()) {
            tapNhom.add(dichVuChinhSua.getNhomDichVu().trim());
        }
        cmbNhomDichVu = new JComboBox<>(tapNhom.toArray(new String[0]));
        cmbNhomDichVu.setEditable(true);
        cmbNhomDichVu.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        if (dichVuChinhSua == null) {
            cmbNhomDichVu.setSelectedIndex(-1);
        }

        List<MucKyNang> dsChonKyNang = new ArrayList<>();
        if (danhMucKyNang != null) {
            for (KyNang kn : danhMucKyNang) {
                dsChonKyNang.add(new MucKyNang(kn, kn.getTenKyNang()));
            }
        }
        cmbKyNang = new JComboBox<>(dsChonKyNang.toArray(new MucKyNang[0]));
        cmbKyNang.setFont(ThemeFlatLaf.FONT_CHU_THUONG);

        cmbDonViTinh = new JComboBox<>(new String[] {"Lần", "Bộ", "Cái", "Giờ"});
        cmbDonViTinh.setEditable(true);
        cmbDonViTinh.setFont(ThemeFlatLaf.FONT_CHU_THUONG);

        txtDonGia = ThemeFlatLaf.taoOThongTin("Ví dụ: 350.000", 16);
        txtDonGia.setToolTipText("Đơn giá tiền công chưa VAT (VNĐ).");
        txtThueSuatVAT = ThemeFlatLaf.taoOThongTin("Nhập thuế suất, kể cả 0 nếu không tính VAT", 16);
        txtThueSuatVAT.setHorizontalAlignment(JTextField.RIGHT);
        txtThueSuatVAT.setToolTipText("Bắt buộc nhập từ 0 đến 100; tối đa 2 số thập phân, dùng dấu . hoặc ,.");
        txtDonGia.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                dinhDangLaiDonGia();
            }
        });

        spnThoiGianPhut = new JSpinner(new SpinnerNumberModel(30, 5, 1440, 5));
        spnThoiGianPhut.setFont(ThemeFlatLaf.FONT_CHU_THUONG);

        cmbHieuLuc = new JComboBox<>(new String[] {"Đang áp dụng", "Ngừng áp dụng"});
        cmbHieuLuc.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        if (dichVuChinhSua == null) {
            cmbHieuLuc.setEnabled(false);
        }

        txaMoTa = new JTextArea(3, 30);
        txaMoTa.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        txaMoTa.setLineWrap(true);
        txaMoTa.setWrapStyleWord(true);
        txaMoTa.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));

        pnlThan.add(taoLuoiForm());
        pnlThan.add(Box.createVerticalStrut(12));
        pnlThan.add(taoBannerGhiChu());

        pnlGoc.add(pnlThan, BorderLayout.CENTER);

        JPanel pnlChan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        pnlChan.setBackground(ThemeFlatLaf.MAU_NEN_APP);
        pnlChan.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, ThemeFlatLaf.MAU_VIEN));

        btnHuy = ThemeFlatLaf.taoNutPhu("Hủy");
        btnLuu = ThemeFlatLaf.taoNutChinh(dichVuChinhSua == null ? "Lưu dịch vụ mới" : "Lưu thay đổi");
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
        ganTheoDoiThayDoi();
        dangKhoiTao = false;
        daChinhSuaDuLieu = false;
        caiDatPhimTat();

        pack();
        setMinimumSize(new Dimension(600, getPreferredSize().height));
        setLocationRelativeTo(owner);
    }

    public boolean isDaLuuThanhCong() {
        return daLuuThanhCong;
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
        txtTenDichVu.getDocument().addDocumentListener(dl);
        txtDonGia.getDocument().addDocumentListener(dl);
        txtThueSuatVAT.getDocument().addDocumentListener(dl);
        txaMoTa.getDocument().addDocumentListener(dl);

        ActionListener al = new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                danhDauDaChinhSua();
            }
        };
        cmbNhomDichVu.addActionListener(al);
        cmbKyNang.addActionListener(al);
        cmbDonViTinh.addActionListener(al);
        cmbHieuLuc.addActionListener(al);
        spnThoiGianPhut.addChangeListener(new ChangeListener() {
            @Override
            public void stateChanged(ChangeEvent e) {
                danhDauDaChinhSua();
            }
        });
    }

    private void dinhDangLaiDonGia() {
        long gia;
        try {
            gia = DinhDangUtil.docTien(txtDonGia.getText());
        } catch (NumberFormatException ex) {
            return;
        }
        boolean trangThaiCu = dangKhoiTao;
        dangKhoiTao = true;
        try {
            txtDonGia.setText(dinhDangTienKhongDonVi(gia));
        } finally {
            dangKhoiTao = trangThaiCu;
        }
    }

    private static String dinhDangTienKhongDonVi(long soTien) {
        return DinhDangUtil.dinhDangTien(soTien).replace(" đ", "");
    }

    private void xuLyDongDialog() {
        if (daChinhSuaDuLieu && !daLuuThanhCong) {
            int chon = JOptionPane.showConfirmDialog(
                    this,
                    "Thông tin dịch vụ đang chỉnh sửa chưa được lưu. Bạn có chắc chắn muốn đóng?",
                    "Xác nhận đóng",
                    JOptionPane.YES_NO_OPTION
            );
            if (chon != JOptionPane.YES_OPTION) {
                return;
            }
        }
        dispose();
    }

    private JPanel taoLuoiForm() {
        JPanel pnlLuoi = new JPanel(new GridBagLayout());
        pnlLuoi.setOpaque(false);
        pnlLuoi.setAlignmentX(LEFT_ALIGNMENT);

        themTruong(pnlLuoi, 0, 0, 2, "Tên dịch vụ *", txtTenDichVu);
        themTruong(pnlLuoi, 0, 1, 1, "Nhóm dịch vụ * (Chọn hoặc gõ mới)", cmbNhomDichVu);
        themTruong(pnlLuoi, 1, 1, 1, "Kỹ năng yêu cầu * (phân công thợ)", cmbKyNang);
        themTruong(pnlLuoi, 0, 2, 1, "Đơn vị tính *", cmbDonViTinh);
        themTruong(pnlLuoi, 1, 2, 1, "Tiền công chưa VAT (VNĐ) *", txtDonGia);
        themTruong(pnlLuoi, 0, 3, 1, "Thời lượng dự kiến (phút) *", spnThoiGianPhut);
        themTruong(pnlLuoi, 1, 3, 1, "Hiệu lực áp dụng", cmbHieuLuc);
        themTruong(pnlLuoi, 0, 4, 2, "VAT (%) *", txtThueSuatVAT);

        JScrollPane scrMoTa = new JScrollPane(txaMoTa);
        scrMoTa.setBorder(BorderFactory.createLineBorder(ThemeFlatLaf.MAU_VIEN, 1));
        scrMoTa.setPreferredSize(new Dimension(540, 74));
        themTruong(pnlLuoi, 0, 5, 2, "Mô tả công việc", scrMoTa);

        return pnlLuoi;
    }

    private void themTruong(JPanel pnlCha, int cot, int dong, int soCotChiem, String nhan, JComponent oNhap) {
        JPanel pnlTruong = new JPanel(new BorderLayout(0, 5));
        pnlTruong.setOpaque(false);

        JLabel lbl = new JLabel(nhan);
        lbl.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lbl.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);

        if (!(oNhap instanceof JScrollPane)) {
            oNhap.setPreferredSize(new Dimension(soCotChiem == 2 ? 540 : 262, 34));
        }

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

        JLabel lbl = new JLabel("Đơn giá và thời lượng mới chỉ áp dụng cho báo giá lập mới, "
                + "không làm thay đổi hóa đơn đã chốt trước đó.");
        lbl.setIcon(BieuTuongUtil.iconThongTin(15, ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU));
        lbl.setIconTextGap(8);
        lbl.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lbl.setForeground(ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU);
        pnlBanner.add(lbl, BorderLayout.CENTER);
        return pnlBanner;
    }

    private void dienDuLieuBanDau() {
        if (dichVuChinhSua == null) {
            return;
        }
        txtTenDichVu.setText(dichVuChinhSua.getTenDichVu());
        cmbNhomDichVu.setSelectedItem(dichVuChinhSua.getNhomDichVu());
        cmbDonViTinh.setSelectedItem(dichVuChinhSua.getDonViTinh());
        txtDonGia.setText(dinhDangTienKhongDonVi(dichVuChinhSua.getDonGia()));
        txtThueSuatVAT.setText(entity.TinhTienVAT.dinhDangThueSuat(dichVuChinhSua.getThueSuatVAT()));
        spnThoiGianPhut.setValue(dichVuChinhSua.getThoiGianDuKienPhut());
        cmbHieuLuc.setSelectedIndex(dichVuChinhSua.isHoatDong() ? 0 : 1);
        txaMoTa.setText(dichVuChinhSua.getMoTa());

        KyNang kn = dichVuChinhSua.getKyNang();
        if (kn != null) {
            for (int i = 0; i < cmbKyNang.getItemCount(); i++) {
                KyNang muc = cmbKyNang.getItemAt(i).kyNang;
                if (muc != null && muc.getMaKyNang().equals(kn.getMaKyNang())) {
                    cmbKyNang.setSelectedIndex(i);
                    break;
                }
            }
        }
    }

    private void caiDatPhimTat() {
        getRootPane().setDefaultButton(btnLuu);
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "dongDichVuEsc");
        getRootPane().getActionMap().put("dongDichVuEsc", new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                xuLyDongDialog();
            }
        });
    }

    private void xuLyLuu() {
        if (!SessionNguoiDung.daDangNhap() || !"QUAN_LY".equals(SessionNguoiDung.getVaiTro())) {
            baoLoiVaFocus("Chỉ tài khoản Quản lý mới được cập nhật dịch vụ và VAT.", txtThueSuatVAT);
            return;
        }
        if (!btnLuu.isEnabled()) {
            return;
        }
        String ten = txtTenDichVu.getText().trim().replaceAll("\\s+", " ");
        if (ten.length() < 2 || ten.length() > 200) {
            baoLoiVaFocus("Tên dịch vụ phải từ 2 đến 200 ký tự.", txtTenDichVu);
            return;
        }

        Object rawNhom = cmbNhomDichVu.getEditor().getItem();
        String nhom = rawNhom == null ? "" : rawNhom.toString().trim().replaceAll("\\s+", " ");
        if (nhom.isEmpty() || nhom.length() > 100) {
            baoLoiVaFocus("Nhóm dịch vụ không được để trống (tối đa 100 ký tự).", cmbNhomDichVu);
            return;
        }

        Object rawDonVi = cmbDonViTinh.getEditor().getItem();
        String donVi = rawDonVi == null ? "" : rawDonVi.toString().trim();
        if (donVi.isEmpty() || donVi.length() > 30) {
            baoLoiVaFocus("Đơn vị tính không được để trống (tối đa 30 ký tự).", cmbDonViTinh);
            return;
        }

        String rawGia = txtDonGia.getText();
        long donGia;
        try {
            donGia = DinhDangUtil.docTien(rawGia);
        } catch (NumberFormatException ex) {
            baoLoiVaFocus("Đơn giá phải là số nguyên không âm (VNĐ).", txtDonGia);
            return;
        }
        if (donGia < 0) {
            baoLoiVaFocus("Đơn giá không được âm.", txtDonGia);
            return;
        }

        long thueSuatVAT;
        try {
            thueSuatVAT = docThueSuatVAT(txtThueSuatVAT.getText());
        } catch (IllegalArgumentException ex) {
            baoLoiVaFocus(ex.getMessage(), txtThueSuatVAT);
            return;
        }

        int thoiGianPhut = (Integer) spnThoiGianPhut.getValue();
        if (thoiGianPhut <= 0) {
            baoLoiVaFocus("Thời lượng dự kiến phải lớn hơn 0 phút.", spnThoiGianPhut);
            return;
        }

        boolean hoatDong = cmbHieuLuc.getSelectedIndex() == 0;
        if (dichVuChinhSua != null && dichVuChinhSua.isHoatDong() && !hoatDong) {
            int chon = JOptionPane.showConfirmDialog(
                    this,
                    "Ngừng áp dụng dịch vụ \"" + ten + "\"?\n"
                            + "Dịch vụ sẽ không hiển thị khi lập báo giá mới nhưng hóa đơn cũ vẫn giữ nguyên.",
                    "Xác nhận ngừng áp dụng dịch vụ",
                    JOptionPane.YES_NO_OPTION
            );
            if (chon != JOptionPane.YES_OPTION) {
                return;
            }
        }

        MucKyNang mucKN = (MucKyNang) cmbKyNang.getSelectedItem();
        KyNang kyNangChon = mucKN == null ? null : mucKN.kyNang;
        if (kyNangChon == null) {
            baoLoiVaFocus("Vui lòng chọn kỹ năng yêu cầu cho dịch vụ.", cmbKyNang);
            return;
        }
        String moTa = txaMoTa.getText().trim();

        final DichVu dv = new DichVu();
        if (dichVuChinhSua != null) {
            dv.setMaDichVu(dichVuChinhSua.getMaDichVu());
        }
        dv.setTenDichVu(ten);
        dv.setNhomDichVu(nhom);
        dv.setKyNang(kyNangChon);
        dv.setDonViTinh(donVi);
        dv.setDonGia(donGia);
        dv.setThueSuatVAT(thueSuatVAT);
        dv.setThoiGianDuKienPhut(thoiGianPhut);
        dv.setMoTa(moTa);
        dv.setHoatDong(hoatDong);

        btnLuu.setEnabled(false);
        btnHuy.setEnabled(false);

        Thread luong = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    if (dichVuChinhSua == null) {
                        final String maMoi = dichVuDAO.themDichVu(dv);
                        SwingUtilities.invokeLater(new Runnable() {
                            @Override
                            public void run() {
                                daLuuThanhCong = true;
                                daChinhSuaDuLieu = false;
                                JOptionPane.showMessageDialog(
                                        DichVuDialog.this,
                                        "Đã thêm dịch vụ mới " + maMoi + " thành công.",
                                        "Thành công",
                                        JOptionPane.INFORMATION_MESSAGE
                                );
                                dispose();
                            }
                        });
                    } else {
                        dichVuDAO.capNhatDichVu(dv);
                        SwingUtilities.invokeLater(new Runnable() {
                            @Override
                            public void run() {
                                daLuuThanhCong = true;
                                daChinhSuaDuLieu = false;
                                JOptionPane.showMessageDialog(
                                        DichVuDialog.this,
                                        "Đã cập nhật dịch vụ " + dv.getMaDichVu() + " thành công.",
                                        "Thành công",
                                        JOptionPane.INFORMATION_MESSAGE
                                );
                                dispose();
                            }
                        });
                    }
                } catch (final SQLException ex) {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            JOptionPane.showMessageDialog(
                                    DichVuDialog.this,
                                    ex.getMessage(),
                                    "Không thể lưu dịch vụ",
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
                        }
                    });
                }
            }
        }, "garage-save-dichvu");
        luong.setDaemon(true);
        luong.start();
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

    private static class MucKyNang {
        final KyNang kyNang;
        final String nhan;

        MucKyNang(KyNang kyNang, String nhan) {
            this.kyNang = kyNang;
            this.nhan = nhan;
        }

        @Override
        public String toString() {
            return nhan;
        }
    }
}
