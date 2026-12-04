package entity;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Hồ sơ tổng hợp một xe đang xử lý trong xưởng (màn 04.2). */
public class HoSoXeTrongXuong {

    private final PhieuTiepNhan phieuTiepNhan;
    private final PhieuSuaChua phieuSuaChua;
    private final NhanVien nguoiPhuTrach;
    private final String trangThaiHoSo;
    private final String trangThaiPhanCongKT;
    private final LocalDateTime hanGiao;
    private final String vanDeDangVuong;
    private final int tongHangMuc;
    private final int soHangMucXong;
    private final int soHangMucHangCho;
    private final int soHangMucSuaLai;
    private final int soPhatSinhChoDuyet;
    private final List<ChiTietSuaChua> danhSachHangMuc;

    /** Khởi tạo hồ sơ xe đang trong xưởng. */
    public HoSoXeTrongXuong(PhieuTiepNhan phieuTiepNhan, PhieuSuaChua phieuSuaChua, NhanVien nguoiPhuTrach,
                            String trangThaiHoSo, String trangThaiPhanCongKT, LocalDateTime hanGiao,
                            String vanDeDangVuong, int tongHangMuc, int soHangMucXong,
                            int soHangMucHangCho, int soHangMucSuaLai, int soPhatSinhChoDuyet,
                            List<ChiTietSuaChua> danhSachHangMuc) {
        if (phieuTiepNhan == null) {
            throw new IllegalArgumentException("Phiếu tiếp nhận không được để trống.");
        }
        this.phieuTiepNhan = phieuTiepNhan;
        this.phieuSuaChua = phieuSuaChua;
        this.nguoiPhuTrach = nguoiPhuTrach;
        this.trangThaiHoSo = trangThaiHoSo == null ? "" : trangThaiHoSo.trim();
        this.trangThaiPhanCongKT = trangThaiPhanCongKT == null ? "" : trangThaiPhanCongKT.trim();
        this.hanGiao = hanGiao;
        this.vanDeDangVuong = vanDeDangVuong == null ? "" : vanDeDangVuong.trim();
        this.tongHangMuc = Math.max(0, tongHangMuc);
        this.soHangMucXong = Math.max(0, soHangMucXong);
        this.soHangMucHangCho = Math.max(0, soHangMucHangCho);
        this.soHangMucSuaLai = Math.max(0, soHangMucSuaLai);
        this.soPhatSinhChoDuyet = Math.max(0, soPhatSinhChoDuyet);
        this.danhSachHangMuc = danhSachHangMuc == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(danhSachHangMuc));
    }

    public PhieuTiepNhan getPhieuTiepNhan() {
        return phieuTiepNhan;
    }

    public PhieuSuaChua getPhieuSuaChua() {
        return phieuSuaChua;
    }

    public NhanVien getNguoiPhuTrach() {
        return nguoiPhuTrach;
    }

    public String getTrangThaiHoSo() {
        return trangThaiHoSo;
    }

    public String getTrangThaiPhanCongKT() {
        return trangThaiPhanCongKT;
    }

    public LocalDateTime getHanGiao() {
        return hanGiao;
    }

    public String getVanDeDangVuong() {
        return vanDeDangVuong;
    }

    public int getTongHangMuc() {
        return tongHangMuc;
    }

    public int getSoHangMucXong() {
        return soHangMucXong;
    }

    public int getSoHangMucHangCho() {
        return soHangMucHangCho;
    }

    public int getSoHangMucSuaLai() {
        return soHangMucSuaLai;
    }

    public int getSoPhatSinhChoDuyet() {
        return soPhatSinhChoDuyet;
    }

    public List<ChiTietSuaChua> getDanhSachHangMuc() {
        return danhSachHangMuc;
    }

    /** Kiểm tra xe đã quá giờ hẹn giao tại thời điểm hiện tại hay chưa. */
    public boolean isTreHen(LocalDateTime hienTai) {
        return hanGiao != null && hienTai != null && hanGiao.isBefore(hienTai);
    }

    /** Tính số phút trễ so với giờ hẹn giao. */
    public long tinhSoPhutTre(LocalDateTime hienTai) {
        if (!isTreHen(hienTai)) {
            return 0;
        }
        return Math.max(1, Duration.between(hanGiao, hienTai).toMinutes());
    }

    /** Kiểm tra xe có đang vướng hàng chờ thợ, kiểm tra hoặc phát sinh chờ duyệt hay không. */
    public boolean isDangChoThoHoacVatTu() {
        return "HANG_CHO".equals(trangThaiPhanCongKT)
                || soHangMucHangCho > 0
                || soPhatSinhChoDuyet > 0;
    }

    /** Trả về tên bước hiện tại tiếng Việt dễ hiểu. */
    public String getBuocHienTaiHienThi() {
        if ("CHO_KIEM_TRA".equals(trangThaiHoSo)) {
            return "HANG_CHO".equals(trangThaiPhanCongKT) ? "Hàng chờ kiểm tra" : "Chờ kiểm tra";
        }
        if ("DANG_KIEM_TRA".equals(trangThaiHoSo)) {
            return "Đang kiểm tra";
        }
        if ("CHO_BAO_GIA".equals(trangThaiHoSo)) {
            return "Chờ lập báo giá";
        }
        if ("CHO_DUYET_GIA".equals(trangThaiHoSo)) {
            return "Chờ khách duyệt giá";
        }
        if ("DANG_SUA_CHUA".equals(trangThaiHoSo)) {
            if (phieuSuaChua != null && "CAN_SUA_LAI".equals(phieuSuaChua.getTrangThai())) {
                return "Cần sửa lại";
            }
            return "Đang sửa chữa";
        }
        if ("CHO_NGHIEM_THU".equals(trangThaiHoSo)) {
            return "Chờ nghiệm thu";
        }
        if ("CHO_THANH_TOAN".equals(trangThaiHoSo)) {
            return "Chờ thu tiền & giao";
        }
        return trangThaiHoSo;
    }

    /** Định dạng thời gian trễ ngắn gọn (ví dụ: Trễ 1 giờ 15 phút). */
    public String getChuoiThoiGianTre(LocalDateTime hienTai) {
        long phut = tinhSoPhutTre(hienTai);
        if (phut <= 0) {
            return "";
        }
        long gio = phut / 60;
        long phutDu = phut % 60;
        if (gio <= 0) {
            return "Trễ " + phut + " phút";
        }
        if (phutDu == 0) {
            return "Trễ " + gio + " giờ";
        }
        return "Trễ " + gio + "g " + phutDu + "p";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof HoSoXeTrongXuong)) {
            return false;
        }
        HoSoXeTrongXuong other = (HoSoXeTrongXuong) o;
        return phieuTiepNhan.equals(other.phieuTiepNhan);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(phieuTiepNhan);
    }
}
