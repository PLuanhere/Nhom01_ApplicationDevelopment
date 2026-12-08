package ui.screen.letan;

import com.formdev.flatlaf.FlatClientProperties;
import dao.HoSoLeTanDAO;
import dao.HoSoLeTanDAO.SapXepNgayNhan;
import entity.HoSoLeTan;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Component;
import java.awt.Insets;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.BiConsumer;
import session.SessionNguoiDung;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import ui.component.PhanTrangPanel;
import ui.component.BangTrangThaiTrong;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;

/** Danh sách hồ sơ và bộ lọc theo giai đoạn, mỗi trang lấy tối đa 10 dòng SQL. */
public class HoSoLeTanPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    // Chỉ đưa các giai đoạn làm việc tại quầy lên thanh lọc; Tất cả vẫn xem đủ luồng.
    private static final String[] BO_LOC_LE_TAN = {
        "", "CHO_KIEM_TRA", "DA_HUY"
    };
    private final JTextField txtTim = ThemeFlatLaf.taoOTimKiem("Mã hồ sơ / biển số / tên khách / SĐT", 30);
    private final JLabel lblKetQua = new JLabel("Chọn giai đoạn hoặc tìm hồ sơ cần xem.");
    private final DefaultTableModel mau = new DefaultTableModel(new String[] {
            "Mã hồ sơ", "Biển số", "Khách hàng", "Ngày nhận",
            "Giai đoạn", "Nhân viên kiểm tra", "Tiến độ", "Giờ dự kiến"
    }, 0) {
        @Override public boolean isCellEditable(int dong, int cot) {
            return false;
        }
        @Override public Class<?> getColumnClass(int cot) {
            return cot == 3 || cot == 7 ? LocalDateTime.class : Object.class;
        }
    };
    private final BangTrangThaiTrong tbl = GiaoDienLeTan.bangTrong(mau);
    private final PhanTrangPanel pnlTrang = new PhanTrangPanel(13, "hồ sơ");
    private final JComboBox<String> cmbTrangThai = new JComboBox<>(new String[] {
            "Tất cả", "Chờ kiểm tra", "Đã hủy"
    });
    private final JComboBox<String> cmbSapXep = new JComboBox<>(new String[] {"Mới nhất", "Cũ nhất"});
    private final JButton btnInPhieu = ThemeFlatLaf.taoNutPhu("In phiếu tiếp nhận");
    private boolean dangDongBoBoLoc;
    private List<HoSoLeTan> danhSach = new ArrayList<>();
    private String trangThai = "";
    private String maXe = "";
    private int trang = 1;
    private int lanTaiThongBao;
    private String maPhieuChoIn;
    private boolean daGo;
    private BiConsumer<HoSoLeTan, JButton> moPhieu = (h, nut) -> { };

    public void datSuKienInPhieu(BiConsumer<HoSoLeTan, JButton> moPhieu) {
        this.moPhieu = moPhieu;
    }

    public HoSoLeTanPanel(Runnable tiepNhan, Consumer<HoSoLeTan> moChiTiet) {
        setLayout(new BorderLayout(12, 12));
        setBackground(ThemeFlatLaf.MAU_NEN_APP);
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        JButton btnThem = ThemeFlatLaf.taoNutChinh("+ Tiếp nhận xe");
        tbl.setDefaultRenderer(LocalDateTime.class, new DefaultTableCellRenderer() {
            @Override protected void setValue(Object giaTri) {
                setText(GiaoDienLeTan.luc((LocalDateTime) giaTri));
            }
        });
        int[] doRongCot = {135, 110, 150, 150, 190, 160, 65, 150};
        for (int i = 0; i < doRongCot.length; i++) {
            tbl.getColumnModel().getColumn(i).setPreferredWidth(doRongCot[i]);
            tbl.getColumnModel().getColumn(i).setMinWidth(i == 6 ? 55 : i == 4 ? 160 : 90);
        }
        tbl.getColumnModel().getColumn(6).setMaxWidth(75);
        tbl.setRowHeight(Math.max(tbl.getRowHeight(), 48));
        tbl.getColumnModel().getColumn(4).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable bang, Object giaTri, boolean chon,
                    boolean focus, int dong, int cot) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(bang, giaTri, chon, focus, dong, cot);
                String chu = giaTri == null ? "" : giaTri.toString();
                String anToan = chu.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
                int rong = Math.max(120, bang.getColumnModel().getColumn(cot).getWidth() - 18);
                lbl.setText("<html><div style='width:" + rong + "px'>" + anToan + "</div></html>");
                lbl.setToolTipText(chu);
                return lbl;
            }
        });
        btnThem.addActionListener(e -> tiepNhan.run());
        JPanel pnlTieuDe = new JPanel(new BorderLayout(0, 4));
        pnlTieuDe.setOpaque(false);
        pnlTieuDe.add(GiaoDienLeTan.dau("Hồ sơ tiếp nhận", btnThem), BorderLayout.NORTH);
        lblKetQua.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblKetQua.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        pnlTieuDe.add(lblKetQua, BorderLayout.SOUTH);
        add(pnlTieuDe, BorderLayout.NORTH);
        JPanel pnlLoc = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6)) {
            @Override public Dimension getPreferredSize() {
                Dimension macDinh = super.getPreferredSize();
                int rong = getParent() == null ? 0 : getParent().getWidth() - 2;
                if (rong <= 0)
                    return macDinh;
                Insets dem = getInsets();
                int rongHang = Math.max(1, rong - dem.left - dem.right - 16);
                int daDung = 0;
                int caoHang = 0;
                int cao = dem.top + dem.bottom + 12;
                for (Component c : getComponents()) {
                    if (!c.isVisible())
                        continue;
                    Dimension co = c.getPreferredSize();
                    if (daDung > 0 && daDung + 8 + co.width > rongHang) {
                        cao += caoHang + 6;
                        daDung = 0;
                        caoHang = 0;
                    }
                    daDung += (daDung == 0 ? 0 : 8) + co.width;
                    caoHang = Math.max(caoHang, co.height);
                }
                return new Dimension(macDinh.width, cao + caoHang);
            }
        };
        pnlLoc.setOpaque(false);
        pnlLoc.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, ThemeFlatLaf.MAU_VIEN),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)));
        txtTim.setPreferredSize(new Dimension(280, 34));
        txtTim.setToolTipText("Tìm mã hồ sơ, biển số, tên khách hoặc SĐT");
        txtTim.putClientProperty(FlatClientProperties.STYLE,
                "arc: 10; focusWidth: 0; borderColor: #D1DFDC; focusedBorderColor: #9CD8BC; margin: 4,10,4,10");
        cmbTrangThai.setPreferredSize(new Dimension(168, 34));
        cmbTrangThai.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        cmbTrangThai.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        cmbTrangThai.setBackground(Color.WHITE);
        cmbTrangThai.setToolTipText("Lọc theo giai đoạn hồ sơ");
        cmbTrangThai.putClientProperty(FlatClientProperties.STYLE,
                "arc: 10; borderColor: #D1DFDC; focusedBorderColor: #9CD8BC; padding: 4,10,4,10");
        cmbTrangThai.addActionListener(e -> {
            if (!dangDongBoBoLoc) {
                int viTri = cmbTrangThai.getSelectedIndex();
                if (viTri >= 0 && viTri < BO_LOC_LE_TAN.length) moDanhSach(BO_LOC_LE_TAN[viTri]);
            }
        });
        cmbSapXep.setPreferredSize(new Dimension(126, 34));
        cmbSapXep.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        cmbSapXep.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        cmbSapXep.setBackground(Color.WHITE);
        cmbSapXep.setToolTipText("Sắp xếp theo thời gian tại cột Ngày nhận");
        cmbSapXep.putClientProperty(FlatClientProperties.STYLE,
                "arc: 10; borderColor: #D1DFDC; focusedBorderColor: #9CD8BC; padding: 4,10,4,10");
        cmbSapXep.addActionListener(e -> {
            trang = 1;
            // Không để thứ tự cột của trang cũ ghi đè thứ tự lấy từ SQL.
            tbl.getRowSorter().setSortKeys(null);
            lamMoi();
        });
        JButton btnTim = ThemeFlatLaf.taoNutPhu("Tìm kiếm");
        JButton btnMoi = ThemeFlatLaf.taoNutPhu("Làm mới");
        btnTim.addActionListener(e -> {
            trang = 1; lamMoi();
        });
        txtTim.addActionListener(e -> {
            trang = 1; lamMoi();
        });
        btnMoi.addActionListener(e -> {
            txtTim.setText(""); maXe = ""; moDanhSach("");
        });
        pnlLoc.add(txtTim);
        pnlLoc.add(cmbTrangThai);
        pnlLoc.add(cmbSapXep);
        pnlLoc.add(btnTim);
        pnlLoc.add(btnMoi);
        JPanel pnlBang = new JPanel(new BorderLayout());
        pnlBang.setOpaque(false);
        pnlBang.add(GiaoDienLeTan.cuon(tbl), BorderLayout.CENTER);
        JButton btnXem = ThemeFlatLaf.taoNutChinh("Xem chi tiết hồ sơ");
        btnXem.addActionListener(e -> {
            int dong = tbl.getSelectedRow();
            if (dong < 0) {
                lblKetQua.setText("Hãy chọn một hồ sơ trong bảng."); return;
            }
            moChiTiet.accept(danhSach.get(tbl.convertRowIndexToModel(dong)));
        });
        tbl.getSelectionModel().addListSelectionListener(e -> btnXem.setEnabled(tbl.getSelectedRow() >= 0));
        btnXem.setEnabled(false);
        btnInPhieu.setEnabled(false);
        tbl.getSelectionModel().addListSelectionListener(e -> {
            int dong = tbl.getSelectedRow();
            btnInPhieu.setEnabled(dong >= 0 && !"DA_HUY".equals(
                    danhSach.get(tbl.convertRowIndexToModel(dong)).getTrangThai()));
        });
        btnInPhieu.addActionListener(e -> {
            int dong = tbl.getSelectedRow();
            if (dong >= 0) moPhieu.accept(danhSach.get(tbl.convertRowIndexToModel(dong)), btnInPhieu);
        });
        pnlTrang.datThaoTac(btnInPhieu, btnXem);
        pnlTrang.datSuKienChuyenTrang(p -> {
            trang = p; lamMoi();
        });
        pnlTrang.capNhatDuLieu(1, 0);
        TheBoGocPanel pnlKhung = new TheBoGocPanel(new BorderLayout(), 8, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        pnlKhung.setBorder(BorderFactory.createEmptyBorder(1, 1, 1, 1));
        pnlKhung.add(pnlLoc, BorderLayout.NORTH);
        pnlKhung.add(pnlBang, BorderLayout.CENTER);
        pnlKhung.add(pnlTrang, BorderLayout.SOUTH);
        add(pnlKhung, BorderLayout.CENTER);
        capNhatThongBaoTrong();
    }

    public void moDanhSach(String tt) {
        maPhieuChoIn = null;
        trangThai = tt == null ? "" : tt;
        trang = 1;
        dongBoBoLoc(null);
        lamMoi();
    }

    public void moToanBo(String tt) {
        maXe = "";
        txtTim.setText("");
        moDanhSach(tt);
    }

    /** Bỏ ngữ cảnh xe/trạng thái cũ để hồ sơ từ thông báo không bị bộ lọc che mất. */
    public void moTuThongBao(String maPhieu) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> moTuThongBao(maPhieu));
            return;
        }
        maPhieuChoIn = null;
        maXe = "";
        txtTim.setText(maPhieu == null ? "" : maPhieu.trim());
        tbl.getRowSorter().setSortKeys(null);
        trangThai = "";
        trang = 1;
        dongBoBoLoc(null);
        int lan = ++lanTaiThongBao;
        String tuKhoa = txtTim.getText();
        SapXepNgayNhan sapXep = laySapXepNgayNhan();
        tbl.datThongBaoTrong("Đang tải dữ liệu…", "");
        mau.setRowCount(0);
        danhSach = new ArrayList<>();
        lblKetQua.setText("Đang mở hồ sơ từ thông báo…");
        Thread luong = new Thread(() -> {
            try {
                HoSoLeTanDAO dao = taoHoSoLeTanDAO();
                Map<String, Integer> dem = dao.demTheoTrangThai(tuKhoa, "");
                int tong = dao.demBoLoc(tuKhoa, "", "");
                List<HoSoLeTan> ds = dao.layTrang(tuKhoa, "", "", 1, sapXep);
                SwingUtilities.invokeLater(() -> {
                    if (lan == lanTaiThongBao) {
                        hienDuLieu(ds, dem, tong);
                    }
                });
            } catch (SQLException | RuntimeException ex) {
                SwingUtilities.invokeLater(() -> {
                    if (lan == lanTaiThongBao) {
                        hienLoiTai(ex);
                    }
                });
            }
        }, "garage-ho-so-tu-thong-bao");
        luong.setDaemon(true);
        luong.start();
    }

    public void moLichSu(String xe) {
        moLichSu(xe, "");
    }

    /** Hiển thị biển số tra cứu, đồng thời giữ mã xe để lọc đúng lịch sử. */
    public void moLichSu(String xe, String bienSo) {
        maXe = xe == null ? "" : xe.trim();
        txtTim.setText(bienSo == null ? "" : bienSo.trim());
        moDanhSach("");
    }

    /** Bỏ bộ lọc cũ, chọn đúng phiếu vừa lưu rồi dùng lại luồng in từ danh sách. */
    public boolean moPhieuVuaTaoVaIn(String maPhieu) {
        if (maPhieu == null || maPhieu.isBlank()) return false;
        maXe = "";
        txtTim.setText(maPhieu);
        tbl.getRowSorter().setSortKeys(null);
        trangThai = "";
        trang = 1;
        dongBoBoLoc(null);
        maPhieuChoIn = maPhieu;
        lamMoi();
        return true;
    }

    public void lamMoi() {
        if (!SwingUtilities.isEventDispatchThread()) { SwingUtilities.invokeLater(this::lamMoi); return; }
        final int lan = ++lanTaiThongBao;
        final String tuKhoa = txtTim.getText();
        final String loc = trangThai;
        final String xe = maXe;
        final int trangCanTai = trang;
        final SapXepNgayNhan sapXep = laySapXepNgayNhan();
        final var phien = SessionNguoiDung.getTaiKhoanHienTai();
        if (maPhieuChoIn != null && !maPhieuChoIn.equals(tuKhoa)) maPhieuChoIn = null;
        tbl.datThongBaoTrong("Đang tải dữ liệu…", "");
        lblKetQua.setText("Đang tải hồ sơ…");
        mau.setRowCount(0);
        danhSach = new ArrayList<>();
        Thread luong = new Thread(() -> {
            try {
                HoSoLeTanDAO.TrangHoSo kq = taoHoSoLeTanDAO().taiTrang(tuKhoa, loc, xe, trangCanTai, sapXep);
                SwingUtilities.invokeLater(() -> {
                    if (daGo || lan != lanTaiThongBao || phien != SessionNguoiDung.getTaiKhoanHienTai()) return;
                    trang = kq.trang();
                    hienDuLieu(kq.danhSach(), kq.dem(), kq.tong());
                    inPhieuVuaTao();
                });
            } catch (SQLException | RuntimeException ex) {
                SwingUtilities.invokeLater(() -> {
                    if (daGo || lan != lanTaiThongBao || phien != SessionNguoiDung.getTaiKhoanHienTai()) return;
                    maPhieuChoIn = null;
                    hienLoiTai(ex);
                });
            }
        }, "garage-ho-so-le-tan");
        luong.setDaemon(true);
        luong.start();
    }

    private void inPhieuVuaTao() {
        String ma = maPhieuChoIn;
        maPhieuChoIn = null;
        if (ma == null) return;
        for (int i = 0; i < danhSach.size(); i++) {
            HoSoLeTan hoSo = danhSach.get(i);
            if (!ma.equals(hoSo.getPhieu().getMaPhieu())) continue;
            int dong = tbl.convertRowIndexToView(i);
            if (dong < 0) break;
            tbl.setRowSelectionInterval(dong, dong);
            tbl.scrollRectToVisible(tbl.getCellRect(dong, 0, true));
            if (btnInPhieu.isEnabled() && isShowing()) moPhieu.accept(hoSo, btnInPhieu);
            return;
        }
        lblKetQua.setText("Phiếu " + ma + " đã lưu. Bấm Làm mới để tìm và in lại.");
    }

    @Override public void addNotify() { super.addNotify(); daGo = false; }
    @Override public void removeNotify() {
        daGo = true;
        lanTaiThongBao++;
        maPhieuChoIn = null;
        super.removeNotify();
    }

    private void hienDuLieu(List<HoSoLeTan> ds, Map<String, Integer> dem, int tong) {
        danhSach = ds;
        mau.setRowCount(0);
        for (HoSoLeTan h : danhSach) {
            var p = h.getPhieu();
            mau.addRow(new Object[] { p.getMaPhieu(), p.getXe().getBienSo(), p.getKhachHang().getHoTen(),
                    p.getThoiGianNhan(), HoSoLeTan.tenTrangThai(h.getTrangThai()),
                    p.getNhanVienKiemTra() == null ? "Chưa phân công" : p.getNhanVienKiemTra().getHoTen(),
                    h.getHangMucXong() + "/" + h.getTongHangMuc(),
                    h.getHanHoanThanh() == null ? p.getGioHen() : h.getHanHoanThanh() });
        }
        dongBoBoLoc(dem);
        pnlTrang.capNhatDuLieu(trang, tong);
        String loc = "HOM_NAY".equals(trangThai) ? "Tiếp nhận hôm nay · "
                : "HANG_CHO".equals(trangThai) ? "Hàng chờ kiểm tra · " : maXe.isEmpty() ? "" : "Lịch sử xe · ";
        lblKetQua.setText(tong == 0 ? "Không tìm thấy hồ sơ phù hợp." : loc + tong + " hồ sơ phù hợp.");
        lblKetQua.setToolTipText(null);
        capNhatThongBaoTrong();
    }

    private void hienLoiTai(Exception ex) {
        mau.setRowCount(0);
        danhSach = new ArrayList<>();
        pnlTrang.capNhatDuLieu(1, 0);
        lblKetQua.setText("Không tải được hồ sơ. Bấm Làm mới để thử lại.");
        lblKetQua.setToolTipText(ex.getMessage());
        tbl.datThongBaoTrong("Không tải được dữ liệu", "Bấm Làm mới để thử lại.");
    }

    private void capNhatThongBaoTrong() {
        boolean coBoLoc = !txtTim.getText().isBlank() || !trangThai.isEmpty();
        String huongDan = coBoLoc ? "Không tìm thấy hồ sơ phù hợp. Hãy thử thay đổi từ khóa hoặc bộ lọc."
                : maXe.isEmpty() ? "Chưa có hồ sơ tiếp nhận."
                : "Xe này chưa có lịch sử tiếp nhận / sửa chữa.";
        tbl.datThongBaoTrong("Không có dữ liệu", huongDan);
    }

    /** Điểm tiêm DAO cho kiểm thử giao diện không kết nối dữ liệu thật. */
    protected HoSoLeTanDAO taoHoSoLeTanDAO() {
        return new HoSoLeTanDAO();
    }

    private SapXepNgayNhan laySapXepNgayNhan() {
        return cmbSapXep.getSelectedIndex() == 1 ? SapXepNgayNhan.CU_NHAT : SapXepNgayNhan.MOI_NHAT;
    }

    private void dongBoBoLoc(Map<String, Integer> dem) {
        dangDongBoBoLoc = true;
        try {
            cmbTrangThai.removeAllItems();
            int viTriChon = -1;
            for (int i = 0; i < BO_LOC_LE_TAN.length; i++) {
                String tt = BO_LOC_LE_TAN[i];
                String ten = tt.isEmpty() ? "Tất cả" : HoSoLeTan.tenTrangThai(tt);
                cmbTrangThai.addItem(ten + (dem == null ? "" : " (" + dem.getOrDefault(tt, 0) + ")"));
                if (tt.equals(trangThai))
                    viTriChon = i;
            }
            // Các lối tắt từ tổng quan/lịch sử có thể mở giai đoạn ngoài ba bộ lọc tại quầy.
            if (viTriChon < 0) {
                cmbTrangThai.addItem("HOM_NAY".equals(trangThai) ? "Tiếp nhận hôm nay"
                        : HoSoLeTan.tenTrangThai(trangThai));
                viTriChon = BO_LOC_LE_TAN.length;
            }
            cmbTrangThai.setSelectedIndex(viTriChon);
        } finally {
            dangDongBoBoLoc = false;
        }
    }
}
