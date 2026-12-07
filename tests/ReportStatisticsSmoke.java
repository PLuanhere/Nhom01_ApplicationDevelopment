import dao.BaoCaoDAO;
import dao.BaoCaoDAO.DoanhThuNgay;
import dao.BaoCaoDAO.KpiDoanhThu;
import dao.ThanhToanDAO;
import entity.BaoCaoLuu;
import entity.HinhThucThanhToan;
import entity.NhanVien;
import entity.TrangThaiGiaoDich;
import java.awt.Component;
import java.awt.Container;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.JPanel;
import javax.swing.table.DefaultTableModel;
import ui.screen.quanly.BaoCaoThongKePanel;
import ui.component.ThemeFlatLaf;
import utils.ThongKeDoanhThuUtil;

/** Kiểm tra không ghi DB: số liệu, tiêu chí, kết luận, bản chụp và sự kiện trên EDT. */
public final class ReportStatisticsSmoke {
    private static BaoCaoThongKePanel panel;
    private static final AtomicInteger soLanTai = new AtomicInteger();
    private static volatile boolean coGiaoDichNgay;
    private static final LocalDate DAU = LocalDate.of(2026, 12, 1);
    private static final List<DoanhThuNgay> DU_LIEU = List.of(
            new DoanhThuNgay(DAU, 100_000), new DoanhThuNgay(DAU.plusDays(1), 200_000),
            new DoanhThuNgay(LocalDate.of(2027, 1, 1), 300_000));
    private static final KpiDoanhThu KPI = new KpiDoanhThu(600_000, 600_000, 3, 2);

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        ThemeFlatLaf.caiDat();
        List<DoanhThuNgay> thang = ThongKeDoanhThuUtil.tongHop(DU_LIEU, true);
        check(thang.size() == 2 && thang.get(0).tienMat() == 300_000, "Gộp tháng đúng, không đổi tổng doanh thu");
        String ketLuan = ThongKeDoanhThuUtil.taoKetLuan(KPI, thang, true);
        check(ketLuan.contains("12/2026, 01/2027") && ketLuan.contains("cùng có"), "Kết luận nêu đủ các tháng đồng hạng");
        check(!ketLuan.contains("tăng") && !ketLuan.contains("giảm"), "Không suy diễn tăng giảm khi chưa so sánh");
        check(ThongKeDoanhThuUtil.taoKetLuan(new KpiDoanhThu(0, 0, 0, 0), List.of(), false)
                .contains("Không phát sinh"), "Kỳ rỗng có kết luận phù hợp");
        String motKy = ThongKeDoanhThuUtil.taoKetLuan(new KpiDoanhThu(100_000, 100_000, 1, 0),
                List.of(new DoanhThuNgay(DAU, 100_000)), false);
        check(motKy.contains("chưa đủ") && !motKy.contains("cao nhất") && !motKy.contains("100,0%"),
                "Một kỳ phát sinh không kết luận cao nhất 100%");
        List<DoanhThuNgay> coNgayTrong = ThongKeDoanhThuUtil.tongHopTrongKhoang(
                DU_LIEU, DAU, DAU.plusDays(2), false);
        check(coNgayTrong.size() == 3 && coNgayTrong.get(2).tienMat() == 0,
                "Trục thời gian có ngày trống và loại số liệu ngoài kỳ");
        check(!ThongKeDoanhThuUtil.nenNhomTheoThang(5, DAU, DAU.plusDays(61))
                && ThongKeDoanhThuUtil.nenNhomTheoThang(5, DAU, DAU.plusDays(62)),
                "Tùy chọn tự nhóm ngày/tháng theo độ dài khoảng ngày");
        BaoCaoDAO baoCao = new BaoCaoDAO() {
            @Override public KpiDoanhThu layKpi(LocalDate tu, LocalDate den) {
                soLanTai.incrementAndGet();
                if (coGiaoDichNgay && tu.equals(den)) return new KpiDoanhThu(1_100_000, 1_100_000, 11, 2);
                long tong = DU_LIEU.stream().filter(d -> !d.ngay().isBefore(tu) && !d.ngay().isAfter(den))
                        .mapToLong(DoanhThuNgay::tienMat).sum();
                int soHoaDon = (int) DU_LIEU.stream().filter(d -> !d.ngay().isBefore(tu) && !d.ngay().isAfter(den)).count();
                return new KpiDoanhThu(tong, tong, soHoaDon, 2);
            }
            @Override public List<DoanhThuNgay> layDoanhThuTheoNgay(LocalDate tu, LocalDate den) {
                if (coGiaoDichNgay && tu.equals(den)) return List.of(new DoanhThuNgay(tu, 1_100_000));
                return DU_LIEU;
            }
            @Override public TrangBaoCao layTrangBaoCaoDaLuu(String tuKhoa, int trang) {
                return new TrangBaoCao(1, 0, List.of());
            }
        };
        ThanhToanDAO giaoDich = new ThanhToanDAO() {
            @Override public TrangGiaoDich layTrangGiaoDich(String tuKhoa, HinhThucThanhToan hinhThuc,
                    TrangThaiGiaoDich trangThai, LocalDate tu, LocalDate den, int trang) {
                if (coGiaoDichNgay && tu.equals(den) && hinhThuc == HinhThucThanhToan.TIEN_MAT
                        && trangThai == TrangThaiGiaoDich.THANH_CONG) {
                    check(hinhThuc == HinhThucThanhToan.TIEN_MAT && trangThai == TrangThaiGiaoDich.THANH_CONG,
                            "Chi tiết tổng quan ngày chỉ lấy giao dịch đã thu thành công");
                    return new TrangGiaoDich(trang, 11, List.of(new DongGiaoDich("GD-TEST", "HD-TEST", "Khách thử",
                            "TEST", HinhThucThanhToan.TIEN_MAT, 100_000, 100_000, 0,
                            TrangThaiGiaoDich.THANH_CONG, "NV002", LocalDateTime.now())));
                }
                return new TrangGiaoDich(1, 0, List.of());
            }
        };
        SwingUtilities.invokeAndWait(() -> panel = new BaoCaoThongKePanel(baoCao, giaoDich));
        choKetQua();
        SwingUtilities.invokeAndWait(() -> {
            try {
                check(!coNhanTienMat(panel), "Không còn nhãn hoặc lựa chọn Tiền mặt trên màn báo cáo");
                check(((DefaultTableModel) doc("modelBaoCao")).getColumnCount() == 6, "Bỏ cột doanh thu trùng lặp");
                check(((JComboBox<?>) doc("cmbHinhThuc")).getItemAt(1).equals("Thu tiền"), "Phân biệt Thu tiền và Miễn thu");
                check(((JComboBox<?>) doc("cmbKy")).getSelectedIndex() == 2
                        && doc("tuNgay").equals(LocalDate.now().withDayOfMonth(1)), "Mặc định mở Tháng này");
                check(!((JPanel) doc("pnlNgayTuyChon")).isVisible(), "Kỳ nhanh không hiện hai ô ngày");
                check(!coNutThongKe(panel), "Bỏ nút Thống kê trùng thao tác tự cập nhật");
                luuAnh("mac-dinh", 1000, 650);
                ((JComboBox<?>) doc("cmbKy")).setSelectedIndex(5);
                check(((JPanel) doc("pnlNgayTuyChon")).isVisible(), "Chỉ hiện ô ngày khi chọn Tùy chọn");
                ((JTextField) doc("txtTuNgay")).setText("01/12/2026");
                ((JTextField) doc("txtDenNgay")).setText("28/02/2027");
            } catch (Exception ex) { throw new AssertionError(ex); }
        });
        Thread.sleep(650);
        choKetQua();
        SwingUtilities.invokeAndWait(() -> {
            try {
                check(((JLabel) doc("lblPhamVi")).getText().contains("theo tháng"), "Phạm vi một dòng, tự nhóm tháng cho kỳ dài");
                check(((JTextArea) doc("txtKetLuan")).getText().contains("50,0%"), "Kết luận tính từ kết quả đang hiển thị");
                Method noiDung = panel.getClass().getDeclaredMethod("taoNoiDungBaoCao", BaoCaoLuu.class);
                noiDung.setAccessible(true);
                String snapshot = ThongKeDoanhThuUtil.taoSnapshot(DAU, LocalDate.of(2027, 1, 31), KPI, DU_LIEU, true);
                BaoCaoLuu bc = new BaoCaoLuu("BC-TEST", "Báo cáo kiểm thử", DAU, LocalDate.of(2027, 1, 31),
                        600_000, 600_000, 3, 2, snapshot, new NhanVien("NV001", "Quản lý"), LocalDateTime.now());
                String noiDungMoLai = (String) noiDung.invoke(panel, bc);
                check(noiDungMoLai.contains("TIÊU CHÍ") && noiDungMoLai.contains("KẾT LUẬN")
                        && noiDungMoLai.contains("theo tháng") && !noiDungMoLai.contains("Tiền mặt"),
                        "Mở snapshot giữ tiêu chí, kết luận và không lặp phương thức");
                bc.setDuLieuChiTiet("NGAY|TIEN_MAT\n2026-12-01|600000");
                check(((String) noiDung.invoke(panel, bc)).contains("Bản chụp cũ"), "Báo cáo cũ được mở có chú thích, không bịa tiêu chí");
                panel.setSize(1200, 850);
                boTri(panel);
                BufferedImage anh = new BufferedImage(1200, 850, BufferedImage.TYPE_INT_RGB);
                java.awt.Graphics2D g = anh.createGraphics();
                panel.printAll(g);
                g.dispose();
                javax.imageio.ImageIO.write(anh, "png", new java.io.File("/tmp/garage-report-preview.png"));
                check(((JButton) doc("btnLuuBaoCao")).getWidth() > 0, "Bố cục gọn render thành công");
                ((JComboBox<?>) doc("cmbKy")).setSelectedIndex(0);
            } catch (Exception ex) { throw new AssertionError(ex); }
        });
        choKetQua();
        check(soLanTai.get() >= 3, "Chọn kỳ tự tải lại kết quả");
        SwingUtilities.invokeAndWait(() -> {
            try {
                check(!((JPanel) doc("pnlNgayTuyChon")).isVisible(), "Chuyển lại kỳ nhanh ẩn ô ngày");
                check(!((JPanel) doc("pnlBieuDo")).isVisible(), "Hôm nay hiện chi tiết thay biểu đồ một cột");
                check(((JLabel) doc("lblTrongNgay")).getText().contains("Chưa có"), "Chi tiết ngày rỗng có thông báo");
                luuAnh("hom-nay", 1000, 650);
                ((JComboBox<?>) doc("cmbKy")).setSelectedIndex(3);
                LocalDate nay = LocalDate.now();
                check(doc("tuNgay").equals(LocalDate.of(nay.getYear(), ((nay.getMonthValue() - 1) / 3) * 3 + 1, 1)),
                        "Quý này bắt đầu đúng quý hiện tại");
            } catch (Exception ex) { throw new AssertionError(ex); }
        });
        choKetQua();
        SwingUtilities.invokeAndWait(() -> {
            try {
                check(((JLabel) doc("lblPhamVi")).getText().contains("theo tháng"), "Quý tự nhóm tháng");
                ((JComboBox<?>) doc("cmbKy")).setSelectedIndex(4);
                check(doc("tuNgay").equals(LocalDate.now().withDayOfYear(1)), "Năm nay bắt đầu ngày 1/1");
                ((JComboBox<?>) doc("cmbKy")).setSelectedIndex(5);
            } catch (Exception ex) { throw new AssertionError(ex); }
        });
        coGiaoDichNgay = true;
        SwingUtilities.invokeAndWait(() -> {
            try { ((JComboBox<?>) doc("cmbKy")).setSelectedIndex(0); }
            catch (Exception ex) { throw new AssertionError(ex); }
        });
        choKetQua();
        SwingUtilities.invokeAndWait(() -> {
            try {
                check(((DefaultTableModel) doc("modelTrongNgay")).getRowCount() == 1,
                        "Tổng quan hôm nay hiển thị giao dịch thực thay một cột");
                Method tai = panel.getClass().getDeclaredMethod("taiTongQuan", int.class);
                tai.setAccessible(true);
                tai.invoke(panel, 2);
            } catch (Exception ex) { throw new AssertionError(ex); }
        });
        choKetQua();
        SwingUtilities.invokeAndWait(() -> {
            try {
                ui.component.PhanTrangPanel phanTrang = (ui.component.PhanTrangPanel) doc("phanTrangTrongNgay");
                check(phanTrang.getTrangHienTai() == 2, "Chi tiết hôm nay có phân trang");
                luuAnh("giao-dich-ngay", 1200, 750);
            } catch (Exception ex) { throw new AssertionError(ex); }
        });
        SwingUtilities.invokeAndWait(() -> {
            try {
                ((JComboBox<?>) doc("cmbKy")).setSelectedIndex(5);
                ((JTextField) doc("txtTuNgay")).setText("31/02/2026");
                ((JTextField) doc("txtTuNgay")).postActionEvent();
                check(!((JButton) doc("btnLuuBaoCao")).isEnabled(), "Ngày sai không được lưu báo cáo");
                check(((JTextArea) doc("txtKetLuan")).getText().contains("chưa hợp lệ"), "Ngày sai không giữ kết luận của kỳ trước");
            } catch (Exception ex) { throw new AssertionError(ex); }
        });
        kiemTraKetQuaCu(giaoDich);
    }

    private static void kiemTraKetQuaCu(ThanhToanDAO giaoDich) throws Exception {
        java.util.concurrent.CountDownLatch batDau = new java.util.concurrent.CountDownLatch(1);
        java.util.concurrent.CountDownLatch choPhep = new java.util.concurrent.CountDownLatch(1);
        java.util.concurrent.CountDownLatch ketThuc = new java.util.concurrent.CountDownLatch(1);
        // Ngày 7 hằng tháng: đầu tháng trùng now-6; chỉ làm chậm yêu cầu sau bước khởi tạo.
        java.util.concurrent.atomic.AtomicBoolean daBatMoPhong = new java.util.concurrent.atomic.AtomicBoolean();
        java.util.concurrent.atomic.AtomicBoolean daNhanYeuCauCham = new java.util.concurrent.atomic.AtomicBoolean();
        BaoCaoDAO daoCham = new BaoCaoDAO() {
            @Override public KpiDoanhThu layKpi(LocalDate tu, LocalDate den) {
                if (daBatMoPhong.get() && tu.equals(LocalDate.now().minusDays(6))
                        && daNhanYeuCauCham.compareAndSet(false, true)) {
                    batDau.countDown();
                    try {
                        if (!choPhep.await(5, java.util.concurrent.TimeUnit.SECONDS)) throw new AssertionError("Chờ quá lâu");
                    } catch (InterruptedException ex) { throw new AssertionError(ex); }
                    return new KpiDoanhThu(999, 999, 1, 0);
                }
                return new KpiDoanhThu(100, 100, 1, 0);
            }
            @Override public List<DoanhThuNgay> layDoanhThuTheoNgay(LocalDate tu, LocalDate den) {
                if (daBatMoPhong.get() && choPhep.getCount() == 0
                        && tu.equals(LocalDate.now().minusDays(6))) ketThuc.countDown();
                return List.of(new DoanhThuNgay(den, 100));
            }
            @Override public TrangBaoCao layTrangBaoCaoDaLuu(String tuKhoa, int trang) {
                return new TrangBaoCao(1, 0, List.of());
            }
        };
        SwingUtilities.invokeAndWait(() -> panel = new BaoCaoThongKePanel(daoCham, giaoDich));
        choKetQua();
        daBatMoPhong.set(true);
        SwingUtilities.invokeAndWait(() -> {
            try { ((JComboBox<?>) doc("cmbKy")).setSelectedIndex(1); }
            catch (Exception ex) { throw new AssertionError(ex); }
        });
        check(batDau.await(5, java.util.concurrent.TimeUnit.SECONDS), "Mô phỏng yêu cầu kỳ cũ đang tải chậm");
        SwingUtilities.invokeAndWait(() -> {
            try { ((JComboBox<?>) doc("cmbKy")).setSelectedIndex(0); }
            catch (Exception ex) { throw new AssertionError(ex); }
        });
        choKetQua();
        choPhep.countDown();
        check(ketThuc.await(5, java.util.concurrent.TimeUnit.SECONDS), "Yêu cầu kỳ cũ hoàn thành sau kỳ mới");
        Thread.sleep(100);
        SwingUtilities.invokeAndWait(() -> {
            try {
                check(((JLabel) doc("lblTongDoanhThu")).getText().equals("100 đ"),
                        "Kết quả chậm của kỳ cũ không ghi đè kỳ đang chọn");
            } catch (Exception ex) { throw new AssertionError(ex); }
        });
    }

    private static void choKetQua() throws Exception {
        for (int i = 0; i < 100; i++) {
            boolean[] xong = {false};
            SwingUtilities.invokeAndWait(() -> {
                try { xong[0] = ((JButton) doc("btnLuuBaoCao")).isEnabled(); }
                catch (Exception ex) { throw new AssertionError(ex); }
            });
            if (xong[0]) return;
            Thread.sleep(50);
        }
        throw new AssertionError("Hết thời gian chờ kết quả");
    }

    private static Object doc(String ten) throws Exception {
        Field f = panel.getClass().getDeclaredField(ten);
        f.setAccessible(true);
        return f.get(panel);
    }

    private static boolean coNhanTienMat(Container root) {
        for (Component c : root.getComponents()) {
            if (c instanceof JLabel lbl && lbl.getText().toLowerCase().contains("tiền mặt")) return true;
            if (c instanceof JComboBox<?> cmb) {
                for (int i = 0; i < cmb.getItemCount(); i++) {
                    if (cmb.getItemAt(i).toString().toLowerCase().contains("tiền mặt")) return true;
                }
            }
            if (c instanceof Container con && coNhanTienMat(con)) return true;
        }
        return false;
    }

    private static boolean coNutThongKe(Container root) {
        for (Component c : root.getComponents()) {
            if (c instanceof JButton nut && nut.getText() != null && nut.getText().equals("Thống kê")) return true;
            if (c instanceof Container con && coNutThongKe(con)) return true;
        }
        return false;
    }

    private static void boTri(Container root) {
        root.doLayout();
        for (Component c : root.getComponents()) if (c instanceof Container con) boTri(con);
    }

    private static void luuAnh(String ten, int rong, int cao) throws Exception {
        panel.setSize(rong, cao);
        boTri(panel);
        BufferedImage anh = new BufferedImage(rong, cao, BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = anh.createGraphics();
        panel.printAll(g);
        g.dispose();
        javax.imageio.ImageIO.write(anh, "png", new java.io.File("/tmp/garage-report-" + ten + ".png"));
        check(((JTextArea) doc("txtKetLuan")).getHeight() > 0 && ((JPanel) doc("pnlKetQua")).getHeight() > 150,
                "Bố cục " + rong + "x" + cao + " hiển thị kết quả và nhận xét: " + ten);
    }

    private static void check(boolean dung, String ten) {
        if (!dung) throw new AssertionError(ten);
        System.out.println("PASS: " + ten);
    }
}