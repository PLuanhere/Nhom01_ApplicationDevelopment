package entity;

/** Tiền VND nguyên; VAT lưu phần trăm x 1000 (8.25% = 8250), không nhân tiền bằng số thực. */
public final class TinhTienVAT {
    public static final long HE_SO_THUE_SUAT = 1000;
    public static final long MAU_SO_VAT = 100000;
    public static final long SO_LUONG_TOI_DA_PHAN_TRAM = 9999999999L;

    private TinhTienVAT() {
    }

    /** Giữ hợp đồng tối đa hai số lẻ phần trăm: giá trị lưu phải chia hết cho 10. */
    public static long kiemTraThueSuat(long thueSuatVAT) {
        if (thueSuatVAT < 0 || thueSuatVAT > MAU_SO_VAT || thueSuatVAT % 10 != 0) {
            throw new IllegalArgumentException("Thuế suất VAT phải từ 0 đến 100%, tối đa 2 số lẻ.");
        }
        return thueSuatVAT;
    }

    /** Đọc chuỗi phần trăm, không qua double và không âm thầm làm tròn đầu vào. */
    public static long docThueSuat(String giaTri) {
        String raw = giaTri == null ? "" : giaTri.trim().replace(',', '.');
        if (!raw.matches("[0-9]{1,3}(\\.[0-9]{1,2})?")) {
            throw new IllegalArgumentException("VAT (%) bắt buộc từ 0 đến 100, tối đa 2 số lẻ.");
        }
        String[] phan = raw.split("\\.");
        long le = phan.length == 1 ? 0 : Long.parseLong((phan[1] + "00").substring(0, 2)) * 10;
        return kiemTraThueSuat(Long.parseLong(phan[0]) * HE_SO_THUE_SUAT + le);
    }

    /** Chuỗi phần trăm để UI thêm ký hiệu %, ví dụ 8250 -> "8.25". */
    public static String dinhDangThueSuat(long thueSuatVAT) {
        kiemTraThueSuat(thueSuatVAT);
        return dinhDangPhanTram(thueSuatVAT / 10);
    }

    /**
     * Cầu nối quantity double cũ sang đơn vị 1/100 chính xác. Chỉ dung sai vài ULP
     * khi chuyển biểu diễn nhị phân (ví dụ 0.1 + 0.2), không làm tròn số lẻ nghiệp vụ.
     */
    public static long soLuongPhanTram(double soLuong) {
        if (!Double.isFinite(soLuong) || soLuong < 0 || soLuong > 99999999.99) {
            throw new IllegalArgumentException("Số lượng phải từ 0 đến 99.999.999,99, tối đa 2 số lẻ.");
        }
        double daNhan = soLuong * 100;
        long nguyen = Math.round(daNhan);
        if (Math.abs(daNhan - nguyen) > 2 * Math.ulp(daNhan)
                || nguyen > SO_LUONG_TOI_DA_PHAN_TRAM || (soLuong > 0 && nguyen == 0)) {
            throw new IllegalArgumentException("Số lượng chỉ được có tối đa 2 số lẻ.");
        }
        return nguyen;
    }

    public static double congSoLuong(double a, double b) {
        long tong = Math.addExact(soLuongPhanTram(a), soLuongPhanTram(b));
        if (tong > SO_LUONG_TOI_DA_PHAN_TRAM) {
            throw new IllegalArgumentException("Tổng số lượng vượt 99.999.999,99.");
        }
        return tong / 100.0;
    }

    public static String dinhDangSoLuong(double soLuong) {
        return dinhDangPhanTram(soLuongPhanTram(soLuong));
    }

    private static String dinhDangPhanTram(long giaTri) {
        long le = giaTri % 100;
        if (le == 0) return Long.toString(giaTri / 100);
        return giaTri / 100 + "." + (le < 10 ? "0" : "")
                + (le % 10 == 0 ? Long.toString(le / 10) : Long.toString(le));
    }

    public static long tienTruocThue(double soLuong, long donGia) {
        long luong = soLuongPhanTram(soLuong);
        if (luong <= 0 || donGia < 0) {
            throw new IllegalArgumentException("Số lượng phải hữu hạn, lớn hơn 0; đơn giá không âm.");
        }
        return nhanChiaLamTron(luong, donGia, 100);
    }

    /** VAT tính trên tiền trước thuế đã làm tròn của dòng, không trên tổng chứng từ. */
    public static long tienVAT(double soLuong, long donGia, long thueSuatVAT) {
        kiemTraThueSuat(thueSuatVAT);
        return nhanChiaLamTron(tienTruocThue(soLuong, donGia), thueSuatVAT, MAU_SO_VAT);
    }

    public static long tongTien(double soLuong, long donGia, long thueSuatVAT) {
        return Math.addExact(tienTruocThue(soLuong, donGia), tienVAT(soLuong, donGia, thueSuatVAT));
    }

    /** a*b/d HALF_UP cho số không âm, tránh tích a*b tràn dù kết quả còn vừa long. */
    private static long nhanChiaLamTron(long a, long b, long d) {
        long phanNguyen = Math.addExact(Math.multiplyExact(a / d, b),
                Math.multiplyExact(a % d, b / d));
        long phanDu = (a % d) * (b % d); // d chỉ là 100 hoặc 100000: tích < 10^10.
        return Math.addExact(phanNguyen, (phanDu + d / 2) / d);
    }
}