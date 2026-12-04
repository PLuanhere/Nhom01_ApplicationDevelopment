package entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Hồ sơ tổng hợp gồm Nhân viên, Tài khoản, Kỹ năng và Trạng thái vận hành. */
public class HoSoNhanVien {

    private final NhanVien nhanVien;
    private final TaiKhoan taiKhoan;
    private final List<KyNang> danhSachKyNang;
    private final String trangThaiVanHanh;

    /** Khởi tạo hồ sơ nhân viên cho màn Quản lý nhân sự. */
    public HoSoNhanVien(NhanVien nhanVien, TaiKhoan taiKhoan,
                        List<KyNang> danhSachKyNang, String trangThaiVanHanh) {
        if (nhanVien == null) {
            throw new IllegalArgumentException("Nhân viên không được để trống.");
        }
        this.nhanVien = nhanVien;
        this.taiKhoan = taiKhoan;
        this.danhSachKyNang = danhSachKyNang == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(danhSachKyNang));
        this.trangThaiVanHanh = trangThaiVanHanh == null ? "" : trangThaiVanHanh.trim();
    }

    public NhanVien getNhanVien() {
        return nhanVien;
    }

    public TaiKhoan getTaiKhoan() {
        return taiKhoan;
    }

    public List<KyNang> getDanhSachKyNang() {
        return danhSachKyNang;
    }

    public String getTrangThaiVanHanh() {
        return trangThaiVanHanh;
    }

    /** Nối tên kỹ năng hoặc phạm vi công việc để hiển thị trên bảng. */
    public String getChuoiKyNangHienThi() {
        if (danhSachKyNang.isEmpty()) {
            String vaiTro = taiKhoan != null ? taiKhoan.getVaiTro() : nhanVien.getBoPhan();
            if ("LE_TAN".equals(vaiTro)) {
                return "Tiếp nhận · Hóa đơn · Bàn giao";
            }
            if ("QUAN_LY".equals(vaiTro)) {
                return "Điều hành xưởng · Kho · Ngoại lệ";
            }
            return "Chưa gán kỹ năng";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < danhSachKyNang.size(); i++) {
            if (i > 0) {
                sb.append(" · ");
            }
            sb.append(danhSachKyNang.get(i).getTenKyNang());
        }
        return sb.toString();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof HoSoNhanVien)) {
            return false;
        }
        HoSoNhanVien other = (HoSoNhanVien) o;
        return nhanVien != null && nhanVien.equals(other.nhanVien);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(nhanVien);
    }
}
