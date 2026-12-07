package ui.dialog.kiemtra;

import dao.BaoGiaDAO;
import entity.ChiTietBaoGia;
import entity.DichVu;
import entity.PhuTung;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Window;
import java.sql.SQLException;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import ui.component.PhanTrangPanel;
import ui.component.ThemeFlatLaf;
import ui.screen.kiemtra.GiaoDienBaoGia;
import utils.HinhAnhUtil;

/** Chọn một vật tư cho đúng dịch vụ đang lập; tồn kho được kiểm tra lại lúc chốt. */
public class ChonPhuTungDialog extends JDialog {
    private static final long serialVersionUID = 1L;
    private final BaoGiaDAO dao = new BaoGiaDAO();
    private final DichVu dichVu;
    private final JTextField txtTim = ThemeFlatLaf.taoOTimKiem("Tên / mã vật tư", 20);
    private final JComboBox<String> cmbLoai = new JComboBox<>(new String[] { "Tất cả loại", "Phụ tùng", "Dầu nhớt", "Nước làm mát", "Vật tư tiêu hao" });
    private final JComboBox<String> cmbHang = new JComboBox<>();
    private final JCheckBox chkConHang = new JCheckBox("Còn hàng", true);
    private final JPanel pnlDanhSach = new JPanel(new GridLayout(0, 1, 0, 6));
    private final JLabel lblTrangThai = new JLabel("Chọn dịch vụ trước khi chọn vật tư.");
    private final PhanTrangPanel pnlTrang = new PhanTrangPanel(true, "vật tư", true);
    private int trang = 1;
    private ChiTietBaoGia ketQua;

    public ChonPhuTungDialog(Window chu, DichVu dichVu) {
        super(chu, "Chọn vật tư · " + dichVu.getTenDichVu(), ModalityType.APPLICATION_MODAL);
        this.dichVu = dichVu;
        setLayout(new BorderLayout(8, 8));
        JPanel pnl = new JPanel(new BorderLayout(8, 8));
        pnl.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        JButton btnTim = ThemeFlatLaf.taoNutPhu("Tìm");
        cmbHang.addItem("Tất cả hãng");
        try {
            for (String h : dao.layHangVatTu()) {
                cmbHang.addItem(h);
            }
        }
        catch (SQLException ex) {
            lblTrangThai.setText("Không tải được danh sách hãng.");
        }
        JPanel pnlDau = new JPanel(new BorderLayout());
        pnlDau.add(GiaoDienBaoGia.hang(txtTim, cmbLoai, cmbHang, chkConHang, btnTim), BorderLayout.NORTH);
        pnlDau.add(new JLabel("RCM: ưu tiên lượng thực dùng của dịch vụ này trong 90 ngày; tự đối chiếu tương thích xe."), BorderLayout.SOUTH);
        pnl.add(pnlDau, BorderLayout.NORTH);
        JPanel pnlCanTren = new JPanel(new BorderLayout());
        pnlCanTren.add(pnlDanhSach, BorderLayout.NORTH);
        pnl.add(GiaoDienBaoGia.cuon(pnlCanTren), BorderLayout.CENTER);
        JPanel pnlDuoi = new JPanel(new BorderLayout());
        pnlDuoi.add(lblTrangThai, BorderLayout.NORTH);
        pnlDuoi.add(pnlTrang, BorderLayout.CENTER);
        JButton btnDong = ThemeFlatLaf.taoNutPhu("Đóng");
        btnDong.addActionListener(e -> dispose());
        pnlDuoi.add(btnDong, BorderLayout.EAST);
        pnl.add(pnlDuoi, BorderLayout.SOUTH);
        add(pnl);
        btnTim.addActionListener(e -> {
            trang = 1; tai();
        });
        txtTim.addActionListener(e -> btnTim.doClick());
        cmbLoai.addActionListener(e -> {
            trang = 1; tai();
        });
        cmbHang.addActionListener(e -> {
            trang = 1; tai();
        });
        chkConHang.addActionListener(e -> {
            trang = 1; tai();
        });
        pnlTrang.datSuKienChuyenTrang(t -> {
            trang = t; tai();
        });
        getRootPane().setDefaultButton(btnTim);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        setSize(930, 680);
        setMinimumSize(new Dimension(820, 500));
        setLocationRelativeTo(chu);
        tai();
    }

    public ChiTietBaoGia getKetQua() {
        return ketQua;
    }

    private void tai() {
        String loai = cmbLoai.getSelectedIndex() == 0 ? "" : (String) cmbLoai.getSelectedItem();
        String hang = cmbHang.getSelectedIndex() == 0 ? "" : (String) cmbHang.getSelectedItem();
        try {
            int tong = dao.demVatTu(txtTim.getText(), loai, hang, chkConHang.isSelected());
            trang = Math.min(trang, Math.max(1, (tong + 9) / 10));
            List<BaoGiaDAO.VatTuGoiY> ds = dao.timVatTu(txtTim.getText(), loai, hang, chkConHang.isSelected(), dichVu.getMaDichVu(), trang);
            pnlDanhSach.removeAll();
            for (BaoGiaDAO.VatTuGoiY goiY : ds) {
                pnlDanhSach.add(taoDong(goiY));
            }
            lblTrangThai.setText(tong == 0 ? "Không tìm thấy vật tư phù hợp." : "Chọn lượng cần dùng; đơn vị lít cho phép số lẻ.");
            pnlTrang.capNhatDuLieu(trang, tong);
            pnlDanhSach.revalidate();
            pnlDanhSach.repaint();
        } catch (SQLException | RuntimeException ex) {
            pnlDanhSach.removeAll();
            pnlDanhSach.revalidate();
            pnlDanhSach.repaint();
            lblTrangThai.setText("Không tải được vật tư: " + ex.getMessage());
        }
    }

    private JPanel taoDong(BaoGiaDAO.VatTuGoiY goiY) {
        PhuTung p = goiY.phuTung();
        JPanel pnl = new JPanel(new BorderLayout(10, 5));
        pnl.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        pnl.add(new JLabel(HinhAnhUtil.taiAnhThuPhong(p.getDuongDanAnh(), 52, 52)), BorderLayout.WEST);
        JPanel pnlChu = new JPanel(new GridLayout(0, 1));
        pnlChu.add(new JLabel(p.getMaPhuTung() + " · " + p.getTenPhuTung()));
        pnlChu.add(new JLabel(GiaoDienBaoGia.tien(p.getGiaBan()) + " / " + p.getDonViTinh() + " chưa VAT · VAT "
                + GiaoDienBaoGia.thueSuat(p.getThueSuatVAT()) + " · Có thể cấp: " + p.getTonKhaDung()));
        pnlChu.add(new JLabel(goiY.luongDaDung() > 0 ? "RCM · đã dùng " + goiY.luongDaDung() + " " + p.getDonViTinh() + "/90 ngày cho dịch vụ này" : "Chưa có lịch sử dùng cho dịch vụ này"));
        pnl.add(pnlChu, BorderLayout.CENTER);
        JTextField txtLuong = ThemeFlatLaf.taoOThongTin("Số lượng", 5);
        txtLuong.setText("1");
        JButton btnChon = ThemeFlatLaf.taoNutChinh("Chọn");
        btnChon.setEnabled(p.getTonKhaDung() > 0);
        btnChon.addActionListener(e -> {
            try {
                double sl = Double.parseDouble(txtLuong.getText().trim().replace(',', '.'));
                ChiTietBaoGia d = new ChiTietBaoGia(null, null, dichVu, p, p.getTenPhuTung(), p.getDonViTinh(), sl, p.getGiaBan(), true,
                        p.getThueSuatVAT());
                if (sl > p.getTonKhaDung()) {
                    throw new IllegalArgumentException("Số lượng vượt tồn khả dụng.");
                }
                ketQua = d; dispose();
            } catch (IllegalArgumentException ex) {
                txtLuong.requestFocusInWindow(); JOptionPane.showMessageDialog(this, "Số lượng không hợp lệ hoặc vượt tồn. " + ex.getMessage());
            }
        });
        txtLuong.addActionListener(e -> btnChon.doClick());
        pnl.add(GiaoDienBaoGia.hang(txtLuong, btnChon), BorderLayout.EAST);
        return pnl;
    }
}
