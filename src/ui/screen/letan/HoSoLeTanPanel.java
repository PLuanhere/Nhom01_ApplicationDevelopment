package ui.screen.letan;

import com.formdev.flatlaf.FlatClientProperties;
import dao.HoSoLeTanDAO;
import entity.HoSoLeTan;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import ui.component.PhanTrangPanel;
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
    private final DefaultTableModel mau = GiaoDienLeTan.mau("Mã hồ sơ", "Biển số", "Khách hàng", "Ngày nhận",
            "Giai đoạn", "Nhân viên kiểm tra", "Tiến độ", "Giờ dự kiến");
    private final JTable tbl = GiaoDienLeTan.bang(mau);
    private final PhanTrangPanel pnlTrang = new PhanTrangPanel(13, "hồ sơ");
    private final JComboBox<String> cmbTrangThai = new JComboBox<>(new String[] {
            "Tất cả", "Chờ kiểm tra", "Đã hủy"
    });
    private boolean dangDongBoBoLoc;
    private List<HoSoLeTan> danhSach = new ArrayList<>();
    private String trangThai = "";
    private String maXe = "";
    private int trang = 1;

    public HoSoLeTanPanel(Runnable tiepNhan, Consumer<HoSoLeTan> moChiTiet) {
        setLayout(new BorderLayout(12, 12)); setBackground(ThemeFlatLaf.MAU_NEN_APP);
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        JButton btnThem = ThemeFlatLaf.taoNutChinh("+ Tiếp nhận xe");
        btnThem.addActionListener(e -> tiepNhan.run());
        add(GiaoDienLeTan.dau("Hồ sơ tiếp nhận", btnThem), BorderLayout.NORTH);
        JPanel pnlLoc = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        pnlLoc.setOpaque(false);
        pnlLoc.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, ThemeFlatLaf.MAU_VIEN),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)));
        txtTim.setPreferredSize(new Dimension(320, 34));
        txtTim.putClientProperty(FlatClientProperties.STYLE,
                "arc: 10; focusWidth: 0; borderColor: #D1DFDC; focusedBorderColor: #9CD8BC; margin: 4,10,4,10");
        cmbTrangThai.setPreferredSize(new Dimension(190, 34));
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
        JButton btnTim = ThemeFlatLaf.taoNutPhu("Tìm kiếm");
        JButton btnMoi = ThemeFlatLaf.taoNutPhu("Làm mới");
        btnTim.addActionListener(e -> { trang = 1; lamMoi(); });
        txtTim.addActionListener(e -> { trang = 1; lamMoi(); });
        btnMoi.addActionListener(e -> { txtTim.setText(""); maXe = ""; moDanhSach(""); });
        pnlLoc.add(txtTim);
        pnlLoc.add(cmbTrangThai);
        pnlLoc.add(btnTim);
        pnlLoc.add(btnMoi);
        JPanel pnlBang = new JPanel(new BorderLayout()); pnlBang.setOpaque(false);
        pnlBang.add(GiaoDienLeTan.cuon(tbl), BorderLayout.CENTER);
        JButton btnXem = ThemeFlatLaf.taoNutChinh("Xem chi tiết hồ sơ");
        btnXem.addActionListener(e -> {
            int dong = tbl.getSelectedRow();
            if (dong < 0) { lblKetQua.setText("Hãy chọn một hồ sơ trong bảng."); return; }
            moChiTiet.accept(danhSach.get(tbl.convertRowIndexToModel(dong)));
        });
        tbl.getSelectionModel().addListSelectionListener(e -> btnXem.setEnabled(tbl.getSelectedRow() >= 0));
        btnXem.setEnabled(false);
        JPanel pnlThaoTac = GiaoDienLeTan.hang(lblKetQua, btnXem);
        pnlThaoTac.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        JPanel pnlChanBang = new JPanel(new BorderLayout()); pnlChanBang.setOpaque(false);
        pnlChanBang.add(pnlThaoTac, BorderLayout.NORTH);
        pnlTrang.datSuKienChuyenTrang(p -> { trang = p; lamMoi(); });
        pnlTrang.capNhatDuLieu(1, 0);
        pnlChanBang.add(pnlTrang, BorderLayout.SOUTH);
        TheBoGocPanel pnlKhung = new TheBoGocPanel(new BorderLayout(), 8, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        pnlKhung.setBorder(BorderFactory.createEmptyBorder(1, 1, 1, 1));
        pnlKhung.add(pnlLoc, BorderLayout.NORTH);
        pnlKhung.add(pnlBang, BorderLayout.CENTER);
        pnlKhung.add(pnlChanBang, BorderLayout.SOUTH);
        add(pnlKhung, BorderLayout.CENTER);
    }

    public void moDanhSach(String tt) {
        trangThai = tt == null ? "" : tt; trang = 1;
        dongBoBoLoc(null);
        lamMoi();
    }

    public void moToanBo(String tt) {
        maXe = ""; txtTim.setText(""); moDanhSach(tt);
    }

    public void moLichSu(String xe) {
        maXe = xe; txtTim.setText(""); moDanhSach("");
    }

    public void lamMoi() {
        try {
            HoSoLeTanDAO dao = new HoSoLeTanDAO();
            Map<String, Integer> dem = dao.demTheoTrangThai(txtTim.getText(), maXe);
            int tong = dao.demBoLoc(txtTim.getText(), trangThai, maXe);
            trang = Math.max(1, Math.min(trang, (tong + 9) / 10));
            danhSach = dao.layTrang(txtTim.getText(), trangThai, maXe, trang);
            mau.setRowCount(0);
            for (HoSoLeTan h : danhSach) {
                var p = h.getPhieu();
                mau.addRow(new Object[] { p.getMaPhieu(), p.getXe().getBienSo(), p.getKhachHang().getHoTen(),
                        GiaoDienLeTan.luc(p.getThoiGianNhan()), HoSoLeTan.tenTrangThai(h.getTrangThai()),
                        p.getNhanVienKiemTra() == null ? "Chưa phân công" : p.getNhanVienKiemTra().getHoTen(),
                        h.getHangMucXong() + "/" + h.getTongHangMuc(),
                        GiaoDienLeTan.luc(h.getHanHoanThanh() == null ? p.getGioHen() : h.getHanHoanThanh()) });
            }
            dongBoBoLoc(dem);
            pnlTrang.capNhatDuLieu(trang, tong);
            String loc = "HOM_NAY".equals(trangThai) ? "Tiếp nhận hôm nay · "
                    : "HANG_CHO".equals(trangThai) ? "Hàng chờ kiểm tra · " : maXe.isEmpty() ? "" : "Lịch sử xe · ";
            lblKetQua.setText(tong == 0 ? "Không tìm thấy hồ sơ phù hợp." : loc + tong + " hồ sơ phù hợp.");
        } catch (SQLException | RuntimeException ex) {
            mau.setRowCount(0); danhSach = new ArrayList<>(); pnlTrang.capNhatDuLieu(1, 0);
            lblKetQua.setText("Không tải được hồ sơ. Bấm Làm mới để thử lại."); lblKetQua.setToolTipText(ex.getMessage());
        }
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
                if (tt.equals(trangThai)) viTriChon = i;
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
