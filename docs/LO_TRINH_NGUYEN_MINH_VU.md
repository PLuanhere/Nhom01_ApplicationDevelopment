# Lộ Trình Thực Hiện — Nguyễn Minh Vũ

> **Dự án:** Hệ thống Quản lý Garage Ô tô Đức Dũng — Nhóm 01
> **Phạm vi:** Hóa đơn bất biến, Thanh toán tiền mặt, tab Chuyển khoản, Bàn giao xe, Hóa đơn bổ sung, Thống kê doanh thu và Báo cáo đã lưu.
> **Nhánh được phân công:** `feature/vu-hoadon-vietqr-doanhthu`
> **Tài liệu gốc:** `docs/PHAN_CONG_CONG_VIEC v2.md` và `.agents/skills/`.
> **Nguyên tắc ưu tiên:** Yêu cầu trực tiếp mới nhất → `.agents/skills/` → tài liệu phân công v2 → mã nguồn hiện tại.

---

## 1. Mục tiêu và phạm vi đã chốt

### 1.1. Các màn hình phụ trách

| Mã | Chức năng | Mức triển khai hiện tại |
| :--- | :--- | :--- |
| `01.7` | Lập hóa đơn bất biến | Làm đầy đủ |
| `06.2` | Xem / In hóa đơn chỉ đọc | Làm đầy đủ |
| `01.8` | Thanh toán tiền mặt đủ 100% | Làm đầy đủ |
| `01.9` | Thanh toán chuyển khoản bằng mã QR | Giữ tab UI; tích hợp PayOS làm sau |
| `01.10` | Bàn giao xe | Làm đầy đủ |
| `06.1` | Hoàn tất bàn giao | Làm đầy đủ |
| `06.3` | Xác nhận miễn thu `0 đ` | Làm đầy đủ |
| `06.5` | Hóa đơn bổ sung `HD-xxxx-BS01` | Làm đầy đủ |
| `04.8` | Thống kê doanh thu | Làm đầy đủ phần dữ liệu hiện có, thiết kế sẵn cho chuyển khoản |
| `06.6` | Danh sách giao dịch trong kỳ | Làm đầy đủ |
| `06.7` | Báo cáo đã lưu | Làm đầy đủ |

### 1.2. Thuật ngữ thống nhất

- Tên nghiệp vụ trên UI: **Thanh toán chuyển khoản**.
- Không gọi phương thức này là “Thanh toán online”.
- Không hiển thị “VietQR” như tên nghiệp vụ chính.
- PayOS là nền tảng kỹ thuật sẽ tích hợp ở giai đoạn sau.
- Hai tab thanh toán trên UI:
  1. `Tiền mặt`
  2. `Chuyển khoản`
- Trong giai đoạn hiện tại, tab `Chuyển khoản` chỉ hiển thị trạng thái chờ tích hợp; không tạo QR giả và không ghi giao dịch chuyển khoản giả.

### 1.3. Ngoài phạm vi hiện tại

- Không tích hợp API PayOS ở giai đoạn đầu.
- Không tạo Payment Gateway Simulator VietQR cũ.
- Không tự sửa schema thanh toán sang PayOS khi chưa được nhóm duyệt.
- Không tự sửa các file lõi dùng chung trong commit tính năng lớn.
- Không tạo tầng `Service`, `Controller` hoặc `Repository`.
- Không thêm Maven, Gradle hoặc thư viện `.jar` mới.

---

## 2. Nguồn quy định phải đọc trước khi code

- [x] Đọc `docs/PHAN_CONG_CONG_VIEC v2.md`.
- [x] Đọc `.agents/skills/nghiep-vu-garage/SKILL.md`.
- [x] Đọc `.agents/skills/quy-dinh-code/SKILL.md`.
- [x] Đọc `.agents/skills/quy-trinh-nhom-git/SKILL.md`.
- [x] Đọc `.agents/skills/co-so-du-lieu-sql/SKILL.md`.
- [x] Đọc `.agents/skills/thiet-ke-ui-swing/SKILL.md`.
- [x] Đọc `.agents/skills/bao-mat-va-validate/SKILL.md`.
- [x] Đọc `.agents/skills/kiem-thu-va-chat-luong/SKILL.md`.
- [x] Đọc schema `database/QuanLiGarage.sql`.
- [x] Đọc dữ liệu mẫu `database/DuLieuMau.sql`.

---

## 3. Điều kiện nền tảng trước khi bắt đầu nhánh tính năng

### Bước 0.1 — Không làm việc trực tiếp trên `main`

- [ ] Xác nhận các thay đổi cục bộ hiện tại không phải do mình tạo nhầm.
- [ ] Không xóa hoặc ghi đè thay đổi cục bộ của thành viên khác.
- [ ] Đảm bảo Leader đã chốt nhánh nền ổn định.
- [ ] Từ `main` mới nhất, tạo hoặc chuyển sang nhánh:

```bash
git checkout main
git pull origin main
git checkout -b feature/vu-hoadon-vietqr-doanhthu
```

- [ ] Kiểm tra lại:

```bash
git branch --show-current
git status
```

> Không tự chạy `git commit`, `git push`, `git merge`, `git rebase` hoặc `git reset` bằng AI Agent nếu người dùng chưa yêu cầu trực tiếp.

### Bước 0.2 — Kiểm tra hợp đồng dùng chung

Trước khi viết DAO có Transaction, xác nhận các thành phần dùng chung đã tồn tại:

- [ ] `ConnectDB.KHOA_GIAO_DICH`.
- [ ] `ConnectDB.moKetNoiDocNganHan()`.
- [ ] `utils.SinhMaUtil.sinhMaMoi(...)` đúng chữ ký:

```java
public static String sinhMaMoi(Connection conn, String tenBang, String tenCotMa,
                               String tienTo, int doDaiSo) throws SQLException
```

- [ ] `ThongBaoDAO.taoThongBao(...)` đúng chữ ký:

```java
public void taoThongBao(Connection conn, String nguoiNhan, String tieuDe,
                        String noiDung, String loai, String maLienKet)
        throws SQLException
```

- [ ] `MainFrame.dangKyManHinh(...)` hoạt động.
- [ ] `MainFrame.chuyenManHinh(...)` hoạt động.
- [ ] `MainFrame.lamMoiThongBaoVaTrangThaiSql()` hoạt động.

Nếu thiếu thành phần dùng chung:

1. Không tự sửa lẫn trong commit tính năng lớn.
2. Báo Leader.
3. Tách thành thay đổi nền hoặc PR nhỏ riêng.
4. Cả nhóm cập nhật nhánh nền trước khi tiếp tục.

### Bước 0.3 — Kiểm tra môi trường chạy

- [ ] Java 17 hoạt động.
- [ ] SQL Server đang chạy.
- [ ] Đã chạy `database/QuanLiGarage.sql`.
- [ ] Đã chạy `database/DuLieuMau.sql`.
- [ ] Đăng nhập được bằng tài khoản `letan2` / `Garage@2026!`.
- [ ] Đăng nhập được bằng tài khoản `quanly` / `Garage@2026!` để kiểm tra thống kê.
- [ ] Dự án biên dịch sạch trước khi bắt đầu thay đổi.

---

## 4. Thứ tự xây dựng tổng thể

```text
Khảo sát dữ liệu & trạng thái
→ Entity nền
→ DAO đọc hóa đơn
→ DAO lập hóa đơn bất biến
→ UI lập/xem/in hóa đơn
→ Thanh toán tiền mặt
→ Tab chuyển khoản chờ PayOS
→ Miễn thu 0 đ
→ Bàn giao xe
→ Hóa đơn bổ sung
→ Thống kê doanh thu
→ Giao dịch trong kỳ
→ Báo cáo đã lưu
→ Gắn MainFrame & thông báo
→ Kiểm thử tích hợp
→ PayOS ở giai đoạn sau
```

---

## 5. Giai đoạn 1 — Khảo sát dữ liệu và thiết kế lớp

### Bước 1.1 — Chốt nguồn dữ liệu cho hóa đơn

- [x] Xác định điều kiện hồ sơ đủ lập hóa đơn:
  - `PhieuSuaChua.TrangThai = 'DA_NGHIEM_THU'`.
  - Chưa tồn tại hóa đơn chính cho `MaPhieuSC`.
- [x] Xác định chi phí công từ các `ChiTietSuaChua` đã `DAT`.
- [x] Xác định vật tư tính tiền từ `PhuTungSuDung.SoLuongThucDung`.
- [ ] Xác định phát sinh tính tiền từ `DeXuatPhatSinh.TrangThai = 'DA_DONG_Y'`.
- [x] Xác định thông tin khách hàng và xe từ hồ sơ tiếp nhận.
- [x] Xác định thông tin garage từ `ThongTinGarage`.
- [x] Không dùng số tiền hoặc thông tin đơn vị hardcode.

### Bước 1.2 — Chốt máy trạng thái thuộc phạm vi Vũ

#### Hóa đơn chính

```text
CHO_THANH_TOAN → DA_THANH_TOAN
```

#### Hóa đơn miễn thu

```text
MIEN_THU_0D
```

#### Giao dịch thanh toán

```text
CHO_XAC_NHAN → THANH_CONG | THAT_BAI
```

#### Phiếu sửa chữa

```text
DA_NGHIEM_THU → DA_THANH_TOAN → DA_BAN_GIAO
```

#### Phiếu tiếp nhận

```text
CHO_THANH_TOAN → DA_BAN_GIAO
```

- [x] Entity không cho phép nhảy cóc trạng thái hóa đơn/giao dịch qua các phương thức nghiệp vụ.
- [ ] DAO kiểm tra lại trạng thái trước thao tác ghi, không chỉ dựa vào UI.

### Bước 1.3 — Danh sách Entity dự kiến

- [x] `entity/HoaDon.java`
- [x] `entity/ChiTietHoaDon.java`
- [x] `entity/GiaoDichThanhToan.java`
- [x] `entity/BanGiaoXe.java`
- [x] `entity/BaoCaoLuu.java`
- [x] `entity/ThongTinGarage.java`

Các enum nghiệp vụ đã hoàn thành:

- [x] `entity/LoaiHoaDon.java`.
- [x] `entity/TrangThaiHoaDon.java`.
- [x] `entity/LoaiDongHoaDon.java`.
- [x] `entity/HinhThucThanhToan.java`.
- [x] `entity/TrangThaiGiaoDich.java`.

Các Entity liên quan có thể cần được Leader hoặc thành viên khác chốt dùng chung:

- [ ] `KhachHang.java`
- [ ] `Xe.java`
- [ ] `PhieuTiepNhan.java`
- [ ] `PhieuSuaChua.java`
- [ ] `ChiTietSuaChua.java`
- [ ] `PheDuyetNgoaiLe.java`

### Bước 1.4 — Quy tắc Entity

- [x] Thuộc tính `private`.
- [x] Constructor mặc định.
- [x] Constructor đầy đủ.
- [x] Getter/setter rõ ràng.
- [x] Tiền dùng `long`.
- [x] Số lượng dùng `double`.
- [x] Ngày giờ dùng `LocalDateTime`.
- [x] Không dùng `BigDecimal` nếu chưa được duyệt.
- [x] Không lưu dữ liệu nghiệp vụ bằng `static List`.
- [x] `HoaDon` không có thuộc tính tổng tiền nhập tay.
- [x] `ChiTietHoaDon.getThanhTien()` tính dẫn xuất.
- [x] `HoaDon.getTongTien()` cộng từ danh sách chi tiết.
- [x] `GiaoDichThanhToan.getTienThua()` hoặc logic tương đương phải nhất quán với tiền khách đưa.
- [x] Trạng thái và loại nghiệp vụ dùng enum, không nhận chuỗi sai chính tả.
- [x] `ChiTietHoaDon` chặn số lượng không hợp lệ và đơn giá âm theo constraint SQL.
- [x] `HoaDon` kiểm tra loại/trạng thái, hóa đơn gốc và mã hóa đơn của từng dòng chi tiết.
- [x] Danh sách chi tiết hóa đơn được sao chép sâu, không làm lộ dữ liệu nội bộ.
- [x] `GiaoDichThanhToan` chặn tiền âm, tiền mặt thiếu và miễn thu khác 0 đồng.
- [x] Giao dịch đã `THANH_CONG`/`THAT_BAI` không cho sửa nội dung qua setter.

Kết quả xác minh cuối Giai đoạn 1:

```text
FINAL_BUILD_OK
FINAL_DIFF_CHECK_OK
STEP1_VALIDATION_OK
```

Phần còn lại chuyển sang Giai đoạn 2: kiểm tra trạng thái/quyền từ CSDL, Transaction, chống tạo hoặc thanh toán trùng và không cung cấp API sửa/xóa hóa đơn đã lập.

---

## 6. Giai đoạn 2 — Xây dựng DAO nền

### Bước 2.1 — `HoaDonDAO`

Các chức năng tối thiểu:

- [ ] Tìm danh sách lệnh sửa chữa đủ điều kiện lập hóa đơn.
- [ ] Đếm tổng bản ghi theo bộ lọc.
- [ ] Tìm hóa đơn theo mã.
- [ ] Tải đầy đủ chi tiết hóa đơn.
- [ ] Kiểm tra lệnh đã có hóa đơn chính chưa.
- [ ] Lập hóa đơn chính trong Transaction.
- [ ] Lập hóa đơn miễn thu trong Transaction.
- [ ] Lập hóa đơn bổ sung trong Transaction.
- [ ] Không cung cấp hàm sửa/xóa hóa đơn đã lập.

Transaction lập hóa đơn chính phải:

1. Kiểm tra quyền `LE_TAN`.
2. Kiểm tra `PhieuSuaChua = DA_NGHIEM_THU`.
3. Kiểm tra chưa có hóa đơn chính.
4. Sinh mã hóa đơn trong Transaction.
5. Thêm `HoaDon`.
6. Tổng hợp và sao chép các dòng chi phí thành `ChiTietHoaDon`.
7. Không lưu `TongTien` vào bảng `HoaDon`.
8. Commit toàn bộ hoặc rollback toàn bộ.

### Bước 2.2 — `ThanhToanDAO`

Các chức năng tối thiểu:

- [ ] Lấy số tiền phải thu từ chi tiết hóa đơn/view.
- [ ] Kiểm tra hóa đơn còn được phép thanh toán.
- [ ] Xác nhận thanh toán tiền mặt.
- [ ] Không hỗ trợ thu một phần.
- [ ] Không tạo giao dịch chuyển khoản ở giai đoạn hiện tại.

Transaction tiền mặt phải:

1. Kiểm tra quyền `LE_TAN`.
2. Khóa chống xử lý trùng ở mức logic DAO.
3. Kiểm tra hóa đơn `CHO_THANH_TOAN`.
4. Tính lại số tiền phải thu từ DB.
5. Kiểm tra `SoTienKhachDua >= SoTienPhaiThu`.
6. Sinh mã `GD-xxxx`.
7. Tạo giao dịch `TIEN_MAT`, trạng thái `THANH_CONG`.
8. Tính `TienThua`.
9. Cập nhật `HoaDon.TrangThai = 'DA_THANH_TOAN'`.
10. Chỉ cập nhật `PhieuSuaChua.TrangThai = 'DA_THANH_TOAN'` khi tất cả hóa đơn cần thanh toán đã hoàn tất.
11. Commit hoặc rollback toàn bộ.

### Bước 2.3 — `BanGiaoXeDAO`

Các chức năng tối thiểu:

- [ ] Kiểm tra điều kiện bàn giao.
- [ ] Kiểm tra tất cả hóa đơn của lệnh đã `DA_THANH_TOAN` hoặc `MIEN_THU_0D`.
- [ ] Kiểm tra chưa tồn tại `BanGiaoXe` cho lệnh sửa chữa.
- [ ] Lưu bàn giao trong Transaction.
- [ ] Tải thông tin màn hoàn tất bàn giao.

Transaction bàn giao phải:

1. Kiểm tra quyền `LE_TAN`.
2. Kiểm tra lại trạng thái hóa đơn từ DB.
3. Sinh mã `BGX-xxxx`.
4. Thêm `BanGiaoXe`.
5. Cập nhật `PhieuSuaChua.TrangThai = 'DA_BAN_GIAO'`.
6. Cập nhật `PhieuTiepNhan.TrangThaiHoSo = 'DA_BAN_GIAO'`.
7. Commit hoặc rollback toàn bộ.

### Bước 2.4 — `BaoCaoDAO`

Các chức năng tối thiểu:

- [ ] Lấy KPI doanh thu theo khoảng ngày.
- [ ] Tách doanh thu tiền mặt và chuyển khoản theo dữ liệu hiện có.
- [ ] Lấy doanh thu theo ngày để vẽ biểu đồ.
- [ ] Lấy danh sách giao dịch phân trang.
- [ ] Đếm tổng giao dịch theo bộ lọc.
- [ ] Lưu snapshot `BaoCaoLuu`.
- [ ] Lấy danh sách báo cáo đã lưu phân trang.
- [ ] Mở chi tiết snapshot đã lưu.

### Bước 2.5 — Quy tắc JDBC bắt buộc

- [ ] Dùng `PreparedStatement` với tham số `?`.
- [ ] Không nối trực tiếp dữ liệu người dùng vào SQL.
- [ ] Chỉ đóng `PreparedStatement` và `ResultSet` khi dùng Connection chính.
- [ ] Không đóng Connection chính trong DAO.
- [ ] Transaction nhiều bảng bọc:

```java
synchronized (ConnectDB.KHOA_GIAO_DICH) {
    Connection conn = ConnectDB.getInstance().getConnection();
    try {
        conn.setAutoCommit(false);
        // Các bước nghiệp vụ
        conn.commit();
    } catch (SQLException ex) {
        conn.rollback();
        throw ex;
    } finally {
        conn.setAutoCommit(true);
    }
}
```

- [ ] Tác vụ đọc nền dùng `moKetNoiDocNganHan()`.
- [ ] Truy vấn danh sách dùng SQL `OFFSET ... FETCH NEXT 10 ROWS ONLY`.

---

## 7. Giai đoạn 3 — Màn `01.7` Lập hóa đơn bất biến

### Bước 3.1 — Thiết kế UI

- [ ] Tạo Panel trong `src/ui/screen/letan/`.
- [ ] Tái sử dụng `ThemeFlatLaf`.
- [ ] Tái sử dụng `TheBoGocPanel` và `NhanBoGocLabel`.
- [ ] Có banner hướng dẫn bước hiện tại và bước kế tiếp.
- [ ] Có bảng hồ sơ đã nghiệm thu đủ điều kiện lập hóa đơn.
- [ ] Có tìm kiếm và tối đa 2–3 bộ lọc cần thiết.
- [ ] Có `PhanTrangPanel`, 10 dòng/trang.
- [ ] Có khu vực xem trước chi phí trước khi lập.
- [ ] Hiển thị rõ công, vật tư thực dùng và phát sinh đã duyệt.
- [ ] Nút `Lập hóa đơn` chỉ bật khi hồ sơ hợp lệ.

### Bước 3.2 — Hành vi bắt buộc

- [ ] Kiểm tra người dùng đang đăng nhập.
- [ ] Kiểm tra vai trò `LE_TAN`.
- [ ] Khi bấm lập hóa đơn, khóa nút ngay.
- [ ] Hiển thị xác nhận: hóa đơn sau khi lập không thể thêm/sửa/xóa.
- [ ] Gọi DAO trên Thread nền đơn giản nếu truy vấn có thể chậm.
- [ ] Cập nhật Swing qua EDT.
- [ ] Khi thành công, tải lại danh sách và chuyển sang xem hóa đơn.
- [ ] Khi lỗi, hiện thông báo tiếng Việt rõ ràng và mở lại nút.

---

## 8. Giai đoạn 4 — Dialog `06.2` Xem / In hóa đơn

### Bước 4.1 — Hiển thị chỉ đọc

- [ ] Tạo `XemInHoaDonDialog` trong `src/ui/dialog/letan/`.
- [ ] Đọc thông tin garage từ `ThongTinGarage`.
- [ ] Hiển thị thông tin khách hàng và xe.
- [ ] Hiển thị mã hóa đơn, loại hóa đơn, hóa đơn gốc nếu có.
- [ ] Hiển thị danh sách chi tiết.
- [ ] Hiển thị tổng tiền dẫn xuất.
- [ ] Không có nút sửa/xóa/thêm dòng.
- [ ] Màu nền vùng chỉ đọc dùng màu quy định trong `ThemeFlatLaf`.

### Bước 4.2 — In hóa đơn

- [ ] Dùng `PrinterJob` + `Printable` hoặc cơ chế in component Swing.
- [ ] Không thêm thư viện PDF.
- [ ] Có hộp thoại chọn máy in.
- [ ] Xử lý trường hợp người dùng hủy in.
- [ ] Hiện lỗi tiếng Việt nếu in thất bại.
- [ ] Gán `Esc` để đóng dialog.

---

## 9. Giai đoạn 5 — Màn thanh toán `01.8` và tab chuyển khoản `01.9`

### Bước 5.1 — Bố cục chung

- [ ] Dùng `JTabbedPane` hoặc component tab phù hợp.
- [ ] Tab 1: `Tiền mặt`.
- [ ] Tab 2: `Chuyển khoản`.
- [ ] Chuyển tab không làm mất dữ liệu đã nhập ở tab tiền mặt.

### Bước 5.2 — Tab Tiền mặt

- [ ] Hiển thị số phải thu chỉ đọc.
- [ ] Ô nhập tiền khách đưa.
- [ ] Chuẩn hóa bằng cách bỏ dấu chấm phân cách nghìn.
- [ ] Không chấp nhận chữ, số âm hoặc giá trị rỗng khi xác nhận.
- [ ] Tự tính tiền thừa khi người dùng nhập.
- [ ] Nếu khách đưa thiếu, hiển thị cảnh báo đỏ.
- [ ] Nếu khách đưa thiếu, khóa nút xác nhận.
- [ ] Không hỗ trợ thu một phần.
- [ ] Trước khi thanh toán, hiển thị hộp thoại xác nhận.
- [ ] Khóa nút ngay khi bắt đầu xử lý.
- [ ] Khi thành công, cập nhật trạng thái hóa đơn và mở bước bàn giao nếu đủ điều kiện.

### Bước 5.3 — Tab Chuyển khoản hiện tại

- [ ] Tên tab và tiêu đề dùng `Chuyển khoản`.
- [ ] Có khung dành cho mã QR trong tương lai.
- [ ] Hiển thị thông báo: tính năng tạo mã QR và tự xác nhận chuyển khoản sẽ được tích hợp qua PayOS ở giai đoạn sau.
- [ ] Có badge `Sắp triển khai` hoặc trạng thái tương đương.
- [ ] Không tạo QR giả.
- [ ] Không tạo giao dịch chuyển khoản giả.
- [ ] Không tự cập nhật hóa đơn thành đã thanh toán.
- [ ] Không cho nút xác nhận thủ công giả lập thành công.

---

## 10. Giai đoạn 6 — Màn `06.3` Miễn thu 0 đồng

- [ ] Kiểm tra có `PheDuyetNgoaiLe.TrangThai = 'DA_DUYET'`.
- [ ] Kiểm tra ngoại lệ thuộc đúng phiếu/lệnh sửa chữa.
- [ ] Không cho Lễ tân tự miễn thu khi chưa được Quản lý duyệt.
- [ ] Hiển thị lý do và người duyệt.
- [ ] Hiển thị xác nhận trước thao tác.
- [ ] Khóa nút chống double-click.
- [ ] Tạo hóa đơn:

```text
LoaiHoaDon = MIEN_THU
TrangThai = MIEN_THU_0D
```

- [ ] Nếu schema yêu cầu giao dịch miễn thu, tạo đúng bản ghi `MIEN_THU` trong cùng Transaction.
- [ ] Sau khi thành công, cập nhật điều kiện bàn giao.

---

## 11. Giai đoạn 7 — Màn `01.10` và `06.1` Bàn giao xe

### Bước 7.1 — Điều kiện bàn giao

- [ ] Tất cả hóa đơn của lệnh đã `DA_THANH_TOAN` hoặc `MIEN_THU_0D`.
- [ ] Không còn hóa đơn bổ sung chưa thanh toán.
- [ ] Chưa tồn tại bản ghi bàn giao cho lệnh.
- [ ] Người dùng có vai trò `LE_TAN`.

### Bước 7.2 — Form bàn giao

- [ ] Người nhận xe.
- [ ] Hiện trạng xe lúc giao.
- [ ] Tài sản đã trả khách.
- [ ] Ghi chú.
- [ ] Người giao lấy từ Session, không nhập tay.
- [ ] Các trường bắt buộc được validate và trim.
- [ ] Có nút `Khách sửa thêm` để mở đúng luồng phát sinh, không sửa hóa đơn gốc.

### Bước 7.3 — Xác nhận và hoàn tất

- [ ] Hỏi xác nhận trước khi bàn giao.
- [ ] Khóa nút chống double-click.
- [ ] Gọi Transaction trong `BanGiaoXeDAO`.
- [ ] Khi thành công mở màn `06.1 Hoàn tất bàn giao`.
- [ ] Màn hoàn tất hiển thị mã bàn giao, xe, khách, thời điểm và trạng thái hoàn tất.
- [ ] Không dùng dữ liệu mẫu hardcode.

---

## 12. Giai đoạn 8 — Màn `06.5` Hóa đơn bổ sung

### Bước 8.1 — Điều kiện tạo

- [ ] Có hóa đơn chính bất biến.
- [ ] Xe chưa bàn giao.
- [ ] Có yêu cầu sửa thêm hợp lệ `SUA_THEM_TRUOC_GIAO`.
- [ ] Hạng mục sửa thêm đã được chấp thuận.
- [ ] Hạng mục sửa thêm đã hoàn tất và nghiệm thu đạt.
- [ ] Chưa lập hóa đơn bổ sung cho chính nhóm chi phí đó.

### Bước 8.2 — Quy tắc mã và liên kết

- [ ] Sinh mã lần lượt:

```text
HD-0248-BS01
HD-0248-BS02
```

- [ ] `MaHoaDonGoc` trỏ đến hóa đơn chính.
- [ ] `LoaiHoaDon = 'BO_SUNG'`.
- [ ] Không sửa bất kỳ dòng nào của hóa đơn chính.
- [ ] Hóa đơn bổ sung cũng bất biến sau khi lập.
- [ ] Bàn giao chỉ mở khi hóa đơn bổ sung đã thanh toán hoặc miễn thu hợp lệ.

---

## 13. Giai đoạn 9 — Màn `04.8` Thống kê doanh thu

### Bước 9.1 — KPI

- [ ] Tổng doanh thu đã thu.
- [ ] Doanh thu tiền mặt.
- [ ] Doanh thu chuyển khoản theo dữ liệu hiện có.
- [ ] Số hóa đơn đã thanh toán.
- [ ] Số xe hoàn thành/bàn giao trong kỳ nếu truy vấn yêu cầu.
- [ ] Chỉ tính giao dịch `THANH_CONG`.

### Bước 9.2 — Bộ lọc

- [ ] `Hôm nay`.
- [ ] `7 ngày`.
- [ ] `Tháng này`.
- [ ] `Tùy chọn`.
- [ ] Validate `TuNgay <= DenNgay`.
- [ ] Khi đổi bộ lọc, tải lại SQL thật.

### Bước 9.3 — Biểu đồ

- [ ] Vẽ biểu đồ đơn giản bằng `Graphics2D`.
- [ ] Không thêm JFreeChart.
- [ ] Có trục/ngày/chú thích dễ đọc.
- [ ] Co giãn hợp lý từ `1280×768` đến fullscreen.
- [ ] Không hardcode dữ liệu biểu đồ.

---

## 14. Giai đoạn 10 — Màn `06.6` Danh sách giao dịch

- [ ] Hiển thị mã giao dịch.
- [ ] Mã hóa đơn.
- [ ] Khách hàng/xe nếu cần.
- [ ] Hình thức thanh toán hiển thị là `Tiền mặt`, `Chuyển khoản`, `Miễn thu`.
- [ ] Số tiền phải thu.
- [ ] Tiền khách đưa và tiền thừa cho tiền mặt.
- [ ] Trạng thái giao dịch.
- [ ] Thời điểm thanh toán.
- [ ] Nhân viên thực hiện.
- [ ] Tìm kiếm và tối đa 2–3 bộ lọc cần thiết.
- [ ] Phân trang SQL 10 dòng/trang.
- [ ] Có `PhanTrangPanel`.
- [ ] Chuyển bộ lọc quay về trang 1.

---

## 15. Giai đoạn 11 — Màn `06.7` Báo cáo đã lưu

### Bước 11.1 — Lưu snapshot

- [ ] Nhập tiêu đề báo cáo.
- [ ] Kiểm tra khoảng ngày hợp lệ.
- [ ] Tính lại số liệu từ DB ngay trước khi lưu.
- [ ] Sinh mã `BC-xxxx` trong Transaction.
- [ ] Lưu:
  - `TongDoanhThu`.
  - `DoanhThuTienMat`.
  - Doanh thu chuyển khoản theo schema hiện tại.
  - `SoHoaDon`.
  - `SoXeHoanThanh`.
  - `DuLieuChiTiet`.
  - `NguoiLap` từ Session.
- [ ] Không lưu số liệu do người dùng tự sửa tay.

### Bước 11.2 — Danh sách và xem lại

- [ ] Danh sách báo cáo phân trang 10 dòng/trang.
- [ ] Tìm kiếm theo mã/tiêu đề.
- [ ] Lọc theo thời gian nếu cần.
- [ ] Mở lại đúng snapshot đã lưu, không tính lại thay cho snapshot.
- [ ] Không cho sửa nội dung snapshot lịch sử nếu nghiệp vụ không yêu cầu.

---

## 16. Giai đoạn 12 — Gắn màn hình và điều hướng

- [ ] Đăng ký màn hình hóa đơn/thanh toán với mã `LT_HOA_DON`.
- [ ] Đăng ký màn hình bàn giao với mã `LT_BAN_GIAO`.
- [ ] Đăng ký thống kê/báo cáo với mã `QL_THONG_KE`.
- [ ] Không sửa `MainFrame.java` chung trong commit lớn nếu có thể tránh.
- [ ] Nếu bắt buộc sửa `MainFrame`, tách thay đổi nhỏ và báo Leader.
- [ ] Khi bấm thông báo `THANH_TOAN`, điều hướng được tới đúng hồ sơ trong `LT_HOA_DON`.
- [ ] Sau thao tác thành công, gọi `lamMoiThongBaoVaTrangThaiSql()` khi phù hợp.
- [ ] Breadcrumb hiển thị đúng tên màn hình.

---

## 17. Giai đoạn 13 — Kiểm thử chức năng

### 17.1. Hóa đơn

- [ ] Không lập hóa đơn nếu phiếu chưa `DA_NGHIEM_THU`.
- [ ] Không lập hai hóa đơn chính cho cùng lệnh.
- [ ] Tổng tiền bằng tổng thành tiền chi tiết.
- [ ] Không sửa/xóa hóa đơn sau khi lập.
- [ ] Lỗi giữa Transaction phải rollback toàn bộ.
- [ ] Bấm đúp không tạo hai hóa đơn.

### 17.2. Tiền mặt

- [ ] Bỏ trống tiền khách đưa bị chặn.
- [ ] Nhập chữ bị chặn.
- [ ] Nhập số âm bị chặn.
- [ ] Nhập thiếu bị chặn và khóa xác nhận.
- [ ] Nhập đủ cho tiền thừa bằng 0.
- [ ] Nhập dư tính đúng tiền thừa.
- [ ] Không tạo hai giao dịch khi bấm đúp.
- [ ] Transaction lỗi không để hóa đơn và giao dịch lệch trạng thái.

### 17.3. Chuyển khoản

- [ ] Tab hiển thị đúng tên `Chuyển khoản`.
- [ ] Có thông báo chờ tích hợp PayOS.
- [ ] Không tạo QR giả.
- [ ] Không tạo giao dịch giả.
- [ ] Không làm mất dữ liệu tab tiền mặt.

### 17.4. Miễn thu

- [ ] Không có phê duyệt thì bị chặn.
- [ ] Phê duyệt sai hồ sơ thì bị chặn.
- [ ] Có phê duyệt hợp lệ thì tạo miễn thu thành công.
- [ ] Không thể miễn thu hai lần.

### 17.5. Bàn giao

- [ ] Còn hóa đơn chưa thanh toán thì bị chặn.
- [ ] Hóa đơn chính đã thanh toán nhưng bổ sung chưa thanh toán thì bị chặn.
- [ ] Đủ điều kiện thì lưu bàn giao.
- [ ] Sau bàn giao, trạng thái phiếu sửa chữa và tiếp nhận đồng bộ.
- [ ] Không bàn giao hai lần.
- [ ] Bấm đúp không tạo hai biên bản.

### 17.6. Thống kê và báo cáo

- [ ] Chỉ tính giao dịch `THANH_CONG`.
- [ ] Không tính giao dịch `THAT_BAI` hoặc `CHO_XAC_NHAN`.
- [ ] Bộ lọc ngày trả đúng dữ liệu.
- [ ] `TuNgay > DenNgay` bị chặn.
- [ ] Phân trang Trang 1 ↔ Trang 2 đúng 10 dòng.
- [ ] Snapshot mở lại giữ nguyên số liệu lúc lưu.

---

## 18. Giai đoạn 14 — Kiểm tra chất lượng trước PR

- [ ] Không có dữ liệu nghiệp vụ hardcode.
- [ ] Không có đường dẫn tuyệt đối máy cá nhân.
- [ ] Không có `System.out.println` debug rác.
- [ ] Không có `catch` rỗng.
- [ ] Không đóng Connection chính trong DAO.
- [ ] Mọi Transaction dùng `synchronized (ConnectDB.KHOA_GIAO_DICH)`.
- [ ] Nút ghi DB quan trọng chống double-click.
- [ ] Hành động không thể hoàn tác có xác nhận.
- [ ] Validate tiếng Việt rõ ràng.
- [ ] Phân quyền kiểm tra ở UI và trước thao tác ghi.
- [ ] Tất cả bảng dùng phân trang 10 dòng/trang.
- [ ] Mọi `JDialog` hỗ trợ `Enter` và `Esc`.
- [ ] ScrollPane có unit increment `16`.
- [ ] UI không vỡ ở `1280×768` và fullscreen.
- [ ] Không thêm thư viện ngoài.

### Lệnh biên dịch bắt buộc

```bash
cd /Users/nguyenminhvu/Documents/code/ptud/Nhom01_ApplicationDevelopment

javac --release 17 \
  -encoding UTF-8 \
  -cp "lib/*" \
  -d bin \
  $(find src -name "*.java" -type f)
```

- [ ] Kết quả biên dịch đạt 0 lỗi.
- [ ] Chạy lại ứng dụng trên database sạch.
- [ ] Đóng ứng dụng, mở lại và xác nhận dữ liệu vẫn còn.
- [ ] Kiểm tra rollback không tạo chứng từ dở dang.

---

## 19. Giai đoạn sau — Tích hợp PayOS cho tab Chuyển khoản

> Chỉ bắt đầu khi phần tiền mặt, hóa đơn và bàn giao đã ổn định, đồng thời nhóm chốt thay đổi schema và phương thức tích hợp.

### 19.1. Việc cần chốt trước khi code

- [ ] Môi trường PayOS dùng sandbox hay production.
- [ ] Cách lưu Client ID, API Key và Checksum Key ngoài source code.
- [ ] URL return/cancel.
- [ ] Cơ chế nhận webhook trong mô hình ứng dụng desktop.
- [ ] Có cần dịch vụ trung gian/backend nhận webhook hay không.
- [ ] Thay đổi schema `GiaoDichThanhToan`.
- [ ] Mã hình thức thanh toán trung lập: ưu tiên `CHUYEN_KHOAN`.
- [ ] Cách migrate dữ liệu `CHUYEN_KHOAN_VIETQR` hiện có.

### 19.2. Luồng dự kiến

```text
Chọn hóa đơn
→ Tạo yêu cầu thanh toán PayOS đúng số tiền
→ Nhận payment link / QR
→ Hiển thị QR trong tab Chuyển khoản
→ Khách chuyển khoản
→ Nhận và xác minh trạng thái thanh toán
→ Chống xử lý trùng
→ Đối chiếu đúng hóa đơn, đúng số tiền
→ Giao dịch THANH_CONG
→ Hóa đơn DA_THANH_TOAN
→ Mở khóa bàn giao
```

### 19.3. Quy tắc an toàn

- [ ] Không lưu khóa bí mật trực tiếp trong Git.
- [ ] Không tin trạng thái thành công chỉ từ phía UI.
- [ ] Kiểm tra chữ ký dữ liệu PayOS.
- [ ] Đối chiếu mã đơn hàng và số tiền.
- [ ] Chống callback/webhook trùng.
- [ ] Không xác nhận thủ công giả lập thành công.
- [ ] Khi PayOS lỗi, hóa đơn vẫn ở `CHO_THANH_TOAN`.

---

## 20. Mốc hoàn thành đề xuất

### Mốc A — Nền dữ liệu hóa đơn

- [x] Entity hoàn chỉnh.
- [ ] `HoaDonDAO` đọc/lập hóa đơn chính.
- [ ] `01.7` và `06.2` hoạt động.

### Mốc B — Thanh toán và miễn thu

- [ ] Tiền mặt hoạt động đầy đủ.
- [ ] Tab Chuyển khoản đã có placeholder đúng thuật ngữ.
- [ ] Miễn thu 0 đ hoạt động đúng phê duyệt.

### Mốc C — Bàn giao và hóa đơn bổ sung

- [ ] Bàn giao kiểm tra đủ tất cả hóa đơn.
- [ ] Màn hoàn tất bàn giao hoạt động.
- [ ] Hóa đơn bổ sung không thay đổi hóa đơn gốc.

### Mốc D — Thống kê và báo cáo

- [ ] Dashboard doanh thu hoạt động.
- [ ] Giao dịch phân trang 10 dòng/trang.
- [ ] Báo cáo snapshot lưu và mở lại được.

### Mốc E — Sẵn sàng tạo PR

- [ ] Biên dịch 0 lỗi.
- [ ] Test dữ liệu sạch.
- [ ] Test nhập sai.
- [ ] Test rollback.
- [ ] Test phân trang và responsive Swing.
- [ ] Leader review thay đổi dùng chung.

### Mốc F — PayOS sau này

- [ ] Nhóm duyệt schema và kiến trúc tích hợp.
- [ ] Tích hợp chuyển khoản PayOS.
- [ ] Kiểm thử đối chiếu và chống giao dịch trùng.

---

## 21. Nhật ký tiến độ

| Ngày | Bước | Trạng thái | File đã thay đổi | Ghi chú / Vướng mắc |
| :--- | :--- | :--- | :--- | :--- |
|  | Khởi tạo lộ trình | Hoàn thành | `docs/LO_TRINH_NGUYEN_MINH_VU.md` | Chuyển khoản giữ tab; PayOS làm sau |
| 02/12/2026 | Bước 1.3–1.4: Entity nền | Hoàn thành phần Vũ | `src/entity/*.java` | Đã map `HoaDon` với `KhachHang`/`Xe`; tiền thừa dẫn xuất; bảo vệ danh sách chi tiết |
|  |  |  |  |  |

---

## 22. Quy ước cập nhật tài liệu này

- Đánh dấu `[x]` chỉ khi chức năng đã được code và kiểm tra thực tế.
- Không đánh dấu hoàn thành chỉ vì đã tạo UI placeholder.
- Sau mỗi mốc, cập nhật mục **Nhật ký tiến độ**.
- Khi yêu cầu nghiệp vụ thay đổi, cập nhật mục **Mục tiêu và phạm vi đã chốt** trước khi sửa code.
- Nếu tài liệu này mâu thuẫn với yêu cầu trực tiếp mới nhất, ưu tiên yêu cầu trực tiếp và cập nhật lại tài liệu ngay.
