import entity.BaoGia;
import entity.ChiTietBaoGia;
import entity.ChiTietHoaDon;
import entity.DichVu;
import entity.DuLieuChiTietHoaDon;
import entity.HoaDon;
import entity.KhachHang;
import entity.LoaiDongHoaDon;
import entity.LoaiHoaDon;
import entity.NhanVien;
import entity.PhieuSuaChua;
import entity.PhuTung;
import entity.TinhTienVAT;
import entity.TrangThaiHoaDon;
import entity.Xe;
import java.time.LocalDateTime;
import java.util.List;

/** Entity-only VAT contract; no SQL Server, Swing or third-party dependencies. */
public class VatEntitySmoke {
    private static int assertions;
    private static final long TAM = 8000L;
    private static final long MUOI = 10000L;

    public static void main(String[] args) {
        kiemTraLamTron();
        kiemTraBaoGiaVaSnapshot();
        kiemTraHoaDonVaBanSao();
        kiemTraTuongThichCu();
        kiemTraDauVaoSai();
        kiemTraTranSo();
        kiemTraKhopKieuSQL();
        System.out.println("VatEntitySmoke PASS: " + assertions + " assertions");
    }

    private static void kiemTraLamTron() {
        bang(3, TinhTienVAT.tienTruocThue(0.5, 5), "HALF_UP base 2.5");
        bang(0, TinhTienVAT.tienVAT(0.5, 5, MUOI), "VAT uses rounded base 3");
        bang(1, TinhTienVAT.tienVAT(0.5, 5, 18000L), "Round base before VAT: 3 * 18%");
        bang(6, TinhTienVAT.tongTien(0.5, 5, 100000L), "Inclusive = rounded base + rounded tax");
        bang(1, TinhTienVAT.tienVAT(1, 5, MUOI), "HALF_UP VAT 0.5");
        bang(123, TinhTienVAT.tienTruocThue(1.23, 100), "Fractional liters");
        bang(10, TinhTienVAT.tienVAT(1.23, 100, TAM), "8% fractional liters");
        bang(133, TinhTienVAT.tongTien(1.23, 100, TAM), "Inclusive fractional liters");
        bang(8, TinhTienVAT.tienVAT(1, 100, 7500L), "Fractional percent");
        bang(9007199254740993L, TinhTienVAT.tienTruocThue(1, 9007199254740993L), "Preserve long beyond double precision");
        bang(Long.MAX_VALUE, TinhTienVAT.tongTien(1, Long.MAX_VALUE, 0L), "Exact long boundary");
        bang(0, TinhTienVAT.tongTien(1, 0, MUOI), "Zero-price line");
    }

    private static void kiemTraBaoGiaVaSnapshot() {
        DichVu dichVu = dichVu(TAM);
        PhuTung phuTung = phuTung(MUOI);
        BaoGia baoGia = new BaoGia();
        bang(0, baoGia.getTongTien(), "Empty quote");
        ChiTietBaoGia cong = new ChiTietBaoGia("BG1", baoGia, dichVu, null, "Công", "lần",
                1, 100, true, dichVu.getThueSuatVAT());
        ChiTietBaoGia vatTu = new ChiTietBaoGia("BG2", baoGia, dichVu, phuTung, "Dầu", "lít",
                1.25, 100, false, phuTung.getThueSuatVAT());
        ChiTietBaoGia khongThue = new ChiTietBaoGia("BG3", baoGia, dichVu, null, "Khác", "lần",
                1, 50, true, 0L);
        baoGia.themChiTiet(cong);
        baoGia.themChiTiet(vatTu);
        baoGia.themChiTiet(khongThue);
        bang(275, baoGia.getTongTienTruocThue(), "Mixed-rate quote base");
        bang(21, baoGia.getTongTienVAT(), "Mixed-rate quote VAT 8 + 13");
        bang(296, baoGia.getTongTien(), "Mixed-rate inclusive quote");
        bang(150, baoGia.getTongTienTruocThueDaChon(), "Partial-selection base");
        bang(8, baoGia.getTongTienVATDaChon(), "Partial-selection VAT");
        bang(158, baoGia.getTongDaChon(), "Partial-selection inclusive");
        HoaDon snapshot = lap(List.of(dong("SN1", cong.getSoLuong(), cong.getDonGia(), cong.getThueSuatVAT()),
                dong("SN2", vatTu.getSoLuong(), vatTu.getDonGia(), vatTu.getThueSuatVAT())));
        dichVu.setThueSuatVAT(MUOI);
        dichVu.setDonGia(999);
        dichVu.setTenDichVu("Tên mới");
        phuTung.setThueSuatVAT(0L);
        phuTung.setGiaBan(999);
        phuTung.setTenPhuTung("Dầu mới");
        bang(8, cong.getTienVAT(), "Service VAT snapshot unchanged");
        bang(13, vatTu.getTienVAT(), "Part VAT snapshot unchanged");
        dung(cong.getThueSuatVAT() == TAM, "Service rate snapshot");
        dung(vatTu.getThueSuatVAT() == MUOI, "Part rate snapshot");
        dung("Công".equals(cong.getTenHangMuc()), "Name snapshot");
        bang(296, baoGia.getTongTien(), "Catalog edits do not alter snapshot totals");
        bang(246, snapshot.getTongTien(), "Catalog edits do not alter invoice snapshot");
        bang(21, snapshot.getTongTienVAT(), "Invoice keeps historical mixed VAT");
        vatTu.setDaChon(true);
        bang(296, baoGia.getTongDaChon(), "Selecting final line");
        cong.setDaChon(false); vatTu.setDaChon(false); khongThue.setDaChon(false);
        bang(0, baoGia.getTongDaChon(), "No selected lines");
        bang(0, baoGia.getTongTienVATDaChon(), "No selected tax");
        BaoGia lamTronTungDong = new BaoGia();
        for (int i = 0; i < 2; i++) {
            lamTronTungDong.themChiTiet(new ChiTietBaoGia("R" + i, null, dichVu, null,
                    "Dòng", "lần", 1, 5, true, MUOI));
        }
        bang(2, lamTronTungDong.getTongTienVAT(), "Sum line rounding, not document VAT");
    }

    private static void kiemTraHoaDonVaBanSao() {
        DuLieuChiTietHoaDon cong = dong("CT1", 1, 100, TAM);
        DuLieuChiTietHoaDon dau = dong("CT2", 1.25, 100, MUOI);
        bang(125, dau.getTienTruocThue(), "Record base");
        bang(13, dau.getTienVAT(), "Record tax");
        bang(138, dau.getThanhTien(), "Record inclusive");
        HoaDon hoaDon = lap(List.of(cong, dau, dong("CT3", 1, 50, 0L)));
        bang(275, hoaDon.getTongTienTruocThue(), "Factory copies base");
        bang(21, hoaDon.getTongTienVAT(), "Factory copies VAT");
        bang(296, hoaDon.getTongTien(), "Factory inclusive");
        List<ChiTietHoaDon> banSao = hoaDon.getDanhSachChiTiet();
        dung(banSao.get(0).getHoaDon() == hoaDon, "Factory/copy parent identity");
        dung(banSao.get(0).getThueSuatVAT() == TAM, "Copy retains rate");
        bang(108, banSao.get(0).getThanhTien(), "Copy inclusive");
        banSao.get(0).setDonGia(9999);
        banSao.clear();
        bang(296, hoaDon.getTongTien(), "Returned detail mutations do not alter invoice");
        HoaDon saoChep = new HoaDon(hoaDon.getMaHoaDon(), hoaDon.getPhieuSuaChua(), null,
                hoaDon.getKhachHang(), hoaDon.getXe(), hoaDon.getLoaiHoaDon(), hoaDon.getTrangThai(),
                hoaDon.getNguoiLap(), hoaDon.getThoiDiemLap(), "", hoaDon.getDanhSachChiTiet());
        bang(21, saoChep.getTongTienVAT(), "Constructor copy retains VAT");
        dung(saoChep.getDanhSachChiTiet().get(0).getHoaDon() == saoChep, "Copy rebinds parent");
    }

    private static void kiemTraTuongThichCu() {
        DichVu dichVu = new DichVu("DV", "Dịch vụ", "Nhóm", null, "lần", 100, 30, "", true);
        PhuTung phuTung = new PhuTung("PT", "Dầu", "Vật tư", "", "lít", 50, 100, 5, 0, 0, "", true);
        dung(dichVu.getThueSuatVAT() == 0L, "Legacy catalog service ZERO");
        dung(phuTung.getThueSuatVAT() == 0L, "Legacy catalog part ZERO");
        dung(new DichVu().getThueSuatVAT() == 0L, "Default service ZERO");
        dung(new PhuTung().getThueSuatVAT() == 0L, "Default part ZERO");
        dichVu.setThueSuatVAT(MUOI);
        ChiTietBaoGia cu = new ChiTietBaoGia("C", null, dichVu, null, "Công", "lần", 1, 100, true);
        bang(0, cu.getTienVAT(), "Legacy quote must not infer catalog VAT");
        bang(100, cu.getThanhTien(), "Legacy quote unchanged");
        DuLieuChiTietHoaDon dongCu = new DuLieuChiTietHoaDon("CT", LoaiDongHoaDon.CONG_SUA_CHUA, "Công", "lần", 1, 100);
        dung(dongCu.thueSuatVAT() == 0L, "Legacy six-component constructor ZERO");
        HoaDon hoaDon = lap(List.of(dongCu));
        bang(100, hoaDon.getTongTien(), "Legacy invoice unchanged");
        bang(0, hoaDon.getTongTienVAT(), "Legacy factory ZERO");
        ChiTietHoaDon ctCu = new ChiTietHoaDon("CT-CU", hoaDon, LoaiDongHoaDon.CONG_SUA_CHUA, "Công", "lần", 1, 100);
        bang(0, ctCu.getTienVAT(), "Legacy invoice detail ZERO");
        dung(new ChiTietHoaDon().getThueSuatVAT() == 0L, "Default detail ZERO");
    }

    private static void kiemTraDauVaoSai() {
        long[] sai = { -10L, 100010L, 8001L, Long.MAX_VALUE, Long.MIN_VALUE };
        HoaDon hoaDon = lap(List.of(dong("C", 1, 1, 0L)));
        for (long rate : sai) {
            nem(IllegalArgumentException.class, () -> TinhTienVAT.kiemTraThueSuat(rate), "Invalid helper VAT");
            nem(IllegalArgumentException.class, () -> dichVu(rate), "Invalid service VAT");
            nem(IllegalArgumentException.class, () -> phuTung(rate), "Invalid part VAT");
            nem(IllegalArgumentException.class, () -> dong("C", 1, 1, rate), "Invalid record VAT");
            nem(IllegalArgumentException.class, () -> new ChiTietBaoGia("C", null, new DichVu(), null,
                    "Công", "lần", 1, 100, true, rate), "Invalid quote VAT");
            nem(IllegalArgumentException.class, () -> new ChiTietHoaDon("C", hoaDon,
                    LoaiDongHoaDon.CONG_SUA_CHUA, "Công", "lần", 1, 100, rate), "Invalid invoice VAT");
        }
        for (double qty : new double[] {0, -1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            nem(IllegalArgumentException.class, () -> TinhTienVAT.tienTruocThue(qty, 1), "Invalid helper quantity");
            nem(IllegalArgumentException.class, () -> dong("C", qty, 1, TAM), "Invalid record quantity");
        }
        nem(IllegalArgumentException.class, () -> dong("C", 1, -1, TAM), "Negative price");
        nem(IllegalArgumentException.class, () -> TinhTienVAT.tienTruocThue(1, -1), "Negative helper price");
        DichVu dv = dichVu(TAM);
        nem(IllegalArgumentException.class, () -> dv.setThueSuatVAT(-1L), "Invalid setter");
        dung(dv.getThueSuatVAT() == TAM, "Failed setter preserves valid rate");
    }

    private static void kiemTraTranSo() {
        nem(ArithmeticException.class, () -> TinhTienVAT.tienTruocThue(2, Long.MAX_VALUE), "Base multiplication overflow");
        nem(ArithmeticException.class, () -> TinhTienVAT.tongTien(1, Long.MAX_VALUE, MUOI), "Inclusive addition overflow");
        nem(IllegalArgumentException.class, () -> TinhTienVAT.tienTruocThue(Double.MAX_VALUE, 1), "Huge finite quantity overflow");
        nem(ArithmeticException.class, () -> dong("C", 2, Long.MAX_VALUE, TAM).getThanhTien(), "Record overflow");
        HoaDon lon = lap(List.of(dong("L1", 1, Long.MAX_VALUE, 0L),
                dong("L2", 1, 1, 0L)));
        nem(ArithmeticException.class, lon::getTongTien, "Invoice total overflow");
        nem(ArithmeticException.class, lon::getTongTienTruocThue, "Invoice base total overflow");
        long nua = Long.MAX_VALUE / 2;
        HoaDon thueLon = lap(List.of(dong("T1", 1, nua, 100000L),
                dong("T2", 1, nua, 100000L), dong("T3", 1, 2, 100000L)));
        nem(ArithmeticException.class, thueLon::getTongTienVAT, "Invoice VAT total overflow");
        BaoGia baoGia = new BaoGia();
        for (int i = 0; i < 2; i++) baoGia.themChiTiet(new ChiTietBaoGia("B" + i, null, new DichVu(), null,
                "Công", "lần", 1, Long.MAX_VALUE, true, 0L));
        nem(ArithmeticException.class, baoGia::getTongTien, "Quote total overflow");
        nem(ArithmeticException.class, baoGia::getTongDaChon, "Selected quote total overflow");
        nem(ArithmeticException.class, baoGia::getTongTienTruocThue, "Quote base total overflow");
        nem(ArithmeticException.class, baoGia::getTongTienTruocThueDaChon, "Selected quote base overflow");
        BaoGia thueBaoGia = new BaoGia();
        for (int i = 0; i < 3; i++) thueBaoGia.themChiTiet(new ChiTietBaoGia("V" + i, null, new DichVu(), null,
                "Công", "lần", 1, i == 2 ? 2 : nua, true, 100000L));
        nem(ArithmeticException.class, thueBaoGia::getTongTienVAT, "Quote VAT total overflow");
        nem(ArithmeticException.class, thueBaoGia::getTongTienVATDaChon, "Selected quote VAT overflow");
    }

    private static void kiemTraKhopKieuSQL() {
        PhuTung pt = phuTung(MUOI);
        for (double qty : new double[] {0.50000001, 1.001, 100000000}) {
            nem(IllegalArgumentException.class, () -> new ChiTietBaoGia("Q", null, null, pt,
                    "Dầu", "lít", qty, 100000000, true, MUOI), "Quote rejects DECIMAL(10,2) drift");
            nem(IllegalArgumentException.class, () -> dong("I", qty, 100000000, MUOI),
                    "Invoice data rejects DECIMAL(10,2) drift");
            nem(IllegalArgumentException.class, () -> new ChiTietHoaDon("I", lap(List.of()),
                    LoaiDongHoaDon.PHU_TUNG, "Dầu", "lít", qty, 100000000, MUOI),
                    "Invoice entity rejects DECIMAL(10,2) drift");
        }
        bang(9007199254740993L, new entity.VatTuPhatSinh(pt, 1, 9007199254740993L).thanhTien(),
                "Supplement base remains exact beyond double precision");
        bang(110, new entity.HoSoXeQuayLai.DongTien(1, 100, MUOI).tinhThanhTien(),
                "Return-vehicle invoice reconciliation includes snapshot VAT");
        bang(100, new entity.HoSoXeQuayLai.DongTien(1, 100).tinhThanhTien(),
                "Legacy return-vehicle reconciliation zero VAT");
    }

    private static DichVu dichVu(long rate) {
        return new DichVu("DV", "Dịch vụ", "Nhóm", null, "lần", 100, 30, "", true, rate);
    }

    private static PhuTung phuTung(long rate) {
        return new PhuTung("PT", "Dầu", "Vật tư", "", "lít", 50, 100, 5, 0, 0, "", true, rate);
    }

    private static DuLieuChiTietHoaDon dong(String ma, double qty, long gia, long rate) {
        return new DuLieuChiTietHoaDon(ma, LoaiDongHoaDon.CONG_SUA_CHUA, "Hạng mục", "lít", qty, gia, rate);
    }

    private static HoaDon lap(List<DuLieuChiTietHoaDon> dong) {
        PhieuSuaChua phieu = new PhieuSuaChua();
        phieu.setMaPhieuSC("SC-VAT");
        KhachHang khach = new KhachHang("KH-VAT", "Khách VAT", "0900000000");
        Xe xe = new Xe("XE-VAT", khach, "TEST", "Hãng", "Model");
        return HoaDon.lapHoaDon("HD-VAT", phieu, null, khach, xe, LoaiHoaDon.CHINH,
                TrangThaiHoaDon.CHO_THANH_TOAN, new NhanVien("NV-VAT", "Nhân viên"),
                LocalDateTime.of(2026, 1, 1, 8, 0), "", dong);
    }

    private static void bang(long expected, long actual, String message) {
        dung(expected == actual, message + ": expected " + expected + ", got " + actual);
    }

    private static void dung(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        assertions++;
    }

    private static void nem(Class<? extends RuntimeException> type, Runnable action, String message) {
        try {
            action.run();
        } catch (RuntimeException ex) {
            if (!type.isInstance(ex)) throw new AssertionError(message + ": wrong exception", ex);
            assertions++;
            return;
        }
        throw new AssertionError(message + ": exception expected");
    }
}