package ui.dialog.letan;

import dao.HoaDonDAO.HoaDonTomTat;
import entity.ThongTinGarage;
import java.awt.Window;
import java.awt.print.PrinterJob;
import java.util.function.Supplier;
import javax.print.PrintService;
import ui.component.InChungTuDialog;
import utils.BanInHoaDon;

/** Cung cấp layout hóa đơn A4; toàn bộ thao tác in thuộc component chung. */
public class InHoaDonDialog extends InChungTuDialog {
    private static final long serialVersionUID = 1L;

    public InHoaDonDialog(Window cha, HoaDonTomTat hoaDon, ThongTinGarage garage) {
        this(cha, hoaDon, garage, PrinterJob::getPrinterJob, PrinterJob::lookupPrintServices);
    }

    protected InHoaDonDialog(Window cha, HoaDonTomTat hoaDon, ThongTinGarage garage,
            Supplier<PrinterJob> taoTacVu, Supplier<PrintService[]> timMayIn) {
        super(cha, "hóa đơn", hoaDon.maHoaDon(), "Hoa don " + hoaDon.maHoaDon(),
                new BanInHoaDon(hoaDon, garage, false),
                taoTacVu, timMayIn);
    }
}