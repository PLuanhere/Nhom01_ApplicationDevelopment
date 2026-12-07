package ui.screen.letan;

import dao.KhachHangDAO;
import dao.XeDAO;
import entity.KhachHang;
import entity.Xe;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import ui.component.BangTrangThaiTrong;
import ui.component.PhanTrangPanel;
import ui.component.ThemeFlatLaf;
import ui.dialog.letan.ThemKhachHangDialog;
import ui.dialog.letan.ThemXeDialog;

/** Quản lý khách và xe; chọn xe để xem lịch sử các lượt tiếp nhận. */
public class KhachHangXePanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private final JTextField txtTimKhach = ThemeFlatLaf.taoOTimKiem("Mã khách / tên / SĐT", 20);
    private final JTextField txtTimXe = ThemeFlatLaf.taoOTimKiem("Biển số / dòng xe của khách", 20);
    private final DefaultTableModel mauKhach = GiaoDienLeTan.mau("Mã", "Họ tên", "Điện thoại", "Email");
    private final DefaultTableModel mauXe = GiaoDienLeTan.mau("Biển số", "Hãng / dòng", "Năm", "Màu");
    private final BangTrangThaiTrong tblKhach = GiaoDienLeTan.bangTrong(mauKhach);
    private final BangTrangThaiTrong tblXe = GiaoDienLeTan.bangTrong(mauXe);
    private final PhanTrangPanel pnlTrangKhach = new PhanTrangPanel(true, "khách", true);
    private final PhanTrangPanel pnlTrangXe = new PhanTrangPanel(true, "xe", true);
    private final JLabel lblKhach = new JLabel("Chọn khách để xem xe.");
    private final JLabel lblXe = new JLabel("Chọn xe để xem lịch sử sửa chữa.");
    private List<KhachHang> khach = new ArrayList<>();
    private List<Xe> xe = new ArrayList<>();
    private int trangKhach = 1;
    private int trangXe = 1;
    private boolean dangTai;

    public KhachHangXePanel(Consumer<Xe> moLichSu, Consumer<Xe> tiepNhan) {
        setLayout(new BorderLayout(12, 12));
        setBackground(ThemeFlatLaf.MAU_NEN_APP);
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        JButton btnThem = ThemeFlatLaf.taoNutChinh("+ Thêm khách");
        btnThem.addActionListener(e -> suaKhach(false));
        JButton btnMoi = ThemeFlatLaf.taoNutPhu("Làm mới");
        btnMoi.addActionListener(e -> lamMoi());
        add(GiaoDienLeTan.dau("Khách hàng & xe", btnMoi, btnThem), BorderLayout.NORTH);
        JPanel pnlNoiDung = new JPanel(new GridLayout(1, 2, 12, 0));
        pnlNoiDung.setOpaque(false);
        // Hai bảng hẹp đã có dòng tổng riêng; giữ thanh dùng chung chỉ với bộ chuyển trang.
        for (PhanTrangPanel pnl : new PhanTrangPanel[] { pnlTrangKhach, pnlTrangXe }) {
            for (java.awt.Component c : pnl.getComponents()) {
                if (c instanceof JLabel) {
                    c.setVisible(false);
                }
            }
        }
        JButton btnTimKhach = ThemeFlatLaf.taoNutPhu("Tìm khách");
        dongBoChieuCaoTimKiem(txtTimKhach, btnTimKhach);
        btnTimKhach.addActionListener(e -> {
            trangKhach = 1; taiKhach();
        });
        txtTimKhach.addActionListener(e -> {
            trangKhach = 1; taiKhach();
        });
        JButton btnSuaKhach = ThemeFlatLaf.taoNutPhu("Sửa khách");
        btnSuaKhach.addActionListener(e -> suaKhach(true));
        JPanel pnlKhach = new JPanel(new BorderLayout(0, 8));
        pnlKhach.setOpaque(false);
        pnlKhach.add(GiaoDienLeTan.hang(txtTimKhach, btnTimKhach, btnSuaKhach), BorderLayout.NORTH);
        pnlKhach.add(GiaoDienLeTan.cuon(tblKhach), BorderLayout.CENTER);
        JPanel pnlCuoiKhach = new JPanel(new BorderLayout(0, 8));
        pnlCuoiKhach.setOpaque(false);
        pnlCuoiKhach.add(lblKhach, BorderLayout.NORTH);
        pnlCuoiKhach.add(pnlTrangKhach, BorderLayout.SOUTH);
        pnlKhach.add(pnlCuoiKhach, BorderLayout.SOUTH);
        pnlNoiDung.add(GiaoDienLeTan.the("1. Chọn khách hàng", pnlKhach));
        JButton btnTimXe = ThemeFlatLaf.taoNutPhu("Tìm xe");
        dongBoChieuCaoTimKiem(txtTimXe, btnTimXe);
        btnTimXe.addActionListener(e -> {
            trangXe = 1; taiXe();
        });
        txtTimXe.addActionListener(e -> {
            trangXe = 1; taiXe();
        });
        JButton btnThemXe = ThemeFlatLaf.taoNutPhu("+ Thêm xe");
        btnThemXe.addActionListener(e -> suaXe(false));
        JButton btnSuaXe = ThemeFlatLaf.taoNutPhu("Sửa xe");
        btnSuaXe.addActionListener(e -> suaXe(true));
        JButton btnLichSu = ThemeFlatLaf.taoNutChinh("Lịch sử / xe quay lại");
        btnLichSu.addActionListener(e -> {
            Xe chon = xeChon(); if (chon != null) {
                moLichSu.accept(chon);
            }
        });
        JButton btnNhan = ThemeFlatLaf.taoNutPhu("Tiếp nhận mới");
        btnNhan.addActionListener(e -> {
            Xe chon = xeChon(); if (chon != null) {
                tiepNhan.accept(chon);
            }
        });
        JPanel pnlXe = new JPanel(new BorderLayout(0, 8));
        pnlXe.setOpaque(false);
        JPanel pnlDauXe = new JPanel(new GridLayout(0, 1, 0, 5));
        pnlDauXe.setOpaque(false);
        pnlDauXe.add(GiaoDienLeTan.hang(txtTimXe, btnTimXe));
        pnlDauXe.add(GiaoDienLeTan.hang(btnThemXe, btnSuaXe, btnNhan));
        pnlXe.add(pnlDauXe, BorderLayout.NORTH);
        pnlXe.add(GiaoDienLeTan.cuon(tblXe), BorderLayout.CENTER);
        JPanel pnlCuoiXe = new JPanel(new BorderLayout(0, 6));
        pnlCuoiXe.setOpaque(false);
        pnlCuoiXe.add(GiaoDienLeTan.hang(lblXe, btnLichSu), BorderLayout.NORTH);
        pnlCuoiXe.add(pnlTrangXe, BorderLayout.SOUTH);
        pnlXe.add(pnlCuoiXe, BorderLayout.SOUTH);
        pnlNoiDung.add(GiaoDienLeTan.the("2. Xe của khách đã chọn", pnlXe));
        add(pnlNoiDung, BorderLayout.CENTER);
        add(new JLabel("Tra cứu bằng một phần thông tin. Lịch sử giữ nguyên chứng từ; xe quay lại mở phiếu mới từ hồ sơ gốc."), BorderLayout.SOUTH);
        pnlTrangKhach.datSuKienChuyenTrang(p -> {
            trangKhach = p; taiKhach();
        });
        pnlTrangXe.datSuKienChuyenTrang(p -> {
            trangXe = p; taiXe();
        });
        tblKhach.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !dangTai) {
                trangXe = 1; taiXe();
            }
        });
        tblXe.getSelectionModel().addListSelectionListener(e -> {
            boolean coXe = tblXe.getSelectedRow() >= 0;
            btnSuaXe.setEnabled(coXe); btnLichSu.setEnabled(coXe); btnNhan.setEnabled(coXe);
        });
        tblKhach.getSelectionModel().addListSelectionListener(e -> {
            boolean coKhach = tblKhach.getSelectedRow() >= 0;
            btnSuaKhach.setEnabled(coKhach); btnThemXe.setEnabled(coKhach); txtTimXe.setEnabled(coKhach); btnTimXe.setEnabled(coKhach);
        });
        btnSuaKhach.setEnabled(false);
        btnThemXe.setEnabled(false);
        btnTimXe.setEnabled(false);
        txtTimXe.setEnabled(false);
        btnSuaXe.setEnabled(false);
        btnLichSu.setEnabled(false);
        btnNhan.setEnabled(false);
        capNhatThongBaoTrongKhach();
        tblXe.datThongBaoTrong("Chưa chọn khách hàng", "Chọn khách ở bảng bên trái để xem xe.");
    }

    private static void dongBoChieuCaoTimKiem(JTextField txt, JButton nut) {
        int cao = Math.max(34, nut.getPreferredSize().height);
        nut.setPreferredSize(new Dimension(nut.getPreferredSize().width, cao));
        txt.setPreferredSize(new Dimension(txt.getPreferredSize().width, cao));
        txt.setMinimumSize(new Dimension(txt.getMinimumSize().width, cao));
    }

    public void lamMoi() {
        taiKhach();
    }

    private void taiKhach() {
        dangTai = true;
        tblKhach.datThongBaoTrong("Đang tải khách hàng…", "");
        try {
            KhachHangDAO dao = new KhachHangDAO();
            int tong = dao.dem(txtTimKhach.getText());
            trangKhach = Math.max(1, Math.min(trangKhach, (tong + 9) / 10));
            khach = dao.layTrang(txtTimKhach.getText(), trangKhach);
            mauKhach.setRowCount(0);
            for (KhachHang k : khach) {
                mauKhach.addRow(new Object[] { k.getMaKhachHang(), k.getHoTen(), k.getSoDienThoai(), k.getEmail() });
            }
            pnlTrangKhach.capNhatDuLieu(trangKhach, tong);
            lblKhach.setText(tong == 0 ? "Không tìm thấy khách phù hợp." : tong + " khách · 10 dòng/trang · Chọn khách để xem xe.");
            lblKhach.setToolTipText(null);
            capNhatThongBaoTrongKhach();
        } catch (SQLException | RuntimeException ex) {
            mauKhach.setRowCount(0);
            khach = new ArrayList<>();
            pnlTrangKhach.capNhatDuLieu(1, 0);
            lblKhach.setText("Không tải được khách. Bấm Làm mới.");
            lblKhach.setToolTipText(ex.getMessage());
            tblKhach.datThongBaoTrong("Không tải được khách hàng", "Bấm Làm mới để thử lại.");
        } finally {
            dangTai = false;
            taiXe();
        }
    }

    private void taiXe() {
        mauXe.setRowCount(0);
        xe = new ArrayList<>();
        KhachHang k = khachChon();
        if (k == null) {
            pnlTrangXe.capNhatDuLieu(1, 0);
            lblXe.setText("Chọn khách hàng trước.");
            lblXe.setToolTipText(null);
            tblXe.datThongBaoTrong("Chưa chọn khách hàng", "Chọn khách ở bảng bên trái để xem xe.");
            return;
        }
        tblXe.datThongBaoTrong("Đang tải xe…", "");
        try {
            XeDAO dao = new XeDAO();
            int tong = dao.dem(k, txtTimXe.getText());
            trangXe = Math.max(1, Math.min(trangXe, (tong + 9) / 10));
            xe = dao.layTrang(k, txtTimXe.getText(), trangXe);
            for (Xe x : xe) {
                mauXe.addRow(new Object[] { x.getBienSo(), x.ghepTenXe(), x.getNamSX(), x.getMauXe() });
            }
            pnlTrangXe.capNhatDuLieu(trangXe, tong);
            lblXe.setText(tong == 0 ? "Không có xe phù hợp." : tong + " xe · 10 dòng/trang.");
            lblXe.setToolTipText(null);
            if (txtTimXe.getText().isBlank()) {
                tblXe.datThongBaoTrong("Chưa có xe", "Khách hàng này chưa có xe được ghi nhận.");
            } else {
                tblXe.datThongBaoTrong("Không tìm thấy xe", "Hãy thử thay đổi từ khóa tìm kiếm.");
            }
        } catch (SQLException | RuntimeException ex) {
            mauXe.setRowCount(0);
            xe = new ArrayList<>();
            pnlTrangXe.capNhatDuLieu(1, 0);
            lblXe.setText("Không tải được xe.");
            lblXe.setToolTipText(ex.getMessage());
            tblXe.datThongBaoTrong("Không tải được xe", "Bấm Làm mới để thử lại.");
        }
    }

    private void capNhatThongBaoTrongKhach() {
        if (txtTimKhach.getText().isBlank()) {
            tblKhach.datThongBaoTrong("Chưa có khách hàng", "Nhấn + Thêm khách để tạo khách hàng mới.");
        } else {
            tblKhach.datThongBaoTrong("Không tìm thấy khách hàng", "Hãy thử thay đổi từ khóa tìm kiếm.");
        }
    }

    private KhachHang khachChon() {
        int dong = tblKhach.getSelectedRow();
        return dong < 0 ? null : khach.get(tblKhach.convertRowIndexToModel(dong));
    }

    private Xe xeChon() {
        int dong = tblXe.getSelectedRow();
        return dong < 0 ? null : xe.get(tblXe.convertRowIndexToModel(dong));
    }

    private void suaKhach(boolean sua) {
        KhachHang cu = sua ? khachChon() : null;
        if (sua && cu == null) {
            return;
        }
        ThemKhachHangDialog win = new ThemKhachHangDialog(SwingUtilities.getWindowAncestor(this), cu);
        win.setVisible(true);
        if (win.getKetQua() != null) {
            txtTimKhach.setText(win.getKetQua().getMaKhachHang());
            trangKhach = 1;
            taiKhach();
            if (!khach.isEmpty()) {
                tblKhach.setRowSelectionInterval(0, 0);
            }
        }
    }

    private void suaXe(boolean sua) {
        KhachHang k = khachChon();
        Xe cu = sua ? xeChon() : null;
        if (k == null || (sua && cu == null)) {
            return;
        }
        ThemXeDialog win = new ThemXeDialog(SwingUtilities.getWindowAncestor(this), k, cu);
        win.setVisible(true);
        if (win.getKetQua() != null) {
            txtTimXe.setText(win.getKetQua().getBienSo());
            trangXe = 1;
            taiXe();
        }
    }
}
