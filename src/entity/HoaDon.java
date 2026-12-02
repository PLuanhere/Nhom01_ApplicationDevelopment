package entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class HoaDon {

    private String maHoaDon;
    private String maPhieuSC;
    private String maHoaDonGoc;
    private KhachHang khachHang;
    private Xe xe;
    private LoaiHoaDon loaiHoaDon;
    private TrangThaiHoaDon trangThai;
    private String nguoiLap;
    private LocalDateTime thoiDiemLap;
    private String ghiChu;
    private List<ChiTietHoaDon> danhSachChiTiet = new ArrayList<>();

    public HoaDon() {
    }

    public HoaDon(String maHoaDon, String maPhieuSC, String maHoaDonGoc, KhachHang khachHang, Xe xe,
                  LoaiHoaDon loaiHoaDon, TrangThaiHoaDon trangThai, String nguoiLap, LocalDateTime thoiDiemLap,
                  String ghiChu, List<ChiTietHoaDon> danhSachChiTiet) {
        this.maHoaDon = batBuocCoNoiDung(maHoaDon, "Mã hóa đơn");
        this.maPhieuSC = batBuocCoNoiDung(maPhieuSC, "Mã phiếu sửa chữa");
        this.maHoaDonGoc = chuanHoaKhongBatBuoc(maHoaDonGoc);
        this.khachHang = batBuocCoKhachHang(khachHang);
        this.xe = batBuocCoXe(xe);
        this.loaiHoaDon = batBuocCoLoaiHoaDon(loaiHoaDon);
        this.trangThai = batBuocCoTrangThai(trangThai);
        this.nguoiLap = batBuocCoNoiDung(nguoiLap, "Người lập");
        if (thoiDiemLap == null) {
            throw new IllegalArgumentException("Thời điểm lập không được để trống.");
        }
        this.thoiDiemLap = thoiDiemLap;
        this.ghiChu = ghiChu == null ? "" : ghiChu.trim();
        kiemTraLoaiVaTrangThai();
        kiemTraQuanHeHoaDonGoc();
        this.danhSachChiTiet = saoChepDanhSachChiTiet(danhSachChiTiet);
    }

    public String getMaHoaDon() {
        return maHoaDon;
    }

    public String getMaPhieuSC() {
        return maPhieuSC;
    }

    public String getMaHoaDonGoc() {
        return maHoaDonGoc;
    }

    public KhachHang getKhachHang() {
        return khachHang;
    }

    public Xe getXe() {
        return xe;
    }

    public LoaiHoaDon getLoaiHoaDon() {
        return loaiHoaDon;
    }

    public TrangThaiHoaDon getTrangThai() {
        return trangThai;
    }

    public String getNguoiLap() {
        return nguoiLap;
    }

    public LocalDateTime getThoiDiemLap() {
        return thoiDiemLap;
    }

    public String getGhiChu() {
        return ghiChu;
    }

    public List<ChiTietHoaDon> getDanhSachChiTiet() {
        return saoChepDanhSachChiTiet(danhSachChiTiet);
    }

    public long getTongTien() {
        long tongTien = 0;
        for (ChiTietHoaDon chiTiet : danhSachChiTiet) {
            if (chiTiet != null) {
                tongTien += chiTiet.getThanhTien();
            }
        }
        return tongTien;
    }

    public void danhDauDaThanhToan() {
        if (trangThai != TrangThaiHoaDon.CHO_THANH_TOAN) {
            throw new IllegalStateException("Chỉ hóa đơn chờ thanh toán mới được chuyển sang đã thanh toán.");
        }
        trangThai = TrangThaiHoaDon.DA_THANH_TOAN;
    }

    private List<ChiTietHoaDon> saoChepDanhSachChiTiet(List<ChiTietHoaDon> danhSachNguon) {
        List<ChiTietHoaDon> banSao = new ArrayList<>();
        if (danhSachNguon == null) {
            throw new IllegalArgumentException("Danh sách chi tiết hóa đơn không được để trống.");
        }

        for (ChiTietHoaDon chiTiet : danhSachNguon) {
            if (chiTiet == null) {
                throw new IllegalArgumentException("Chi tiết hóa đơn không được là null.");
            }
            if (!maHoaDon.equals(chiTiet.getMaHoaDon())) {
                throw new IllegalArgumentException("Chi tiết hóa đơn phải thuộc đúng mã hóa đơn " + maHoaDon + ".");
            }
            banSao.add(new ChiTietHoaDon(
                    chiTiet.getMaChiTietHD(),
                    chiTiet.getMaHoaDon(),
                    chiTiet.getLoaiDong(),
                    chiTiet.getTenHangMuc(),
                    chiTiet.getDonViTinh(),
                    chiTiet.getSoLuong(),
                    chiTiet.getDonGia()));
        }
        return banSao;
    }

    private void kiemTraLoaiVaTrangThai() {
        if (loaiHoaDon == LoaiHoaDon.MIEN_THU
                && trangThai != TrangThaiHoaDon.MIEN_THU_0D) {
            throw new IllegalArgumentException("Hóa đơn miễn thu phải ở trạng thái miễn thu 0 đồng.");
        }
        if (loaiHoaDon != LoaiHoaDon.MIEN_THU
                && trangThai == TrangThaiHoaDon.MIEN_THU_0D) {
            throw new IllegalArgumentException("Chỉ hóa đơn miễn thu mới có trạng thái miễn thu 0 đồng.");
        }
    }

    private void kiemTraQuanHeHoaDonGoc() {
        if (loaiHoaDon == LoaiHoaDon.BO_SUNG && maHoaDonGoc == null) {
            throw new IllegalArgumentException("Hóa đơn bổ sung phải tham chiếu hóa đơn gốc.");
        }
        if (loaiHoaDon == LoaiHoaDon.CHINH && maHoaDonGoc != null) {
            throw new IllegalArgumentException("Hóa đơn chính không được tham chiếu hóa đơn gốc.");
        }
        if (maHoaDon.equals(maHoaDonGoc)) {
            throw new IllegalArgumentException("Hóa đơn không được tham chiếu chính nó làm hóa đơn gốc.");
        }
    }

    private String batBuocCoNoiDung(String giaTri, String tenTruong) {
        if (giaTri == null || giaTri.isBlank()) {
            throw new IllegalArgumentException(tenTruong + " không được để trống.");
        }
        return giaTri.trim();
    }

    private String chuanHoaKhongBatBuoc(String giaTri) {
        return giaTri == null || giaTri.isBlank() ? null : giaTri.trim();
    }

    private KhachHang batBuocCoKhachHang(KhachHang giaTri) {
        if (giaTri == null || giaTri.getMaKhachHang() == null || giaTri.getMaKhachHang().isBlank()) {
            throw new IllegalArgumentException("Khách hàng của hóa đơn không hợp lệ.");
        }
        return giaTri;
    }

    private Xe batBuocCoXe(Xe giaTri) {
        if (giaTri == null || giaTri.getMaXe() == null || giaTri.getMaXe().isBlank()) {
            throw new IllegalArgumentException("Xe của hóa đơn không hợp lệ.");
        }
        return giaTri;
    }

    private LoaiHoaDon batBuocCoLoaiHoaDon(LoaiHoaDon giaTri) {
        if (giaTri == null) {
            throw new IllegalArgumentException("Loại hóa đơn không được để trống.");
        }
        return giaTri;
    }

    private TrangThaiHoaDon batBuocCoTrangThai(TrangThaiHoaDon giaTri) {
        if (giaTri == null) {
            throw new IllegalArgumentException("Trạng thái hóa đơn không được để trống.");
        }
        return giaTri;
    }
}