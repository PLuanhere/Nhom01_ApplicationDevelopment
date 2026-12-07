package utils;

import dao.HoaDonDAO.HoaDonTomTat;
import entity.DuLieuChiTietHoaDon;
import entity.ThongTinGarage;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.PrinterException;
import java.text.AttributedString;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Locale;
import ui.component.ThemeFlatLaf;

/** Bản in vector độc lập Swing/EDT; mọi kích thước tính bằng point (1/72 inch). */
public final class BanInHoaDon implements BanInChungTu {
    private static final double POINT_MOI_MM = 72.0 / 25.4;
    private static final double LE_BILL = 4 * POINT_MOI_MM;
    private static final double RONG_BILL = 80 * POINT_MOI_MM;
    private static final double DEM = 4;
    private static final double[] TY_LE_COT = {0.06, 0.34, 0.10, 0.10, 0.19, 0.21};
    private static final FontRenderContext DO_CHU = new FontRenderContext(null, true, true);
    private static final Font CHU = ThemeFlatLaf.FONT_CHU_THUONG.deriveFont(10f);
    private static final Font DAM = ThemeFlatLaf.FONT_CHU_DAM.deriveFont(10f);
    private static final Font TIEU_DE = ThemeFlatLaf.FONT_TIEU_DE_VUA;
    private static final Font NHAN = DAM.deriveFont(8f);
    private static final Font TEN_GARAGE = DAM.deriveFont(13f);
    private final HoaDonTomTat hoaDon;
    private final String tenGarage;
    private final String diaChi;
    private final String dienThoaiGarage;
    private final boolean bill80;
    private double rongDaBoTri = -1;
    private double caoDaBoTri = -1;
    private List<Trang> trangDaBoTri;

    public BanInHoaDon(HoaDonTomTat hoaDon, ThongTinGarage garage, boolean bill80) {
        Objects.requireNonNull(hoaDon, "Hóa đơn không được null.");
        // Record chi tiết chỉ chứa String, enum và số: copy danh sách là snapshot đủ dùng.
        this.hoaDon = new HoaDonTomTat(hoaDon.maHoaDon(), hoaDon.maPhieuSC(), hoaDon.maHoaDonGoc(),
                hoaDon.tenKhachHang(), hoaDon.soDienThoai(), hoaDon.bienSo(), hoaDon.tenXe(),
                hoaDon.loaiHoaDon(), hoaDon.trangThai(), hoaDon.nguoiLap(), hoaDon.thoiDiemLap(),
                hoaDon.ghiChu(), hoaDon.tongTien(), List.copyOf(hoaDon.chiTiet()));
        tenGarage = chuoi(garage == null ? null : garage.getTenGarage());
        diaChi = chuoi(garage == null ? null : garage.getDiaChi());
        dienThoaiGarage = chuoi(garage == null ? null : garage.getSoDienThoai());
        this.bill80 = bill80;
    }

    public int demSoTrang(PageFormat dinhDang) {
        return chiaTrang(dinhDang).size();
    }

    /** Trang ngoài phạm vi có biểu diễn rỗng, tương ứng NO_SUCH_PAGE của Printable. */
    public String layNoiDungTrang(PageFormat dinhDang, int trang) {
        if (trang < 0) return "";
        List<Trang> cacTrang = chiaTrang(dinhDang);
        if (trang >= cacTrang.size()) return "";
        StringBuilder noiDung = new StringBuilder();
        for (Khoi khoi : cacTrang.get(trang).cacKhoi) noiDung.append(khoi.noiDung).append('\n');
        return noiDung.append("Trang ").append(trang + 1).append(" / ").append(cacTrang.size()).toString();
    }

    /** Giấy cuộn 80 mm, lề bốn phía 4 mm, vừa toàn bộ nội dung ở cỡ chữ thật. */
    public PageFormat taoDinhDangBill() {
        if (!bill80) throw new IllegalStateException("Chỉ bản in bill80 mới tạo giấy cuộn 80 mm.");
        double rong = RONG_BILL - 2 * LE_BILL;
        double cao = taoDau(rong).cao + taoCuoi(rong).cao + taoChan(rong, "Trang 1 / 1").cao;
        for (Khoi dong : taoCacDong(rong)) {
            kiemTraDongBill(dong);
            cao += dong.cao;
        }
        // Dư 1 point để sai số số thực của Paper không đẩy khối cuối sang trang mới.
        Paper giay = new Paper();
        giay.setSize(RONG_BILL, cao + 2 * LE_BILL + 1);
        giay.setImageableArea(LE_BILL, LE_BILL, rong, cao + 1);
        PageFormat dinhDang = new PageFormat();
        dinhDang.setPaper(giay);
        return dinhDang;
    }

    @Override
    public int print(Graphics graphics, PageFormat dinhDang, int trang) throws PrinterException {
        if (trang < 0) return NO_SUCH_PAGE;
        List<Trang> cacTrang = chiaTrang(dinhDang);
        if (trang >= cacTrang.size()) return NO_SUCH_PAGE;
        if (!(graphics instanceof Graphics2D)) throw new IllegalArgumentException("Bản in vector cần Graphics2D.");
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.translate(dinhDang.getImageableX(), dinhDang.getImageableY());
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            double y = 0;
            for (Khoi khoi : cacTrang.get(trang).cacKhoi) {
                khoi.ve(g, y);
                y += khoi.cao;
            }
            Khoi chan = taoChan(dinhDang.getImageableWidth(), "Trang " + (trang + 1) + " / " + cacTrang.size());
            chan.ve(g, dinhDang.getImageableHeight() - chan.cao);
            return PAGE_EXISTS;
        } finally {
            g.dispose();
        }
    }

    private synchronized List<Trang> chiaTrang(PageFormat dinhDang) {
        kiemTraGiay(dinhDang);
        double rong = dinhDang.getImageableWidth();
        if (trangDaBoTri != null && rong == rongDaBoTri && dinhDang.getImageableHeight() == caoDaBoTri) {
            return trangDaBoTri;
        }
        Khoi dau = taoDau(rong);
        Khoi cuoi = taoCuoi(rong);
        List<Khoi> cacDong = taoCacDong(rong);
        double caoChan = taoChan(rong, bill80 ? "Trang 1 / 1" : "Trang 9999999999 / 9999999999").cao;
        double sucChua = dinhDang.getImageableHeight() - dau.cao - caoChan;
        if (sucChua < 1) throw loiGiay("Đầu/chân trang quá cao; không còn chỗ cho nội dung.");
        List<Trang> cacTrang = new ArrayList<>();
        Trang trang = new Trang(dau);
        cacTrang.add(trang);
        double daDung = 0;
        for (Khoi dong : cacDong) {
            if (bill80) kiemTraDongBill(dong);
            if (dong.cao > sucChua) throw loiGiay("Một dòng hạng mục quá cao, không thể in nguyên dòng.");
            if (daDung + dong.cao > sucChua) {
                trang = new Trang(dau);
                cacTrang.add(trang);
                daDung = 0;
            }
            trang.cacKhoi.add(dong);
            daDung += dong.cao;
        }
        if (cuoi.cao > sucChua) throw loiGiay("Tổng tiền/ghi chú quá cao cho một trang.");
        if (daDung + cuoi.cao > sucChua) {
            trang = new Trang(dau);
            cacTrang.add(trang);
        }
        trang.cacKhoi.add(cuoi);
        if (bill80 && cacTrang.size() != 1) throw loiGiay("Giấy bill không đủ chiều cao; hãy dùng taoDinhDangBill().");
        rongDaBoTri = rong;
        caoDaBoTri = dinhDang.getImageableHeight();
        trangDaBoTri = cacTrang;
        return cacTrang;
    }

    private Khoi taoDau(double rong) {
        Khoi dau = new Khoi();
        double rongCot = (rong - 16) / 2;
        Khoi garage = new Khoi();
        garage.themCan(tenGarage.isBlank() ? "GARAGE Ô TÔ" : tenGarage, TEN_GARAGE,
                bill80 ? rong : rongCot, bill80 ? 0.5 : 0, ThemeFlatLaf.MAU_CHU_CHINH);
        garage.themCan(diaChi, CHU.deriveFont(9f), bill80 ? rong : rongCot,
                bill80 ? 0.5 : 0, ThemeFlatLaf.MAU_CHU_PHU);
        garage.themCan("Điện thoại: " + dienThoaiGarage, CHU.deriveFont(9f), bill80 ? rong : rongCot,
                bill80 ? 0.5 : 0, ThemeFlatLaf.MAU_CHU_PHU);
        Khoi tieuDe = new Khoi();
        double rongTieuDe = bill80 ? rong : rongCot;
        double canTieuDe = bill80 ? 0.5 : 1;
        tieuDe.themCan("HÓA ĐƠN DỊCH VỤ", TIEU_DE, rongTieuDe, canTieuDe, ThemeFlatLaf.MAU_CHINH);
        tieuDe.themCan(chuoi(hoaDon.maHoaDon()), DAM.deriveFont(11f), rongTieuDe,
                canTieuDe, ThemeFlatLaf.MAU_CHU_CHINH);
        tieuDe.noiDung = "HÓA ĐƠN DỊCH VỤ\nMã hóa đơn: " + chuoi(hoaDon.maHoaDon());
        tieuDe.ghep(taoTrangThai(rongTieuDe, canTieuDe));
        if (bill80) {
            dau.ghep(garage);
            dau.cao += 6;
            dau.ghep(tieuDe);
        } else {
            dau.dat(garage, 0, 0);
            dau.dat(tieuDe, rongCot + 16, 0);
            dau.cao = Math.max(garage.cao, tieuDe.cao);
        }
        dau.cao += 12;
        dau.ghep(taoThongTin(rong));
        dau.cao += 12;
        if (!bill80) {
            Khoi cot = taoDongBang(new String[] {"STT", "HẠNG MỤC", "ĐVT", "SL", "ĐƠN GIÁ", "THÀNH TIỀN"}, DAM, rong);
            cot.cacNen.add(new NenVe(0, 0, rong, cot.cao, 0, ThemeFlatLaf.MAU_NEN_THE_MOI, null));
            dau.ghep(cot);
        }
        return dau;
    }

    private Khoi taoTrangThai(double rong, double can) {
        Khoi badge = new Khoi();
        String text = tenTrangThai().toUpperCase(Locale.ROOT);
        Font font = DAM.deriveFont(8f);
        double rongBadge = Math.min(rong, new TextLayout(text, font, DO_CHU).getAdvance() + 16);
        boolean daThu = "DA_THANH_TOAN".equals(hoaDon.trangThai());
        boolean mienThu = "MIEN_THU_0D".equals(hoaDon.trangThai());
        Color nen = daThu ? ThemeFlatLaf.MAU_CHINH_NHE
                : mienThu ? ThemeFlatLaf.MAU_NEN_CHI_DOC : ThemeFlatLaf.MAU_CAM_NEN;
        Color mauChu = daThu ? ThemeFlatLaf.MAU_CHINH
                : mienThu ? ThemeFlatLaf.MAU_CHU_PHU : ThemeFlatLaf.MAU_CAM_CHU;
        Khoi chu = new Khoi();
        chu.cao = 4;
        chu.themCan(text, font, rongBadge, 0.5, mauChu);
        chu.cao += 1;
        chu.cacNen.add(new NenVe(0, 0, rongBadge, chu.cao, 8, nen, null));
        badge.dat(chu, (rong - rongBadge) * can, 0);
        badge.cao = chu.cao;
        badge.noiDung = "Trạng thái: " + tenTrangThai();
        return badge;
    }

    private Khoi taoThongTin(double rong) {
        String[][] thongTin = {
                {"Phiếu sửa chữa", chuoi(hoaDon.maPhieuSC())}, {"Loại hóa đơn", tenLoai()},
                {"Khách hàng", chuoi(hoaDon.tenKhachHang())}, {"Điện thoại", chuoi(hoaDon.soDienThoai())},
                {"Biển số", chuoi(hoaDon.bienSo())}, {"Xe", chuoi(hoaDon.tenXe())},
                {"Người lập", chuoi(hoaDon.nguoiLap())},
                {"Thời điểm lập", DinhDangUtil.dinhDangNgayGio(hoaDon.thoiDiemLap())}
        };
        Khoi card = new Khoi();
        card.cao = 10;
        for (int i = 0; i < thongTin.length; i += 2) {
            if (bill80) {
                for (int j = i; j < i + 2; j++) {
                    Khoi o = new Khoi();
                    o.themCan(thongTin[j][0] + ": " + thongTin[j][1], CHU, rong - 12, 0, ThemeFlatLaf.MAU_CHU_CHINH);
                    card.dat(o, 6, card.cao);
                    card.cao += o.cao;
                }
            } else {
                double rongO = (rong - 32) / 2;
                Khoi trai = taoOThongTin(thongTin[i], rongO);
                Khoi phai = taoOThongTin(thongTin[i + 1], rongO);
                card.dat(trai, 8, card.cao);
                card.dat(phai, 24 + rongO, card.cao);
                card.cao += Math.max(trai.cao, phai.cao) + 5;
            }
        }
        if (hoaDon.maHoaDonGoc() != null && !hoaDon.maHoaDonGoc().isBlank()) {
            Khoi goc = new Khoi();
            goc.them("Hóa đơn gốc: " + hoaDon.maHoaDonGoc(), DAM, rong - 16);
            card.dat(goc, 8, card.cao);
            card.cao += goc.cao;
        }
        card.cao += 6;
        card.cacNen.add(new NenVe(0, 0, rong, card.cao, 6, ThemeFlatLaf.MAU_NEN_THE_MOI, ThemeFlatLaf.MAU_VIEN));
        return card;
    }

    private Khoi taoOThongTin(String[] thongTin, double rong) {
        Khoi o = new Khoi();
        o.themCan(thongTin[0].toUpperCase(Locale.ROOT), NHAN, rong, 0, ThemeFlatLaf.MAU_CHU_PHU);
        o.them(thongTin[1].isBlank() ? "—" : thongTin[1], DAM, rong);
        o.noiDung = thongTin[0] + ": " + thongTin[1];
        return o;
    }

    private List<Khoi> taoCacDong(double rong) {
        List<Khoi> cacDong = new ArrayList<>();
        int stt = 1;
        for (DuLieuChiTietHoaDon dong : hoaDon.chiTiet()) {
            if (!Double.isFinite(dong.soLuong())) throw new IllegalArgumentException("Số lượng hạng mục phải hữu hạn.");
            String[] giaTri = {String.valueOf(stt++), chuoi(dong.tenHangMuc()), chuoi(dong.donViTinh()),
                    entity.TinhTienVAT.dinhDangSoLuong(dong.soLuong()).replace('.', ','),
                    DinhDangUtil.dinhDangTien(dong.donGia()),
                    DinhDangUtil.dinhDangTien(dong.getThanhTien())};
            // Giữ sáu cột A4 và layout chứng từ cũ; VAT nằm trong cùng ô tên, không ép cột tiền hẹp.
            if (hoaDon.chiTiet().stream().anyMatch(d -> d.thueSuatVAT() != 0)) {
                giaTri[1] += "\nVAT " + entity.TinhTienVAT.dinhDangThueSuat(dong.thueSuatVAT())
                        + "%: " + DinhDangUtil.dinhDangTien(dong.getTienVAT());
            }
            if (bill80) {
                Khoi khoi = new Khoi();
                khoi.them(giaTri[0] + ". " + giaTri[1], DAM, rong);
                khoi.them("ĐVT: " + giaTri[2] + " | SL: " + giaTri[3], CHU, rong);
                khoi.them("Đơn giá: " + giaTri[4], CHU, rong);
                khoi.them("Thành tiền: " + giaTri[5], DAM, rong);
                khoi.gach(rong);
                cacDong.add(khoi);
            } else cacDong.add(taoDongBang(giaTri, CHU, rong));
        }
        if (cacDong.isEmpty()) {
            Khoi trong = new Khoi();
            trong.them("Không có dòng chi tiết", CHU, rong);
            cacDong.add(trong);
        }
        return cacDong;
    }

    private Khoi taoDongBang(String[] giaTri, Font font, double rong) {
        Khoi dong = new Khoi();
        dong.cao = 4;
        double x = 0;
        double cao = 0;
        for (int i = 0; i < giaTri.length; i++) {
            Khoi o = new Khoi();
            double rongCot = rong * TY_LE_COT[i];
            o.them(giaTri[i], font, rongCot);
            for (ChuVe chu : o.cacChu) {
                // Căn từng dòng sau khi wrap, bỏ khoảng trắng cuối dòng khỏi chiều rộng hữu hình.
                double khoangTrong = Math.max(0, rongCot - 2 * DEM - chu.layout.getVisibleAdvance());
                double dichX = i >= 3 ? khoangTrong : (i == 0 || i == 2 ? khoangTrong / 2 : 0);
                dong.cacChu.add(new ChuVe(chu.layout, chu.x + x + dichX, chu.y + 4, chu.mau));
            }
            x += rongCot;
            cao = Math.max(cao, o.cao);
        }
        dong.noiDung = String.join(" | ", giaTri);
        dong.cao = Math.max(20, cao + 4);
        dong.gach(rong);
        return dong;
    }

    private Khoi taoCuoi(double rong) {
        Khoi cuoi = new Khoi();
        cuoi.cao = 12;
        if (hoaDon.chiTiet().stream().anyMatch(d -> d.thueSuatVAT() != 0)) {
            cuoi.themCan("Trước thuế: " + DinhDangUtil.dinhDangTien(hoaDon.tongTienTruocThue()),
                    CHU, rong, 1, ThemeFlatLaf.MAU_CHU_CHINH);
            cuoi.themCan("Tiền VAT: " + DinhDangUtil.dinhDangTien(hoaDon.tongTienVAT()),
                    CHU, rong, 1, ThemeFlatLaf.MAU_CHU_CHINH);
        }
        if (!chuoi(hoaDon.ghiChu()).isBlank()) {
            cuoi.themCan("Ghi chú: " + hoaDon.ghiChu(), CHU.deriveFont(9f), rong, 0, ThemeFlatLaf.MAU_CHU_PHU);
        }
        if (bill80 && ("MIEN_THU".equals(hoaDon.loaiHoaDon()) || "MIEN_THU_0D".equals(hoaDon.trangThai()))) {
            cuoi.them("Hóa đơn miễn thu 0 đ", DAM, rong);
        }
        // Giữ nguyên tổng chốt do DAO cung cấp, không tính lại từ danh mục.
        Khoi tong = new Khoi();
        if (bill80) {
            tong.themCan("TỔNG CỘNG", DAM, rong, 1, ThemeFlatLaf.MAU_CHU_CHINH);
            tong.themCan(DinhDangUtil.dinhDangTien(hoaDon.tongTien()), DAM.deriveFont(15f), rong, 1, ThemeFlatLaf.MAU_CHINH);
        } else {
            TextLayout nhanTong = new TextLayout("TỔNG CỘNG", DAM.deriveFont(11f), DO_CHU);
            TextLayout soTien = new TextLayout(DinhDangUtil.dinhDangTien(hoaDon.tongTien()), DAM.deriveFont(14f), DO_CHU);
            double khoangCach = 20;
            double xTien = rong - DEM - soTien.getVisibleAdvance();
            double xNhan = xTien - khoangCach - nhanTong.getVisibleAdvance();
            if (xTien < DEM) throw loiGiay("Không đủ chỗ cho tổng tiền.");
            boolean tongHaiDong = xNhan < DEM;
            Khoi nhan = new Khoi();
            String snapshot = hoaDon.chiTiet().stream().allMatch(d -> d.thueSuatVAT() == 0)
                    ? "Trước thuế = tổng cộng; VAT mỗi dòng 0% (0 đ)."
                    : "Hóa đơn được lưu dưới dạng snapshot bất biến.";
            Font fontSnapshot = CHU.deriveFont(8f);
            TextLayout chuSnapshot = new TextLayout(snapshot, fontSnapshot, DO_CHU);
            boolean cungHang = chuSnapshot.getVisibleAdvance() + 2 * DEM + 16 <= xNhan;
            double yTong = 0;
            if (cungHang) {
                double baseline = Math.max(soTien.getAscent(), Math.max(nhanTong.getAscent(), chuSnapshot.getAscent()));
                tong.cacChu.add(new ChuVe(chuSnapshot, DEM, baseline, ThemeFlatLaf.MAU_CHU_PHU));
            } else {
                // Giữ nguyên cỡ chữ và số tiền trên một dòng; chuyển snapshot lên trên nếu giấy hẹp.
                nhan.themCan(snapshot, fontSnapshot, rong, 0, ThemeFlatLaf.MAU_CHU_PHU);
                tong.dat(nhan, 0, 0);
                yTong = nhan.cao + 4;
            }
            double baseline = Math.max(soTien.getAscent(), Math.max(nhanTong.getAscent(), cungHang ? chuSnapshot.getAscent() : 0));
            tong.cacChu.add(new ChuVe(nhanTong, tongHaiDong ? rong - DEM - nhanTong.getVisibleAdvance() : xNhan,
                    yTong + baseline, ThemeFlatLaf.MAU_CHU_CHINH));
            if (tongHaiDong) yTong += nhanTong.getDescent() + 6 + soTien.getAscent();
            tong.cacChu.add(new ChuVe(soTien, xTien, yTong + baseline, ThemeFlatLaf.MAU_CHINH));
            tong.cao = yTong + baseline + Math.max(soTien.getDescent() + soTien.getLeading(),
                    Math.max(nhanTong.getDescent() + nhanTong.getLeading(), chuSnapshot.getDescent() + chuSnapshot.getLeading())) + DEM;
        }
        tong.noiDung = "TỔNG THANH TOÁN: " + DinhDangUtil.dinhDangTien(hoaDon.tongTien());
        cuoi.ghep(tong);
        if (bill80) {
            cuoi.cao += 8;
            cuoi.themCan("Cảm ơn quý khách! Vui lòng giữ hóa đơn để đối chiếu.", CHU.deriveFont(9f), rong,
                    0.5, ThemeFlatLaf.MAU_CHU_PHU);
        }
        return cuoi;
    }

    private Khoi taoChan(double rong, String soTrang) {
        Khoi chan = new Khoi();
        chan.themCan(soTrang, CHU.deriveFont(8f), rong, 1, ThemeFlatLaf.MAU_CHU_PHU);
        return chan;
    }

    private String tenLoai() {
        return switch (chuoi(hoaDon.loaiHoaDon())) {
            case "CHINH" -> "Hóa đơn chính";
            case "BO_SUNG" -> "Hóa đơn bổ sung";
            case "MIEN_THU" -> "Miễn thu 0 đ";
            default -> chuoi(hoaDon.loaiHoaDon());
        };
    }

    private String tenTrangThai() {
        return switch (chuoi(hoaDon.trangThai())) {
            case "CHO_THANH_TOAN" -> "Chờ thanh toán";
            case "DA_THANH_TOAN" -> "Đã thanh toán";
            case "MIEN_THU_0D" -> "Miễn thu 0 đ";
            default -> chuoi(hoaDon.trangThai());
        };
    }

    private void kiemTraGiay(PageFormat giay) {
        if (giay == null) throw loiGiay("Chưa chọn khổ giấy.");
        double x = giay.getImageableX();
        double y = giay.getImageableY();
        double rong = giay.getImageableWidth();
        double cao = giay.getImageableHeight();
        if (!Double.isFinite(x + y + rong + cao + giay.getWidth() + giay.getHeight())
                || x < 0 || y < 0 || rong < (bill80 ? 150 : 300) || cao <= 0
                || x + rong > giay.getWidth() + 0.01 || y + cao > giay.getHeight() + 0.01) {
            throw loiGiay("Vùng in quá hẹp hoặc nằm ngoài khổ giấy.");
        }
    }

    private void kiemTraDongBill(Khoi dong) {
        if (dong.cao > 14400) throw loiGiay("Một hạng mục bill cao quá 200 inch, hãy rút gọn dữ liệu.");
    }

    private static IllegalArgumentException loiGiay(String lyDo) {
        return new IllegalArgumentException("Không thể bố trí bản in: " + lyDo);
    }

    private static String chuoi(String giaTri) {
        return giaTri == null ? "" : giaTri;
    }

    private static final class Trang {
        private final List<Khoi> cacKhoi = new ArrayList<>();
        private Trang(Khoi dau) { cacKhoi.add(dau); }
    }

    private static final class ChuVe {
        private final TextLayout layout;
        private final double x;
        private final double y;
        private final Color mau;
        private ChuVe(TextLayout layout, double x, double y, Color mau) {
            this.layout = layout;
            this.x = x;
            this.y = y;
            this.mau = mau;
        }
    }

    private record NenVe(double x, double y, double rong, double cao, double boGoc, Color mau, Color vien) {
        private void ve(Graphics2D g, double dichY) {
            // Nằm hoàn toàn trong vùng in, kể cả nét viền có độ dày 1 point.
            RoundRectangle2D.Double hinh = new RoundRectangle2D.Double(x + 0.5, y + dichY + 0.5,
                    rong - 1, cao - 1, boGoc, boGoc);
            g.setColor(mau);
            g.fill(hinh);
            if (vien != null) { g.setColor(vien); g.draw(hinh); }
        }
    }

    /** Một khối luôn được giữ nguyên trang. TextLayout vừa đo vừa vẽ cùng metrics. */
    private static final class Khoi {
        private final List<ChuVe> cacChu = new ArrayList<>();
        private final List<Line2D.Double> cacGach = new ArrayList<>();
        private final List<NenVe> cacNen = new ArrayList<>();
        private double cao;
        private String noiDung = "";

        private void them(String text, Font font, double rong) {
            themCan(text, font, rong, 0, ThemeFlatLaf.MAU_CHU_CHINH);
        }

        private void themCan(String text, Font font, double rong, double can, Color mau) {
            noiDung += (noiDung.isEmpty() ? "" : "\n") + text;
            double rongChu = rong - 2 * DEM;
            for (String doan : text.replace("\r\n", "\n").replace('\r', '\n').replace('\t', ' ').split("\n", -1)) {
                AttributedString chu = new AttributedString(doan.isEmpty() ? " " : doan);
                chu.addAttribute(TextAttribute.FONT, font);
                LineBreakMeasurer ngat = new LineBreakMeasurer(chu.getIterator(), DO_CHU);
                while (ngat.getPosition() < chu.getIterator().getEndIndex()) {
                    TextLayout layout = ngat.nextLayout((float) rongChu);
                    // LineBreakMeasurer có thể giữ khoảng trắng cuối dòng ngoài advance hữu hình.
                    if (layout == null || layout.getVisibleAdvance() > rongChu + 0.01) {
                        throw loiGiay("Một ký tự không vừa chiều rộng cột.");
                    }
                    cao += layout.getAscent();
                    double dichX = Math.max(0, rongChu - layout.getVisibleAdvance()) * can;
                    cacChu.add(new ChuVe(layout, DEM + dichX, cao, mau));
                    cao += layout.getDescent() + layout.getLeading() + 2;
                }
            }
            cao += DEM;
        }

        private void gach(double rong) {
            cao += DEM;
            cacGach.add(new Line2D.Double(DEM, cao, rong - DEM, cao));
            cao += DEM;
        }

        private void ghep(Khoi khoi) {
            dat(khoi, 0, cao);
            cao += khoi.cao;
        }

        private void dat(Khoi khoi, double x, double y) {
            for (ChuVe chu : khoi.cacChu) cacChu.add(new ChuVe(chu.layout, chu.x + x, chu.y + y, chu.mau));
            for (Line2D.Double gach : khoi.cacGach) {
                cacGach.add(new Line2D.Double(gach.x1 + x, gach.y1 + y, gach.x2 + x, gach.y2 + y));
            }
            for (NenVe nen : khoi.cacNen) {
                cacNen.add(new NenVe(nen.x + x, nen.y + y, nen.rong, nen.cao, nen.boGoc, nen.mau, nen.vien));
            }
            noiDung += "\n" + khoi.noiDung;
        }

        private void ve(Graphics2D g, double y) {
            for (NenVe nen : cacNen) nen.ve(g, y);
            for (ChuVe chu : cacChu) {
                g.setColor(chu.mau);
                chu.layout.draw(g, (float) chu.x, (float) (chu.y + y));
            }
            g.setColor(ThemeFlatLaf.MAU_VIEN);
            for (Line2D.Double gach : cacGach) {
                g.draw(new Line2D.Double(gach.x1, gach.y1 + y, gach.x2, gach.y2 + y));
            }
        }
    }
}