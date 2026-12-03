package entity;

/**
 * Dữ liệu snapshot đầu vào để factory của {@link HoaDon} tạo object graph hai
 * chiều HoaDon - ChiTietHoaDon mà không phụ thuộc danh mục dịch vụ/phụ tùng.
 */
public record DuLieuChiTietHoaDon(
        String maChiTietHD,
        LoaiDongHoaDon loaiDong,
        String tenHangMuc,
        String donViTinh,
        double soLuong,
        long donGia) {
}