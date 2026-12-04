package entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Dữ liệu tổng hợp cho màn hình Tổng quan vận hành xưởng (04.1). */
public class TongQuanXuong {

    private final int soXeTrongXuong;
    private final int soXeTreHen;
    private final int soXeQuayLai30Ngay;
    private final int soNgoaiLeChoDuyet;
    private final long thuTienMatHomNay;
    private final long thuTienMat30Ngay;

    private final int soChoKiemTraHangCho;
    private final int soDangKiemTraChoDuyet;
    private final int soDangSuaChoVatTu;
    private final int soChoThuTienBanGiao;
    private final int soNhanVienDangLam;
    private final int tongNhanVien;

    private final List<HoSoXeTrongXuong> danhSachXeTreHen;
    private final List<PhuTung> danhSachVatTuSapHet;
    private final List<HoSoNgoaiLeQuayLai> danhSachNgoaiLeChoDuyet;

    /** Khởi tạo gói dữ liệu tổng quan vận hành xưởng. */
    public TongQuanXuong(int soXeTrongXuong, int soXeTreHen, int soXeQuayLai30Ngay,
                         int soNgoaiLeChoDuyet, long thuTienMatHomNay, long thuTienMat30Ngay,
                         int soChoKiemTraHangCho, int soDangKiemTraChoDuyet,
                         int soDangSuaChoVatTu, int soChoThuTienBanGiao,
                         int soNhanVienDangLam, int tongNhanVien,
                         List<HoSoXeTrongXuong> danhSachXeTreHen,
                         List<PhuTung> danhSachVatTuSapHet,
                         List<HoSoNgoaiLeQuayLai> danhSachNgoaiLeChoDuyet) {
        this.soXeTrongXuong = Math.max(0, soXeTrongXuong);
        this.soXeTreHen = Math.max(0, soXeTreHen);
        this.soXeQuayLai30Ngay = Math.max(0, soXeQuayLai30Ngay);
        this.soNgoaiLeChoDuyet = Math.max(0, soNgoaiLeChoDuyet);
        this.thuTienMatHomNay = Math.max(0, thuTienMatHomNay);
        this.thuTienMat30Ngay = Math.max(0, thuTienMat30Ngay);
        this.soChoKiemTraHangCho = Math.max(0, soChoKiemTraHangCho);
        this.soDangKiemTraChoDuyet = Math.max(0, soDangKiemTraChoDuyet);
        this.soDangSuaChoVatTu = Math.max(0, soDangSuaChoVatTu);
        this.soChoThuTienBanGiao = Math.max(0, soChoThuTienBanGiao);
        this.soNhanVienDangLam = Math.max(0, soNhanVienDangLam);
        this.tongNhanVien = Math.max(0, tongNhanVien);
        this.danhSachXeTreHen = danhSachXeTreHen == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(danhSachXeTreHen));
        this.danhSachVatTuSapHet = danhSachVatTuSapHet == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(danhSachVatTuSapHet));
        this.danhSachNgoaiLeChoDuyet = danhSachNgoaiLeChoDuyet == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(danhSachNgoaiLeChoDuyet));
    }

    public int getSoXeTrongXuong() {
        return soXeTrongXuong;
    }

    public int getSoXeTreHen() {
        return soXeTreHen;
    }

    public int getSoXeQuayLai30Ngay() {
        return soXeQuayLai30Ngay;
    }

    public int getSoNgoaiLeChoDuyet() {
        return soNgoaiLeChoDuyet;
    }

    public long getThuTienMatHomNay() {
        return thuTienMatHomNay;
    }

    public long getThuTienMat30Ngay() {
        return thuTienMat30Ngay;
    }

    public int getSoChoKiemTraHangCho() {
        return soChoKiemTraHangCho;
    }

    public int getSoDangKiemTraChoDuyet() {
        return soDangKiemTraChoDuyet;
    }

    public int getSoDangSuaChoVatTu() {
        return soDangSuaChoVatTu;
    }

    public int getSoChoThuTienBanGiao() {
        return soChoThuTienBanGiao;
    }

    public int getSoNhanVienDangLam() {
        return soNhanVienDangLam;
    }

    public int getTongNhanVien() {
        return tongNhanVien;
    }

    public List<HoSoXeTrongXuong> getDanhSachXeTreHen() {
        return danhSachXeTreHen;
    }

    public List<PhuTung> getDanhSachVatTuSapHet() {
        return danhSachVatTuSapHet;
    }

    public List<HoSoNgoaiLeQuayLai> getDanhSachNgoaiLeChoDuyet() {
        return danhSachNgoaiLeChoDuyet;
    }
}
