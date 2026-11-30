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
        if (soLuong == Math.floor(soLuong)) {
            return String.valueOf((long) soLuong);
        }
        return String.format(Locale.US, "%.2f", soLuong).replace('.', ',');
    }

    public static String dinhDangNgay(LocalDate ngay) {
        return ngay == null ? "" : ngay.format(DINH_DANG_NGAY);
    }

    public static String dinhDangNgayGio(LocalDateTime thoiDiem) {
        return thoiDiem == null ? "" : thoiDiem.format(DINH_DANG_NGAY_GIO);
    }
}
