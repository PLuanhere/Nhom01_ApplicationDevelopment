package utils;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Dinh dang tien te VND (long), so luong vat tu le (double) va ngay gio thong nhat.
 */
public class DinhDangUtil {

    private static final DateTimeFormatter DINH_DANG_NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DINH_DANG_NGAY_GIO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private DinhDangUtil() {
    }

    public static String dinhDangTien(long soTien) {
        DecimalFormatSymbols kyHieu = new DecimalFormatSymbols(Locale.forLanguageTag("vi-VN"));
        kyHieu.setGroupingSeparator('.');
        DecimalFormat df = new DecimalFormat("#,##0", kyHieu);
        return df.format(soTien) + " đ";
    }

    public static String dinhDangSoLuong(double soLuong) {
        // Chỉ định dạng hiển thị, không validate lại hiệu số tồn kho có sai số nhị phân.
        DecimalFormatSymbols kyHieu = new DecimalFormatSymbols(Locale.forLanguageTag("vi-VN"));
        kyHieu.setDecimalSeparator(',');
        return new DecimalFormat("0.##", kyHieu).format(soLuong);
    }

    /** Tiền VND nguyên: chữ số liền hoặc nhóm ba chữ số, không nhận số thập phân. */
    public static long docTien(String giaTri) {
        String raw = giaTri == null ? "" : giaTri.trim();
        if (!raw.matches("[0-9]+|[0-9]{1,3}(\\.[0-9]{3})+|[0-9]{1,3}(,[0-9]{3})+|[0-9]{1,3}( [0-9]{3})+")) {
            throw new NumberFormatException("Tiền phải là số nguyên không âm; dấu phân nhóm phải đủ 3 chữ số.");
        }
        return Long.parseLong(raw.replace(".", "").replace(",", "").replace(" ", ""));
    }

    public static String dinhDangNgay(LocalDate ngay) {
        return ngay == null ? "" : ngay.format(DINH_DANG_NGAY);
    }

    public static String dinhDangNgayGio(LocalDateTime thoiDiem) {
        return thoiDiem == null ? "" : thoiDiem.format(DINH_DANG_NGAY_GIO);
    }
}
