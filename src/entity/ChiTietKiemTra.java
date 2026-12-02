package entity;

import java.util.Objects;

// Một hạng mục của báo cáo kiểm tra xe.
public class ChiTietKiemTra {
    public enum TrangThai {
        CHUA_KIEM_TRA("Chưa kiểm tra được"), BINH_THUONG("Đã kiểm tra · Bình thường"),
        CAN_SUA("Đã kiểm tra · Cần sửa"), CAN_THAY("Đã kiểm tra · Cần thay");

        private final String nhan;

        TrangThai(String nhan) {
            this.nhan = nhan;
        }

        // Trả nhãn tiếng Việt cho ô chọn trạng thái.
        @Override
        public String toString() {
            return nhan;
        }
    }

    private final String ma;
    private final BaoCaoKiemTra baoCaoKiemTra;
    private final String khuVuc;
    private final String ten;
    private final boolean yeuCauKhach;
    private final TrangThai trangThai;
    private final String ghiChu;

    public ChiTietKiemTra(String ma, BaoCaoKiemTra baoCaoKiemTra,
            String khuVuc, String ten, boolean yeuCauKhach,
            TrangThai trangThai, String ghiChu) {
        this.ma = ma;
        this.baoCaoKiemTra = baoCaoKiemTra;
        this.khuVuc = khuVuc;
        this.ten = ten;
        this.yeuCauKhach = yeuCauKhach;
        this.trangThai = trangThai;
        this.ghiChu = ghiChu;
    }

    public String getMa() {
        return ma;
    }
    public BaoCaoKiemTra getBaoCaoKiemTra() {
        return baoCaoKiemTra;
    }
    public String getKhuVuc() {
        return khuVuc;
    }
    public String getTen() {
        return ten;
    }
    public boolean isYeuCauKhach() {
        return yeuCauKhach;
    }
    public TrangThai getTrangThai() {
        return trangThai;
    }
    public String getGhiChu() {
        return ghiChu;
    }

    // Kiểm tra hạng mục đã có kết quả.
    public boolean daKiemTra() {
        return trangThai != TrangThai.CHUA_KIEM_TRA;
    }

    @Override
    public boolean equals(Object doiTuong) {
        if (this == doiTuong) {
            return true;
        }
        if (!(doiTuong instanceof ChiTietKiemTra)) {
            return false;
        }
        ChiTietKiemTra chiTietKhac = (ChiTietKiemTra) doiTuong;
        return ma != null && ma.equals(chiTietKhac.ma);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(ma);
    }
}
