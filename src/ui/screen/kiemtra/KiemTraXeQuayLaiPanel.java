package ui.screen.kiemtra;

import com.formdev.flatlaf.FlatClientProperties;
import dao.KiemTraXeQuayLaiDAO;
import entity.ChiTietSuaChua;
import entity.HoSoXeQuayLai;
import entity.HoSoXeQuayLai.HoaDonDoiChieu;
import entity.HoSoXeQuayLai.HuongXuLy;
import entity.NhanVien;
import entity.PhieuTiepNhan;
import entity.TrangThaiHoaDon;
import ui.component.NhanBoGocLabel;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import utils.BieuTuongUtil;
import utils.DinhDangUtil;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.sql.SQLException;
import java.util.LinkedHashSet;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

// Màn 02.7: đối chiếu xe quay lại với hồ sơ lần trước và ghi hướng xử lý.
public class KiemTraXeQuayLaiPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int RONG_THE_GOC = 350;

    private final transient KiemTraXeQuayLaiDAO dao = new KiemTraXeQuayLaiDAO();
    private final transient PhieuTiepNhan phieu;
    private final transient Runnable quayLai;
    private final transient Runnable sangBaoGia;
    private final transient Runnable lamMoiThongBao;
    private final JButton nutQuayLai = ThemeFlatLaf.taoNutPhu("Quay lại");
    private final JButton nutBaoGia = ThemeFlatLaf.taoNutPhu("Lập báo giá phần phát sinh mới");
    private final JButton nutGuiDuyet = ThemeFlatLaf.taoNutChinh("Chuyển ngoại lệ cho Quản lý duyệt");
    private final JTextArea ketLuan = taoVanBan("", ThemeFlatLaf.FONT_CHU_THUONG, ThemeFlatLaf.MAU_CHU_CHINH);
    private final JComboBox<HuongXuLy> phanLoai = new JComboBox<>(HuongXuLy.values());
    private HoSoXeQuayLai hoSo;
    private boolean dangLuu;
    private boolean daLuu;

    public KiemTraXeQuayLaiPanel(PhieuTiepNhan phieu, Runnable quayLai, Runnable sangBaoGia,
            Runnable lamMoiThongBao) {
        super(new BorderLayout());
        this.phieu = phieu;
        this.quayLai = quayLai;
        this.sangBaoGia = sangBaoGia;
        this.lamMoiThongBao = lamMoiThongBao;
        setBackground(Color.WHITE);
        cauHinhNhapLieu();
        hienTrangThaiTai("Đang tải thông tin phiếu…");
        taiHoSo();
    }

    // Giữ nội dung đang nhập khi người dùng rời màn trước khi lưu.
    public boolean coTheRoiTrang() {
        if (dangLuu) {
            return false;
        }
        if (daLuu || hoSo == null || !hoSo.isDuocKiemTra()) {
            return true;
        }
        boolean daSua = !ketLuan.getText().trim().equals(hoSo.getKetLuan().trim())
                || phanLoai.getSelectedItem() != hoSo.getHuongXuLyDaLuu();
        return !daSua || JOptionPane.showConfirmDialog(this, "Bỏ kết quả đối chiếu chưa lưu?",
                "Kiểm tra xe quay lại", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    // Dùng nút, phông chữ và màu chọn của giao diện chung.
    private void cauHinhNhapLieu() {
        nutQuayLai.setForeground(ThemeFlatLaf.MAU_CHINH);
        nutQuayLai.setIcon(BieuTuongUtil.iconMuiTenTrai(13, ThemeFlatLaf.MAU_CHINH));
        nutQuayLai.setIconTextGap(4);
        nutQuayLai.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        nutQuayLai.putClientProperty(FlatClientProperties.STYLE,
                "arc: 10; margin: 5,8,5,10; borderColor: #D1DFDC");
        nutQuayLai.addActionListener(e -> {
            if (coTheRoiTrang()) {
                quayLai.run();
            }
        });
        nutBaoGia.addActionListener(e -> luuDoiChieu(true));
        nutGuiDuyet.addActionListener(e -> luuDoiChieu(false));
        phanLoai.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        phanLoai.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        phanLoai.setBackground(Color.WHITE);
        phanLoai.setPreferredSize(new Dimension(100, 33));
        phanLoai.putClientProperty(FlatClientProperties.STYLE,
                "arc: 10; buttonStyle: none; padding: 4,8,4,8");
        phanLoai.setRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(JList<?> danhSach, Object giaTri, int viTri,
                    boolean duocChon, boolean coFocus) {
                super.getListCellRendererComponent(danhSach, giaTri, viTri, duocChon, coFocus);
                setText(giaTri == null ? "Chọn phân loại nguyên nhân" : giaTri.toString());
                if (viTri >= 0) {
                    setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
                    setBackground(duocChon ? ThemeFlatLaf.MAU_CHINH_NHE : Color.WHITE);
                    setForeground(duocChon ? ThemeFlatLaf.MAU_CHINH : ThemeFlatLaf.MAU_CHU_CHINH);
                }
                return this;
            }
        });
        phanLoai.setSelectedIndex(-1);
        phanLoai.addActionListener(e -> capNhatNut());
    }

    // Truy vấn lịch sử trên luồng nền, cập nhật Swing trên EDT.
    private void taiHoSo() {
        Thread luong = new Thread(() -> {
            try {
                HoSoXeQuayLai duLieu = dao.taiHoSo(phieu);
                SwingUtilities.invokeLater(() -> dungManHinh(duLieu));
            } catch (SQLException | RuntimeException loi) {
                SwingUtilities.invokeLater(() -> hienTrangThaiTai("Không tải được hồ sơ: " + loi.getMessage()));
            }
        }, "tai-xe-quay-lai");
        luong.setDaemon(true);
        luong.start();
    }

    // Hiển thị tiến trình tải cùng nút trở về danh sách.
    private void hienTrangThaiTai(String noiDung) {
        JPanel trang = taoCot();
        trang.setBorder(BorderFactory.createEmptyBorder(15, 22, 15, 22));
        themKhoi(trang, taoTieuDe(), 12);
        themKhoi(trang, taoNhan(noiDung, ThemeFlatLaf.FONT_CHU_THUONG, ThemeFlatLaf.MAU_CHU_PHU), 0);
        chuyenNoiDung(trang);
    }

    // Dựng phần đầu và hai cột nội dung đúng thứ tự của frame.
    private void dungManHinh(HoSoXeQuayLai duLieu) {
        hoSo = duLieu;
        ketLuan.setText(hoSo.getKetLuan());
        phanLoai.setSelectedItem(hoSo.getHuongXuLyDaLuu());
        JPanel trang = taoCot();
        trang.setBorder(BorderFactory.createEmptyBorder(15, 22, 15, 22));
        themKhoi(trang, taoTieuDe(), 12);
        themKhoi(trang, taoTienTrinh(), 12);
        themKhoi(trang, taoThongTinXe(), 12);
        JPanel than = new JPanel(new BorderLayout(16, 0));
        than.setOpaque(false);
        JPanel cotTrai = new JPanel(new BorderLayout());
        JPanel cotPhai = new JPanel(new BorderLayout());
        cotTrai.setOpaque(false);
        cotPhai.setOpaque(false);
        cotTrai.add(taoTheDoiChieu(), BorderLayout.NORTH);
        cotPhai.add(taoTheHoSoGoc(), BorderLayout.NORTH);
        than.add(cotTrai, BorderLayout.CENTER);
        than.add(cotPhai, BorderLayout.EAST);
        themKhoi(trang, than, 0);
        capNhatNut();
        chuyenNoiDung(trang);
    }

    // Đặt nội dung ở mép trên để bố cục không giãn theo chiều cao cửa sổ.
    private void chuyenNoiDung(JPanel trang) {
        removeAll();
        JPanel nen = new JPanel(new BorderLayout());
        nen.setBackground(Color.WHITE);
        nen.add(trang, BorderLayout.NORTH);
        JScrollPane cuon = new JScrollPane(nen);
        cuon.setBorder(BorderFactory.createEmptyBorder());
        cuon.getVerticalScrollBar().setUnitIncrement(16);
        add(cuon, BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    // Tiêu đề có mã hiện tại, mã gốc và nhãn xe quay lại.
    private JPanel taoTieuDe() {
        JPanel hang = new JPanel(new BorderLayout(10, 0));
        hang.setOpaque(false);
        String lienKet = phieu.getPhieuGoc() == null ? "" : " (Liên kết " + phieu.getPhieuGoc().getMaPhieu() + ")";
        hang.add(canGiua(nutQuayLai), BorderLayout.WEST);
        hang.add(taoNhan("Kiểm tra xe quay lại · " + phieu.getMaPhieu() + lienKet,
                ThemeFlatLaf.FONT_TIEU_DE_LON, ThemeFlatLaf.MAU_CHU_CHINH), BorderLayout.CENTER);
        hang.add(canGiua(taoNhanCanhBao("Xe quay lại sau bàn giao")), BorderLayout.EAST);
        return hang;
    }

    // Dùng đệm dọc 12 ở ngoài thanh, đồng bộ các màn đã làm.
    private JPanel taoTienTrinh() {
        String[] cacBuoc = {"1 Tiếp nhận", "2 Kiểm tra & Báo giá", "3 Sửa chữa",
                "4 Nghiệm thu", "5 Hóa đơn & Thu tiền", "6 Bàn giao"};
        TheBoGocPanel thanh = taoThe(6, 12, 14);
        JPanel hang = new JPanel();
        hang.setOpaque(false);
        hang.setLayout(new BoxLayout(hang, BoxLayout.X_AXIS));
        for (int viTri = 0; viTri < cacBuoc.length; viTri++) {
            if (viTri > 0) {
                hang.add(Box.createHorizontalGlue());
            }
            if (viTri < 2) {
                Color nen = viTri == 1 ? ThemeFlatLaf.MAU_CHINH : ThemeFlatLaf.MAU_CHINH_NHE;
                Color chu = viTri == 1 ? Color.WHITE : ThemeFlatLaf.MAU_CHINH;
                hang.add(taoNhanMau(cacBuoc[viTri], nen, chu, null));
            } else {
                hang.add(taoNhan(cacBuoc[viTri], ThemeFlatLaf.FONT_CHU_NHO, ThemeFlatLaf.MAU_CHU_PHU));
            }
        }
        thanh.add(hang);
        return thanh;
    }

    // Tóm tắt phương tiện, khách hàng và trạng thái đối chiếu hiện tại.
    private JPanel taoThongTinXe() {
        TheBoGocPanel the = taoThe(6, 9, 14);
        JPanel thongTin = taoCot();
        String moTa = phieu.getMaPhieu() + (phieu.getPhieuGoc() == null ? " · Chưa có hồ sơ gốc"
                : " · Liên kết hồ sơ gốc " + phieu.getPhieuGoc().getMaPhieu());
        if (hoSo.getNgayBanGiaoGoc() != null) {
            moTa += " (bàn giao " + DinhDangUtil.dinhDangNgay(hoSo.getNgayBanGiaoGoc().toLocalDate()) + ")";
        }
        thongTin.add(taoNhan(phieu.getXe().ghepTenXe() + " · " + phieu.getKhachHang().getHoTen(),
                ThemeFlatLaf.FONT_CHU_DAM, ThemeFlatLaf.MAU_CHU_CHINH));
        thongTin.add(Box.createVerticalStrut(1));
        thongTin.add(taoNhan(moTa, ThemeFlatLaf.FONT_CHU_NHO, ThemeFlatLaf.MAU_CHU_PHU));
        the.add(canGiua(taoNhanMau(phieu.getXe().getBienSo(), ThemeFlatLaf.MAU_NEN_CHI_DOC,
                ThemeFlatLaf.MAU_CHU_CHINH, ThemeFlatLaf.MAU_VIEN)), BorderLayout.WEST);
        the.add(thongTin, BorderLayout.CENTER);
        the.add(canGiua(taoNhanCanhBao(layNhanTrangThai())), BorderLayout.EAST);
        return the;
    }

    // Nêu rõ kết quả đã gửi, đã duyệt hoặc còn chờ đối chiếu.
    private String layNhanTrangThai() {
        if (hoSo.isDuocKiemTra()) {
            return "Cần xác định nguyên nhân";
        }
        String duyet = hoSo.getTrangThaiDuyet();
        if ("CHO_DUYET".equals(duyet)) {
            return "Chờ Quản lý duyệt";
        }
        if ("DA_DUYET".equals(duyet)) {
            return "Đã duyệt ngoại lệ";
        }
        return "TU_CHOI".equals(duyet) ? "Ngoại lệ bị từ chối" : "Chỉ đọc";
    }

    // Giữ nhãn và nội dung tách rõ, hai nút ở hai đầu chân thẻ.
    private JPanel taoTheDoiChieu() {
        TheBoGocPanel the = taoThe(7, 14, 14);
        JPanel cot = taoCot();
        themKhoi(cot, taoNhan("Ghi nhận kết luận kiểm tra & Phân loại nguyên nhân",
                ThemeFlatLaf.FONT_TIEU_DE_VUA, ThemeFlatLaf.MAU_CHU_CHINH), 10);
        JTextArea phanAnh = taoVanBan(phieu.getYeuCauKhachHang(), ThemeFlatLaf.FONT_CHU_THUONG,
                ThemeFlatLaf.MAU_CHU_CHINH);
        phanAnh.setEditable(false);
        themO(cot, "Phản ánh của khách khi quay lại (Từ Lễ tân)",
                bocOChu(phanAnh, ThemeFlatLaf.MAU_NEN_CHI_DOC, false));
        themO(cot, "Kết quả kiểm tra đối chiếu thực tế *", bocOChu(ketLuan, Color.WHITE, hoSo.isDuocKiemTra()));
        themO(cot, "Phân loại nguyên nhân & Đề xuất hướng xử lý *", phanLoai);
        JPanel nut = new JPanel(new BorderLayout(10, 0));
        nut.setOpaque(false);
        nut.add(nutBaoGia, BorderLayout.WEST);
        nut.add(nutGuiDuyet, BorderLayout.EAST);
        themKhoi(cot, nut, 0);
        the.add(cot, BorderLayout.NORTH);
        return the;
    }

    // Tạo ô chữ bo góc, cho phép nội dung dài xuống hàng và cuộn dọc.
    private JPanel bocOChu(JTextArea oChu, Color nen, boolean choNhap) {
        TheBoGocPanel khung = new TheBoGocPanel(new BorderLayout(), 5, nen,
                choNhap ? ThemeFlatLaf.MAU_CHINH : ThemeFlatLaf.MAU_VIEN);
        khung.setBorder(BorderFactory.createEmptyBorder(5, 9, 5, 9));
        oChu.setRows(oChu.getText().length() > 100 ? 2 : 1);
        oChu.setEditable(choNhap);
        JScrollPane cuon = new JScrollPane(oChu, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        cuon.setBorder(BorderFactory.createEmptyBorder());
        cuon.setOpaque(false);
        cuon.getViewport().setOpaque(false);
        khung.add(cuon);
        oChu.addFocusListener(new FocusAdapter() {
            // Nhấn nhẹ viền khi ô nhập nhận phím.
            @Override
            public void focusGained(FocusEvent e) {
                if (choNhap) {
                    khung.setMauVienBoGoc(ThemeFlatLaf.MAU_CHINH_VIEN);
                }
            }

            @Override
            public void focusLost(FocusEvent e) {
                if (choNhap) {
                    khung.setMauVienBoGoc(ThemeFlatLaf.MAU_CHINH);
                }
            }
        });
        return khung;
    }

    // Hiển thị các thông tin lịch sử sẵn có ở cột phải.
    private JPanel taoTheHoSoGoc() {
        TheBoGocPanel the = taoThe(7, 14, 14);
        JPanel cot = taoCot();
        String maGoc = phieu.getPhieuGoc() == null ? "—" : phieu.getPhieuGoc().getMaPhieu();
        themKhoi(cot, taoNhan("Đối chiếu hồ sơ gốc " + maGoc + " (Chỉ đọc)",
                ThemeFlatLaf.FONT_TIEU_DE_VUA, ThemeFlatLaf.MAU_CHU_CHINH), 8);
        String ngayGiao = hoSo.getNgayBanGiaoGoc() == null ? ""
                : " · Bàn giao " + DinhDangUtil.dinhDangNgay(hoSo.getNgayBanGiaoGoc().toLocalDate());
        Set<String> hangMuc = new LinkedHashSet<>();
        Set<String> thucHien = new LinkedHashSet<>();
        for (ChiTietSuaChua muc : hoSo.getHangMucGoc()) {
            hangMuc.add(muc.getTenHangMuc());
            NhanVien tho = muc.getThoThucHien();
            if (tho != null) {
                thucHien.add(tho.getHoTen() + " (" + tho.getMaNhanVien() + ")");
            }
        }
        themDongGoc(cot, "Hồ sơ gốc", maGoc + ngayGiao);
        themDongGoc(cot, "Hạng mục đã làm", String.join(" · ", hangMuc));
        themDongGoc(cot, "Thợ thực hiện", String.join(" · ", thucHien));
        themDongGoc(cot, "NV nghiệm thu", "Chưa ghi nhận");
        themDongGoc(cot, "Hóa đơn gốc", moTaHoaDon());
        themKhoi(cot, taoGoiY(), 0);
        the.add(cot, BorderLayout.NORTH);
        the.setPreferredSize(new Dimension(RONG_THE_GOC, Math.max(320, cot.getPreferredSize().height + 28)));
        return the;
    }

    // Tổng tiền lấy từ phương thức tính của dữ liệu đối chiếu.
    private String moTaHoaDon() {
        HoaDonDoiChieu hoaDon = hoSo.getHoaDonGoc();
        if (hoaDon == null) {
            return "";
        }
        String trangThai = hoaDon.getTrangThai() == TrangThaiHoaDon.DA_THANH_TOAN ? "Đã thu"
                : hoaDon.getTrangThai() == TrangThaiHoaDon.MIEN_THU_0D ? "Miễn thu" : "Chưa thu";
        return hoaDon.getMaHoaDon() + " · " + DinhDangUtil.dinhDangTien(hoaDon.tinhTongTien()) + " (" + trangThai + ")";
    }

    // Giữ nhãn và giá trị lịch sử thẳng hàng; giá trị dài tự xuống dòng.
    private void themDongGoc(JPanel cot, String ten, String giaTri) {
        JPanel dong = new JPanel(new BorderLayout(8, 0));
        dong.setOpaque(false);
        JLabel nhan = taoNhan(ten, ThemeFlatLaf.FONT_CHU_NHO, ThemeFlatLaf.MAU_CHU_PHU);
        JLabel chu = taoNhan("", ThemeFlatLaf.FONT_CHU_NHO_DAM, ThemeFlatLaf.MAU_CHU_CHINH);
        String noiDung = giaTri.isBlank() ? "—" : giaTri;
        String anToan = noiDung.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        chu.setText("<html><div style='width:150px;text-align:right'>" + anToan + "</div></html>");
        chu.setHorizontalAlignment(JLabel.RIGHT);
        dong.add(nhan, BorderLayout.WEST);
        dong.add(chu, BorderLayout.CENTER);
        themKhoi(cot, dong, 8);
    }

    // Khối hướng dẫn màu xanh với biểu tượng thông tin chung của dự án.
    private JPanel taoGoiY() {
        TheBoGocPanel goiY = new TheBoGocPanel(new BorderLayout(8, 0), 6,
                ThemeFlatLaf.MAU_XANH_HUONG_DAN_NEN, ThemeFlatLaf.MAU_XANH_HUONG_DAN_VIEN);
        goiY.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        String chu;
        if (hoSo.isDuocLapBaoGiaSauDuyet()) {
            chu = "Quản lý đã duyệt. Có thể chuyển sang Báo giá phần phát sinh.";
        } else if (hoSo.isDuocKiemTra()) {
            chu = "Bước tiếp theo: Quản lý sẽ nhận chấm đỏ ngoại lệ để duyệt trách nhiệm & chi phí.";
        } else if ("CHO_DUYET".equals(hoSo.getTrangThaiDuyet())) {
            chu = "Kết quả đối chiếu đã chuyển cho Quản lý duyệt trách nhiệm & chi phí.";
        } else {
            chu = "Thông tin lịch sử dùng để đối chiếu lần sửa trước.";
        }
        JLabel noiDung = taoNhan("<html><div style='width:210px'>" + chu + "</div></html>",
                ThemeFlatLaf.FONT_CHU_NHO, ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU);
        goiY.add(new JLabel(BieuTuongUtil.iconThongTin(15, new Color(0x0284C7))), BorderLayout.WEST);
        goiY.add(noiDung, BorderLayout.CENTER);
        return goiY;
    }

    // Điều khiển chỉ mở nếu hướng xử lý phù hợp và phiếu còn ở bước tương ứng.
    private void capNhatNut() {
        if (hoSo == null) {
            return;
        }
        HuongXuLy huong = (HuongXuLy) phanLoai.getSelectedItem();
        boolean choNhap = hoSo.isDuocKiemTra() && !dangLuu && !daLuu;
        ketLuan.setEditable(choNhap);
        phanLoai.setEnabled(choNhap);
        nutQuayLai.setEnabled(!dangLuu);
        nutGuiDuyet.setEnabled(choNhap && huong != null && huong != HuongXuLy.PHAT_SINH);
        nutBaoGia.setEnabled(!dangLuu && !daLuu
                && (hoSo.isDuocLapBaoGiaSauDuyet() || choNhap && huong == HuongXuLy.PHAT_SINH));
        nutBaoGia.setToolTipText(huong == HuongXuLy.KET_HOP && !hoSo.isDuocLapBaoGiaSauDuyet()
                ? "Chuyển Quản lý duyệt trước khi lập báo giá phần phát sinh." : null);
    }

    // Chụp dữ liệu Swing trước khi chạy giao dịch nền.
    private void luuDoiChieu(boolean chuyenBaoGia) {
        String noiDung = ketLuan.getText().trim();
        HuongXuLy huong = (HuongXuLy) phanLoai.getSelectedItem();
        if (noiDung.isBlank() || noiDung.length() > 1000 || huong == null) {
            JOptionPane.showMessageDialog(this, "Nhập kết quả từ 1 đến 1.000 ký tự và chọn hướng xử lý.",
                    "Kiểm tra xe quay lại", JOptionPane.WARNING_MESSAGE);
            return;
        }
        dangLuu = true;
        capNhatNut();
        Thread luong = new Thread(() -> {
            try {
                dao.luuDoiChieu(phieu, noiDung, huong, chuyenBaoGia);
                SwingUtilities.invokeLater(() -> sauKhiLuu(chuyenBaoGia));
            } catch (SQLException | RuntimeException loi) {
                SwingUtilities.invokeLater(() -> {
                    dangLuu = false;
                    capNhatNut();
                    JOptionPane.showMessageDialog(this, "Không lưu được kết quả. " + loi.getMessage(),
                            "Kiểm tra xe quay lại", JOptionPane.ERROR_MESSAGE);
                });
            }
        }, "luu-xe-quay-lai");
        luong.setDaemon(true);
        luong.start();
    }

    // Cập nhật thông báo và chuyển sang màn của bước tiếp theo sau khi giao dịch thành công.
    private void sauKhiLuu(boolean chuyenBaoGia) {
        dangLuu = false;
        daLuu = true;
        capNhatNut();
        lamMoiThongBao.run();
        if (chuyenBaoGia) {
            sangBaoGia.run();
        } else {
            quayLai.run();
        }
    }

    // Đặt nhãn trên ô, giữ khoảng cách giữa hai nhóm nhập.
    private static void themO(JPanel cot, String ten, JComponent o) {
        JLabel nhan = taoNhan(ten, ThemeFlatLaf.FONT_CHU_NHO_DAM, ThemeFlatLaf.MAU_CHU_PHU);
        nhan.setLabelFor(o);
        themKhoi(cot, nhan, 4);
        themKhoi(cot, o, 10);
    }

    // Bao thành phần để giữ kích thước và căn giữa dọc.
    private static JPanel canGiua(JComponent thanhPhan) {
        JPanel viTri = new JPanel(new GridBagLayout());
        viTri.setOpaque(false);
        viTri.add(thanhPhan);
        return viTri;
    }

    // Thẻ trắng viền mảnh, bo góc theo style chung.
    private static TheBoGocPanel taoThe(int goc, int demDoc, int demNgang) {
        TheBoGocPanel the = new TheBoGocPanel(new BorderLayout(12, 0), goc, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        the.setBorder(BorderFactory.createEmptyBorder(demDoc, demNgang, demDoc, demNgang));
        return the;
    }

    // Dùng một kiểu nhãn hổ phách cho hai dấu trạng thái trên frame.
    private static JLabel taoNhanCanhBao(String chu) {
        return taoNhanMau(chu, ThemeFlatLaf.MAU_CAM_NEN, ThemeFlatLaf.MAU_CAM_CHU, ThemeFlatLaf.MAU_CAM_VIEN);
    }

    // Tạo nhãn nhỏ với bo góc và đệm ngang như thiết kế.
    private static JLabel taoNhanMau(String chu, Color nen, Color mauChu, Color vien) {
        JLabel nhan = new NhanBoGocLabel(chu, 4, nen, mauChu, vien, 2, 8);
        nhan.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        return nhan;
    }

    // Tạo nhãn dùng font và màu của ứng dụng.
    private static JLabel taoNhan(String chu, Font font, Color mau) {
        JLabel nhan = new JLabel(chu);
        nhan.setFont(font);
        nhan.setForeground(mau);
        return nhan;
    }

    // Văn bản nhận nội dung dài theo từ trong độ rộng của thẻ.
    private static JTextArea taoVanBan(String chu, Font font, Color mau) {
        JTextArea vanBan = new JTextArea(chu, 1, 1);
        vanBan.setFont(font);
        vanBan.setForeground(mau);
        vanBan.setLineWrap(true);
        vanBan.setWrapStyleWord(true);
        vanBan.setOpaque(false);
        vanBan.setBorder(BorderFactory.createEmptyBorder());
        return vanBan;
    }

    // Cột xếp các khối từ trên xuống.
    private static JPanel taoCot() {
        JPanel cot = new JPanel();
        cot.setOpaque(false);
        cot.setLayout(new BoxLayout(cot, BoxLayout.Y_AXIS));
        return cot;
    }

    // Cho khối dùng hết chiều ngang, giữ chiều cao theo nội dung.
    private static void themKhoi(JPanel cot, JComponent khoi, int khoangSau) {
        khoi.setAlignmentX(Component.LEFT_ALIGNMENT);
        khoi.setMaximumSize(new Dimension(Integer.MAX_VALUE, khoi.getPreferredSize().height));
        cot.add(khoi);
        if (khoangSau > 0) {
            cot.add(Box.createVerticalStrut(khoangSau));
        }
    }
}
