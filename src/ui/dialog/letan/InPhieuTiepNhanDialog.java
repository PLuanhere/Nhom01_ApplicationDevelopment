package ui.dialog.letan;

import dao.HoaDonDAO;
import dao.HoSoLeTanDAO;
import entity.HoSoLeTan;
import entity.ThongTinGarage;
import java.awt.Component;
import java.awt.Window;
import java.awt.print.PrinterJob;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import javax.print.PrintService;
import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import ui.component.InChungTuDialog;
import utils.BanInPhieuTiepNhan;
import utils.MauPhieuTiepNhan;

/** Phiếu chỉ in A4 với layout riêng; preview/options/in dùng InChungTuDialog. */
public class InPhieuTiepNhanDialog extends InChungTuDialog {
    private static final long serialVersionUID = 1L;

    public InPhieuTiepNhanDialog(Window cha, HoSoLeTan hoSo, ThongTinGarage garage) {
        this(cha, hoSo, garage, PrinterJob::getPrinterJob, PrinterJob::lookupPrintServices);
    }

    protected InPhieuTiepNhanDialog(Window cha, HoSoLeTan hoSo, ThongTinGarage garage,
            Supplier<PrinterJob> taoTacVu, Supplier<PrintService[]> timMayIn) {
        super(cha, "phiếu tiếp nhận", hoSo.getPhieu().getMaPhieu(),
                "Phieu tiep nhan " + hoSo.getPhieu().getMaPhieu(),
                new BanInPhieuTiepNhan(MauPhieuTiepNhan.taoNoiDung(hoSo, garage)),
                taoTacVu, timMayIn);
    }

    /** Tải lại dữ liệu thật rồi mở thẳng dialog, không điều hướng sang màn hình khác. */
    public static void mo(Component cha, String maPhieu, JButton btnMo) {
        mo(cha, btnMo, () -> new HoSoLeTanDAO().timTheoMa(maPhieu),
                () -> new HoaDonDAO().layThongTinGarage(),
                (hoSo, garage) -> {
                    Window chuSoHuu = cha instanceof Window window ? window : SwingUtilities.getWindowAncestor(cha);
                    new InPhieuTiepNhanDialog(chuSoHuu, hoSo, garage).setVisible(true);
                });
    }

    /** Điểm tiêm dữ liệu để test luồng mở không cần DB hay máy in thật. */
    protected static void mo(Component cha, JButton btnMo, Callable<HoSoLeTan> taiHoSo,
            Callable<ThongTinGarage> taiGarage, BiConsumer<HoSoLeTan, ThongTinGarage> moDialog) {
        if (!btnMo.isEnabled()) return;
        btnMo.setEnabled(false);
        new SwingWorker<DuLieuPhieu, Void>() {
            @Override protected DuLieuPhieu doInBackground() throws Exception {
                HoSoLeTan hoSo = taiHoSo.call();
                if (hoSo == null) throw new IllegalArgumentException("Hồ sơ không còn tồn tại.");
                if ("DA_HUY".equals(hoSo.getTrangThai())) {
                    throw new IllegalArgumentException("Không in phiếu nhận xe cho hồ sơ đã hủy.");
                }
                return new DuLieuPhieu(hoSo, taiGarage.call());
            }

            @Override protected void done() {
                try {
                    DuLieuPhieu duLieu = get();
                    if (cha != null && !cha.isDisplayable()) return;
                    moDialog.accept(duLieu.hoSo, duLieu.garage);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException | RuntimeException ex) {
                    Throwable loi = ex.getCause() == null ? ex : ex.getCause();
                    JOptionPane.showMessageDialog(cha, "Không mở được phiếu tiếp nhận: " + loi.getMessage(),
                            "Phiếu tiếp nhận", JOptionPane.ERROR_MESSAGE);
                } finally { btnMo.setEnabled(true); }
            }
        }.execute();
    }

    private record DuLieuPhieu(HoSoLeTan hoSo, ThongTinGarage garage) { }
}