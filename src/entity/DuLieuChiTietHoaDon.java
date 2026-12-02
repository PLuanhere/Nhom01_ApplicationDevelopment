package entity;

/**
 * Dữ liệu đầu vào để factory của {@link HoaDon} tạo object graph hai chiều
 * HoaDon - ChiTietHoaDon mà không cần giữ mã hóa đơn dạng chuỗi.
 */
public record DuLieuChiTietHoaDon(
        String maChiTietHD,
        LoaiDongHoaDon loaiDong,
        DichVu dichVu,
        PhuTung phuTung,
        String tenHangMuc,
        String donViTinh,
        double soLuong,
        long donGia) {
}