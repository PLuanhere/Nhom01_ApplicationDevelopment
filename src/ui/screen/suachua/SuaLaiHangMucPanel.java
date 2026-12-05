package ui.screen.suachua;

import dao.ThucHienHangMucDAO;
import entity.HoSoSuaLaiHangMuc;
import entity.NhanVien;
import entity.PhieuTiepNhan;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import ui.component.NhanBoGocLabel;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import utils.BieuTuongUtil;

// Màn 03.3 hiển thị nguyên nhân chưa đạt và ghi nhận lần khắc phục tiếp theo.
public class SuaLaiHangMucPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter GIO = DateTimeFormatter.ofPattern("HH:mm");
    private final transient ThucHienHangMucDAO dao = new ThucHienHangMucDAO();
    private final transient Runnable quayLai;
    private final transient Consumer<String> capNhatDuongDan;
    private final JPanel noiDung = taoCot();
    private JTextArea txtKhacPhuc;
    private JButton btnBaoXong;
    private int luotMo;
    private boolean dangLuu;

    public SuaLaiHangMucPanel(Runnable quayLai, Consumer<String> capNhatDuongDan) {
        super(new BorderLayout());
        this.quayLai = quayLai;
        this.capNhatDuongDan = capNhatDuongDan;
        noiDung.setBorder(BorderFactory.createEmptyBorder(15, 22, 18, 22));
        JPanel nen = new JPanel(new BorderLayout());
        nen.setBackground(Color.WHITE);
        nen.add(noiDung, BorderLayout.NORTH);
        JScrollPane cuon = new JScrollPane(nen);
        cuon.setBorder(BorderFactory.createEmptyBorder());
        cuon.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        cuon.getVerticalScrollBar().setUnitIncrement(16);
        add(cuon, BorderLayout.CENTER);
    }

    // Tải hồ sơ trong luồng nền và chỉ vẽ kết quả của lượt mở hiện tại.
    public void moHangMuc(String maHangMuc) {
        int luot = ++luotMo;
        txtKhacPhuc = null;
        capNhatDuongDan.accept("Sửa lại");
        hienTrangThai("Đang tải hạng mục…", false);
        Thread tai = new Thread(() -> {
            try {
                HoSoSuaLaiHangMuc hoSo = dao.taiHoSoSuaLai(maHangMuc);
                SwingUtilities.invokeLater(() -> {
                    if (luot == luotMo && isVisible()) {
                        hienHoSo(hoSo);
                    }
                });
            } catch (java.sql.SQLException | RuntimeException loi) {
                SwingUtilities.invokeLater(() -> {
                    if (luot == luotMo && isVisible()) {
                        hienTrangThai(loi.getMessage(), true);
                    }
                });
            }
        }, "tai-hang-muc-sua-lai");
        tai.setDaemon(true);
        tai.start();
    }

    // Giữ kết quả đang nhập nếu người dùng đổi màn giữa chừng.
    public boolean coTheRoiMan() {
        if (dangLuu) {
            return false;
        }
        return txtKhacPhuc == null || txtKhacPhuc.getText().isBlank()
                || JOptionPane.showConfirmDialog(this, "Rời màn và bỏ nội dung chưa lưu?",
                        "Sửa lại hạng mục", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    // Hiện thông báo tải hoặc lỗi, vẫn cho phép quay về danh sách.
    private void hienTrangThai(String chu, boolean loi) {
        noiDung.removeAll();
        themKhoi(noiDung, taoTieuDe("Khắc phục hạng mục chưa đạt", null));
        themKhoi(noiDung, taoNhan(chu, ThemeFlatLaf.FONT_CHU_THUONG,
                loi ? ThemeFlatLaf.MAU_DO_CHU : ThemeFlatLaf.MAU_CHU_PHU));
        noiDung.revalidate();
        noiDung.repaint();
    }

    // Dựng bố cục từ hồ sơ hạng mục và lần nghiệm thu vừa trả về.
    private void hienHoSo(HoSoSuaLaiHangMuc hoSo) {
        PhieuTiepNhan phieu = hoSo.hangMuc().getPhieuSuaChua().getPhieuTiepNhan();
        String maPhieu = phieu.getMaPhieu();
        capNhatDuongDan.accept("Sửa lại · " + maPhieu);
        noiDung.removeAll();
        themKhoi(noiDung, taoTieuDe("Khắc phục hạng mục chưa đạt · " + maPhieu,
                "Nghiệm thu lần " + hoSo.hangMuc().getSoLanSuaLai() + ": Chưa đạt"));
        themKhoi(noiDung, taoTienTrinh());
        themKhoi(noiDung, taoThongTinXe(hoSo, phieu));
        themKhoi(noiDung, taoLyDo(hoSo));
        themKhoi(noiDung, taoVungKhacPhuc(hoSo, maPhieu));
        noiDung.revalidate();
        noiDung.repaint();
    }

    // Căn nút quay lại, tiêu đề và nhãn đỏ của lần nghiệm thu trên cùng hàng.
    private JPanel taoTieuDe(String chu, String ketQua) {
        JPanel hang = new JPanel(new BorderLayout(10, 0));
        hang.setOpaque(false);
        JButton nut = ThemeFlatLaf.taoNutPhu("Quay lại");
        nut.setIcon(BieuTuongUtil.iconMuiTenTrai(14, ThemeFlatLaf.MAU_CHINH));
        nut.setForeground(ThemeFlatLaf.MAU_CHINH);
        nut.addActionListener(suKien -> quayLai.run());
        hang.add(nut, BorderLayout.WEST);
        hang.add(taoNhan(chu, ThemeFlatLaf.FONT_TIEU_DE_LON, ThemeFlatLaf.MAU_CHU_CHINH), BorderLayout.CENTER);
        if (ketQua != null) {
            hang.add(canGiua(taoBadge(ketQua, ThemeFlatLaf.MAU_DO_DAM, Color.WHITE)), BorderLayout.EAST);
        }
        return hang;
    }

    // Đánh dấu bước sửa chữa đang thực hiện.
    private JPanel taoTienTrinh() {
        String[] buoc = {"1 Tiếp nhận", "2 Kiểm tra & Báo giá", "3 Sửa chữa", "4 Nghiệm thu",
            "5 Hóa đơn & Thu tiền", "6 Bàn giao"};
        TheBoGocPanel thanh = taoThe(new GridLayout(1, buoc.length, 4, 0), 14, 8);
        for (int i = 0; i < buoc.length; i++) {
            Color nen = i == 2 ? ThemeFlatLaf.MAU_CHINH : i < 2 ? ThemeFlatLaf.MAU_CHINH_NHE : Color.WHITE;
            Color chu = i == 2 ? Color.WHITE : i < 2 ? ThemeFlatLaf.MAU_CHINH : ThemeFlatLaf.MAU_CHU_PHU;
            JPanel o = new JPanel(new FlowLayout(i == buoc.length - 1 ? FlowLayout.RIGHT : FlowLayout.LEFT, 0, 0));
            o.setOpaque(false);
            o.add(taoBadge(buoc[i], nen, chu));
            thanh.add(o);
        }
        return thanh;
    }

    // Hiện khách, xe, hạng mục cần khắc phục và giờ hẹn từ phiếu.
    private JPanel taoThongTinXe(HoSoSuaLaiHangMuc hoSo, PhieuTiepNhan phieu) {
        TheBoGocPanel the = taoThe(new BorderLayout(12, 0), 14, 10);
        the.add(canGiua(taoBadge(phieu.getXe().getBienSo(), ThemeFlatLaf.MAU_NEN_CHI_DOC,
                ThemeFlatLaf.MAU_CHU_CHINH)), BorderLayout.WEST);
        JPanel chu = taoCot();
        JLabel tenXe = taoNhan(phieu.getXe().ghepTenXe() + " · " + phieu.getKhachHang().getHoTen(),
                ThemeFlatLaf.FONT_CHU_DAM, ThemeFlatLaf.MAU_CHU_CHINH);
        tenXe.setAlignmentX(LEFT_ALIGNMENT);
        chu.add(tenXe);
        String han = hoSo.henGiao() == null ? "" : " · Hạn hoàn thành: " + GIO.format(hoSo.henGiao());
        JTextArea chiTiet = taoDoan(phieu.getMaPhieu() + " · Hạng mục trả về: " + hoSo.hangMuc().getTenHangMuc() + han,
                ThemeFlatLaf.FONT_CHU_NHO, ThemeFlatLaf.MAU_CHU_PHU, Math.max(520, getWidth() - 270));
        chiTiet.setAlignmentX(LEFT_ALIGNMENT);
        chu.add(chiTiet);
        the.add(chu);
        the.add(canGiua(taoBadge("Cần sửa lại ngay", ThemeFlatLaf.MAU_DO_NEN, ThemeFlatLaf.MAU_DO_CHU)),
                BorderLayout.EAST);
        return the;
    }

    // Hiện lý do thật do 02.6 ghi và thời điểm gửi thông báo trả về nếu có.
    private JPanel taoLyDo(HoSoSuaLaiHangMuc hoSo) {
        TheBoGocPanel the = new TheBoGocPanel(new BorderLayout(10, 0), 5,
                ThemeFlatLaf.MAU_DO_NEN, ThemeFlatLaf.MAU_DO_VIEN);
        the.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        JLabel icon = new JLabel(BieuTuongUtil.iconThongTin(16, ThemeFlatLaf.MAU_DO_DAM));
        icon.setVerticalAlignment(JLabel.TOP);
        the.add(icon, BorderLayout.WEST);
        String ten = tenNhanVien(hoSo.nguoiKiemTra());
        LocalDateTime thoiDiem = hoSo.thoiDiemTraVe();
        String luc = thoiDiem == null ? "" : " · " + GIO.format(thoiDiem);
        String lyDo = hoSo.hangMuc().getLyDoChuaDat();
        the.add(taoDoan("Lý do chưa đạt từ " + ten + luc + ": " + (lyDo.isBlank() ? "Chưa ghi nhận." : lyDo),
                ThemeFlatLaf.FONT_CHU_DAM, ThemeFlatLaf.MAU_DO_CHU, Math.max(520, getWidth() - 100)));
        return the;
    }

    // Xếp form khắc phục và hướng dẫn bước tiếp theo theo hai cột Figma.
    private JPanel taoVungKhacPhuc(HoSoSuaLaiHangMuc hoSo, String maPhieu) {
        JPanel haiCot = new JPanel(new GridBagLayout());
        haiCot.setOpaque(false);
        GridBagConstraints trai = new GridBagConstraints();
        trai.gridx = 0;
        trai.weightx = 1;
        trai.fill = GridBagConstraints.HORIZONTAL;
        trai.anchor = GridBagConstraints.NORTH;
        trai.insets.right = 16;
        haiCot.add(taoForm(hoSo, maPhieu), trai);

        TheBoGocPanel the = taoThe(new BorderLayout(0, 6), 14, 14);
        JPanel chu = taoCot();
        themKhoi(chu, taoNhan("Bước tiếp theo", ThemeFlatLaf.FONT_TIEU_DE_VUA, ThemeFlatLaf.MAU_CHU_CHINH));
        themKhoi(chu, taoDoan("Sau khi báo xong, hạng mục này sẽ được gửi cho "
                + tenNhanVien(hoSo.nguoiKiemTra()) + " để nghiệm thu lại. Hồ sơ chỉ chuyển sang lập hóa đơn "
                + "khi tất cả hạng mục đạt và đã xử lý xong các phát sinh chờ duyệt.",
                ThemeFlatLaf.FONT_CHU_NHO, ThemeFlatLaf.MAU_CHU_PHU, 290));
        the.add(chu, BorderLayout.NORTH);
        the.setPreferredSize(new Dimension(330, Math.max(238, the.getPreferredSize().height)));
        GridBagConstraints phai = new GridBagConstraints();
        phai.gridx = 1;
        phai.anchor = GridBagConstraints.NORTH;
        haiCot.add(the, phai);
        return haiCot;
    }

    // Hiện lần sửa trước chỉ đọc và ô nhập bo viền xanh cho kết quả mới.
    private JPanel taoForm(HoSoSuaLaiHangMuc hoSo, String maPhieu) {
        TheBoGocPanel the = taoThe(new BorderLayout(), 14, 14);
        JPanel cot = taoCot();
        themKhoi(cot, taoNhan("Ghi nhận lần sửa trước (Chỉ đọc)",
                ThemeFlatLaf.FONT_CHU_NHO_DAM, ThemeFlatLaf.MAU_CHU_PHU));
        String ghiNhan = hoSo.ghiNhanTruoc();
        JTextArea truoc = taoVanBan(ghiNhan == null || ghiNhan.isBlank() ? "Chưa có ghi nhận lần sửa trước." : ghiNhan,
                ThemeFlatLaf.FONT_CHU_THUONG, ThemeFlatLaf.MAU_CHU_CHINH);
        truoc.setRows(1);
        themKhoi(cot, bocO(truoc, ThemeFlatLaf.MAU_NEN_CHI_DOC, ThemeFlatLaf.MAU_VIEN, 34), 4);

        JLabel nhanNhap = taoNhan("Kết quả khắc phục lần " + hoSo.tinhLanSuaHienTai() + " *",
                ThemeFlatLaf.FONT_CHU_NHO_DAM, ThemeFlatLaf.MAU_CHU_PHU);
        themKhoi(cot, nhanNhap);
        txtKhacPhuc = taoVanBan("", ThemeFlatLaf.FONT_CHU_THUONG, ThemeFlatLaf.MAU_CHU_CHINH);
        txtKhacPhuc.setEditable(true);
        nhanNhap.setLabelFor(txtKhacPhuc);
        themKhoi(cot, bocO(txtKhacPhuc, Color.WHITE, ThemeFlatLaf.MAU_CHINH, 38), 4);

        JPanel chan = new JPanel(new BorderLayout(8, 0));
        chan.setOpaque(false);
        chan.add(taoDoan("Các hạng mục khác đã đạt của xe " + maPhieu + " được giữ nguyên kết quả.",
                ThemeFlatLaf.FONT_CHU_NHO, ThemeFlatLaf.MAU_CHU_PHU, Math.max(260, getWidth() - 700)));
        String tenNgan = tenNhanVien(hoSo.nguoiKiemTra());
        if (hoSo.nguoiKiemTra() != null) {
            tenNgan = tenNgan.replaceFirst("^.*? ([^ ]+ [^ ]+)$", "$1");
        }
        btnBaoXong = ThemeFlatLaf.taoNutChinh("Báo xong để " + tenNgan + " nghiệm thu lại");
        btnBaoXong.addActionListener(suKien -> baoXong(hoSo));
        chan.add(btnBaoXong, BorderLayout.EAST);
        themKhoi(cot, chan);
        the.add(cot);
        the.setPreferredSize(new Dimension(0, the.getPreferredSize().height));
        return the;
    }

    // Kiểm tra nội dung và chỉ khóa form trong lúc giao dịch đang chạy.
    private void baoXong(HoSoSuaLaiHangMuc hoSo) {
        String ketQua = txtKhacPhuc.getText().trim();
        if (dangLuu) {
            return;
        }
        if (ketQua.isEmpty() || ketQua.length() > 1000) {
            hienLoi("Nhập kết quả khắc phục từ 1 đến 1.000 ký tự.");
            txtKhacPhuc.requestFocusInWindow();
            return;
        }
        dangLuu = true;
        btnBaoXong.setEnabled(false);
        txtKhacPhuc.setEditable(false);
        String maHangMuc = hoSo.hangMuc().getMaChiTietSC();
        String maPhieuSua = hoSo.hangMuc().getPhieuSuaChua().getMaPhieuSC();
        new Thread(() -> {
            try {
                boolean choNghiemThu = dao.hoanTatSuaLai(maHangMuc, maPhieuSua, ketQua);
                SwingUtilities.invokeLater(() -> {
                    dangLuu = false;
                    txtKhacPhuc.setText("");
                    String chu = choNghiemThu ? "Đã báo xong. Hồ sơ đã chuyển sang Chờ nghiệm thu."
                            : "Đã gửi hạng mục đi nghiệm thu lại. Các việc còn lại của hồ sơ tiếp tục được xử lý riêng.";
                    JOptionPane.showMessageDialog(this, chu, "Sửa lại hạng mục", JOptionPane.INFORMATION_MESSAGE);
                    quayLai.run();
                });
            } catch (java.sql.SQLException | RuntimeException loi) {
                SwingUtilities.invokeLater(() -> {
                    dangLuu = false;
                    btnBaoXong.setEnabled(true);
                    txtKhacPhuc.setEditable(true);
                    hienLoi(loi.getMessage());
                });
            }
        }, "bao-xong-sua-lai").start();
    }

    // Hiện thông tin lỗi bên cạnh nghiệp vụ đang thực hiện.
    private void hienLoi(String chu) {
        JOptionPane.showMessageDialog(this, chu, "Sửa lại hạng mục", JOptionPane.WARNING_MESSAGE);
    }

    // Trả tên được ghi trong phiếu; hồ sơ cũ có thể chưa được phân công kiểm tra.
    private String tenNhanVien(NhanVien nhanVien) {
        return nhanVien == null ? "NV kiểm tra" : nhanVien.getHoTen();
    }

    // Dùng chung khung bo góc cho phần chỉ đọc và phần nhập liệu, cho cuộn đoạn dài.
    private JPanel bocO(JTextArea vanBan, Color nen, Color vien, int cao) {
        TheBoGocPanel the = new TheBoGocPanel(new BorderLayout(), 5, nen, vien);
        the.setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
        vanBan.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        JScrollPane cuon = new JScrollPane(vanBan);
        cuon.setBorder(BorderFactory.createEmptyBorder());
        cuon.setOpaque(false);
        cuon.getViewport().setOpaque(false);
        the.add(cuon);
        the.setPreferredSize(new Dimension(0, cao));
        return the;
    }

    // Đo chiều cao đoạn chữ theo chiều rộng vùng hiển thị.
    private JTextArea taoDoan(String chu, Font font, Color mau, int rong) {
        JTextArea doan = taoVanBan(chu, font, mau);
        doan.setFocusable(false);
        doan.setSize(rong, Short.MAX_VALUE);
        doan.setPreferredSize(new Dimension(0, doan.getPreferredSize().height));
        return doan;
    }

    // Cho văn bản dài tự xuống hàng, dùng nền của khung chứa.
    private JTextArea taoVanBan(String chu, Font font, Color mau) {
        JTextArea vanBan = new JTextArea(chu);
        vanBan.setEditable(false);
        vanBan.setOpaque(false);
        vanBan.setFont(font);
        vanBan.setForeground(mau);
        vanBan.setLineWrap(true);
        vanBan.setWrapStyleWord(true);
        vanBan.setBorder(BorderFactory.createEmptyBorder());
        return vanBan;
    }

    // Tạo thẻ theo bảng màu và khoảng đệm dùng chung.
    private TheBoGocPanel taoThe(java.awt.LayoutManager boCuc, int ngang, int doc) {
        TheBoGocPanel the = new TheBoGocPanel(boCuc, 7, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        the.setBorder(BorderFactory.createEmptyBorder(doc, ngang, doc, ngang));
        return the;
    }

    // Đặt badge vào giữa theo chiều dọc của hàng.
    private JPanel canGiua(JComponent con) {
        JPanel o = new JPanel(new GridBagLayout());
        o.setOpaque(false);
        o.add(con);
        return o;
    }

    // Tạo nhãn trạng thái bo nhẹ như Figma.
    private NhanBoGocLabel taoBadge(String chu, Color nen, Color mau) {
        NhanBoGocLabel nhan = new NhanBoGocLabel(chu, 4, nen, mau, null, 3, 8);
        nhan.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        return nhan;
    }

    // Đặt font và màu rõ ràng cho nhãn.
    private JLabel taoNhan(String chu, Font font, Color mau) {
        JLabel nhan = new JLabel(chu);
        nhan.setFont(font);
        nhan.setForeground(mau);
        return nhan;
    }

    // Xếp các khối thẳng mép trái và cho giãn ngang theo màn.
    private void themKhoi(JPanel cha, JComponent con) {
        themKhoi(cha, con, 10);
    }

    // Đặt khoảng cách nhỏ hơn giữa nhãn và ô nhập tương ứng.
    private void themKhoi(JPanel cha, JComponent con, int khoangCach) {
        if (cha.getComponentCount() > 0) {
            cha.add(Box.createVerticalStrut(khoangCach));
        }
        con.setAlignmentX(LEFT_ALIGNMENT);
        con.setMaximumSize(new Dimension(Integer.MAX_VALUE, con.getPreferredSize().height));
        cha.add(con);
    }

    // Tạo cột xếp dọc dùng cho nội dung màn và form.
    private JPanel taoCot() {
        JPanel cot = new JPanel();
        cot.setLayout(new BoxLayout(cot, BoxLayout.Y_AXIS));
        cot.setOpaque(false);
        return cot;
    }
}
