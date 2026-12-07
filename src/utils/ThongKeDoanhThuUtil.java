package utils;

import dao.BaoCaoDAO.DoanhThuNgay;
import dao.BaoCaoDAO.KpiDoanhThu;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/** Tổng hợp và diễn giải cùng một bộ số liệu cho màn hình và bản chụp báo cáo. */
public final class ThongKeDoanhThuUtil {
    public static final String DAU_SNAPSHOT = "BAO_CAO_DOANH_THU_V2\n";

    private ThongKeDoanhThuUtil() {
    }

    /** Quý/năm xem theo tháng; khoảng tùy chọn tối đa 62 ngày xem theo ngày. */
    public static boolean nenNhomTheoThang(int ky, LocalDate tu, LocalDate den) {
        return ky == 3 || ky == 4 || ChronoUnit.DAYS.between(tu, den) >= 62;
    }

    /** Điền cả kỳ không phát sinh để trục thời gian không bỏ mất ngày/tháng trống. */
    public static List<DoanhThuNgay> tongHopTrongKhoang(List<DoanhThuNgay> theoNgay,
            LocalDate tu, LocalDate den, boolean theoThang) {
        Map<LocalDate, Long> cacKy = new TreeMap<>();
        LocalDate kyCuoi = theoThang ? den.withDayOfMonth(1) : den;
        for (LocalDate ky = theoThang ? tu.withDayOfMonth(1) : tu;
                !ky.isAfter(kyCuoi); ky = theoThang ? ky.plusMonths(1) : ky.plusDays(1)) {
            cacKy.put(ky, 0L);
        }
        for (DoanhThuNgay dong : theoNgay) {
            if (dong.ngay().isBefore(tu) || dong.ngay().isAfter(den))
                continue;
            LocalDate ky = theoThang ? dong.ngay().withDayOfMonth(1) : dong.ngay();
            cacKy.merge(ky, dong.tienMat(), Math::addExact);
        }
        List<DoanhThuNgay> ketQua = new ArrayList<>();
        cacKy.forEach((ky, tong) -> ketQua.add(new DoanhThuNgay(ky, tong)));
        return List.copyOf(ketQua);
    }

    public static List<DoanhThuNgay> tongHop(List<DoanhThuNgay> theoNgay, boolean theoThang) {
        Map<LocalDate, Long> tongTheoKy = new TreeMap<>();
        for (DoanhThuNgay dong : theoNgay) {
            LocalDate ky = theoThang ? dong.ngay().withDayOfMonth(1) : dong.ngay();
            tongTheoKy.merge(ky, dong.tienMat(), Math::addExact);
        }
        List<DoanhThuNgay> ketQua = new ArrayList<>();
        tongTheoKy.forEach((ky, tong) -> ketQua.add(new DoanhThuNgay(ky, tong)));
        return List.copyOf(ketQua);
    }

    public static String taoTieuChi(LocalDate tu, LocalDate den, boolean theoThang) {
        if (tu.equals(den)) {
            return "Doanh thu ngày " + DinhDangUtil.dinhDangNgay(tu)
                    + ". Xem chi tiết giao dịch thu tiền thành công; không cộng miễn thu.";
        }
        return "Doanh thu theo " + (theoThang ? "tháng" : "ngày") + " · "
                + DinhDangUtil.dinhDangNgay(tu) + " – " + DinhDangUtil.dinhDangNgay(den)
                + ". Chỉ tính giao dịch thu tiền thành công; không cộng miễn thu."
                + (theoThang ? " Các tháng chỉ tính trong khoảng ngày đã chọn." : "");
    }

    public static String taoKetLuan(KpiDoanhThu kpi, List<DoanhThuNgay> daTongHop, boolean theoThang) {
        if (kpi.tongDoanhThu() == 0) {
            return "Không phát sinh doanh thu trong kỳ đã chọn. Số xe đã bàn giao trong kỳ: "
                    + kpi.soXeHoanThanh() + ".";
        }
        String ketLuan = "Trong kỳ, tổng doanh thu đạt " + DinhDangUtil.dinhDangTien(kpi.tongDoanhThu())
                + " từ " + kpi.soHoaDon() + " hóa đơn đã thu. Có " + kpi.soXeHoanThanh()
                + " xe đã bàn giao trong kỳ.";
        long lonNhat = 0;
        int soKyPhatSinh = 0;
        for (DoanhThuNgay dong : daTongHop) {
            lonNhat = Math.max(lonNhat, dong.tienMat());
            if (dong.tienMat() > 0)
                soKyPhatSinh++;
        }
        if (soKyPhatSinh == 1) {
            return ketLuan + " Chỉ có một " + (theoThang ? "tháng" : "ngày")
                    + " phát sinh doanh thu, chưa đủ để nhận xét xu hướng.";
        }
        if (lonNhat > 0) {
            List<String> cacKy = new ArrayList<>();
            DateTimeFormatter dinhDang = DateTimeFormatter.ofPattern(theoThang ? "MM/uuuu" : "dd/MM/uuuu");
            for (DoanhThuNgay dong : daTongHop) {
                if (dong.tienMat() == lonNhat)
                    cacKy.add(dong.ngay().format(dinhDang));
            }
            ketLuan += " " + (theoThang ? "Tháng " : "Ngày ") + String.join(", ", cacKy)
                    + (cacKy.size() > 1 ? " cùng có" : " có") + " doanh thu cao nhất: "
                    + DinhDangUtil.dinhDangTien(lonNhat) + (cacKy.size() > 1 ? " mỗi kỳ (" : " (")
                    + String.format(Locale.forLanguageTag("vi-VN"), "%.1f", lonNhat * 100.0 / kpi.tongDoanhThu())
                    + "% tổng doanh thu" + (cacKy.size() > 1 ? " mỗi kỳ)." : ").");
        }
        return ketLuan;
    }

    public static String taoSnapshot(LocalDate tu, LocalDate den, KpiDoanhThu kpi,
            List<DoanhThuNgay> theoNgay, boolean theoThang) {
        List<DoanhThuNgay> cacKy = tongHopTrongKhoang(theoNgay, tu, den, theoThang);
        StringBuilder noiDung = new StringBuilder(DAU_SNAPSHOT)
                .append("TIÊU CHÍ THỐNG KÊ\n").append(taoTieuChi(tu, den, theoThang))
                .append("\n\nKẾT LUẬN\n").append(taoKetLuan(kpi, cacKy, theoThang))
                .append("\n\nDỮ LIỆU BIỂU ĐỒ\n").append(theoThang ? "THÁNG" : "NGÀY")
                .append(" | DOANH THU\n");
        DateTimeFormatter dinhDang = DateTimeFormatter.ofPattern(theoThang ? "MM/uuuu" : "dd/MM/uuuu");
        for (DoanhThuNgay dong : cacKy) {
            noiDung.append(dong.ngay().format(dinhDang)).append(" | ")
                    .append(DinhDangUtil.dinhDangTien(dong.tienMat())).append('\n');
        }
        return noiDung.toString();
    }
}