package entity;

import java.time.LocalDateTime;
import java.util.List;

// Một hạng mục của thợ đã thực hiện, kèm dữ liệu nghiệm thu và vật tư dùng thực tế.
public record LichSuHangMuc(ChiTietSuaChua hangMuc, List<VatTuThucDung> vatTu, LocalDateTime thoiDiem,
        boolean theoThoiDiemPhieu) {

    // Vật tư dùng thực tế theo mã kho, tổng hợp từ các lần cấp của hạng mục.
    public record VatTuThucDung(PhuTung phuTung, double soLuong) { }

    // Lần nghiệm thu đạt bằng lần đầu cộng số lần đã sửa lại.
    public int tinhLanNghiemThuDat() {
        return hangMuc.getSoLanSuaLai() + 1;
    }
}
