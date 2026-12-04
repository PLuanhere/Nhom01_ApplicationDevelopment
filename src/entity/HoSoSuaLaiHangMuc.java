package entity;

import java.time.LocalDateTime;

// Hạng mục bị trả về và thông tin cần hiện khi thợ thực hiện lần sửa tiếp theo.
public record HoSoSuaLaiHangMuc(ChiTietSuaChua hangMuc, NhanVien nguoiKiemTra,
        LocalDateTime henGiao, LocalDateTime thoiDiemTraVe, String ghiNhanTruoc) {

    // Mỗi lần nghiệm thu chưa đạt mở thêm một lần sửa mới.
    public int tinhLanSuaHienTai() {
        return hangMuc.getSoLanSuaLai() + 1;
    }
}
