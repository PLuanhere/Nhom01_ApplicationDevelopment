package entity;

import java.util.ArrayList;
import java.util.List;

// Dữ liệu của một phiếu sửa chữa trên màn nghiệm thu.
public class PhieuNghiemThu {
    private final PhieuSuaChua phieuSuaChua;
    private final List<DongNghiemThu> danhSachDong = new ArrayList<>();

    public PhieuNghiemThu(PhieuSuaChua phieuSuaChua) {
        this.phieuSuaChua = phieuSuaChua;
    }

    public PhieuSuaChua getPhieuSuaChua() {
        return phieuSuaChua;
    }

    public List<DongNghiemThu> getDanhSachDong() {
        return danhSachDong;
    }

    // Suy ra lượt hiện tại từ số lần sửa lại đã ghi nhận trên các hạng mục.
    public int tinhLanNghiemThu() {
        int soLanSuaLaiNhieuNhat = 0;
        for (DongNghiemThu dong : danhSachDong) {
            soLanSuaLaiNhieuNhat = Math.max(soLanSuaLaiNhieuNhat, dong.getChiTiet().getSoLanSuaLai());
        }
        return soLanSuaLaiNhieuNhat + 1;
    }

    // Một dòng hiển thị, gồm thực thể sửa chữa và mô tả vật tư tổng hợp từ SQL.
    public static class DongNghiemThu {
        private final ChiTietSuaChua chiTiet;
        private final String moTaVatTu;

        public DongNghiemThu(ChiTietSuaChua chiTiet, String moTaVatTu) {
            this.chiTiet = chiTiet;
            this.moTaVatTu = moTaVatTu;
        }

        public ChiTietSuaChua getChiTiet() {
            return chiTiet;
        }

        public String getMoTaVatTu() {
            return moTaVatTu;
        }
    }
}
