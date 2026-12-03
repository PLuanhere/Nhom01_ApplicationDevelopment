package ui.dialog.quanly;

import dao.DichVuDAO;
import entity.DichVu;
import entity.KyNang;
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
import java.util.ArrayList;
import java.util.List;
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
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import utils.BieuTuongUtil;

/**
 * Dialog Them / Chinh sua Dich vu & Bang gia tien cong (mo tu man 04.4).
 */
public class DichVuDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private final transient DichVuDAO dichVuDAO;
    private final transient DichVu dichVuChinhSua;

    private final JTextField txtTenDichVu;
    private final JTextField txtNhomDichVu;
    private final JComboBox<MucKyNang> cmbKyNang;
    private final JComboBox<String> cmbDonViTinh;
    private final JTextField txtDonGia;
    private final JSpinner spnThoiGianPhut;
    private final JComboBox<String> cmbHieuLuc;
    private final JTextArea txaMoTa;
    private final JButton btnHuy;
    private final JButton btnLuu;

    private boolean daLuuThanhCong;

    /**
     * Khoi tao Dialog Them / Sua Dich vu.
     *
     * @param owner cua so cha
     * @param dichVuDAO DAO quan ly dich vu
     * @param dichVuChinhSua null neu them moi; co gia tri neu chinh sua
     * @param danhMucKyNang danh sach ky nang chuyen mon trong DB
     */
    public DichVuDialog(Frame owner, DichVuDAO dichVuDAO, DichVu dichVuChinhSua, List<KyNang> danhMucKyNang) {
        super(owner, dichVuChinhSua == null
                ? "Thêm dịch vụ mới"
                : "Chỉnh sửa dịch vụ · " + dichVuChinhSua.getMaDichVu(), true);
        this.dichVuDAO = dichVuDAO;
        this.dichVuChinhSua = dichVuChinhSua;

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

        txtTenDichVu = ThemeFlatLaf.taoOThongTin("Ví dụ: Công thay má phanh trước", 32);
        txtNhomDichVu = ThemeFlatLaf.taoOThongTin("Ví dụ: Gầm & Phanh, Bảo dưỡng nhanh...", 20);

        List<MucKyNang> dsChonKyNang = new ArrayList<>();
        dsChonKyNang.add(new MucKyNang(null, "Không yêu cầu kỹ năng riêng"));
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

        txtDonGia = ThemeFlatLaf.taoOThongTin("Ví dụ: 350000", 16);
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
        caiDatPhimTat();

        pack();
        setMinimumSize(new Dimension(600, getPreferredSize().height));
        setLocationRelativeTo(owner);
    }

    public boolean isDaLuuThanhCong() {
        return daLuuThanhCong;
    }

    private JPanel taoHeaderDialog() {
        JPanel pnlHeader = new JPanel(new BorderLayout(10, 0));
        pnlHeader.setBackground(ThemeFlatLaf.MAU_TITLE_BAR);
        pnlHeader.setBorder(BorderFactory.createEmptyBorder(11, 18, 11, 14));

        String tieuDe = dichVuChinhSua == null
                ? "Thêm dịch vụ & Bảng giá mới"
                : "Chỉnh sửa dịch vụ · " + dichVuChinhSua.getMaDichVu();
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

    private JPanel taoLuoiForm() {
        JPanel pnlLuoi = new JPanel(new GridBagLayout());
        pnlLuoi.setOpaque(false);
        pnlLuoi.setAlignmentX(LEFT_ALIGNMENT);

        themTruong(pnlLuoi, 0, 0, 2, "Tên dịch vụ *", txtTenDichVu);
        themTruong(pnlLuoi, 0, 1, 1, "Nhóm dịch vụ *", txtNhomDichVu);
        themTruong(pnlLuoi, 1, 1, 1, "Kỹ năng yêu cầu (phân công thợ)", cmbKyNang);
        themTruong(pnlLuoi, 0, 2, 1, "Đơn vị tính *", cmbDonViTinh);
        themTruong(pnlLuoi, 1, 2, 1, "Đơn giá tiền công (VNĐ) *", txtDonGia);
        themTruong(pnlLuoi, 0, 3, 1, "Thời lượng dự kiến (phút) *", spnThoiGianPhut);
        themTruong(pnlLuoi, 1, 3, 1, "Hiệu lực áp dụng", cmbHieuLuc);

        JScrollPane scrMoTa = new JScrollPane(txaMoTa);
        scrMoTa.setBorder(BorderFactory.createLineBorder(ThemeFlatLaf.MAU_VIEN, 1));
        scrMoTa.setPreferredSize(new Dimension(540, 74));
        themTruong(pnlLuoi, 0, 4, 2, "Mô tả công việc", scrMoTa);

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
        txtNhomDichVu.setText(dichVuChinhSua.getNhomDichVu());
        cmbDonViTinh.setSelectedItem(dichVuChinhSua.getDonViTinh());
        txtDonGia.setText(String.valueOf(dichVuChinhSua.getDonGia()));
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
                dispose();
            }
        });
    }

    private void xuLyLuu() {
        String ten = txtTenDichVu.getText().trim().replaceAll("\\s+", " ");
        if (ten.length() < 2 || ten.length() > 200) {
            baoLoiVaFocus("Tên dịch vụ phải từ 2 đến 200 ký tự.", txtTenDichVu);
            return;
        }

        String nhom = txtNhomDichVu.getText().trim().replaceAll("\\s+", " ");
        if (nhom.isEmpty() || nhom.length() > 100) {
            baoLoiVaFocus("Nhóm dịch vụ không được để trống (tối đa 100 ký tự).", txtNhomDichVu);
            return;
        }

        Object rawDonVi = cmbDonViTinh.getEditor().getItem();
        String donVi = rawDonVi == null ? "" : rawDonVi.toString().trim();
        if (donVi.isEmpty() || donVi.length() > 30) {
            baoLoiVaFocus("Đơn vị tính không được để trống (tối đa 30 ký tự).", cmbDonViTinh);
            return;
        }

        String rawGia = txtDonGia.getText().trim().replace(".", "").replace(",", "").replace(" ", "");
        long donGia;
        try {
            donGia = Long.parseLong(rawGia);
        } catch (NumberFormatException ex) {
            baoLoiVaFocus("Đơn giá phải là số nguyên không âm (VNĐ).", txtDonGia);
            return;
        }
        if (donGia < 0) {
            baoLoiVaFocus("Đơn giá không được âm.", txtDonGia);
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
                            btnLuu.setEnabled(true);
                            btnHuy.setEnabled(true);
                        }
                    });
                }
            }
        }, "garage-save-dichvu");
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
