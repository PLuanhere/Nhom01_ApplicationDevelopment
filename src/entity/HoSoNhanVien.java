package entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Ho so tong hop cua mot nhan vien (chuan OOP tham chieu nguyen doi tuong NhanVien, TaiKhoan, KyNang).
 */
public class HoSoNhanVien {

    private final NhanVien nhanVien;
    private final TaiKhoan taiKhoan;
    private final List<KyNang> danhSachKyNang;
    private final String trangThaiVanHanh;

    /**
     * Khoi tao ho so tong hop nhan vien cho man hinh Quan ly Nhan vien & Ky nang (04.3).
     *
     * @param nhanVien doi tuong nhan vien
     * @param taiKhoan tai khoan dang nhap tuong ung
     * @param danhSachKyNang danh sach ky nang chuyen mon cua nhan vien
     * @param trangThaiVanHanh trang thai van hanh hien thi (Dang kiem tra, Dang sua, San sang, Dang truc, TK bi khoa, Da nghi)
     */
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

    /**
     * Noi ten cac ky nang bang dau cham giua de hien thi gon tren bang.
     *
     * @return chuoi ky nang phan cong hoac "Chưa gán kỹ năng"
     */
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
}
