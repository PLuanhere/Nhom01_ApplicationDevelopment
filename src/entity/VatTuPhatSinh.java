package entity;

/** Số lượng và giá vật tư đã ghi nhận riêng cho một đề xuất phát sinh. */
public record VatTuPhatSinh(PhuTung phuTung, double soLuong, long donGia) {
    public VatTuPhatSinh {
        if (phuTung == null || phuTung.getMaPhuTung() == null) {
            throw new IllegalArgumentException("Chọn vật tư cho dòng phát sinh.");
        }
        new ChiTietBaoGia(null, null, null, phuTung, phuTung.getTenPhuTung(),
                phuTung.getDonViTinh(), soLuong, donGia, true);
    }

    public long thanhTien() {
        return TinhTienVAT.tienTruocThue(soLuong, donGia);
    }
}
