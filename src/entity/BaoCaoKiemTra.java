package entity;

import java.util.List;
import java.util.ArrayList;
import java.util.Objects;

// Báo cáo gắn với phiếu tiếp nhận và danh sách hạng mục của phiếu đó.
public class BaoCaoKiemTra {
    private final String maBaoCaoKT;
    private final PhieuTiepNhan phieu;
    private final NhanVien nguoiKiemTra;
    private final long soKm;
    private final String hienTrang;
    private final String ketLuanChung;
    private final boolean hoanTat;
    private final List<ChiTietKiemTra> hangMuc;

    public BaoCaoKiemTra(String maBaoCaoKT, PhieuTiepNhan phieu, NhanVien nguoiKiemTra,
            long soKm, String hienTrang, boolean hoanTat, List<ChiTietKiemTra> hangMuc) {
        this(maBaoCaoKT, phieu, nguoiKiemTra, soKm, hienTrang, "", hoanTat, hangMuc);
    }

    public BaoCaoKiemTra(String maBaoCaoKT, PhieuTiepNhan phieu, NhanVien nguoiKiemTra,
            long soKm, String hienTrang, String ketLuanChung, boolean hoanTat, List<ChiTietKiemTra> hangMuc) {
        this.maBaoCaoKT = maBaoCaoKT;
        this.phieu = phieu;
        this.nguoiKiemTra = nguoiKiemTra;
        this.soKm = soKm;
        this.hienTrang = hienTrang;
        this.ketLuanChung = ketLuanChung == null ? "" : ketLuanChung;
        this.hoanTat = hoanTat;
        this.hangMuc = ganBaoCaoChoHangMuc(hangMuc);
    }

    public String getMaBaoCaoKT() {
        return maBaoCaoKT;
    }

    public PhieuTiepNhan getPhieu() {
        return phieu;
    }
    public NhanVien getNguoiKiemTra() {
        return nguoiKiemTra;
    }
    public long getSoKm() {
        return soKm;
    }
    public String getHienTrang() {
        return hienTrang;
    }

    public String getKetLuanChung() {
        return ketLuanChung;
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

    private List<ChiTietKiemTra> ganBaoCaoChoHangMuc(List<ChiTietKiemTra> danhSachNguon) {
        if (danhSachNguon == null) {
            throw new IllegalArgumentException("Danh sách hạng mục kiểm tra không được để trống.");
        }
        List<ChiTietKiemTra> danhSachDaGan = new ArrayList<>();
        for (ChiTietKiemTra muc : danhSachNguon) {
            if (muc == null) {
                throw new IllegalArgumentException("Hạng mục kiểm tra không được là null.");
            }
            danhSachDaGan.add(new ChiTietKiemTra(muc.getMa(), this, muc.getKhuVuc(), muc.getTen(),
                    muc.isYeuCauKhach(), muc.getTrangThai(), muc.getGhiChu()));
        }
        return List.copyOf(danhSachDaGan);
    }

    @Override
    public boolean equals(Object doiTuong) {
        if (this == doiTuong) {
            return true;
        }
        if (!(doiTuong instanceof BaoCaoKiemTra)) {
            return false;
        }
        BaoCaoKiemTra baoCaoKhac = (BaoCaoKiemTra) doiTuong;
        return maBaoCaoKT != null && maBaoCaoKT.equals(baoCaoKhac.maBaoCaoKT);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(maBaoCaoKT);
    }
}
