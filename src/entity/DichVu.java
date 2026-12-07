package entity;

import java.util.Objects;

/** Dịch vụ sửa chữa trong danh mục của garage. */
public class DichVu {
    private String maDichVu;
    private String tenDichVu;
    private String nhomDichVu;
    private KyNang kyNang;
    private String donViTinh;
    private long donGia;
    private int thoiGianDuKienPhut;
    private String moTa;
    private boolean hoatDong;
    /** Phần trăm x 1000: 8.25% = 8250. */
    private long thueSuatVAT = 0L;

    public DichVu() { }
    public DichVu(String maDichVu, String tenDichVu, String nhomDichVu, KyNang kyNang,
                  String donViTinh, long donGia, int thoiGianDuKienPhut, String moTa, boolean hoatDong) {
        setMaDichVu(maDichVu);
        setTenDichVu(tenDichVu);
        setNhomDichVu(nhomDichVu);
        setKyNang(kyNang);
        setDonViTinh(donViTinh);
        setDonGia(donGia);
        setThoiGianDuKienPhut(thoiGianDuKienPhut);
        setMoTa(moTa);
        setHoatDong(hoatDong);
    }
    public String getMaDichVu() {
        return maDichVu;
    }
    public void setMaDichVu(String v) {
        maDichVu = batBuoc(v, "Mã dịch vụ");
    }
    public String getTenDichVu() {
        return tenDichVu;
    }
    public void setTenDichVu(String v) {
        tenDichVu = batBuoc(v, "Tên dịch vụ");
    }
    public String getNhomDichVu() {
        return nhomDichVu;
    }
    public void setNhomDichVu(String v) {
        nhomDichVu = batBuoc(v, "Nhóm dịch vụ");
    }
    public KyNang getKyNang() {
        return kyNang;
    }
    public void setKyNang(KyNang v) {
        kyNang = v;
    }
    public String getDonViTinh() {
        return donViTinh;
    }
    public void setDonViTinh(String v) {
        donViTinh = batBuoc(v, "Đơn vị tính");
    }
    public long getDonGia() {
        return donGia;
    }
    public void setDonGia(long v) {
        if (v < 0)
            throw new IllegalArgumentException("Đơn giá không được âm.");
        donGia = v;
    }
    public int getThoiGianDuKienPhut() {
        return thoiGianDuKienPhut;
    }
    public void setThoiGianDuKienPhut(int v) {
        if (v <= 0)
            throw new IllegalArgumentException("Thời gian dự kiến phải lớn hơn 0.");
        thoiGianDuKienPhut = v;
    }
    public String getMoTa() {
        return moTa;
    }
    public void setMoTa(String v) {
        moTa = v == null ? "" : v.trim();
    }
    public boolean isHoatDong() {
        return hoatDong;
    }
    public void setHoatDong(boolean v) {
        hoatDong = v;
    }
    @Override public boolean equals(Object o) {
        return this == o || o instanceof DichVu && maDichVu != null && maDichVu.equals(((DichVu) o).maDichVu);
    }
    @Override public int hashCode() {
        return Objects.hashCode(maDichVu);
    }
    private String batBuoc(String v, String f) {
        if (v == null || v.isBlank())
            throw new IllegalArgumentException(f + " không được để trống.");
        return v.trim();
    }
    public DichVu(String maDichVu, String tenDichVu, String nhomDichVu, KyNang kyNang,
                  String donViTinh, long donGia, int thoiGianDuKienPhut, String moTa, boolean hoatDong,
                  long thueSuatVAT) {
        this(maDichVu, tenDichVu, nhomDichVu, kyNang, donViTinh, donGia, thoiGianDuKienPhut, moTa, hoatDong);
        setThueSuatVAT(thueSuatVAT);
    }

    public long getThueSuatVAT() {
        return thueSuatVAT;
    }

    public void setThueSuatVAT(long v) {
        thueSuatVAT = TinhTienVAT.kiemTraThueSuat(v);
    }
}
