package utils;

import entity.HoSoLeTan;
import entity.ThongTinGarage;
import java.awt.Color;
import java.time.format.DateTimeFormatter;
import ui.component.ThemeFlatLaf;

/** Phiếu giao khách giữ; chỉ đọc dữ liệu tiếp nhận, không xác nhận thanh toán/bàn giao. */
public final class MauPhieuTiepNhan {
    private MauPhieuTiepNhan() { }

    public static String taoNoiDung(HoSoLeTan hoSo, ThongTinGarage garage) {
        var p = hoSo.getPhieu();
        var khach = p.getKhachHang();
        var xe = p.getXe();
        StringBuilder html = new StringBuilder("<html><head><style>"
                + "body {font-family: sans-serif; font-size: 11pt; color: " + mau(ThemeFlatLaf.MAU_CHU_CHINH)
                + "; background-color: #ffffff; margin: 24px;}"
                + "h1 {font-size: 17pt; margin-top: 0; color: " + mau(ThemeFlatLaf.MAU_CHINH) + ";}"
                + "h2 {font-size: 14pt; margin-top: 0;}"
                + "td {padding: 8px; vertical-align: top;} p {margin-top: 8px; margin-bottom: 8px;}"
                + ".phu {color: " + mau(ThemeFlatLaf.MAU_CHU_PHU) + "; font-size: 10pt;}"
                + ".nhan {color: " + mau(ThemeFlatLaf.MAU_CHU_PHU) + "; font-size: 10pt;}"
                + ".thongtin {background-color: " + mau(ThemeFlatLaf.MAU_NEN_THE_MOI)
                // Viền 1px bị làm tròn mất cạnh khi Swing thu xuống ~0,62 trên A4.
                // Dùng 3px để cả bốn cạnh vẫn có độ dày hữu hiệu sau khi thu tỷ lệ.
                + "; border: 3px solid " + mau(ThemeFlatLaf.MAU_VIEN) + ";}"
                + ".muc {background-color: " + mau(ThemeFlatLaf.MAU_NEN_CHI_DOC)
                + "; color: " + mau(ThemeFlatLaf.MAU_CHINH) + "; padding: 8px; font-weight: bold;}"
                + "</style></head><body><table width='100%' cellspacing='0'><tr><td width='50%'>");
        html.append("<h2>").append(chu(garage == null ? "GARAGE" : garage.getTenGarage())).append("</h2>");
        if (garage != null) html.append("<p class='phu'>").append(chu(garage.getDiaChi()))
                .append("<br>Điện thoại: ").append(chu(garage.getSoDienThoai())).append("</p>");
        html.append("</td><td align='right'><h1>PHIẾU TIẾP NHẬN XE</h1><b>")
                .append(chu(p.getMaPhieu())).append("</b><p class='phu'>BẢN GIAO KHÁCH HÀNG</p>")
                .append("</td></tr></table><br><table class='thongtin' width='100%' cellspacing='0'>");
        capThongTin(html, "Khách hàng", khach == null ? null : khach.getHoTen(),
                "Số điện thoại", khach == null ? null : khach.getSoDienThoai());
        capThongTin(html, "Biển số", xe == null ? null : xe.getBienSo(),
                "Xe", xe == null ? null : xe.ghepTenXe());
        capThongTin(html, "Ngày nhận", p.getThoiGianNhan() == null ? "—"
                        : p.getThoiGianNhan().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")),
                "Số km lúc nhận", Long.toString(p.getSoKm()));
        capThongTin(html, "Màu xe", xe == null ? null : xe.getMauXe(), "Mã hồ sơ", p.getMaPhieu());
        html.append("</table><br>");
        if (p.getPhieuGoc() != null) them(html, "Hồ sơ gốc (xe quay lại)", p.getPhieuGoc().getMaPhieu());
        html.append("<p class='muc'>NỘI DUNG TIẾP NHẬN</p>");
        them(html, "Tình trạng xe lúc nhận", p.getTinhTrangBanDau());
        them(html, "Tài sản / vật dụng gửi kèm", p.getTaiSanGuiKem());
        them(html, "Yêu cầu của khách hàng", p.getYeuCauKhachHang());
        html.append("<hr><p><b>Vui lòng giữ phiếu này và xuất trình khi nhận lại xe để garage đối chiếu hồ sơ, "
                + "biển số và tài sản gửi kèm.</b></p><p>Phiếu tiếp nhận không phải hóa đơn hoặc chứng từ "
                + "xác nhận đã thanh toán; không thay thế biên bản bàn giao xe.</p>"
                + "<table width='100%'><tr><td width='50%' align='center'><b>KHÁCH HÀNG</b>"
                + "<br>(Ký, ghi rõ họ tên)</td><td align='center'><b>ĐẠI DIỆN GARAGE TIẾP NHẬN</b>"
                + "<br>(Ký, ghi rõ họ tên)</td></tr></table><p>&nbsp;</p><p>&nbsp;</p></body></html>");
        return html.toString();
    }

    private static void them(StringBuilder html, String nhan, String giaTri) {
        html.append("<p><span class='nhan'>").append(nhan).append("</span><br>")
                .append(chu(giaTri)).append("</p>");
    }

    private static void capThongTin(StringBuilder html, String nhanTrai, String trai,
                                    String nhanPhai, String phai) {
        html.append("<tr><td width='50%'><span class='nhan'>").append(nhanTrai)
                .append("</span><br><b>").append(chu(trai))
                .append("</b></td><td width='50%'><span class='nhan'>").append(nhanPhai)
                .append("</span><br><b>").append(chu(phai)).append("</b></td></tr>");
    }

    private static String mau(Color mau) {
        return String.format("#%02x%02x%02x", mau.getRed(), mau.getGreen(), mau.getBlue());
    }

    private static String chu(String giaTri) {
        return giaTri == null || giaTri.isBlank() ? "—"
                : giaTri.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
    }
}