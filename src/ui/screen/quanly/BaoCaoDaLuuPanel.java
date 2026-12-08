package ui.screen.quanly;

import dao.BaoCaoDAO;
import entity.BaoCaoLuu;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import ui.component.PhanTrangPanel;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import ui.dialog.quanly.XemBaoCaoLuuDialog;
import utils.DinhDangUtil;

/** Kho bản chụp riêng, không dùng bộ lọc kỳ của màn Doanh thu. */
public class BaoCaoDaLuuPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private final transient BaoCaoDAO baoCaoDAO;
    private final transient Consumer<BaoCaoLuu> xemDuLieuHienTai;
    private final JTextField txtTimKiem = ThemeFlatLaf.taoOTimKiem("Tìm mã hoặc tiêu đề báo cáo...", 28);
    private final JButton btnMo = ThemeFlatLaf.taoNutPhu("Mở báo cáo đã chọn");
    private final JLabel lblTrangThai = new JLabel(" ");
    private final DefaultTableModel model = new DefaultTableModel(new String[] {
            "Mã báo cáo", "Tiêu đề", "Khoảng kỳ", "Tổng doanh thu", "Hóa đơn / Xe", "Người lập / Thời điểm"
    }, 0) {
        private static final long serialVersionUID = 1L;
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable tblBaoCao = new JTable(model);
    private final PhanTrangPanel phanTrang = new PhanTrangPanel(12, "báo cáo");
    private final Timer henTimKiem;
    private List<BaoCaoLuu> danhSach = List.of();
    private int yeuCau;
    private boolean dangMoTheoMa;

    public BaoCaoDaLuuPanel(BaoCaoDAO dao, Runnable quayLai, Consumer<BaoCaoLuu> xemHienTai) {
        super(new BorderLayout(0, 14));
        baoCaoDAO = Objects.requireNonNull(dao);
        xemDuLieuHienTai = Objects.requireNonNull(xemHienTai);
        Objects.requireNonNull(quayLai);
        henTimKiem = new Timer(250, e -> taiTrang(1));
        henTimKiem.setRepeats(false);
        setOpaque(false);
        JPanel pnlDau = new JPanel(new BorderLayout(12, 0));
        pnlDau.setOpaque(false);
        JPanel pnlTieuDe = new JPanel(new BorderLayout(0, 5));
        pnlTieuDe.setOpaque(false);
        JLabel lblTieuDe = new JLabel("Báo cáo đã lưu");
        lblTieuDe.setFont(ThemeFlatLaf.FONT_TIEU_DE_LON);
        lblTieuDe.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        JLabel lblMoTa = new JLabel("Kho bản chụp doanh thu · Số liệu giữ tại thời điểm lập, không lọc theo kỳ đang xem.");
        lblMoTa.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        lblMoTa.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        pnlTieuDe.add(lblTieuDe, BorderLayout.NORTH);
        pnlTieuDe.add(lblMoTa, BorderLayout.CENTER);
        pnlDau.add(pnlTieuDe, BorderLayout.CENTER);
        JButton btnQuayLai = ThemeFlatLaf.taoNutPhu("Quay lại Doanh thu");
        btnQuayLai.addActionListener(e -> {
            henTimKiem.stop();
            quayLai.run();
        });
        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        pnlNut.setOpaque(false);
        pnlNut.add(btnQuayLai);
        pnlDau.add(pnlNut, BorderLayout.EAST);
        add(pnlDau, BorderLayout.NORTH);

        TheBoGocPanel pnlKhung = new TheBoGocPanel(new BorderLayout(0, 8), 9,
                ThemeFlatLaf.MAU_NEN_THE, ThemeFlatLaf.MAU_VIEN);
        JPanel pnlLoc = new JPanel(new BorderLayout(10, 8));
        pnlLoc.setOpaque(false);
        pnlLoc.setBorder(BorderFactory.createEmptyBorder(12, 12, 0, 12));
        txtTimKiem.setPreferredSize(new Dimension(390, 34));
        pnlLoc.add(txtTimKiem, BorderLayout.CENTER);
        JPanel pnlThaoTac = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlThaoTac.setOpaque(false);
        JButton btnLamMoi = ThemeFlatLaf.taoNutPhu("Làm mới");
        btnLamMoi.addActionListener(e -> lamMoi());
        pnlThaoTac.add(btnLamMoi);
        pnlThaoTac.add(btnMo);
        pnlLoc.add(pnlThaoTac, BorderLayout.EAST);
        lblTrangThai.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblTrangThai.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        pnlLoc.add(lblTrangThai, BorderLayout.SOUTH);
        pnlKhung.add(pnlLoc, BorderLayout.NORTH);
        ThemeFlatLaf.chuanHoaBang(tblBaoCao);
        tblBaoCao.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblBaoCao.setFillsViewportHeight(true);
        DefaultTableCellRenderer rendererTien = new DefaultTableCellRenderer();
        rendererTien.setHorizontalAlignment(SwingConstants.RIGHT);
        tblBaoCao.getColumnModel().getColumn(3).setCellRenderer(rendererTien);
        JScrollPane scrBang = new JScrollPane(tblBaoCao);
        scrBang.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, ThemeFlatLaf.MAU_VIEN));
        scrBang.getVerticalScrollBar().setUnitIncrement(16);
        pnlKhung.add(scrBang, BorderLayout.CENTER);
        phanTrang.datSuKienChuyenTrang(this::taiTrang);
        pnlKhung.add(phanTrang, BorderLayout.SOUTH);
        add(pnlKhung, BorderLayout.CENTER);
        txtTimKiem.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { henTimKiem.restart(); }
            @Override public void removeUpdate(DocumentEvent e) { henTimKiem.restart(); }
            @Override public void changedUpdate(DocumentEvent e) { henTimKiem.restart(); }
        });
        txtTimKiem.addActionListener(e -> { henTimKiem.stop(); taiTrang(1); });
        btnMo.setEnabled(false);
        btnMo.addActionListener(e -> moDaChon());
        tblBaoCao.getSelectionModel().addListSelectionListener(e ->
                btnMo.setEnabled(tblBaoCao.getSelectedRow() >= 0));
        tblBaoCao.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e) && e.getClickCount() == 2
                        && tblBaoCao.rowAtPoint(e.getPoint()) >= 0) moDaChon();
            }
        });
        tblBaoCao.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "moBanChup");
        tblBaoCao.getActionMap().put("moBanChup", new AbstractAction() {
            private static final long serialVersionUID = 1L;
            @Override public void actionPerformed(ActionEvent e) { moDaChon(); }
        });
    }

    public void lamMoi() {
        henTimKiem.stop();
        taiTrang(phanTrang.getTrangHienTai());
    }

    private void taiTrang(int trang) {
        int phien = ++yeuCau;
        String tuKhoa = txtTimKiem.getText().trim();
        model.setRowCount(0);
        danhSach = List.of();
        lblTrangThai.setText("Đang tải báo cáo đã lưu…");
        Thread luong = new Thread(() -> {
            try {
                BaoCaoDAO.TrangBaoCao ketQua = baoCaoDAO.layTrangBaoCaoDaLuu(tuKhoa, trang);
                SwingUtilities.invokeLater(() -> {
                    if (phien != yeuCau) return;
                    danhSach = List.copyOf(ketQua.danhSach());
                    for (BaoCaoLuu bc : danhSach) {
                        model.addRow(new Object[] {bc.getMaBaoCao(), bc.getTieuDe(),
                                DinhDangUtil.dinhDangNgay(bc.getTuNgay()) + " – " + DinhDangUtil.dinhDangNgay(bc.getDenNgay()),
                                DinhDangUtil.dinhDangTien(bc.getTongDoanhThu()),
                                bc.getSoHoaDon() + " hóa đơn / " + bc.getSoXeHoanThanh() + " xe",
                                bc.getNguoiLap().getHoTen() + " · " + DinhDangUtil.dinhDangNgayGio(bc.getThoiDiemLap())});
                    }
                    phanTrang.capNhatDuLieu(ketQua.trang(), ketQua.tongBanGhi());
                    lblTrangThai.setText(ketQua.tongBanGhi() == 0 ? "Không có báo cáo phù hợp."
                            : ketQua.tongBanGhi() + " báo cáo · Chọn dòng để mở; nhấp đúp hoặc Enter để xem nhanh.");
                });
            } catch (SQLException | RuntimeException ex) {
                SwingUtilities.invokeLater(() -> {
                    if (phien != yeuCau) return;
                    lblTrangThai.setText("Không tải được báo cáo. Bấm Làm mới để thử lại.");
                    phanTrang.capNhatDuLieu(1, 0);
                    if (isShowing()) baoLoi("Không tải được báo cáo đã lưu: " + ex.getMessage());
                });
            }
        }, "garage-kho-bao-cao");
        luong.setDaemon(true);
        luong.start();
    }

    private void moDaChon() {
        int dong = tblBaoCao.getSelectedRow();
        if (dong < 0) return;
        int modelRow = tblBaoCao.convertRowIndexToModel(dong);
        if (modelRow >= 0 && modelRow < danhSach.size()) moBanChup(danhSach.get(modelRow));
    }

    public void moBaoCaoTheoMa(String ma) {
        if (dangMoTheoMa) return;
        dangMoTheoMa = true;
        Thread luong = new Thread(() -> {
            try {
                BaoCaoLuu bc = baoCaoDAO.timBaoCaoTheoMa(ma);
                SwingUtilities.invokeLater(() -> {
                    dangMoTheoMa = false;
                    if (!isShowing()) return;
                    if (bc == null) baoLoi("Không tìm thấy bản chụp " + ma + ".");
                    else moBanChup(bc);
                });
            } catch (SQLException | RuntimeException ex) {
                SwingUtilities.invokeLater(() -> {
                    dangMoTheoMa = false;
                    if (isShowing()) baoLoi("Không mở được bản chụp: " + ex.getMessage());
                });
            }
        }, "garage-kho-mo-ban-chup");
        luong.setDaemon(true);
        luong.start();
    }

    private void moBanChup(BaoCaoLuu bc) {
        new XemBaoCaoLuuDialog(SwingUtilities.getWindowAncestor(this), bc,
                () -> SwingUtilities.invokeLater(() -> xemDuLieuHienTai.accept(bc))).setVisible(true);
    }

    private void baoLoi(String noiDung) {
        JOptionPane.showMessageDialog(this, noiDung, "Báo cáo đã lưu", JOptionPane.ERROR_MESSAGE);
    }
}