package ui.dialog.quanly;

import com.formdev.flatlaf.FlatClientProperties;
import dao.NhanVienDAO;
import entity.HoSoNhanVien;
import entity.KyNang;
import entity.NhanVien;
import entity.TaiKhoan;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import utils.BieuTuongUtil;
import utils.DinhDangUtil;
import utils.MatKhauUtil;

/**
 * Dialog 05.7: Them / Sua Nhan vien Fulltime, gan Ky nang chuyen mon va quan ly khoa/mo khoa Tai khoan.
 */
public class NhanVienKyNangDialog extends JDialog {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter DINH_DANG_NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final transient NhanVienDAO nhanVienDAO;
    private final transient HoSoNhanVien hoSoChinhSua;
    private final transient List<KyNang> tatCaKyNang;
    private final transient Map<KyNang, JToggleButton> mapChipKyNang = new LinkedHashMap<>();

    private final JTextField txtHoTen;
    private final JTextField txtSoDienThoai;
    private final JTextField txtNgaySinh;
    private final JComboBox<String> cmbGioiTinh;
    private final JComboBox<MucVaiTro> cmbVaiTro;
    private final JComboBox<MucTrangThai> cmbTrangThai;
    private final JSpinner spnKinhNghiem;
    private final JTextField txtDiaChi;

    private JPanel pnlKhuVucKyNang;
    private java.awt.Component khoangCachSauKyNang;
    private JButton btnKhoaMoTaiKhoan;
    private JLabel lblThongTinTaiKhoan;
    private final JButton btnHuy;
    private final JButton btnLuu;

    private boolean daLuuThanhCong;
    private boolean taiKhoanDangHoatDong;

    /**
     * Khoi tao Dialog 05.7.
     *
     * @param owner cua so cha
     * @param nhanVienDAO DAO quan ly nhan vien
     * @param hoSoChinhSua null neu them moi; co gia tri neu chinh sua
     * @param tatCaKyNang danh muc ky nang tu dbo.KyNang
     */
    public NhanVienKyNangDialog(Frame owner, NhanVienDAO nhanVienDAO,
                                HoSoNhanVien hoSoChinhSua, List<KyNang> tatCaKyNang) {
        super(owner, hoSoChinhSua == null
                ? "Thêm nhân viên & Cấp quyền tài khoản"
                : "Chỉnh sửa nhân viên · " + hoSoChinhSua.getNhanVien().getMaNhanVien(), true);
        this.nhanVienDAO = nhanVienDAO;
        this.hoSoChinhSua = hoSoChinhSua;
        this.tatCaKyNang = tatCaKyNang == null ? new ArrayList<>() : tatCaKyNang;
        this.taiKhoanDangHoatDong = hoSoChinhSua != null
                && hoSoChinhSua.getTaiKhoan() != null
                && hoSoChinhSua.getTaiKhoan().isHoatDong();

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);

        JPanel pnlGoc = new JPanel(new BorderLayout());
        pnlGoc.setBackground(Color.WHITE);
        pnlGoc.setBorder(BorderFactory.createLineBorder(ThemeFlatLaf.MAU_VIEN_DAM, 1));

        pnlGoc.add(taoHeaderDialog(), BorderLayout.NORTH);

        JPanel pnlThan = new JPanel();
        pnlThan.setLayout(new BoxLayout(pnlThan, BoxLayout.Y_AXIS));
        pnlThan.setBackground(Color.WHITE);
        pnlThan.setBorder(BorderFactory.createEmptyBorder(16, 20, 14, 20));

        txtHoTen = ThemeFlatLaf.taoOThongTin("Ví dụ: Nguyễn Quốc Huy", 20);
        txtSoDienThoai = ThemeFlatLaf.taoOThongTin("10 số bắt đầu bằng 0", 16);
        txtNgaySinh = ThemeFlatLaf.taoOThongTin("dd/MM/yyyy (đủ 18 tuổi)", 16);
        cmbGioiTinh = new JComboBox<>(new String[] {"Nam", "Nữ", "Khác"});
        cmbGioiTinh.setFont(ThemeFlatLaf.FONT_CHU_THUONG);

        cmbVaiTro = new JComboBox<>(new MucVaiTro[] {
                new MucVaiTro("NHAN_VIEN_SUA_CHUA", "Nhân viên sửa chữa (Kỹ thuật)"),
                new MucVaiTro("NHAN_VIEN_KIEM_TRA", "Nhân viên kiểm tra (Kỹ thuật)"),
                new MucVaiTro("LE_TAN", "Lễ tân (Tiếp nhận & Thanh toán)"),
                new MucVaiTro("QUAN_LY", "Quản lý xưởng")
        });
        cmbVaiTro.setFont(ThemeFlatLaf.FONT_CHU_THUONG);

        cmbTrangThai = new JComboBox<>(new MucTrangThai[] {
                new MucTrangThai("DANG_LAM", "Đang làm việc"),
                new MucTrangThai("DA_NGHI", "Đã nghỉ")
        });
        cmbTrangThai.setFont(ThemeFlatLaf.FONT_CHU_THUONG);

        spnKinhNghiem = new JSpinner(new SpinnerNumberModel(0, 0, 60, 1));
        spnKinhNghiem.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        txtDiaChi = ThemeFlatLaf.taoOThongTin("Quận/Huyện, TP. Hồ Chí Minh", 20);

        pnlThan.add(taoLuoiNhapLieu());
        pnlThan.add(Box.createVerticalStrut(14));
        pnlKhuVucKyNang = taoKhuVucChipKyNang();
        pnlThan.add(pnlKhuVucKyNang);
        khoangCachSauKyNang = Box.createVerticalStrut(14);
        pnlThan.add(khoangCachSauKyNang);
        pnlThan.add(taoBannerTaiKhoan());

        cmbVaiTro.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                capNhatHienThiKyNangTheoVaiTro();
            }
        });

        pnlGoc.add(pnlThan, BorderLayout.CENTER);

        // Nut phu (Huy) ben trai, nut chinh (Luu) ben phai theo quy chuan UI.
        JPanel pnlChan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        pnlChan.setBackground(ThemeFlatLaf.MAU_NEN_APP);
        pnlChan.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, ThemeFlatLaf.MAU_VIEN));

        btnHuy = ThemeFlatLaf.taoNutPhu("Hủy");
        btnLuu = ThemeFlatLaf.taoNutChinh(hoSoChinhSua == null
                ? "Lưu nhân viên & Tạo tài khoản"
                : "Lưu thay đổi");

        btnHuy.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dispose();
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

        setContentPane(pnlGoc);
        dienDuLieuBanDau();
        capNhatHienThiKyNangTheoVaiTro();
        caiDatPhimTat();

        pack();
        setMinimumSize(new Dimension(620, getPreferredSize().height));
        setLocationRelativeTo(owner);
    }

    public boolean isDaLuuThanhCong() {
        return daLuuThanhCong;
    }

    private JPanel taoHeaderDialog() {
        JPanel pnlHeader = new JPanel(new BorderLayout(10, 0));
        pnlHeader.setBackground(ThemeFlatLaf.MAU_TITLE_BAR);
        pnlHeader.setBorder(BorderFactory.createEmptyBorder(11, 18, 11, 14));

        String tieuDe = hoSoChinhSua == null
                ? "Thêm nhân viên & Cấp quyền tài khoản"
                : "Chỉnh sửa nhân viên · " + hoSoChinhSua.getNhanVien().getMaNhanVien();
        JLabel lblTieuDe = new JLabel(tieuDe);
        lblTieuDe.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        lblTieuDe.setForeground(ThemeFlatLaf.MAU_SIDEBAR_CHU);

        JLabel lblDong = new JLabel(BieuTuongUtil.iconDong(13, ThemeFlatLaf.MAU_SIDEBAR_CHU));
        lblDong.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lblDong.setToolTipText("Đóng (Esc)");
        lblDong.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                dispose();
            }
        });

        pnlHeader.add(lblTieuDe, BorderLayout.CENTER);
        pnlHeader.add(lblDong, BorderLayout.EAST);
        return pnlHeader;
    }

    private JPanel taoLuoiNhapLieu() {
        JPanel pnlLuoi = new JPanel(new GridBagLayout());
        pnlLuoi.setOpaque(false);
        pnlLuoi.setAlignmentX(LEFT_ALIGNMENT);

        themTruong(pnlLuoi, 0, 0, "Họ và tên nhân viên *", txtHoTen);
        themTruong(pnlLuoi, 1, 0, "Số điện thoại *", txtSoDienThoai);
        themTruong(pnlLuoi, 0, 1, "Ngày sinh (dd/MM/yyyy) *", txtNgaySinh);
        themTruong(pnlLuoi, 1, 1, "Giới tính *", cmbGioiTinh);
        themTruong(pnlLuoi, 0, 2, "Vai trò hệ thống *", cmbVaiTro);
        themTruong(pnlLuoi, 1, 2, "Trạng thái làm việc *", cmbTrangThai);
        themTruong(pnlLuoi, 0, 3, "Số năm kinh nghiệm", spnKinhNghiem);
        themTruong(pnlLuoi, 1, 3, "Địa chỉ", txtDiaChi);

        return pnlLuoi;
    }

    private void themTruong(JPanel pnlCha, int cot, int dong, String nhan, JComponent oNhap) {
        JPanel pnlTruong = new JPanel(new BorderLayout(0, 5));
        pnlTruong.setOpaque(false);

        JLabel lbl = new JLabel(nhan);
        lbl.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lbl.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);

        oNhap.setPreferredSize(new Dimension(270, 34));
        pnlTruong.add(lbl, BorderLayout.NORTH);
        pnlTruong.add(oNhap, BorderLayout.CENTER);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = cot;
        gbc.gridy = dong;
        gbc.weightx = 0.5;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(0, cot == 0 ? 0 : 14, 10, 0);
        pnlCha.add(pnlTruong, gbc);
    }

    private JPanel taoKhuVucChipKyNang() {
        JPanel pnlKhu = new JPanel(new BorderLayout(0, 8));
        pnlKhu.setOpaque(false);
        pnlKhu.setAlignmentX(LEFT_ALIGNMENT);

        JLabel lbl = new JLabel("Kỹ năng chuyên môn (Dùng cho thuật toán tự động phân công) *");
        lbl.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lbl.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        pnlKhu.add(lbl, BorderLayout.NORTH);

        JPanel pnlChip = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        pnlChip.setOpaque(false);

        Set<String> maKyNangDaChon = new HashSet<>();
        if (hoSoChinhSua != null) {
            for (KyNang kn : hoSoChinhSua.getDanhSachKyNang()) {
                maKyNangDaChon.add(kn.getMaKyNang());
            }
        }

        for (KyNang kn : tatCaKyNang) {
            final JToggleButton tgl = new JToggleButton();
            tgl.setFocusPainted(false);
            tgl.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            tgl.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
            boolean daChon = maKyNangDaChon.contains(kn.getMaKyNang());
            tgl.setSelected(daChon);
            capNhatGiaoDienChip(tgl, kn.getTenKyNang());
            tgl.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    capNhatGiaoDienChip(tgl, kn.getTenKyNang());
                }
            });
            mapChipKyNang.put(kn, tgl);
            pnlChip.add(tgl);
        }

        if (tatCaKyNang.isEmpty()) {
            JLabel lblTrong = new JLabel("Chưa có danh mục kỹ năng trong hệ thống.");
            lblTrong.setFont(ThemeFlatLaf.FONT_CHU_NHO);
            lblTrong.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
            pnlChip.add(lblTrong);
        }

        pnlKhu.add(pnlChip, BorderLayout.CENTER);
        return pnlKhu;
    }

    private boolean laVaiTroKyThuat(String maVaiTro) {
        return "NHAN_VIEN_KIEM_TRA".equals(maVaiTro) || "NHAN_VIEN_SUA_CHUA".equals(maVaiTro);
    }

    private void capNhatHienThiKyNangTheoVaiTro() {
        MucVaiTro vaiTroChon = (MucVaiTro) cmbVaiTro.getSelectedItem();
        boolean laKyThuat = vaiTroChon != null && laVaiTroKyThuat(vaiTroChon.maVaiTro);

        pnlKhuVucKyNang.setVisible(laKyThuat);
        khoangCachSauKyNang.setVisible(laKyThuat);
        for (Map.Entry<KyNang, JToggleButton> entry : mapChipKyNang.entrySet()) {
            JToggleButton tgl = entry.getValue();
            tgl.setEnabled(laKyThuat);
            if (!laKyThuat && tgl.isSelected()) {
                tgl.setSelected(false);
                capNhatGiaoDienChip(tgl, entry.getKey().getTenKyNang());
            }
        }
        getContentPane().revalidate();
        getContentPane().repaint();
        if (isDisplayable()) {
            setMinimumSize(null);
            pack();
            setMinimumSize(new Dimension(620, getPreferredSize().height));
        }
    }

    private void capNhatGiaoDienChip(JToggleButton tgl, String tenKyNang) {
        if (tgl.isSelected()) {
            tgl.setText("✓ " + tenKyNang);
            tgl.setBackground(ThemeFlatLaf.MAU_CHINH_NHE);
            tgl.setForeground(ThemeFlatLaf.MAU_CHINH);
            tgl.putClientProperty(FlatClientProperties.STYLE,
                    "arc: 14; margin: 4,11,4,11; borderColor: #9CD8BC; selectedBackground: #E2F3EB");
        } else {
            tgl.setText("+ " + tenKyNang);
            tgl.setBackground(ThemeFlatLaf.MAU_NEN_APP);
            tgl.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
            tgl.putClientProperty(FlatClientProperties.STYLE,
                    "arc: 14; margin: 4,11,4,11; borderColor: #D1DFDC");
        }
    }

    private TheBoGocPanel taoBannerTaiKhoan() {
        TheBoGocPanel pnlBanner = new TheBoGocPanel(new BorderLayout(10, 0), 8,
                ThemeFlatLaf.MAU_XANH_HUONG_DAN_NEN, ThemeFlatLaf.MAU_XANH_HUONG_DAN_VIEN);
        pnlBanner.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        pnlBanner.setAlignmentX(LEFT_ALIGNMENT);

        lblThongTinTaiKhoan = new JLabel();
        lblThongTinTaiKhoan.setIcon(BieuTuongUtil.iconThongTin(16, ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU));
        lblThongTinTaiKhoan.setIconTextGap(9);
        lblThongTinTaiKhoan.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblThongTinTaiKhoan.setForeground(ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU);
        pnlBanner.add(lblThongTinTaiKhoan, BorderLayout.CENTER);

        if (hoSoChinhSua == null) {
            lblThongTinTaiKhoan.setText("<html>Hệ thống tự sinh mã nhân viên (VD: NV009), tạo tài khoản đăng nhập "
                    + "bằng Mã nhân viên với mật khẩu mặc định <b>" + MatKhauUtil.MAT_KHAU_MAC_DINH
                    + "</b> (băm SHA-256 + Salt) và buộc đổi ở lần đăng nhập đầu.</html>");
        } else {
            btnKhoaMoTaiKhoan = taiKhoanDangHoatDong
                    ? ThemeFlatLaf.taoNutCanhBao("Khóa tài khoản")
                    : ThemeFlatLaf.taoNutPhu("Mở khóa tài khoản");
            btnKhoaMoTaiKhoan.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
            btnKhoaMoTaiKhoan.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    xuLyKhoaMoTaiKhoan();
                }
            });
            capNhatNhanTaiKhoanKhiSua();
            pnlBanner.add(btnKhoaMoTaiKhoan, BorderLayout.EAST);
        }

        return pnlBanner;
    }

    private void capNhatNhanTaiKhoanKhiSua() {
        if (hoSoChinhSua == null) {
            return;
        }
        TaiKhoan tk = hoSoChinhSua.getTaiKhoan();
        String tenDangNhap = tk != null ? tk.getTenDangNhap() : hoSoChinhSua.getNhanVien().getMaNhanVien();
        String trangThaiTK = taiKhoanDangHoatDong ? "Đang hoạt động" : "Đã khóa";
        String doiMK = tk != null && tk.isBuocDoiMatKhau() ? "Chờ đổi MK lần đầu" : "Đã đổi MK";
        lblThongTinTaiKhoan.setText("<html>Tài khoản: <b>" + tenDangNhap + "</b> · Trạng thái: <b>"
                + trangThaiTK + "</b> · " + doiMK + "</html>");
        if (btnKhoaMoTaiKhoan != null) {
            btnKhoaMoTaiKhoan.setText(taiKhoanDangHoatDong ? "Khóa tài khoản" : "Mở khóa tài khoản");
        }
    }

    private void dienDuLieuBanDau() {
        if (hoSoChinhSua == null) {
            txtNgaySinh.setText("01/01/1998");
            return;
        }
        NhanVien nv = hoSoChinhSua.getNhanVien();
        txtHoTen.setText(nv.getHoTen());
        txtSoDienThoai.setText(nv.getSoDienThoai());
        txtNgaySinh.setText(DinhDangUtil.dinhDangNgay(nv.getNgaySinh()));
        cmbGioiTinh.setSelectedItem(nv.getGioiTinh());
        spnKinhNghiem.setValue(nv.getSoNamKinhNghiem());
        txtDiaChi.setText(nv.getDiaChi());

        for (int i = 0; i < cmbVaiTro.getItemCount(); i++) {
            if (cmbVaiTro.getItemAt(i).maVaiTro.equals(nv.getBoPhan())) {
                cmbVaiTro.setSelectedIndex(i);
                break;
            }
        }
        for (int i = 0; i < cmbTrangThai.getItemCount(); i++) {
            if (cmbTrangThai.getItemAt(i).maTrangThai.equals(nv.getTrangThai())) {
                cmbTrangThai.setSelectedIndex(i);
                break;
            }
        }
    }

    private void caiDatPhimTat() {
        getRootPane().setDefaultButton(btnLuu);
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "dongDialogEsc");
        getRootPane().getActionMap().put("dongDialogEsc", new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                dispose();
            }
        });
    }

    private void xuLyKhoaMoTaiKhoan() {
        if (hoSoChinhSua == null) {
            return;
        }
        final boolean moKhoa = !taiKhoanDangHoatDong;
        String hanhDong = moKhoa ? "mở khóa" : "khóa";
        int chon = JOptionPane.showConfirmDialog(
                this,
                "Bạn có chắc chắn muốn " + hanhDong + " tài khoản của nhân viên "
                        + hoSoChinhSua.getNhanVien().getHoTen() + " ("
                        + hoSoChinhSua.getNhanVien().getMaNhanVien() + ")?",
                "Xác nhận " + hanhDong + " tài khoản",
                JOptionPane.YES_NO_OPTION
        );
        if (chon != JOptionPane.YES_OPTION) {
            return;
        }

        btnKhoaMoTaiKhoan.setEnabled(false);
        btnLuu.setEnabled(false);
        Thread luong = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    nhanVienDAO.capNhatTrangThaiTaiKhoan(
                            hoSoChinhSua.getNhanVien().getMaNhanVien(), moKhoa);
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            taiKhoanDangHoatDong = moKhoa;
                            daLuuThanhCong = true;
                            capNhatNhanTaiKhoanKhiSua();
                            JOptionPane.showMessageDialog(
                                    NhanVienKyNangDialog.this,
                                    "Đã " + hanhDong + " tài khoản thành công.",
                                    "Thành công",
                                    JOptionPane.INFORMATION_MESSAGE
                            );
                        }
                    });
                } catch (final SQLException ex) {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            JOptionPane.showMessageDialog(
                                    NhanVienKyNangDialog.this,
                                    ex.getMessage(),
                                    "Không thể " + hanhDong + " tài khoản",
                                    JOptionPane.WARNING_MESSAGE
                            );
                        }
                    });
                } finally {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            btnKhoaMoTaiKhoan.setEnabled(true);
                            btnLuu.setEnabled(true);
                        }
                    });
                }
            }
        }, "garage-toggle-tk");
        luong.setDaemon(true);
        luong.start();
    }

    private void xuLyLuu() {
        String hoTen = txtHoTen.getText().trim().replaceAll("\\s+", " ");
        if (hoTen.length() < 2 || hoTen.length() > 150) {
            baoLoiVaFocus("Họ và tên nhân viên phải từ 2 đến 150 ký tự.", txtHoTen);
            return;
        }

        String sdt = txtSoDienThoai.getText().replaceAll("[\\s\\-]", "");
        if (!sdt.matches("^0\\d{9}$")) {
            baoLoiVaFocus("Số điện thoại phải gồm đúng 10 chữ số và bắt đầu bằng số 0.", txtSoDienThoai);
            return;
        }

        LocalDate ngaySinh;
        try {
            ngaySinh = LocalDate.parse(txtNgaySinh.getText().trim(), DINH_DANG_NGAY);
        } catch (DateTimeParseException ex) {
            baoLoiVaFocus("Ngày sinh không đúng định dạng dd/MM/yyyy (ví dụ 15/05/1996).", txtNgaySinh);
            return;
        }
        if (Period.between(ngaySinh, LocalDate.now()).getYears() < 18) {
            baoLoiVaFocus("Nhân viên phải đủ 18 tuổi trở lên.", txtNgaySinh);
            return;
        }

        String gioiTinh = String.valueOf(cmbGioiTinh.getSelectedItem());
        MucVaiTro vaiTroChon = (MucVaiTro) cmbVaiTro.getSelectedItem();
        MucTrangThai trangThaiChon = (MucTrangThai) cmbTrangThai.getSelectedItem();
        int soNamKN = (Integer) spnKinhNghiem.getValue();
        String diaChi = txtDiaChi.getText().trim();

        boolean canKyNang = laVaiTroKyThuat(vaiTroChon.maVaiTro);
        List<KyNang> kyNangDaChon = new ArrayList<>();
        if (canKyNang) {
            for (Map.Entry<KyNang, JToggleButton> entry : mapChipKyNang.entrySet()) {
                if (entry.getValue().isSelected()) {
                    kyNangDaChon.add(entry.getKey());
                }
            }
            if (kyNangDaChon.isEmpty()) {
                JOptionPane.showMessageDialog(
                        this,
                        "Nhân viên kiểm tra và Nhân viên sửa chữa cần chọn ít nhất 1 kỹ năng chuyên môn.",
                        "Thiếu kỹ năng chuyên môn",
                        JOptionPane.WARNING_MESSAGE
                );
                return;
            }
        }

        if (hoSoChinhSua != null
                && "DANG_LAM".equals(hoSoChinhSua.getNhanVien().getTrangThai())
                && "DA_NGHI".equals(trangThaiChon.maTrangThai)) {
            int chon = JOptionPane.showConfirmDialog(
                    this,
                    "Chuyển nhân viên sang trạng thái Đã nghỉ sẽ tự động khóa tài khoản đăng nhập.\n"
                            + "Bạn có chắc chắn muốn tiếp tục?",
                    "Xác nhận cho nhân viên nghỉ việc",
                    JOptionPane.YES_NO_OPTION
            );
            if (chon != JOptionPane.YES_OPTION) {
                return;
            }
        }

        final NhanVien nv = new NhanVien();
        if (hoSoChinhSua != null) {
            nv.setMaNhanVien(hoSoChinhSua.getNhanVien().getMaNhanVien());
        }
        nv.setHoTen(hoTen);
        nv.setNgaySinh(ngaySinh);
        nv.setSoDienThoai(sdt);
        nv.setGioiTinh(gioiTinh);
        nv.setDiaChi(diaChi);
        nv.setSoNamKinhNghiem(soNamKN);
        nv.setBoPhan(vaiTroChon.maVaiTro);
        nv.setTrangThai(trangThaiChon.maTrangThai);

        btnLuu.setEnabled(false);
        btnHuy.setEnabled(false);
        if (btnKhoaMoTaiKhoan != null) {
            btnKhoaMoTaiKhoan.setEnabled(false);
        }

        Thread luong = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    if (hoSoChinhSua == null) {
                        final String maMoi = nhanVienDAO.themNhanVien(nv, kyNangDaChon);
                        SwingUtilities.invokeLater(new Runnable() {
                            @Override
                            public void run() {
                                daLuuThanhCong = true;
                                JOptionPane.showMessageDialog(
                                        NhanVienKyNangDialog.this,
                                        "Đã thêm nhân viên " + maMoi + " thành công.\n"
                                                + "Tài khoản đăng nhập: " + maMoi
                                                + " · Mật khẩu mặc định: " + MatKhauUtil.MAT_KHAU_MAC_DINH
                                                + " (bắt buộc đổi ở lần đăng nhập đầu).",
                                        "Thêm nhân viên thành công",
                                        JOptionPane.INFORMATION_MESSAGE
                                );
                                dispose();
                            }
                        });
                    } else {
                        nhanVienDAO.capNhatNhanVien(nv, kyNangDaChon);
                        SwingUtilities.invokeLater(new Runnable() {
                            @Override
                            public void run() {
                                daLuuThanhCong = true;
                                JOptionPane.showMessageDialog(
                                        NhanVienKyNangDialog.this,
                                        "Đã cập nhật thông tin nhân viên " + nv.getMaNhanVien() + " thành công.",
                                        "Cập nhật thành công",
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
                                    NhanVienKyNangDialog.this,
                                    ex.getMessage(),
                                    "Không thể lưu nhân viên",
                                    JOptionPane.ERROR_MESSAGE
                            );
                        }
                    });
                } finally {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            btnLuu.setEnabled(true);
                            btnHuy.setEnabled(true);
                            if (btnKhoaMoTaiKhoan != null) {
                                btnKhoaMoTaiKhoan.setEnabled(true);
                            }
                        }
                    });
                }
            }
        }, "garage-save-nhanvien");
        luong.setDaemon(true);
        luong.start();
    }

    private void baoLoiVaFocus(String thongBao, JComponent oLoi) {
        JOptionPane.showMessageDialog(this, thongBao, "Dữ liệu chưa hợp lệ", JOptionPane.WARNING_MESSAGE);
        oLoi.requestFocusInWindow();
        if (oLoi instanceof JTextField) {
            ((JTextField) oLoi).selectAll();
        }
    }

    private static class MucVaiTro {
        final String maVaiTro;
        final String tenHienThi;

        MucVaiTro(String maVaiTro, String tenHienThi) {
            this.maVaiTro = maVaiTro;
            this.tenHienThi = tenHienThi;
        }

        @Override
        public String toString() {
            return tenHienThi;
        }
    }

    private static class MucTrangThai {
        final String maTrangThai;
        final String tenHienThi;

        MucTrangThai(String maTrangThai, String tenHienThi) {
            this.maTrangThai = maTrangThai;
            this.tenHienThi = tenHienThi;
        }

        @Override
        public String toString() {
            return tenHienThi;
        }
    }
}
