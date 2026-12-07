package entity;

import java.time.LocalDateTime;
import java.util.List;

// Dữ liệu đối chiếu của màn 02.7, lấy từ phiếu quay lại và lịch sử của phiếu gốc.
public class HoSoXeQuayLai {
    // Các hướng xử lý dùng chung giữa giao diện và DAO.
    public enum HuongXuLy {
        BAO_HANH("Liên quan lần sửa trước → Chuyển Quản lý duyệt bảo hành"),
        PHAT_SINH("Phát sinh mới → Lập báo giá phần phát sinh mới"),
        KET_HOP("Có phần liên quan lần sửa trước & có phần phát sinh mới → Chuyển Quản lý duyệt");

        private final String ten;

        HuongXuLy(String ten) {
            this.ten = ten;
        }

        @Override
        public String toString() {
            return ten;
        }
    }

    private final PhieuTiepNhan phieu;
    private final LocalDateTime ngayBanGiaoGoc;
    private final List<ChiTietSuaChua> hangMucGoc;
    private final HoaDonDoiChieu hoaDonGoc;
    private final String ketLuan;
    private final boolean duocKiemTra;
    private final HuongXuLy huongXuLyDaLuu;
    private final String trangThaiDuyet;
    private final boolean duocLapBaoGiaSauDuyet;

    public HoSoXeQuayLai(PhieuTiepNhan phieu, LocalDateTime ngayBanGiaoGoc, List<ChiTietSuaChua> hangMucGoc,
            HoaDonDoiChieu hoaDonGoc, String ketLuan, boolean duocKiemTra, HuongXuLy huongXuLyDaLuu,
            String trangThaiDuyet, boolean duocLapBaoGiaSauDuyet) {
        this.phieu = phieu;
        this.ngayBanGiaoGoc = ngayBanGiaoGoc;
        this.hangMucGoc = List.copyOf(hangMucGoc);
        this.hoaDonGoc = hoaDonGoc;
        this.ketLuan = ketLuan == null ? "" : ketLuan;
        this.duocKiemTra = duocKiemTra;
        this.huongXuLyDaLuu = huongXuLyDaLuu;
        this.trangThaiDuyet = trangThaiDuyet;
        this.duocLapBaoGiaSauDuyet = duocLapBaoGiaSauDuyet;
    }

    public PhieuTiepNhan getPhieu() {
        return phieu;
    }

    public LocalDateTime getNgayBanGiaoGoc() {
        return ngayBanGiaoGoc;
    }

    public List<ChiTietSuaChua> getHangMucGoc() {
        return hangMucGoc;
    }

    public HoaDonDoiChieu getHoaDonGoc() {
        return hoaDonGoc;
    }

    public String getKetLuan() {
        return ketLuan;
    }

    public boolean isDuocKiemTra() {
        return duocKiemTra;
    }

    public HuongXuLy getHuongXuLyDaLuu() {
        return huongXuLyDaLuu;
    }

    public String getTrangThaiDuyet() {
        return trangThaiDuyet;
    }

    public boolean isDuocLapBaoGiaSauDuyet() {
        return duocLapBaoGiaSauDuyet;
    }

    // Bản đọc hóa đơn lịch sử. Các dòng SQL lưu snapshot và không có khóa dịch vụ, phụ tùng.
    public static class HoaDonDoiChieu {
        private final String maHoaDon;
        private final TrangThaiHoaDon trangThai;
        private final List<DongTien> danhSachDong;

        public HoaDonDoiChieu(String maHoaDon, TrangThaiHoaDon trangThai, List<DongTien> danhSachDong) {
            this.maHoaDon = maHoaDon;
            this.trangThai = trangThai;
            this.danhSachDong = List.copyOf(danhSachDong);
        }

        public String getMaHoaDon() {
            return maHoaDon;
        }

        public TrangThaiHoaDon getTrangThai() {
            return trangThai;
        }

        // Tính từ số lượng và đơn giá, cùng cách làm tròn theo dòng với HoaDon.
        public long tinhTongTien() {
            long tong = 0;
            for (DongTien dong : danhSachDong) {
                tong = Math.addExact(tong, dong.tinhThanhTien());
            }
            return tong;
        }
    }

    // Số lượng và đơn giá lưu trên một dòng hóa đơn gốc.
    public static class DongTien {
        private final double soLuong;
        private final long donGia;
        private final long thueSuatVAT;

        public DongTien(double soLuong, long donGia) {
            this(soLuong, donGia, 0L);
        }

        public DongTien(double soLuong, long donGia, long thueSuatVAT) {
            this.soLuong = soLuong;
            this.donGia = donGia;
            this.thueSuatVAT = TinhTienVAT.kiemTraThueSuat(thueSuatVAT);
        }

        // Giá trị một dòng được suy ra khi hiển thị.
        public long tinhThanhTien() {
            return TinhTienVAT.tongTien(soLuong, donGia, thueSuatVAT);
        }
    }
}
