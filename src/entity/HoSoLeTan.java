package entity;

import java.time.LocalDateTime;

/** Dữ liệu đọc của một lượt xe trên quầy lễ tân, không thay đổi chứng từ nguồn. */
public class HoSoLeTan {
    private final PhieuTiepNhan phieu;
    private final String trangThai;
    private final LocalDateTime hanHoanThanh;
    private final int tongHangMuc;
    private final int hangMucXong;
    private final boolean duocQuayLai;

    public HoSoLeTan(PhieuTiepNhan phieu, String trangThai, LocalDateTime han,
                     int tongHangMuc, int hangMucXong, boolean duocQuayLai) {
        this.phieu = phieu;
        this.trangThai = trangThai;
        this.hanHoanThanh = han;
        this.tongHangMuc = tongHangMuc;
        this.hangMucXong = hangMucXong;
        this.duocQuayLai = duocQuayLai;
    }

    public PhieuTiepNhan getPhieu() {
        return phieu;
    }
    public String getTrangThai() {
        return trangThai;
    }
    public LocalDateTime getHanHoanThanh() {
        return hanHoanThanh;
    }
    public int getTongHangMuc() {
        return tongHangMuc;
    }
    public int getHangMucXong() {
        return hangMucXong;
    }
    public boolean isDuocQuayLai() {
        return duocQuayLai;
    }
    public boolean isTreHen() {
        return hanHoanThanh != null && hanHoanThanh.isBefore(LocalDateTime.now())
                && !"DA_BAN_GIAO".equals(trangThai) && !"DA_HUY".equals(trangThai);
    }

    public static String tenTrangThai(String ma) {
        if (ma == null) {
            return "Chưa có";
        }
        return switch (ma) {
            case "CHO_KIEM_TRA" -> "Chờ kiểm tra";
            case "DANG_KIEM_TRA" -> "Đang kiểm tra";
            case "CHO_BAO_GIA" -> "Chờ báo giá";
            case "CHO_DUYET_GIA" -> "Chờ khách duyệt giá";
            case "DANG_SUA_CHUA", "DANG_SUA" -> "Đang sửa chữa";
            case "CHO_NGHIEM_THU" -> "Chờ nghiệm thu";
            case "CHO_THANH_TOAN" -> "Chờ thanh toán / bàn giao";
            case "DA_BAN_GIAO" -> "Đã bàn giao";
            case "DA_HUY" -> "Đã hủy";
            case "HANG_CHO" -> "Hàng chờ";
            case "DA_PHAN_CONG", "DA_GIAO" -> "Đã phân công";
            case "DA_KIEM_TRA", "HOAN_TAT", "HOAN_THANH" -> "Hoàn thành";
            case "CHO_SUA" -> "Chờ sửa";
            case "CAN_SUA_LAI" -> "Cần sửa lại";
            case "DAT" -> "Đạt";
            case "CHUA_DAT" -> "Chưa đạt";
            case "CHUA_NGHIEM_THU" -> "Chưa nghiệm thu";
            case "NHAP" -> "Nháp";
            case "CHO_KHACH_DUYET" -> "Chờ khách duyệt";
            case "DA_DUYET_TOAN_PHAN" -> "Đồng ý toàn phần";
            case "DA_DUYET_MOT_PHAN" -> "Đồng ý một phần";
            case "YEU_CAU_SUA" -> "Yêu cầu sửa báo giá";
            case "TU_CHOI" -> "Từ chối";
            case "DA_THANH_TOAN" -> "Đã thanh toán";
            case "MIEN_THU_0D" -> "Miễn thu 0 đ";
            case "THANH_CONG" -> "Thành công";
            case "CHO_XAC_NHAN" -> "Chờ xác nhận";
            case "THAT_BAI" -> "Thất bại";
            case "DANG_XU_LY" -> "Đang xử lý";
            case "CHO_LAP_HD" -> "Chờ lập hóa đơn";
            case "TRE_HEN" -> "Trễ hẹn giao";
            case "CHO_BAN_GIAO" -> "Chờ bàn giao xe";
            case "HOM_NAY" -> "Tiếp nhận hôm nay";
            case "CHINH" -> "Hóa đơn chính";
            case "BO_SUNG" -> "Hóa đơn bổ sung";
            case "MIEN_THU" -> "Hóa đơn miễn thu";
            case "BINH_THUONG" -> "Bình thường";
            case "CAN_SUA" -> "Cần sửa";
            case "CAN_THAY" -> "Cần thay";
            case "CHUA_KIEM_TRA" -> "Chưa kiểm tra";
            default -> ma;
        };
    }
}
