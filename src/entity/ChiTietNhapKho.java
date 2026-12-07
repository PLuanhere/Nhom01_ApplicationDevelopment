package entity;

import java.util.Objects;

/** Thực thể Chi tiết phiếu nhập kho. */
public class ChiTietNhapKho {

    private PhieuNhapKho phieuNhapKho;
    private PhuTung phuTung;
    private double soLuong;
    private long donGiaNhap;

    public ChiTietNhapKho() {
    }

    public ChiTietNhapKho(PhieuNhapKho phieuNhapKho, PhuTung phuTung, double soLuong, long donGiaNhap) {
        setPhieuNhapKho(phieuNhapKho);
        setPhuTung(phuTung);
        setSoLuong(soLuong);
        setDonGiaNhap(donGiaNhap);
    }

    public PhieuNhapKho getPhieuNhapKho() {
        return phieuNhapKho;
    }

    public void setPhieuNhapKho(PhieuNhapKho phieuNhapKho) {
        this.phieuNhapKho = phieuNhapKho;
    }

    public PhuTung getPhuTung() {
        return phuTung;
    }

    public void setPhuTung(PhuTung phuTung) {
        if (phuTung == null) {
            throw new IllegalArgumentException("Phụ tùng nhập kho không được để trống.");
        }
        this.phuTung = phuTung;
    }

    public double getSoLuong() {
        return soLuong;
    }

    public void setSoLuong(double soLuong) {
        if (!Double.isFinite(soLuong) || soLuong <= 0) {
            throw new IllegalArgumentException("Số lượng nhập phải lớn hơn 0.");
        }
        this.soLuong = TinhTienVAT.soLuongPhanTram(soLuong) / 100.0;
    }

    public long getDonGiaNhap() {
        return donGiaNhap;
    }

    public void setDonGiaNhap(long donGiaNhap) {
        if (donGiaNhap < 0) {
            throw new IllegalArgumentException("Đơn giá nhập không được âm.");
        }
        this.donGiaNhap = donGiaNhap;
    }

    /** Tính thành tiền của dòng nhập kho. */
    public long getThanhTien() {
        return TinhTienVAT.tienTruocThue(soLuong, donGiaNhap);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ChiTietNhapKho)) {
            return false;
        }
        ChiTietNhapKho other = (ChiTietNhapKho) o;
        return phieuNhapKho != null && phuTung != null
                && phieuNhapKho.equals(other.phieuNhapKho)
                && phuTung.equals(other.phuTung);
    }

    @Override
    public int hashCode() {
        return Objects.hash(phieuNhapKho, phuTung);
    }
}
