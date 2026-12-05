package entity;

import java.time.LocalDateTime;

/** Bản chụp đề xuất và mức giá đã đọc để đối chiếu trước khi cập nhật. */
public record HoSoPhatSinh(String maPhatSinh, PhieuSuaChua phieu, String moTa, String deXuat,
        DichVu dichVu, PhuTung vatTu, double soLuong, long giaCong, long giaVatTu,
        int soPhut, String trangThai, LocalDateTime lucBao, long giaCu, boolean daLienKet, String phanHoi) {
    public long tongTien() {
        return "DA_DONG_Y".equals(trangThai) && !daLienKet ? Math.round(soLuong * giaCu)
                : Math.addExact(giaCong, Math.round(soLuong * giaVatTu));
    }
}
