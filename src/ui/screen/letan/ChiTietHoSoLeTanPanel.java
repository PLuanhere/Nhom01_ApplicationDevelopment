package ui.screen.letan;

import dao.HoSoLeTanDAO;
import entity.HoSoLeTan;
import java.awt.BorderLayout;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.function.Consumer;
import java.util.function.BiConsumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import session.SessionNguoiDung;
import javax.swing.table.DefaultTableModel;
import ui.component.PhanTrangPanel;
import ui.component.ThemeFlatLaf;
import utils.DinhDangUtil;

/** Xem tiến độ theo hạng mục; không chỉnh sửa kết quả kỹ thuật, giá hoặc hóa đơn. */
public class ChiTietHoSoLeTanPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final String[] LOAI = { "kiemtra", "baogia", "suachua", "hoadon", "bangiao" };
    private final JLabel lblThongTin = new JLabel("Chọn hồ sơ từ danh sách.");
    private final JLabel lblTrangThai = new JLabel(" ");
    private final DefaultTableModel mau = GiaoDienLeTan.mau("Nội dung");
    private final JTable tbl = GiaoDienLeTan.bang(mau);
    private final JTabbedPane tab = new JTabbedPane();
    private final PhanTrangPanel pnlTrang = new PhanTrangPanel(true, "dòng", true);
    private final JButton btnQuayLai = ThemeFlatLaf.taoNutPhu("Tiếp nhận xe quay lại");
    private final JButton btnInPhieu = ThemeFlatLaf.taoNutPhu("In phiếu tiếp nhận");
    private HoSoLeTan hoSo;
    private int trang = 1;
    private String maDangMo;
    private int lanTai;
    private boolean dangTai;
    private boolean daGo;

    @Override public void addNotify() {
        super.addNotify();
        daGo = false;
    }

    @Override public void removeNotify() {
        daGo = true;
        lanTai++;
        super.removeNotify();
    }
    private BiConsumer<HoSoLeTan, JButton> moPhieu = (h, nut) -> { };

    public void datSuKienInPhieu(BiConsumer<HoSoLeTan, JButton> moPhieu) {
        this.moPhieu = moPhieu;
    }

    public ChiTietHoSoLeTanPanel(Runnable quayVe, Consumer<HoSoLeTan> tiepNhanQuayLai) {
        setLayout(new BorderLayout(12, 12));
        setBackground(ThemeFlatLaf.MAU_NEN_APP);
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        JButton btnVe = ThemeFlatLaf.taoNutPhu("‹ Quay lại hồ sơ");
        btnVe.addActionListener(e -> quayVe.run());
        JButton btnMoi = ThemeFlatLaf.taoNutPhu("Làm mới");
        btnMoi.addActionListener(e -> {
            if (maDangMo != null) {
                moHoSo(maDangMo);
            }
        });
        btnInPhieu.setEnabled(false);
        btnInPhieu.addActionListener(e -> {
            if (hoSo != null) moPhieu.accept(hoSo, btnInPhieu);
        });
        btnQuayLai.setEnabled(false);
        btnQuayLai.addActionListener(e -> {
            if (hoSo != null) {
                tiepNhanQuayLai.accept(hoSo);
            }
        });
        JPanel pnlDau = new JPanel(new BorderLayout(0, 12));
        pnlDau.setOpaque(false);
        pnlDau.add(GiaoDienLeTan.dau("Chi tiết hồ sơ", btnVe, btnMoi, btnInPhieu), BorderLayout.NORTH);
        pnlDau.add(GiaoDienLeTan.the("Thông tin tiếp nhận · chỉ đọc", lblThongTin), BorderLayout.CENTER);
        add(pnlDau, BorderLayout.NORTH);
        for (String ten : new String[] { "Kiểm tra", "Các bản báo giá", "Sửa chữa & nghiệm thu", "Hóa đơn", "Bàn giao" }) {
            tab.addTab(ten, new JPanel());
        }
        tab.setPreferredSize(new java.awt.Dimension(500, 36));
        tab.addChangeListener(e -> {
            trang = 1; taiChiTiet();
        });
        JPanel pnlBang = new JPanel(new BorderLayout(0, 8));
        pnlBang.setOpaque(false);
        pnlBang.add(tab, BorderLayout.NORTH);
        pnlBang.add(GiaoDienLeTan.cuon(tbl), BorderLayout.CENTER);
        pnlBang.add(pnlTrang, BorderLayout.SOUTH);
        add(GiaoDienLeTan.the("Tiến độ và chứng từ liên quan", pnlBang), BorderLayout.CENTER);
        add(GiaoDienLeTan.hang(lblTrangThai, btnQuayLai), BorderLayout.SOUTH);
        pnlTrang.datSuKienChuyenTrang(p -> {
            trang = p; taiChiTiet();
        });
    }

    public void moHoSo(String ma) {
        maDangMo = ma;
        hoSo = null;
        trang = 1;
        lblThongTin.setText("Đang tải thông tin tiếp nhận…");
        taiChiTiet();
    }

    private void hienThongTin() {
            btnInPhieu.setEnabled(hoSo != null && !"DA_HUY".equals(hoSo.getTrangThai()));
            var p = hoSo.getPhieu();
            String nv = p.getNhanVienKiemTra() == null ? "Chưa phân công" : p.getNhanVienKiemTra().getHoTen();
            lblThongTin.setText("<html><b>" + GiaoDienLeTan.html(p.getMaPhieu() + " · " + p.getXe().getBienSo())
                    + "</b> · " + HoSoLeTan.tenTrangThai(hoSo.getTrangThai())
                    + "<br>Khách: " + GiaoDienLeTan.html(p.getKhachHang().getHoTen()) + " · " + p.getKhachHang().getSoDienThoai()
                    + "<br>Ngày nhận: " + GiaoDienLeTan.luc(p.getThoiGianNhan()) + " · Km: " + p.getSoKm()
                    + " · Kiểm tra: " + GiaoDienLeTan.html(nv) + " (" + HoSoLeTan.tenTrangThai(p.getTrangThaiPhanCong()) + ")"
                    + "<br>Hiện trạng: " + GiaoDienLeTan.html(p.getTinhTrangBanDau())
                    + "<br>Tài sản: " + GiaoDienLeTan.html(p.getTaiSanGuiKem())
                    + "<br>Yêu cầu: " + GiaoDienLeTan.html(p.getYeuCauKhachHang())
                    + (p.getPhieuGoc() == null ? "" : "<br>Xe quay lại · hồ sơ gốc: " + GiaoDienLeTan.html(p.getPhieuGoc().getMaPhieu()))
                    + "</html>");
            btnQuayLai.setEnabled(hoSo.isDuocQuayLai());
            btnQuayLai.setToolTipText(hoSo.isDuocQuayLai() ? "Mở phiếu mới có liên kết hồ sơ này"
                    : "Chỉ mở lượt quay lại khi đã bàn giao hoặc toàn bộ hóa đơn đã thanh toán/miễn thu.");
    }

    private void taiChiTiet() {
        if (maDangMo == null) {
            return;
        }
        lanTai++;
        btnInPhieu.setEnabled(false);
        btnQuayLai.setEnabled(false);
        mau.setRowCount(0);
        lblTrangThai.setText("Đang tải chi tiết hồ sơ…");
        lblTrangThai.setToolTipText(null);
        if (!dangTai) {
            batDauTai();
        }
    }

    private void batDauTai() {
        dangTai = true;
        int lan = lanTai;
        String ma = maDangMo;
        int loai = tab.getSelectedIndex();
        int trangCanTai = trang;
        var taiKhoan = SessionNguoiDung.getTaiKhoanHienTai();
        Thread luong = new Thread(() -> {
            HoSoLeTanDAO.TrangChiTiet ketQua = null;
            String loi = null;
            try {
                ketQua = taoHoSoDAO().taiChiTiet(ma, LOAI[loai], trangCanTai);
            } catch (SQLException | RuntimeException ex) {
                loi = ex.getMessage();
            }
            var duLieu = ketQua;
            String thongBao = loi;
            SwingUtilities.invokeLater(() -> {
                dangTai = false;
                if (daGo || SessionNguoiDung.getTaiKhoanHienTai() != taiKhoan) {
                    return;
                }
                if (lan != lanTai) {
                    batDauTai();
                    return;
                }
                if (duLieu != null) {
                    hienChiTiet(duLieu, loai);
                } else {
                    hoSo = null;
                    lblThongTin.setText("Không tải được hồ sơ. Bấm Làm mới để thử lại.");
                    lblTrangThai.setText("Không tải được chi tiết.");
                    lblTrangThai.setToolTipText(thongBao);
                    pnlTrang.capNhatDuLieu(1, 0);
                }
            });
        }, "garage-chi-tiet-ho-so");
        luong.setDaemon(true);
        luong.start();
    }

    protected HoSoLeTanDAO taoHoSoDAO() {
        return new HoSoLeTanDAO();
    }

    private void hienChiTiet(HoSoLeTanDAO.TrangChiTiet duLieu, int loai) {
        String[][] cot = {
            { "Khu vực", "Hạng mục", "Kết quả", "Ghi chú / đề xuất" },
            { "Mã báo giá", "Phiên bản", "Trạng thái", "Ngày lập", "Tổng tiền (đ)" },
            { "Hạng mục", "Người thực hiện", "Phân công", "Tiến độ", "Nghiệm thu", "Lý do chưa đạt", "Giờ dự kiến xong" },
            { "Mã hóa đơn", "Loại", "Trạng thái", "Ngày lập", "Tổng tiền (đ)" },
            { "Mã bàn giao", "Người nhận", "Hiện trạng giao", "Tài sản trả", "Ngày giao" }
        };
            hoSo = duLieu.hoSo();
            hienThongTin();
            int tong = duLieu.tong();
            trang = duLieu.trang();
            mau.setColumnIdentifiers(cot[loai]);
            mau.setRowCount(0);
            for (Object[] dong : duLieu.danhSach()) {
                for (int i = 0; i < dong.length; i++) {
                    if (dong[i] instanceof Timestamp t) {
                        dong[i] = GiaoDienLeTan.luc(t.toLocalDateTime());
                    } else if ((loai == 1 || loai == 3) && i == 4 && dong[i] instanceof Number soTien) {
                        dong[i] = DinhDangUtil.dinhDangTien(soTien.longValue());
                    } else if (dong[i] instanceof String s) {
                        dong[i] = HoSoLeTan.tenTrangThai(s);
                    }
                }
                mau.addRow(dong);
            }
            pnlTrang.capNhatDuLieu(trang, tong);
            lblTrangThai.setText(tong == 0 ? "Chưa có dữ liệu ở bước này." : "Dữ liệu chỉ đọc · " + tong + " dòng.");
    }
}
