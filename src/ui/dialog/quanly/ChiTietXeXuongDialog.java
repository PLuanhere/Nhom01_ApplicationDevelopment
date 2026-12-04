package ui.dialog.quanly;

import dao.XeTrongXuongDAO;
import entity.ChiTietSuaChua;
import entity.HoSoXeTrongXuong;
import entity.KhachHang;
import entity.NhanVien;
import entity.PhieuSuaChua;
import entity.PhieuTiepNhan;
import entity.Xe;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import utils.DinhDangUtil;

/** Dialog xem chi tiết tiến độ từng hạng mục và thợ phụ trách của xe trong xưởng. */
public class ChiTietXeXuongDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private final transient XeTrongXuongDAO xeTrongXuongDAO;
    private final transient HoSoXeTrongXuong hoSo;
    private final transient java.util.List<ChiTietSuaChua> danhSachHangMuc = new java.util.ArrayList<>();
    private final DefaultTableModel modelHangMuc;
    private final JTable tblHangMuc;
    private final JLabel lblThongBaoHangMuc;
    private final JButton btnDong;

    /** Khởi tạo dialog chi tiết xe đang xử lý trong xưởng. */
    public ChiTietXeXuongDialog(Frame owner, XeTrongXuongDAO xeTrongXuongDAO, HoSoXeTrongXuong hoSo) {
        super(owner, "Chi tiết tiến độ xe · " + hoSo.getPhieuTiepNhan().getMaPhieu()
                + " (" + hoSo.getPhieuTiepNhan().getXe().getBienSo() + ")", true);
        this.xeTrongXuongDAO = xeTrongXuongDAO;
        this.hoSo = hoSo;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(true);
        getRootPane().putClientProperty("JRootPane.titleBarBackground", ThemeFlatLaf.MAU_TITLE_BAR);
        getRootPane().putClientProperty("JRootPane.titleBarForeground", ThemeFlatLaf.MAU_SIDEBAR_CHU);

        JPanel pnlGoc = new JPanel(new BorderLayout());
        pnlGoc.setBackground(Color.WHITE);

        JPanel pnlThan = new JPanel(new BorderLayout(0, 14));
        pnlThan.setBackground(Color.WHITE);
        pnlThan.setBorder(BorderFactory.createEmptyBorder(16, 20, 14, 20));

        pnlThan.add(taoTheThongTinChung(), BorderLayout.NORTH);

        JPanel pnlKhuBang = new JPanel(new BorderLayout(0, 8));
        pnlKhuBang.setOpaque(false);

        lblThongBaoHangMuc = new JLabel("Danh sách hạng mục sửa chữa & thợ phụ trách:");
        lblThongBaoHangMuc.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        lblThongBaoHangMuc.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        pnlKhuBang.add(lblThongBaoHangMuc, BorderLayout.NORTH);

        String[] cot = {
                "MÃ MỤC", "HẠNG MỤC SỬA CHỮA", "THỢ PHỤ TRÁCH", "PHÂN CÔNG",
                "TIẾN ĐỘ", "NGHIỆM THU", "CÔNG (VNĐ)"
        };
        modelHangMuc = new DefaultTableModel(cot, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tblHangMuc = new JTable(modelHangMuc);
        ThemeFlatLaf.chuanHoaBang(tblHangMuc);
        tblHangMuc.setRowHeight(42);
        tblHangMuc.setRowSelectionAllowed(false);

        cauHinhCot(0, 82, 88, 100);
        cauHinhCot(1, 180, 240, 0);
        cauHinhCot(2, 130, 150, 0);
        cauHinhCot(3, 86, 92, 106);
        cauHinhCot(4, 96, 104, 120);
        cauHinhCot(5, 114, 122, 140);
        cauHinhCot(6, 102, 110, 130);

        tblHangMuc.getColumnModel().getColumn(0).setCellRenderer(new RendererDam());
        tblHangMuc.getColumnModel().getColumn(1).setCellRenderer(new RendererThuong());
        tblHangMuc.getColumnModel().getColumn(2).setCellRenderer(new RendererThuong());
        tblHangMuc.getColumnModel().getColumn(3).setCellRenderer(new RendererThuong());
        tblHangMuc.getColumnModel().getColumn(4).setCellRenderer(new RendererTrangThai());
        tblHangMuc.getColumnModel().getColumn(5).setCellRenderer(new RendererTrangThai());
        tblHangMuc.getColumnModel().getColumn(6).setCellRenderer(new RendererCanPhai());

        JScrollPane scrBang = new JScrollPane(tblHangMuc);
        scrBang.setBorder(BorderFactory.createLineBorder(ThemeFlatLaf.MAU_VIEN, 1));
        scrBang.getViewport().setBackground(Color.WHITE);
        scrBang.getVerticalScrollBar().setUnitIncrement(16);
        scrBang.setPreferredSize(new Dimension(880, 230));
        pnlKhuBang.add(scrBang, BorderLayout.CENTER);

        pnlThan.add(pnlKhuBang, BorderLayout.CENTER);
        pnlGoc.add(pnlThan, BorderLayout.CENTER);

        JPanel pnlChan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        pnlChan.setBackground(ThemeFlatLaf.MAU_NEN_APP);
        pnlChan.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, ThemeFlatLaf.MAU_VIEN));

        btnDong = ThemeFlatLaf.taoNutChinh("Đóng");
        btnDong.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dispose();
            }
        });
        pnlChan.add(btnDong);
        pnlGoc.add(pnlChan, BorderLayout.SOUTH);

        setContentPane(pnlGoc);
        caiDatPhimTat();
        taiDanhSachHangMuc();

        setSize(960, 560);
        setMinimumSize(new Dimension(900, 480));
        setLocationRelativeTo(owner);
    }

    private void cauHinhCot(int chiSo, int minW, int prefW, int maxW) {
        TableColumn col = tblHangMuc.getColumnModel().getColumn(chiSo);
        col.setMinWidth(minW);
        col.setPreferredWidth(prefW);
        if (maxW > 0) {
            col.setMaxWidth(maxW);
        }
    }

    private TheBoGocPanel taoTheThongTinChung() {
        LocalDateTime hienTai = LocalDateTime.now();
        boolean treHen = hoSo.isTreHen(hienTai);
        Color mauNen = treHen ? ThemeFlatLaf.MAU_DO_THE_TB : ThemeFlatLaf.MAU_NEN_THE_MOI;
        Color mauVien = treHen ? ThemeFlatLaf.MAU_DO_VIEN : ThemeFlatLaf.MAU_VIEN;

        TheBoGocPanel pnl = new TheBoGocPanel(new BorderLayout(0, 10), 8, mauNen, mauVien);
        pnl.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));

        PhieuTiepNhan ptn = hoSo.getPhieuTiepNhan();
        Xe xe = ptn.getXe();
        KhachHang kh = ptn.getKhachHang();
        PhieuSuaChua psc = hoSo.getPhieuSuaChua();
        NhanVien phuTrach = hoSo.getNguoiPhuTrach();

        JPanel pnlLuoi = new JPanel(new GridLayout(3, 2, 18, 6));
        pnlLuoi.setOpaque(false);

        String maHoSo = ptn.getMaPhieu() + (psc != null ? "  ·  Lệnh: " + psc.getMaPhieuSC() : "");
        String khach = kh.getHoTen() + " (" + kh.getSoDienThoai() + ")";
        String henGiaoText = hoSo.getHanGiao() == null
                ? "Chưa ấn định hạn giao"
                : DinhDangUtil.dinhDangNgayGio(hoSo.getHanGiao())
                  + (treHen ? " (" + hoSo.getChuoiThoiGianTre(hienTai) + ")" : "");
        String nguoiPhuTrachText = phuTrach == null
                ? "Đang chờ phân công"
                : phuTrach.getHoTen() + " (" + phuTrach.getMaNhanVien() + ")";

        pnlLuoi.add(taoDongThongTin("Mã hồ sơ:", maHoSo, ThemeFlatLaf.MAU_CHU_CHINH));
        pnlLuoi.add(taoDongThongTin("Xe:", xe.getBienSo() + " · " + xe.ghepTenXe(), ThemeFlatLaf.MAU_CHU_CHINH));
        pnlLuoi.add(taoDongThongTin("Khách hàng:", khach, ThemeFlatLaf.MAU_CHU_CHINH));
        pnlLuoi.add(taoDongThongTin("Bước hiện tại:", hoSo.getBuocHienTaiHienThi(), ThemeFlatLaf.MAU_CHINH));
        pnlLuoi.add(taoDongThongTin("Hạn giao:", henGiaoText,
                treHen ? ThemeFlatLaf.MAU_DO_DAM : ThemeFlatLaf.MAU_CHU_CHINH));
        pnlLuoi.add(taoDongThongTin("Phụ trách:", nguoiPhuTrachText, ThemeFlatLaf.MAU_CHU_CHINH));

        JPanel pnlDuoi = new JPanel();
        pnlDuoi.setLayout(new BoxLayout(pnlDuoi, BoxLayout.Y_AXIS));
        pnlDuoi.setOpaque(false);
        pnlDuoi.add(taoDongThongTin("Yêu cầu khách:", ptn.getYeuCauKhachHang(), ThemeFlatLaf.MAU_CHU_PHU));
        pnlDuoi.add(Box.createVerticalStrut(4));
        pnlDuoi.add(taoDongThongTin("Vấn đề / Tiến độ:", hoSo.getVanDeDangVuong(),
                treHen ? ThemeFlatLaf.MAU_DO_CHU : ThemeFlatLaf.MAU_CHU_CHINH));

        pnl.add(pnlLuoi, BorderLayout.CENTER);
        pnl.add(pnlDuoi, BorderLayout.SOUTH);
        return pnl;
    }

    private JPanel taoDongThongTin(String nhan, String giaTri, Color mauGiaTri) {
        JPanel pnl = new JPanel(new BorderLayout(6, 0));
        pnl.setOpaque(false);

        JLabel lblNhan = new JLabel(nhan);
        lblNhan.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblNhan.setForeground(ThemeFlatLaf.MAU_CHU_PHU);

        String hienThi = giaTri == null || giaTri.isBlank() ? "—" : giaTri;
        JLabel lblGiaTri = new JLabel(hienThi);
        lblGiaTri.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblGiaTri.setForeground(mauGiaTri);
        lblGiaTri.setMinimumSize(new Dimension(0, 0));
        lblGiaTri.setToolTipText(hienThi);

        pnl.add(lblNhan, BorderLayout.WEST);
        pnl.add(lblGiaTri, BorderLayout.CENTER);
        return pnl;
    }

    private void taiDanhSachHangMuc() {
        final PhieuSuaChua psc = hoSo.getPhieuSuaChua();
        if (psc == null) {
            lblThongBaoHangMuc.setText("Hồ sơ chưa phát hành lệnh sửa chữa (đang ở bước kiểm tra / báo giá).");
            return;
        }
        Thread luong = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final List<ChiTietSuaChua> ds = xeTrongXuongDAO.layDanhSachHangMucCuaPhieu(psc);
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            if (!isDisplayable()) {
                                return;
                            }
                            danhSachHangMuc.clear();
                            danhSachHangMuc.addAll(ds);
                            modelHangMuc.setRowCount(0);
                            int soXong = 0;
                            long tongTienCong = 0L;
                            for (ChiTietSuaChua ct : ds) {
                                if ("HOAN_THANH".equals(ct.getTrangThaiSua())) {
                                    soXong++;
                                }
                                tongTienCong += ct.getDonGiaCong();
                                String tenTho = ct.getThoThucHien() == null
                                        ? "Chưa gán"
                                        : ct.getThoThucHien().getHoTen() + " (" + ct.getThoThucHien().getMaNhanVien() + ")";
                                String phanCong = "HANG_CHO".equals(ct.getTrangThaiPhanCong())
                                        ? "Hàng chờ"
                                        : "Đã giao";
                                String tenHM = ct.getTenHangMuc()
                                        + (ct.isPhatSinh() ? " [Phát sinh]" : "")
                                        + (ct.getSoLanSuaLai() > 0 ? " (Sửa lại lần " + ct.getSoLanSuaLai() + ")" : "");
                                modelHangMuc.addRow(new Object[] {
                                        ct.getMaChiTietSC(),
                                        tenHM,
                                        tenTho,
                                        phanCong,
                                        dinhDangTrangThaiSua(ct.getTrangThaiSua()),
                                        dinhDangNghiemThu(ct.getKetQuaNghiemThu()),
                                        DinhDangUtil.dinhDangTien(ct.getDonGiaCong())
                                });
                            }
                            lblThongBaoHangMuc.setText("Danh sách hạng mục sửa chữa (" + soXong + "/" + ds.size()
                                    + " hoàn thành · Tổng công: " + DinhDangUtil.dinhDangTien(tongTienCong) + "):");
                        }
                    });
                } catch (final SQLException ex) {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            JOptionPane.showMessageDialog(
                                    ChiTietXeXuongDialog.this,
                                    "Không tải được danh sách hạng mục: " + ex.getMessage(),
                                    "Lỗi dữ liệu",
                                    JOptionPane.ERROR_MESSAGE
                            );
                        }
                    });
                }
            }
        }, "garage-load-chitiet-xexuong");
        luong.setDaemon(true);
        luong.start();
    }

    private String dinhDangTrangThaiSua(String ma) {
        if ("HOAN_THANH".equals(ma)) {
            return "Hoàn thành";
        }
        if ("DANG_SUA".equals(ma)) {
            return "Đang sửa";
        }
        if ("CAN_SUA_LAI".equals(ma)) {
            return "Cần sửa lại";
        }
        return "Chờ sửa";
    }

    private String dinhDangNghiemThu(String ma) {
        if ("DAT".equals(ma)) {
            return "Đạt";
        }
        if ("CHUA_DAT".equals(ma)) {
            return "Chưa đạt";
        }
        return "Chưa nghiệm thu";
    }

    private void caiDatPhimTat() {
        getRootPane().setDefaultButton(btnDong);
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "dongChiTietXeEsc");
        getRootPane().getActionMap().put("dongChiTietXeEsc", new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                dispose();
            }
        });
    }

    private static class RendererDam extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            lbl.setFont(ThemeFlatLaf.FONT_CHU_DAM);
            lbl.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
            lbl.setBackground(Color.WHITE);
            lbl.setToolTipText(value == null ? "" : value.toString());
            return lbl;
        }
    }

    private class RendererThuong extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            String txt = value == null ? "" : value.toString();
            lbl.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
            lbl.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
            lbl.setBackground(Color.WHITE);
            int modelRow = table.convertRowIndexToModel(row);
            if (column == 1 && modelRow >= 0 && modelRow < danhSachHangMuc.size()) {
                String lyDo = danhSachHangMuc.get(modelRow).getLyDoChuaDat();
                if (lyDo != null && !lyDo.isBlank()) {
                    lbl.setToolTipText(txt + " — Lý do chưa đạt: " + lyDo);
                } else {
                    lbl.setToolTipText(txt);
                }
            } else {
                lbl.setToolTipText(txt);
            }
            return lbl;
        }
    }

    private class RendererTrangThai extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            String txt = value == null ? "" : value.toString();
            lbl.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
            if ("Cần sửa lại".equals(txt) || "Chưa đạt".equals(txt)) {
                lbl.setForeground(ThemeFlatLaf.MAU_DO_DAM);
            } else if ("Hoàn thành".equals(txt) || "Đạt".equals(txt)) {
                lbl.setForeground(ThemeFlatLaf.MAU_CHINH);
            } else if ("Đang sửa".equals(txt)) {
                lbl.setForeground(ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU);
            } else {
                lbl.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
            }
            lbl.setBackground(Color.WHITE);
            int modelRow = table.convertRowIndexToModel(row);
            if (modelRow >= 0 && modelRow < danhSachHangMuc.size()) {
                String lyDo = danhSachHangMuc.get(modelRow).getLyDoChuaDat();
                if (lyDo != null && !lyDo.isBlank()) {
                    lbl.setToolTipText(txt + " — " + lyDo);
                } else {
                    lbl.setToolTipText(txt);
                }
            } else {
                lbl.setToolTipText(txt);
            }
            return lbl;
        }
    }

    private static class RendererCanPhai extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        RendererCanPhai() {
            setHorizontalAlignment(SwingConstants.RIGHT);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            lbl.setFont(ThemeFlatLaf.FONT_CHU_DAM);
            lbl.setForeground(ThemeFlatLaf.MAU_CHINH);
            lbl.setBackground(Color.WHITE);
            return lbl;
        }
    }
}
