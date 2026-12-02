package entity;

import java.util.List;

// Báo cáo gắn với phiếu tiếp nhận và danh sách hạng mục của phiếu đó.
public class BaoCaoKiemTra {
    private final PhieuTiepNhan phieu;
    private final long soKm;
    private final String hienTrang;
    private final boolean hoanTat;
    private final List<ChiTietKiemTra> hangMuc;

    public BaoCaoKiemTra(PhieuTiepNhan phieu, long soKm, String hienTrang,
            boolean hoanTat, List<ChiTietKiemTra> hangMuc) {
        this.phieu = phieu;
        this.soKm = soKm;
        this.hienTrang = hienTrang;
        this.hoanTat = hoanTat;
        this.hangMuc = List.copyOf(hangMuc);
    }

    public PhieuTiepNhan getPhieu() {
        return phieu;
    }
    public long getSoKm() {
        return soKm;
    }
    public String getHienTrang() {
        return hienTrang;
    }
    public boolean isHoanTat() {
        return hoanTat;
    }
    public List<ChiTietKiemTra> getHangMuc() {
        return hangMuc;
    }

    // Chỉ hoàn tất khi có cả phần khách yêu cầu và phần tổng quát, đều đã kiểm tra.
    public boolean duKetQuaDeHoanTat() {
        boolean coYeuCau = false;
        boolean coTongQuat = false;
        for (ChiTietKiemTra muc : hangMuc) {
            if (!muc.daKiemTra() || muc.getGhiChu().isBlank()) {
                return false;
            }
            coYeuCau |= muc.isYeuCauKhach();
            coTongQuat |= !muc.isYeuCauKhach();
        }
        return coYeuCau && coTongQuat;
    }
}
