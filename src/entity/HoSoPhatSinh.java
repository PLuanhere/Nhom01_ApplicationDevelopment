package entity;

import java.time.LocalDateTime;
import java.util.List;

/** Bản chụp đề xuất và mức giá đã đọc để đối chiếu trước khi cập nhật. */
public record HoSoPhatSinh(String maPhatSinh, PhieuSuaChua phieu, String moTa, String deXuat,
        DichVu dichVu, PhuTung vatTu, double soLuong, long giaCong, long giaVatTu,
        int soPhut, String trangThai, LocalDateTime lucBao, long giaCu, boolean daLienKet, String phanHoi,
        List<VatTuPhatSinh> danhSachVatTu) {
    public HoSoPhatSinh {
        danhSachVatTu = List.copyOf(danhSachVatTu);
    }

    // Giữ cách tạo bản chụp một vật tư của dữ liệu/harness cũ.
    public HoSoPhatSinh(String maPhatSinh, PhieuSuaChua phieu, String moTa, String deXuat,
            DichVu dichVu, PhuTung vatTu, double soLuong, long giaCong, long giaVatTu,
            int soPhut, String trangThai, LocalDateTime lucBao, long giaCu, boolean daLienKet, String phanHoi) {
        this(maPhatSinh, phieu, moTa, deXuat, dichVu, vatTu, soLuong, giaCong, giaVatTu, soPhut,
                trangThai, lucBao, giaCu, daLienKet, phanHoi,
                vatTu == null ? List.of() : List.of(new VatTuPhatSinh(vatTu, soLuong, giaVatTu)));
    }

    public long tongTien() {
        if ("DA_DONG_Y".equals(trangThai) && !daLienKet) {
            return TinhTienVAT.tienTruocThue(soLuong, giaCu);
        }
        long tong = giaCong;
        for (VatTuPhatSinh dong : danhSachVatTu) {
            tong = Math.addExact(tong, dong.thanhTien());
        }
        return tong;
    }

    public String tenTrangThai() {
        return switch (trangThai) {
            case "CHO_KHACH_DUYET" -> "Chờ khách duyệt";
            case "DA_DONG_Y" -> "Khách đã đồng ý";
            case "TU_CHOI" -> "Khách đã từ chối";
            default -> "Chưa xác định";
        };
    }
}
