package ui.screen.letan;

import dao.HoSoLeTanDAO;
import dao.TrangChuLeTanDAO;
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
import javax.swing.table.DefaultTableModel;
import ui.component.ThemeFlatLaf;

/** Tổng quan công việc tại quầy, số liệu được đọc lại mỗi lần mở màn hình. */
public class TrangChuLeTanPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private final JLabel[] lblKpi = { new JLabel("—"), new JLabel("—"), new JLabel("—"), new JLabel("—") };
    private final JLabel lblTomTat = new JLabel("Chưa tải dữ liệu.");
    private final JLabel lblKetQua = new JLabel(" ");
    private final DefaultTableModel mau = GiaoDienLeTan.mau("Hồ sơ", "Biển số", "Khách hàng", "Giai đoạn", "Cần chú ý");
    private final JTable tbl = GiaoDienLeTan.bang(mau);
    private List<HoSoLeTan> danhSach = new ArrayList<>();

    public TrangChuLeTanPanel(Runnable tiepNhan, Consumer<String> moDanhSach, Consumer<HoSoLeTan> moHoSo,
                              Runnable moKhachXe) {
        setLayout(new BorderLayout(12, 12));
        setBackground(ThemeFlatLaf.MAU_NEN_APP);
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        JButton btnThem = ThemeFlatLaf.taoNutChinh("+ Tiếp nhận xe");
        btnThem.addActionListener(e -> tiepNhan.run());
        JButton btnMoi = ThemeFlatLaf.taoNutPhu("Làm mới");
        btnMoi.addActionListener(e -> lamMoi());
        JPanel pnlDau = new JPanel(new BorderLayout(0, 12));
        pnlDau.setOpaque(false);
        pnlDau.add(GiaoDienLeTan.dau("Tổng quan quầy Lễ tân", btnMoi, btnThem), BorderLayout.NORTH);
        JPanel pnlKpi = new JPanel(new GridLayout(1, 4, 10, 0));
        pnlKpi.setOpaque(false);
        String[] ten = { "Hồ sơ đang xử lý", "Chờ lập hóa đơn", "Quá giờ hẹn giao", "Chờ bàn giao xe" };
        String[] loc = { "DANG_XU_LY", "CHO_LAP_HD", "TRE_HEN", "CHO_BAN_GIAO" };
        for (int i = 0; i < ten.length; i++) {
            lblKpi[i].setFont(ThemeFlatLaf.FONT_TIEU_DE_LON);
            JButton btn = ThemeFlatLaf.taoNutPhu("Xem hồ sơ");
            final int viTri = i;
            btn.addActionListener(e -> moDanhSach.accept(loc[viTri]));
            if (i == 2) {
                lblKpi[i].setForeground(ThemeFlatLaf.MAU_DO_CHU);
            }
            JPanel pnl = new JPanel(new BorderLayout(0, 8));
            pnl.setOpaque(false);
            pnl.add(lblKpi[i], BorderLayout.CENTER);
            pnl.add(btn, BorderLayout.SOUTH);
            pnlKpi.add(GiaoDienLeTan.the(ten[i], pnl));
        }
        pnlDau.add(pnlKpi, BorderLayout.CENTER);
        pnlDau.add(lblTomTat, BorderLayout.SOUTH);
        add(pnlDau, BorderLayout.NORTH);
        JPanel pnlBang = new JPanel(new BorderLayout(0, 10));
        pnlBang.setOpaque(false);
        pnlBang.add(GiaoDienLeTan.cuon(tbl), BorderLayout.CENTER);
        JButton btnXem = ThemeFlatLaf.taoNutChinh("Mở hồ sơ đã chọn");
        btnXem.setEnabled(false);
        tbl.getSelectionModel().addListSelectionListener(e -> btnXem.setEnabled(tbl.getSelectedRow() >= 0));
        btnXem.addActionListener(e -> {
            if (tbl.getSelectedRow() >= 0) {
                moHoSo.accept(danhSach.get(tbl.convertRowIndexToModel(tbl.getSelectedRow())));
            }
        });
        pnlBang.add(GiaoDienLeTan.hang(lblKetQua, btnXem), BorderLayout.SOUTH);
        add(GiaoDienLeTan.the("Việc ưu tiên · tối đa 10 hồ sơ · trễ hẹn → chờ thu/giao → hàng chờ", pnlBang), BorderLayout.CENTER);
        JLabel lblHuongDan = new JLabel("Chọn hồ sơ để xem tiến độ. Xe quay lại phải tham chiếu hồ sơ cũ, không sửa đè chứng từ.");
        lblHuongDan.setForeground(ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU);
        JButton btnQuayLai = ThemeFlatLaf.taoNutPhu("Khách quay lại / bảo hành · Tra cứu lịch sử xe");
        btnQuayLai.addActionListener(e -> moKhachXe.run());
        JPanel pnlCuoi = new JPanel(new BorderLayout(0, 8));
        pnlCuoi.setOpaque(false);
        pnlCuoi.add(lblHuongDan, BorderLayout.NORTH);
        pnlCuoi.add(btnQuayLai, BorderLayout.SOUTH);
        add(pnlCuoi, BorderLayout.SOUTH);
    }

    public void lamMoi() {
        try {
            Map<String, Integer> so = new TrangChuLeTanDAO().laySoLieu();
            String[] khoa = { "DANG_XU_LY", "CHO_LAP_HD", "TRE_HEN", "CHO_BAN_GIAO" };
            for (int i = 0; i < khoa.length; i++) {
                lblKpi[i].setText(String.valueOf(so.get(khoa[i])));
            }
            lblTomTat.setText("Hôm nay nhận: " + so.get("MoiHomNay") + " xe · Đã giao: " + so.get("GiaoHomNay")
                    + " · Hàng chờ kiểm tra: " + so.get("HangCho") + " · Xe quay lại đang xử lý: " + so.get("QuayLai"));
            danhSach = new HoSoLeTanDAO().layUuTien();
            mau.setRowCount(0);
            for (HoSoLeTan h : danhSach) {
                var p = h.getPhieu();
                String chuY = h.isTreHen() ? "Trễ hẹn: " + GiaoDienLeTan.luc(h.getHanHoanThanh())
                        : "HANG_CHO".equals(p.getTrangThaiPhanCong()) ? "Chờ kiểm tra: " + GiaoDienLeTan.luc(p.getGioHen())
                        : p.isXeQuayLai() ? "Xe quay lại" : "Theo dõi bước tiếp theo";
                mau.addRow(new Object[] { p.getMaPhieu(), p.getXe().getBienSo(), p.getKhachHang().getHoTen(),
                        HoSoLeTan.tenTrangThai(h.getTrangThai()), chuY });
            }
            lblKetQua.setText(danhSach.isEmpty() ? "Không có hồ sơ đang xử lý." : "Chọn dòng để mở chi tiết.");
        } catch (SQLException | RuntimeException ex) {
            mau.setRowCount(0);
            danhSach = new ArrayList<>();
            for (JLabel lbl : lblKpi) {
                lbl.setText("—");
            }
            lblTomTat.setText("Không tải được số liệu, không coi dữ liệu lỗi là số 0.");
            lblKetQua.setText("Bấm Làm mới để thử lại.");
            lblKetQua.setToolTipText(ex.getMessage());
        }
    }
}
