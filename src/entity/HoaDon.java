package entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Hóa đơn bất biến về nội dung, hỗ trợ hóa đơn chính, bổ sung và miễn thu 0 đồng.
 */
public class HoaDon {

    private String maHoaDon;
    private PhieuSuaChua phieuSuaChua;
    private HoaDon hoaDonGoc;
    private KhachHang khachHang;
    private Xe xe;
    private LoaiHoaDon loaiHoaDon;
    private TrangThaiHoaDon trangThai;
    private NhanVien nguoiLap;
    private LocalDateTime thoiDiemLap;
    private String ghiChu;
    private List<ChiTietHoaDon> danhSachChiTiet = new ArrayList<>();

    public HoaDon() {
    }

    public HoaDon(String maHoaDon, PhieuSuaChua phieuSuaChua, HoaDon hoaDonGoc, KhachHang khachHang, Xe xe,
                  LoaiHoaDon loaiHoaDon, TrangThaiHoaDon trangThai, NhanVien nguoiLap, LocalDateTime thoiDiemLap,
                  String ghiChu, List<ChiTietHoaDon> danhSachChiTiet) {
        this.maHoaDon = batBuocCoNoiDung(maHoaDon, "Mã hóa đơn");
        this.phieuSuaChua = batBuocCoPhieuSuaChua(phieuSuaChua);
        this.hoaDonGoc = hoaDonGoc;
        this.khachHang = batBuocCoKhachHang(khachHang);
        this.xe = batBuocCoXe(xe);
        this.loaiHoaDon = batBuocCoLoaiHoaDon(loaiHoaDon);
        this.trangThai = batBuocCoTrangThai(trangThai);
        this.nguoiLap = batBuocCoNhanVien(nguoiLap, "Người lập");
        if (thoiDiemLap == null) {
            throw new IllegalArgumentException("Thời điểm lập không được để trống.");
        }
        this.thoiDiemLap = thoiDiemLap;
        this.ghiChu = ghiChu == null ? "" : ghiChu.trim();
        kiemTraLoaiVaTrangThai();
        kiemTraQuanHeHoaDonGoc();
        this.danhSachChiTiet = saoChepDanhSachChiTiet(danhSachChiTiet);
    }

    /**
     * Lập hóa đơn cùng toàn bộ chi tiết trong một lần, bảo đảm mỗi chi tiết tham chiếu
     * đúng object hóa đơn cha mà không cần khóa ngoại dạng String hoặc setter nội dung.
     */
    public static HoaDon lapHoaDon(String maHoaDon, PhieuSuaChua phieuSuaChua, HoaDon hoaDonGoc,
            KhachHang khachHang, Xe xe, LoaiHoaDon loaiHoaDon, TrangThaiHoaDon trangThai,
            NhanVien nguoiLap, LocalDateTime thoiDiemLap, String ghiChu,
            List<DuLieuChiTietHoaDon> duLieuChiTiet) {
        if (duLieuChiTiet == null || duLieuChiTiet.isEmpty()) {
            throw new IllegalArgumentException("Hóa đơn phải có ít nhất một dòng chi tiết.");
        }
        HoaDon hoaDon = new HoaDon(maHoaDon, phieuSuaChua, hoaDonGoc, khachHang, xe,
                loaiHoaDon, trangThai, nguoiLap, thoiDiemLap, ghiChu, List.of());
        List<ChiTietHoaDon> chiTietDaLap = new ArrayList<>();
        for (DuLieuChiTietHoaDon duLieu : duLieuChiTiet) {
            if (duLieu == null) {
                throw new IllegalArgumentException("Dữ liệu một dòng hóa đơn không được là null.");
            }
            chiTietDaLap.add(new ChiTietHoaDon(duLieu.maChiTietHD(), hoaDon, duLieu.loaiDong(),
                    duLieu.tenHangMuc(), duLieu.donViTinh(), duLieu.soLuong(), duLieu.donGia(), duLieu.thueSuatVAT()));
        }
        hoaDon.danhSachChiTiet = chiTietDaLap;
        return hoaDon;
    }

    public String getMaHoaDon() {
        return maHoaDon;
    }

    public PhieuSuaChua getPhieuSuaChua() {
        return phieuSuaChua;
    }

    public HoaDon getHoaDonGoc() {
        return hoaDonGoc;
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

    public NhanVien getNguoiLap() {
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
                tongTien = Math.addExact(tongTien, chiTiet.getThanhTien());
            }
        }
        return tongTien;
    }

    public long getTongTienTruocThue() {
        long tong = 0;
        for (ChiTietHoaDon chiTiet : danhSachChiTiet) {
            tong = Math.addExact(tong, chiTiet.getTienTruocThue());
        }
        return tong;
    }

    public long getTongTienVAT() {
        long tong = 0;
        for (ChiTietHoaDon chiTiet : danhSachChiTiet) {
            tong = Math.addExact(tong, chiTiet.getTienVAT());
        }
        return tong;
    }

    public void danhDauDaThanhToan() {
        if (trangThai != TrangThaiHoaDon.CHO_THANH_TOAN) {
            throw new IllegalStateException("Chỉ hóa đơn chờ thanh toán mới được chuyển sang đã thanh toán.");
        }
        trangThai = TrangThaiHoaDon.DA_THANH_TOAN;
    }

    @Override
    public boolean equals(Object doiTuong) {
        if (this == doiTuong) {
            return true;
        }
        if (!(doiTuong instanceof HoaDon)) {
            return false;
        }
        HoaDon hoaDonKhac = (HoaDon) doiTuong;
        return maHoaDon != null && maHoaDon.equals(hoaDonKhac.maHoaDon);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(maHoaDon);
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
            if (chiTiet.getHoaDon() == null || !maHoaDon.equals(chiTiet.getHoaDon().getMaHoaDon())) {
                throw new IllegalArgumentException("Chi tiết hóa đơn phải thuộc đúng mã hóa đơn " + maHoaDon + ".");
            }
            banSao.add(new ChiTietHoaDon(
                    chiTiet.getMaChiTietHD(),
                    this,
                    chiTiet.getLoaiDong(),
                    chiTiet.getTenHangMuc(),
                    chiTiet.getDonViTinh(),
                    chiTiet.getSoLuong(),
                    chiTiet.getDonGia(),
                    chiTiet.getThueSuatVAT()));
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
        if (loaiHoaDon == LoaiHoaDon.BO_SUNG && hoaDonGoc == null) {
            throw new IllegalArgumentException("Hóa đơn bổ sung phải tham chiếu hóa đơn gốc.");
        }
        if (loaiHoaDon == LoaiHoaDon.CHINH && hoaDonGoc != null) {
            throw new IllegalArgumentException("Hóa đơn chính không được tham chiếu hóa đơn gốc.");
        }
        if (hoaDonGoc != null && maHoaDon.equals(hoaDonGoc.getMaHoaDon())) {
            throw new IllegalArgumentException("Hóa đơn không được tham chiếu chính nó làm hóa đơn gốc.");
        }
    }

    private String batBuocCoNoiDung(String giaTri, String tenTruong) {
        if (giaTri == null || giaTri.isBlank()) {
            throw new IllegalArgumentException(tenTruong + " không được để trống.");
        }
        return giaTri.trim();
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

    private PhieuSuaChua batBuocCoPhieuSuaChua(PhieuSuaChua giaTri) {
        if (giaTri == null || giaTri.getMaPhieuSC() == null || giaTri.getMaPhieuSC().isBlank()) {
            throw new IllegalArgumentException("Phiếu sửa chữa của hóa đơn không hợp lệ.");
        }
        return giaTri;
    }

    private NhanVien batBuocCoNhanVien(NhanVien giaTri, String tenTruong) {
        if (giaTri == null || giaTri.getMaNhanVien() == null || giaTri.getMaNhanVien().isBlank()) {
            throw new IllegalArgumentException(tenTruong + " không hợp lệ.");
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