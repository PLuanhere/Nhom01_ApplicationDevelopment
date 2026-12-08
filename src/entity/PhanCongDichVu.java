package entity;

import java.time.LocalDateTime;

/** Kết quả đọc phân công đã lưu; không lập lịch lại khi mở báo giá. */
public record PhanCongDichVu(String maChiTietSC, DichVu dichVu, KyNang kyNangYeuCau,
                            NhanVien thoThucHien, String trangThaiPhanCong, String trangThaiSua,
                            LocalDateTime batDau, LocalDateTime xong) { }
