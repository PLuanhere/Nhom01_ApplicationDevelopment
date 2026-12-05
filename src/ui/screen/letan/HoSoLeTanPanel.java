package ui.screen.letan;

import dao.HoSoLeTanDAO;
import entity.HoSoLeTan;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import ui.component.PhanTrangPanel;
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
    private final PhanTrangPanel pnlTrang = new PhanTrangPanel(true, "hồ sơ", true);
    private final List<JButton> nutLoc = new ArrayList<>();
    private List<HoSoLeTan> danhSach = new ArrayList<>();
    private String trangThai = "";
    private String maXe = "";
    private int trang = 1;

    public HoSoLeTanPanel(Runnable tiepNhan, Consumer<HoSoLeTan> moChiTiet) {
        setLayout(new BorderLayout(12, 12)); setBackground(ThemeFlatLaf.MAU_NEN_APP);
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        JButton btnThem = ThemeFlatLaf.taoNutChinh("+ Tiếp nhận xe");
        btnThem.addActionListener(e -> tiepNhan.run());
        JPanel pnlDau = new JPanel(new BorderLayout(0, 10)); pnlDau.setOpaque(false);
        pnlDau.add(GiaoDienLeTan.dau("Hồ sơ tiếp nhận", btnThem), BorderLayout.NORTH);
        JPanel pnlLoc = new JPanel(new GridLayout(1, BO_LOC_LE_TAN.length, 6, 5)); pnlLoc.setOpaque(false);
        for (String tt : BO_LOC_LE_TAN) {
            JButton btn = ThemeFlatLaf.taoNutPhu(tt.isEmpty() ? "Tất cả" : HoSoLeTan.tenTrangThai(tt));
            btn.addActionListener(e -> moDanhSach(tt)); nutLoc.add(btn); pnlLoc.add(btn);
        }
        pnlDau.add(pnlLoc, BorderLayout.CENTER);
        JButton btnTim = ThemeFlatLaf.taoNutPhu("Tìm kiếm");
        JButton btnMoi = ThemeFlatLaf.taoNutPhu("Làm mới");
        btnTim.addActionListener(e -> { trang = 1; lamMoi(); });
        txtTim.addActionListener(e -> { trang = 1; lamMoi(); });
        btnMoi.addActionListener(e -> { txtTim.setText(""); maXe = ""; moDanhSach(""); });
        pnlDau.add(GiaoDienLeTan.hang(txtTim, btnTim, btnMoi), BorderLayout.SOUTH);
        add(pnlDau, BorderLayout.NORTH);
        JPanel pnlBang = new JPanel(new BorderLayout(0, 8)); pnlBang.setOpaque(false);
        pnlBang.add(GiaoDienLeTan.cuon(tbl), BorderLayout.CENTER);
        JButton btnXem = ThemeFlatLaf.taoNutChinh("Xem chi tiết hồ sơ");
        btnXem.addActionListener(e -> {
            int dong = tbl.getSelectedRow();
            if (dong < 0) { lblKetQua.setText("Hãy chọn một hồ sơ trong bảng."); return; }
            moChiTiet.accept(danhSach.get(tbl.convertRowIndexToModel(dong)));
        });
        tbl.getSelectionModel().addListSelectionListener(e -> btnXem.setEnabled(tbl.getSelectedRow() >= 0));
        btnXem.setEnabled(false);
        pnlBang.add(GiaoDienLeTan.hang(lblKetQua, btnXem), BorderLayout.SOUTH);
        add(GiaoDienLeTan.the("Theo dõi hồ sơ · dữ liệu SQL Server", pnlBang), BorderLayout.CENTER);
        pnlTrang.datSuKienChuyenTrang(p -> { trang = p; lamMoi(); });
        add(pnlTrang, BorderLayout.SOUTH);
    }

    public void moDanhSach(String tt) {
        trangThai = tt; trang = 1; lamMoi();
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
            for (int i = 0; i < nutLoc.size(); i++) {
                String tt = BO_LOC_LE_TAN[i];
                nutLoc.get(i).setText((tt.isEmpty() ? "Tất cả" : HoSoLeTan.tenTrangThai(tt)) + " (" + dem.get(tt) + ")");
                nutLoc.get(i).setForeground(tt.equals(trangThai) ? ThemeFlatLaf.MAU_CHINH : ThemeFlatLaf.MAU_CHU_PHU);
            }
            pnlTrang.capNhatDuLieu(trang, tong);
            String loc = "HOM_NAY".equals(trangThai) ? "Tiếp nhận hôm nay · "
                    : "HANG_CHO".equals(trangThai) ? "Hàng chờ kiểm tra · " : maXe.isEmpty() ? "" : "Lịch sử xe · ";
            lblKetQua.setText(tong == 0 ? "Không tìm thấy hồ sơ phù hợp." : loc + tong + " hồ sơ phù hợp.");
        } catch (SQLException | RuntimeException ex) {
            mau.setRowCount(0); danhSach = new ArrayList<>(); pnlTrang.capNhatDuLieu(1, 0);
            lblKetQua.setText("Không tải được hồ sơ. Bấm Làm mới để thử lại."); lblKetQua.setToolTipText(ex.getMessage());
        }
    }
}
