package entity;

import java.time.LocalDateTime;
import java.util.Objects;

/** Hồ sơ đối chiếu xe quay lại và phê duyệt ngoại lệ (màn 04.7). */
public class HoSoNgoaiLeQuayLai {

    private final PheDuyetNgoaiLe pheDuyet;
    private final PhieuTiepNhan phieuTiepNhan;
    private final PhieuSuaChua phieuSuaChua;
    private final NhanVien nguoiTiepNhan;
    private final NhanVien nhanVienKiemTra;
    private final String tinhTrangBanDau;
    private final String ketLuanKiemTra;
    private final LocalDateTime ngayBanGiaoGoc;
    private final NhanVien thoSuaGoc;
    private final NhanVien nvKiemTraGoc;
    private final HoaDon hoaDonGoc;

    /** Khởi tạo hồ sơ xe quay lại kèm thông tin hồ sơ gốc liên kết. */
    public HoSoNgoaiLeQuayLai(PheDuyetNgoaiLe pheDuyet, PhieuTiepNhan phieuTiepNhan,
                              PhieuSuaChua phieuSuaChua, NhanVien nguoiTiepNhan,
                              NhanVien nhanVienKiemTra, String tinhTrangBanDau, String ketLuanKiemTra,
                              LocalDateTime ngayBanGiaoGoc, NhanVien thoSuaGoc, NhanVien nvKiemTraGoc,
                              HoaDon hoaDonGoc) {
        if (phieuTiepNhan == null) {
            throw new IllegalArgumentException("Phiếu tiếp nhận không được để trống.");
        }
        this.pheDuyet = pheDuyet;
        this.phieuTiepNhan = phieuTiepNhan;
        this.phieuSuaChua = phieuSuaChua;
        this.nguoiTiepNhan = nguoiTiepNhan;
        this.nhanVienKiemTra = nhanVienKiemTra;
        this.tinhTrangBanDau = tinhTrangBanDau == null ? "" : tinhTrangBanDau.trim();
        this.ketLuanKiemTra = ketLuanKiemTra == null ? "" : ketLuanKiemTra.trim();
        this.ngayBanGiaoGoc = ngayBanGiaoGoc;
        this.thoSuaGoc = thoSuaGoc;
        this.nvKiemTraGoc = nvKiemTraGoc;
        this.hoaDonGoc = hoaDonGoc;
    }

    public PheDuyetNgoaiLe getPheDuyet() {
        return pheDuyet;
    }

    public PhieuTiepNhan getPhieuTiepNhan() {
        return phieuTiepNhan;
    }

    public PhieuSuaChua getPhieuSuaChua() {
        return phieuSuaChua;
    }

    public NhanVien getNguoiTiepNhan() {
        return nguoiTiepNhan;
    }

    public NhanVien getNhanVienKiemTra() {
        return nhanVienKiemTra;
    }

    public String getTinhTrangBanDau() {
        return tinhTrangBanDau;
    }

    public String getKetLuanKiemTra() {
        return ketLuanKiemTra;
    }

    public LocalDateTime getNgayBanGiaoGoc() {
        return ngayBanGiaoGoc;
    }

    public NhanVien getThoSuaGoc() {
        return thoSuaGoc;
    }

    public NhanVien getNvKiemTraGoc() {
        return nvKiemTraGoc;
    }

    public HoaDon getHoaDonGoc() {
        return hoaDonGoc;
    }

    /** Trả về mã trạng thái duyệt hiện tại (CHO_DUYET, DA_DUYET, TU_CHOI). */
    public String getTrangThaiDuyet() {
        return pheDuyet == null ? "CHO_DUYET" : pheDuyet.getTrangThai();
    }

    /** Kiểm tra hồ sơ có đang chờ Quản lý phê duyệt hay không. */
    public boolean isChoDuyet() {
        return "CHO_DUYET".equals(getTrangThaiDuyet());
    }

    /** Trả về tên trạng thái duyệt tiếng Việt. */
    public String getTenTrangThaiHienThi() {
        String tt = getTrangThaiDuyet();
        if ("DA_DUYET".equals(tt)) {
            return "Đã phê duyệt";
        }
        if ("TU_CHOI".equals(tt)) {
            return "Từ chối miễn thu";
        }
        return "Chờ Quản lý duyệt";
    }

    /** Trả về tên loại ngoại lệ tiếng Việt. */
    public String getTenLoaiNgoaiLeHienThi() {
        String loai = pheDuyet == null ? "BAO_HANH_MIEN_THU" : pheDuyet.getLoaiNgoaiLe();
        if ("UU_TIEN_QUAY_LAI".equals(loai)) {
            return "Ưu tiên xe quay lại";
        }
        return "Bảo hành miễn thu (0 đ)";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof HoSoNgoaiLeQuayLai)) {
            return false;
        }
        HoSoNgoaiLeQuayLai other = (HoSoNgoaiLeQuayLai) o;
        if (pheDuyet != null && other.pheDuyet != null) {
            return pheDuyet.equals(other.pheDuyet);
        }
        return phieuTiepNhan.equals(other.phieuTiepNhan);
    }

    @Override
    public int hashCode() {
        return pheDuyet != null ? Objects.hashCode(pheDuyet) : Objects.hashCode(phieuTiepNhan);
    }
}
