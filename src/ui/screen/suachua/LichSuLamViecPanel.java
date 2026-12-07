package ui.screen.suachua;

import com.formdev.flatlaf.FlatClientProperties;
import dao.LichSuLamViecDAO;
import dao.LichSuLamViecDAO.TrangLichSu;
import entity.ChiTietSuaChua;
import entity.LichSuHangMuc;
import entity.LichSuHangMuc.VatTuThucDung;
import entity.PhieuTiepNhan;
import entity.TaiKhoan;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellRenderer;
import ui.component.NhanBoGocLabel;
import ui.component.PhanTrangPanel;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;

// Màn 03.4 đọc lịch sử hạng mục qua JTable và phân trang phía SQL Server.
public class LichSuLamViecPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final String[] TEN_COT = {
        "PHIẾU / BIỂN SỐ", "HẠNG MỤC ĐÃ LÀM", "VẬT TƯ THỰC DÙNG", "NGHIỆM THU", "THỜI ĐIỂM"
    };
    private static final int[] RONG_COT = {202, 240, 220, 175, 140};
    private static final int CAO_DONG = 42;
    private static final DateTimeFormatter MAU_NGAY = DateTimeFormatter.ofPattern("dd/MM · HH:mm");
    private static final DateTimeFormatter MAU_CHI_TIET = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final String[] KET_QUA_SQL = {"", "DAT", "CHUA_DAT", "CHUA_NGHIEM_THU"};
    private static final int[] SO_NGAY = {7, 30, 90, 0};

    private final transient LichSuLamViecDAO dao = new LichSuLamViecDAO();
    private final JTextField txtTim = ThemeFlatLaf.taoOTimKiem("Tìm biển số, mã phiếu hoặc hạng mục...", 0);
    private final JComboBox<String> cboNghiemThu = new JComboBox<>(new String[]{
        "Nghiệm thu: Tất cả kết quả", "Nghiệm thu: Đạt", "Nghiệm thu: Chưa đạt", "Nghiệm thu: Chờ kết quả"
    });
    private final JComboBox<String> cboThoiGian = new JComboBox<>(new String[]{
        "Thời gian: 7 ngày gần nhất", "Thời gian: 30 ngày gần nhất", "Thời gian: 90 ngày gần nhất", "Thời gian: Tất cả"
    });
    private List<LichSuHangMuc> danhSach = List.of();
    private final MauBang mauBang = new MauBang();
    private final JTable bang = new JTable(mauBang);
    private final PhanTrangPanel phanTrang = new PhanTrangPanel(true, "hạng mục", true);
    private final JLabel lblTrangThai = new JLabel();
    private final Timer choNhap;
    private int luotTai;
    private int trang = 1;
    private boolean dangTai;

    public LichSuLamViecPanel(TaiKhoan taiKhoan) {
        super(new BorderLayout());
        choNhap = new Timer(250, suKien -> lamMoi());
        choNhap.setRepeats(false);
        JPanel cot = new JPanel(new GridBagLayout());
        cot.setOpaque(false);
        cot.setBorder(BorderFactory.createEmptyBorder(15, 22, 18, 22));
        themKhoi(cot, taoNhan("Lịch sử hạng mục đã thực hiện · " + taiKhoan.getHoTen(),
                ThemeFlatLaf.FONT_TIEU_DE_LON, ThemeFlatLaf.MAU_CHU_CHINH), 0);
        themKhoi(cot, taoNhan("Tra cứu lại lượt sửa theo biển số, vật tư thực dùng và kết quả nghiệm thu của từng hạng mục.",
                ThemeFlatLaf.FONT_CHU_THUONG, ThemeFlatLaf.MAU_CHU_PHU), 3);
        themKhoi(cot, taoKhung(), 12);

        JPanel nen = new JPanel(new BorderLayout());
        nen.setBackground(Color.WHITE);
        nen.add(cot, BorderLayout.NORTH);
        JScrollPane cuon = new JScrollPane(nen);
        cuon.setBorder(BorderFactory.createEmptyBorder());
        cuon.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        cuon.getVerticalScrollBar().setUnitIncrement(16);
        add(cuon, BorderLayout.CENTER);
        caiDatLoc();
    }

    // Đọc một trang trên luồng nền và bỏ kết quả cũ khi người dùng đổi bộ lọc.
    public void lamMoi() {
        if (dangTai || choNhap.isRunning()) {
            return;
        }
        dangTai = true;
        int luot = luotTai;
        int trangYeuCau = trang;
        String tuKhoa = txtTim.getText();
        String ketQua = KET_QUA_SQL[cboNghiemThu.getSelectedIndex()];
        int soNgay = SO_NGAY[cboThoiGian.getSelectedIndex()];
        LocalDate tuNgay = soNgay == 0 ? null : LocalDate.now().minusDays(soNgay - 1L);
        Thread doc = new Thread(() -> {
            TrangLichSu duLieu = null;
            String loi = null;
            try {
                duLieu = dao.taiLichSu(tuKhoa, ketQua, tuNgay, trangYeuCau, PhanTrangPanel.SO_DONG_MOI_TRANG);
            } catch (SQLException | RuntimeException ex) {
                loi = "Không tải được lịch sử: " + ex.getMessage();
            }
            TrangLichSu ketQuaDoc = duLieu;
            String loiDoc = loi;
            SwingUtilities.invokeLater(() -> nhanDuLieu(luot, ketQuaDoc, loiDoc));
        }, "tai-lich-su-sua-chua");
        doc.setDaemon(true);
        doc.start();
    }

    // Điền dữ liệu vào JTable, cập nhật số trang và trạng thái khi bảng rỗng.
    private void nhanDuLieu(int luot, TrangLichSu duLieu, String loi) {
        dangTai = false;
        if (luot != luotTai) {
            lamMoi();
            return;
        }
        trang = duLieu == null ? 1 : duLieu.trang();
        danhSach = duLieu == null ? List.of() : duLieu.danhSach();
        mauBang.fireTableDataChanged();
        phanTrang.capNhatDuLieu(trang, duLieu == null ? 0 : duLieu.tongDong());
        lblTrangThai.setForeground(loi == null ? ThemeFlatLaf.MAU_CHU_PHU : ThemeFlatLaf.MAU_DO_CHU);
        lblTrangThai.setText(loi == null ? "Không có hạng mục phù hợp." : loi);
        lblTrangThai.setVisible(danhSach.isEmpty());
        canCaoDong();
    }

    // Dựng thẻ với bộ lọc hai bên, đầu bảng và phân trang như thiết kế.
    private JPanel taoKhung() {
        TheBoGocPanel the = new TheBoGocPanel(new BorderLayout(0, 10), 7, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        the.setBorder(BorderFactory.createEmptyBorder(14, 15, 14, 15));
        JPanel loc = new JPanel(new BorderLayout(10, 0));
        loc.setOpaque(false);
        txtTim.setPreferredSize(new Dimension(320, 32));
        loc.add(txtTim, BorderLayout.WEST);
        JPanel locPhai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        locPhai.setOpaque(false);
        locPhai.add(cboNghiemThu);
        locPhai.add(cboThoiGian);
        loc.add(locPhai, BorderLayout.EAST);
        the.add(loc, BorderLayout.NORTH);

        caiDatBang();
        JPanel khungBang = new JPanel(new BorderLayout());
        khungBang.setBackground(Color.WHITE);
        khungBang.setBorder(BorderFactory.createLineBorder(ThemeFlatLaf.MAU_VIEN));
        khungBang.add(bang.getTableHeader(), BorderLayout.NORTH);
        khungBang.add(bang, BorderLayout.CENTER);
        lblTrangThai.setText("Đang tải lịch sử…");
        lblTrangThai.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        lblTrangThai.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        lblTrangThai.setBorder(BorderFactory.createEmptyBorder(12, 10, 12, 10));
        khungBang.add(lblTrangThai, BorderLayout.SOUTH);
        the.add(khungBang, BorderLayout.CENTER);
        the.add(phanTrang, BorderLayout.SOUTH);
        return the;
    }

    // Tìm theo nội dung đã nhập, chuyển về trang một khi đổi tiêu chí lọc.
    private void caiDatLoc() {
        cboNghiemThu.putClientProperty(FlatClientProperties.STYLE, "arc: 10; padding: 4,10,4,10; borderColor: #D1DFDC; focusedBorderColor: #116653");
        cboThoiGian.putClientProperty(FlatClientProperties.STYLE, "arc: 10; padding: 4,10,4,10; borderColor: #D1DFDC; focusedBorderColor: #116653");
        for (JComboBox<String> o : List.of(cboNghiemThu, cboThoiGian)) {
            o.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
            o.setBackground(Color.WHITE);
            o.setPreferredSize(new Dimension(o.getPreferredSize().width + 8, 32));
            o.addActionListener(suKien -> datTrang(1, false));
        }
        txtTim.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent suKien) {
                datTrang(1, true);
            }
            @Override public void removeUpdate(DocumentEvent suKien) {
                datTrang(1, true);
            }
            @Override public void changedUpdate(DocumentEvent suKien) {
                datTrang(1, true);
            }
        });
        phanTrang.capNhatDuLieu(1, 0);
        phanTrang.datSuKienChuyenTrang(trangMoi -> datTrang(trangMoi, false));
    }

    // Trì hoãn nhẹ khi gõ tìm để tránh truy vấn lại sau mỗi phím.
    private void datTrang(int trangMoi, boolean doiNhap) {
        trang = trangMoi;
        luotTai++;
        if (doiNhap) {
            choNhap.restart();
        } else {
            choNhap.stop();
            lamMoi();
        }
    }

    // Chỉ kẻ ngang, đồng bộ mép chữ đầu cột và các dòng, giữ bảng chỉ đọc.
    private void caiDatBang() {
        ThemeFlatLaf.chuanHoaBang(bang);
        bang.setRowHeight(CAO_DONG);
        bang.setRowSelectionAllowed(false);
        bang.getTableHeader().setPreferredSize(new Dimension(0, 34));
        bang.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getTableCellRendererComponent(JTable b, Object giaTri, boolean chon,
                    boolean focus, int dong, int cot) {
                JLabel nhan = (JLabel) super.getTableCellRendererComponent(b, giaTri, false, false, dong, cot);
                nhan.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
                nhan.setBackground(ThemeFlatLaf.MAU_NEN_CHI_DOC);
                nhan.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
                nhan.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, cot < RONG_COT.length - 1 ? 1 : 0, ThemeFlatLaf.MAU_VIEN),
                        BorderFactory.createEmptyBorder(0, 12, 0, 0)));
                return nhan;
            }
        });
        for (int i = 0; i < RONG_COT.length; i++) {
            bang.getColumnModel().getColumn(i).setPreferredWidth(RONG_COT[i]);
            bang.getColumnModel().getColumn(i).setCellRenderer(new ODuLieu());
        }
        bang.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent suKien) {
                SwingUtilities.invokeLater(LichSuLamViecPanel.this::canCaoDong);
            }
        });
    }

    // Tăng chiều cao cho tên hạng mục dài và danh sách nhiều vật tư.
    private void canCaoDong() {
        for (int i = 0; i < bang.getRowCount(); i++) {
            int cao = CAO_DONG;
            for (int cot = 0; cot < 3; cot++) {
                JTextArea chu = taoChuO(i, cot);
                chu.setSize(Math.max(20, bang.getColumnModel().getColumn(cot).getWidth() - 20), Short.MAX_VALUE);
                cao = Math.max(cao, chu.getPreferredSize().height + 14);
            }
            if (bang.getRowHeight(i) != cao) {
                bang.setRowHeight(i, cao);
            }
        }
        revalidate();
        repaint();
    }

    // Dùng tên thật và số lượng đã ghi trong SQL để soạn nội dung cột vật tư.
    private String moTaVatTu(LichSuHangMuc muc) {
        DecimalFormat mauSo = new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.forLanguageTag("vi-VN")));
        List<String> ten = new ArrayList<>();
        for (VatTuThucDung vatTu : muc.vatTu()) {
            ten.add(mauSo.format(vatTu.soLuong()) + " " + vatTu.phuTung().getDonViTinh() + " "
                    + vatTu.phuTung().getTenPhuTung());
        }
        return ten.isEmpty() ? "—" : String.join(", ", ten);
    }

    // Màu nghiệm thu phân biệt đạt lần đầu, đạt sau sửa lại và chưa đạt.
    private NhanBoGocLabel taoKetQua(LichSuHangMuc muc) {
        String ketQua = muc.hangMuc().getKetQuaNghiemThu();
        boolean suaLai = muc.hangMuc().getSoLanSuaLai() > 0;
        if ("DAT".equals(ketQua)) {
            return ThemeFlatLaf.taoNhanTrangThai(suaLai ? "Đạt (Lần " + muc.tinhLanNghiemThuDat() + " · Đã sửa lại)"
                    : "Đạt (Lần 1)", suaLai ? ThemeFlatLaf.MAU_CAM_NEN : ThemeFlatLaf.MAU_CHINH_NHE,
                    suaLai ? ThemeFlatLaf.MAU_CAM_CHU : ThemeFlatLaf.MAU_CHINH);
        }
        if ("CHUA_DAT".equals(ketQua)) {
            return ThemeFlatLaf.taoNhanTrangThai("Chưa đạt", ThemeFlatLaf.MAU_DO_NEN, ThemeFlatLaf.MAU_DO_CHU);
        }
        return ThemeFlatLaf.taoNhanTrangThai("Chờ kết quả", ThemeFlatLaf.MAU_NEN_CHI_DOC, ThemeFlatLaf.MAU_CHU_PHU);
    }

    // Tạo ô chữ nhiều dòng, tự xuống dòng theo bề rộng cột.
    private JTextArea taoChuO(int dong, int cot) {
        JTextArea chu = new JTextArea(String.valueOf(mauBang.getValueAt(dong, cot)));
        chu.setEditable(false);
        chu.setLineWrap(true);
        chu.setWrapStyleWord(true);
        chu.setOpaque(false);
        chu.setBorder(BorderFactory.createEmptyBorder());
        chu.setFont(cot == 0 ? ThemeFlatLaf.FONT_CHU_DAM : ThemeFlatLaf.FONT_CHU_THUONG);
        chu.setForeground(cot == 2 ? ThemeFlatLaf.MAU_CHU_PHU : ThemeFlatLaf.MAU_CHU_CHINH);
        return chu;
    }

    // Căn các khối dọc theo cùng lề của màn.
    private void themKhoi(JPanel cha, JComponent con, int dem) {
        GridBagConstraints viTri = new GridBagConstraints();
        viTri.gridx = 0;
        viTri.gridy = cha.getComponentCount();
        viTri.weightx = 1;
        viTri.fill = GridBagConstraints.HORIZONTAL;
        viTri.insets.top = dem;
        cha.add(con, viTri);
    }

    // Dùng màu và font của bảng thiết kế cho nhãn.
    private JLabel taoNhan(String chu, Font font, Color mau) {
        JLabel nhan = new JLabel(chu);
        nhan.setFont(font);
        nhan.setForeground(mau);
        return nhan;
    }

    // Mô hình JTable chỉ đọc, giữ dữ liệu theo thực thể lịch sử.
    private class MauBang extends AbstractTableModel {
        private static final long serialVersionUID = 1L;

        @Override public int getRowCount() {
            return danhSach.size();
        }
        @Override public int getColumnCount() {
            return TEN_COT.length;
        }
        @Override public String getColumnName(int cot) {
            return TEN_COT[cot];
        }

        // Trả giá trị từng cột từ hồ sơ đã nạp.
        @Override
        public Object getValueAt(int dong, int cot) {
            LichSuHangMuc muc = danhSach.get(dong);
            ChiTietSuaChua hangMuc = muc.hangMuc();
            PhieuTiepNhan phieu = hangMuc.getPhieuSuaChua().getPhieuTiepNhan();
            return switch (cot) {
                case 0 -> phieu.getMaPhieu() + " · " + phieu.getXe().getBienSo();
                case 1 -> hangMuc.getTenHangMuc();
                case 2 -> moTaVatTu(muc);
                case 3 -> hangMuc.getKetQuaNghiemThu();
                default -> muc.thoiDiem() == null ? "—" : MAU_NGAY.format(muc.thoiDiem());
            };
        }
    }

    // Vẽ ô chữ, thời điểm và badge theo màu, giữ căn giữa theo chiều dọc.
    private class ODuLieu implements TableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(JTable b, Object giaTri, boolean chon,
                boolean focus, int dong, int cot) {
            LichSuHangMuc muc = danhSach.get(dong);
            int rong = b.getColumnModel().getColumn(cot).getWidth();
            int cao = b.getRowHeight(dong) - b.getRowMargin();
            if (cot < 3) {
                JTextArea chu = taoChuO(dong, cot);
                chu.setSize(Math.max(20, rong - 20), Short.MAX_VALUE);
                int tren = Math.max(3, (cao - chu.getPreferredSize().height) / 2);
                chu.setBorder(BorderFactory.createEmptyBorder(tren, 10, 0, 10));
                chu.setToolTipText(chu.getText());
                chu.setOpaque(true);
                chu.setBackground(Color.WHITE);
                return chu;
            }
            if (cot == 4) {
                JLabel nhan = taoNhan(String.valueOf(giaTri), ThemeFlatLaf.FONT_CHU_NHO, ThemeFlatLaf.MAU_CHU_PHU);
                nhan.setOpaque(true);
                nhan.setBackground(Color.WHITE);
                nhan.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                if (muc.thoiDiem() != null) {
                    nhan.setToolTipText((muc.theoThoiDiemPhieu() ? "Thời điểm hoàn tất phiếu: " : "Thời điểm báo xong: ")
                            + MAU_CHI_TIET.format(muc.thoiDiem()));
                }
                return nhan;
            }
            JPanel o = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            o.setBackground(Color.WHITE);
            NhanBoGocLabel nhan = taoKetQua(muc);
            int tren = Math.max(3, (cao - nhan.getPreferredSize().height) / 2);
            o.setBorder(BorderFactory.createEmptyBorder(tren, 10, 0, 10));
            o.add(nhan);
            o.setSize(rong, cao);
            o.doLayout();
            return o;
        }
    }
}
