package entity;

import java.time.LocalDateTime;
import java.util.Objects;

/** Một hạng mục công việc trong phiếu sửa chữa. */
public class ChiTietSuaChua {
    private String maChiTietSC;
    private PhieuSuaChua phieuSuaChua;
    private DichVu dichVu;
    private KyNang kyNangYeuCau;
    private String tenHangMuc;
    private long donGiaCong;
    private int thoiGianDuKienPhut;
    private NhanVien thoThucHien;
    private String trangThaiPhanCong;
    private LocalDateTime thoiDiemDuKienBatDau;
    private LocalDateTime thoiDiemDuKienXong;
    private String trangThaiSua;
    private String ketQuaNghiemThu;
    private String lyDoChuaDat;
    private int soLanSuaLai;
    private boolean phatSinh;

    public ChiTietSuaChua() { }
    public ChiTietSuaChua(String maChiTietSC, PhieuSuaChua phieuSuaChua, DichVu dichVu,
            KyNang kyNangYeuCau, String tenHangMuc, long donGiaCong, int thoiGianDuKienPhut,
            NhanVien thoThucHien, String trangThaiPhanCong, LocalDateTime thoiDiemDuKienBatDau,
            LocalDateTime thoiDiemDuKienXong, String trangThaiSua, String ketQuaNghiemThu,
            String lyDoChuaDat, int soLanSuaLai, boolean phatSinh) {
        setMaChiTietSC(maChiTietSC);
        setPhieuSuaChua(phieuSuaChua);
        setDichVu(dichVu);
        setKyNangYeuCau(kyNangYeuCau);
        setTenHangMuc(tenHangMuc);
        setDonGiaCong(donGiaCong);
        setThoiGianDuKienPhut(thoiGianDuKienPhut);
        setThoThucHien(thoThucHien);
        setTrangThaiPhanCong(trangThaiPhanCong);
        setThoiDiemDuKienBatDau(thoiDiemDuKienBatDau);
        setThoiDiemDuKienXong(thoiDiemDuKienXong);
        setTrangThaiSua(trangThaiSua);
        setKetQuaNghiemThu(ketQuaNghiemThu);
        setLyDoChuaDat(lyDoChuaDat);
        setSoLanSuaLai(soLanSuaLai);
        setPhatSinh(phatSinh);
    }
    public String getMaChiTietSC() {
        return maChiTietSC;
    }
    public void setMaChiTietSC(String v) {
        maChiTietSC = batBuoc(v, "Mã chi tiết sửa chữa");
    }
    public PhieuSuaChua getPhieuSuaChua() {
        return phieuSuaChua;
    }
    public void setPhieuSuaChua(PhieuSuaChua v) {
        if (v == null)
            throw new IllegalArgumentException("Phiếu sửa chữa không được trống.");
        phieuSuaChua = v;
    }
    public DichVu getDichVu() {
        return dichVu;
    }
    public void setDichVu(DichVu v) {
        dichVu = v;
    }
    public KyNang getKyNangYeuCau() {
        return kyNangYeuCau;
    }
    public void setKyNangYeuCau(KyNang v) {
        kyNangYeuCau = v;
    }
    public String getTenHangMuc() {
        return tenHangMuc;
    }
    public void setTenHangMuc(String v) {
        tenHangMuc = batBuoc(v, "Tên hạng mục");
    }
    public long getDonGiaCong() {
        return donGiaCong;
    }
    public void setDonGiaCong(long v) {
        if (v < 0)
            throw new IllegalArgumentException("Đơn giá công không được âm.");
        donGiaCong = v;
    }
    public int getThoiGianDuKienPhut() {
        return thoiGianDuKienPhut;
    }
    public void setThoiGianDuKienPhut(int v) {
        if (v <= 0)
            throw new IllegalArgumentException("Thời gian dự kiến phải lớn hơn 0.");
        thoiGianDuKienPhut = v;
    }
    public NhanVien getThoThucHien() {
        return thoThucHien;
    }
    public void setThoThucHien(NhanVien v) {
        thoThucHien = v;
    }
    public String getTrangThaiPhanCong() {
        return trangThaiPhanCong;
    }
    public void setTrangThaiPhanCong(String v) {
        trangThaiPhanCong = batBuoc(v, "Trạng thái phân công");
    }
    public LocalDateTime getThoiDiemDuKienBatDau() {
        return thoiDiemDuKienBatDau;
    }
    public void setThoiDiemDuKienBatDau(LocalDateTime v) {
        thoiDiemDuKienBatDau = v;
    }
    public LocalDateTime getThoiDiemDuKienXong() {
        return thoiDiemDuKienXong;
    }
    public void setThoiDiemDuKienXong(LocalDateTime v) {
        thoiDiemDuKienXong = v;
    }
    public String getTrangThaiSua() {
        return trangThaiSua;
    }
    public void setTrangThaiSua(String v) {
        trangThaiSua = batBuoc(v, "Trạng thái sửa");
    }
    public String getKetQuaNghiemThu() {
        return ketQuaNghiemThu;
    }
    public void setKetQuaNghiemThu(String v) {
        ketQuaNghiemThu = batBuoc(v, "Kết quả nghiệm thu");
    }
    public String getLyDoChuaDat() {
        return lyDoChuaDat;
    }
    public void setLyDoChuaDat(String v) {
        lyDoChuaDat = v == null ? "" : v.trim();
    }
    public int getSoLanSuaLai() {
        return soLanSuaLai;
    }
    public void setSoLanSuaLai(int v) {
        if (v < 0)
            throw new IllegalArgumentException("Số lần sửa lại không được âm.");
        soLanSuaLai = v;
    }
    public boolean isPhatSinh() {
        return phatSinh;
    }
    public void setPhatSinh(boolean v) {
        phatSinh = v;
    }
    @Override public boolean equals(Object o) {
        return this == o || o instanceof ChiTietSuaChua && maChiTietSC != null && maChiTietSC.equals(((ChiTietSuaChua) o).maChiTietSC);
    }
    @Override public int hashCode() {
        return Objects.hashCode(maChiTietSC);
    }
    private String batBuoc(String v, String f) {
        if (v == null || v.isBlank())
            throw new IllegalArgumentException(f + " không được để trống.");
        return v.trim();
    }
}