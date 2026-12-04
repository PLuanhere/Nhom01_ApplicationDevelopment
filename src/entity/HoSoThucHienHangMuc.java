package entity;

import java.util.List;

// Hồ sơ đang sửa, gồm hạng mục được giao và các vật tư đã xuất cho hạng mục.
public record HoSoThucHienHangMuc(ChiTietSuaChua hangMuc, List<VatTuDaCap> vatTu,
        List<ChiTietSuaChua> hangMucConLai, boolean choDuyetPhatSinh, List<VatTuChoCap> vatTuChoCap,
        NhanVien nguoiKiemTra) {

    // Số lượng được khách duyệt còn có thể cấp theo mã phụ tùng và đơn giá.
    public record VatTuChoCap(PhuTung phuTung, long donGia, double soLuongConLai) {

        // Phân biệt cùng phụ tùng xuất theo các mức giá đã duyệt khác nhau.
        public String maDong() {
            return phuTung.getMaPhuTung() + "|" + donGia;
        }

        // Kiểm tra giới hạn và quy tắc đơn vị trước khi ghi kho.
        public boolean hopLe(double soLuong) {
            return soLuong > 0 && soLuong <= soLuongConLai
                    && Math.abs(soLuong - Math.round(soLuong * 100) / 100.0) < 0.000001
                    && ("lít".equals(phuTung.getDonViTinh()) || Math.rint(soLuong) == soLuong);
        }
    }

    // Theo dõi từng chứng từ cấp để không hoàn lại phần đã nhập kho trước đó.
    public record VatTuDaCap(String maCap, PhuTung phuTung, double daCap, double thucDung, double daHoan) {

        // Tính phần vật tư còn ở hạng mục theo độ chính xác của kho.
        public double tinhConLai() {
            return Math.round((daCap - daHoan) * 100) / 100.0;
        }

        // Tính lượng cần hoàn thêm sau khi nhập số lượng thực dùng.
        public double tinhCanHoan(double soLuongDung) {
            return Math.round((tinhConLai() - soLuongDung) * 100) / 100.0;
        }

        // Vật tư theo lít cho phép hai chữ số lẻ, các đơn vị đếm chỉ nhận số nguyên.
        public boolean hopLe(double soLuongDung) {
            return Double.isFinite(soLuongDung) && soLuongDung >= 0 && soLuongDung <= tinhConLai()
                    && Math.abs(soLuongDung - Math.round(soLuongDung * 100) / 100.0) < 0.000001
                    && ("lít".equals(phuTung.getDonViTinh()) || Math.rint(soLuongDung) == soLuongDung);
        }
    }
}
