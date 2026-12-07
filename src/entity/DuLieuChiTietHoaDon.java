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
        long donGia,
        long thueSuatVAT) {
    public DuLieuChiTietHoaDon(String maChiTietHD, LoaiDongHoaDon loaiDong,
            String tenHangMuc, String donViTinh, double soLuong, long donGia) {
        this(maChiTietHD, loaiDong, tenHangMuc, donViTinh, soLuong, donGia, 0L);
    }

    public DuLieuChiTietHoaDon {
        thueSuatVAT = TinhTienVAT.kiemTraThueSuat(thueSuatVAT);
        long luong = TinhTienVAT.soLuongPhanTram(soLuong);
        if (luong <= 0 || donGia < 0) {
            throw new IllegalArgumentException("Số lượng phải lớn hơn 0; giá không âm.");
        }
        soLuong = luong / 100.0;
    }

    public long getTienTruocThue() {
        return TinhTienVAT.tienTruocThue(soLuong, donGia);
    }

    public long getTienVAT() {
        return TinhTienVAT.tienVAT(soLuong, donGia, thueSuatVAT);
    }

    public long getThanhTien() {
        return TinhTienVAT.tongTien(soLuong, donGia, thueSuatVAT);
    }
}
