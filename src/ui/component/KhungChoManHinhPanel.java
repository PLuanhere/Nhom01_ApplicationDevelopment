package ui.component;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import utils.BieuTuongUtil;

/**
 * Khung mau man hinh chuan chi tiet Figma Trang 6:
 * - Man Tong quan (01.1, 02.1, 04.1): 4 KPI card + Banner xanh duong + Bo cuc 2 cot (Uu tien + Tom tat hom nay).
 * - Man Danh sach (01.4, 03.1...): Thanh Tab loc co so dem + O tim kiem noi trang + Bang JTable + PhanTrang 10 dong/trang.
 */
public class KhungChoManHinhPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    public KhungChoManHinhPanel(String maFigma, String tieuDe, String moTa, String nutChinh,
                                String nguoiPhuTrach, String goiYBuocTiep, boolean laManTongQuan) {
        this(maFigma, tieuDe, moTa, nutChinh, nguoiPhuTrach, goiYBuocTiep, laManTongQuan, null);
    }

    public KhungChoManHinhPanel(String maFigma, String tieuDe, String moTa, String nutChinh,
                                String nguoiPhuTrach, String goiYBuocTiep, boolean laManTongQuan,
                                Runnable khiBamNutChinh) {
        setLayout(new BorderLayout(0, 14));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(16, 22, 16, 22));
        setDoubleBuffered(true);

        // 1. Dau trang: Tieu de + Mo ta + Nut chinh #116653
        JPanel pnlTren = new JPanel();
        pnlTren.setLayout(new BoxLayout(pnlTren, BoxLayout.Y_AXIS));
        pnlTren.setOpaque(false);

        JPanel pnlHeader = new JPanel(new BorderLayout(12, 0));
        pnlHeader.setOpaque(false);

        JPanel pnlTieuDe = new JPanel();
        pnlTieuDe.setLayout(new BoxLayout(pnlTieuDe, BoxLayout.Y_AXIS));
        pnlTieuDe.setOpaque(false);

        JLabel lblTitle = new JLabel(tieuDe);
        lblTitle.setFont(ThemeFlatLaf.FONT_TIEU_DE_LON);
        lblTitle.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);

        JLabel lblSub = new JLabel(moTa + " · [Figma " + maFigma + " · Phụ trách: " + nguoiPhuTrach + "]");
        lblSub.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        lblSub.setForeground(ThemeFlatLaf.MAU_CHU_PHU);

        pnlTieuDe.add(lblTitle);
        pnlTieuDe.add(Box.createVerticalStrut(2));
        pnlTieuDe.add(lblSub);

        pnlHeader.add(pnlTieuDe, BorderLayout.WEST);
        if (nutChinh != null && !nutChinh.isEmpty()) {
            javax.swing.JButton btnChinh = ThemeFlatLaf.taoNutChinh(nutChinh);
            if (khiBamNutChinh != null) {
                btnChinh.addActionListener(e -> khiBamNutChinh.run());
            }
            pnlHeader.add(btnChinh, BorderLayout.EAST);
        }
        pnlTren.add(pnlHeader);

        if (laManTongQuan) {
            pnlTren.add(Box.createVerticalStrut(14));
            JPanel pnlKpi = new JPanel(new GridLayout(1, 4, 12, 0));
            pnlKpi.setOpaque(false);
            pnlKpi.add(taoTheKpi("Đang xử lý", "05", "Hồ sơ đang thực hiện trong xưởng",
                    Color.WHITE, ThemeFlatLaf.MAU_VIEN, ThemeFlatLaf.MAU_CHU_CHINH, ThemeFlatLaf.MAU_CHU_PHU));
            pnlKpi.add(taoTheKpi("Sẵn sàng bước tiếp", "03", "Đủ điều kiện chuyển bước (Xanh rêu)",
                    ThemeFlatLaf.MAU_CHINH_NHE, ThemeFlatLaf.MAU_CHINH_VIEN, ThemeFlatLaf.MAU_CHINH, ThemeFlatLaf.MAU_CHINH));
            pnlKpi.add(taoTheKpi("Quá giờ / Trễ hẹn", "01", "Cần ưu tiên xử lý ngay (Đỏ)",
                    ThemeFlatLaf.MAU_DO_NEN, ThemeFlatLaf.MAU_DO_VIEN, ThemeFlatLaf.MAU_DO_CHU, ThemeFlatLaf.MAU_DO_CHU));
            pnlKpi.add(taoTheKpi("Cảnh báo / Hàng chờ", "02", "Chờ xử lý / Sắp hết kho (Cam)",
                    ThemeFlatLaf.MAU_CAM_NEN, ThemeFlatLaf.MAU_CAM_VIEN, ThemeFlatLaf.MAU_CAM_CHU, ThemeFlatLaf.MAU_CAM_CHU));
            pnlTren.add(pnlKpi);
        }

        // Banner xanh duong bo goc + icon thong tin vector
        pnlTren.add(Box.createVerticalStrut(12));
        TheBoGocPanel pnlGoiY = new TheBoGocPanel(
                new BorderLayout(8, 0), 6,
                ThemeFlatLaf.MAU_XANH_HUONG_DAN_NEN, ThemeFlatLaf.MAU_XANH_HUONG_DAN_VIEN);
        pnlGoiY.setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));

        JLabel lblGoiY = new JLabel("Gợi ý bước tiếp theo: " + goiYBuocTiep,
                BieuTuongUtil.iconThongTin(15, ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU), JLabel.LEFT);
        lblGoiY.setIconTextGap(8);
        lblGoiY.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblGoiY.setForeground(ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU);
        pnlGoiY.add(lblGoiY, BorderLayout.CENTER);
        pnlTren.add(pnlGoiY);

        add(pnlTren, BorderLayout.NORTH);

        if (laManTongQuan) {
            add(taoNoiDungTongQuanHaiCot(maFigma, nguoiPhuTrach), BorderLayout.CENTER);
        } else {
            add(taoNoiDungDanhSachChuan(maFigma, tieuDe, nguoiPhuTrach), BorderLayout.CENTER);
        }
    }

    private JPanel taoNoiDungTongQuanHaiCot(String maFigma, String nguoiPhuTrach) {
        JPanel pnlChinh = new JPanel(new BorderLayout(16, 0));
        pnlChinh.setOpaque(false);

        // Cot trai: Viec can xu ly ngay (giong Figma 01.1 / 02.1 / 04.1)
        TheBoGocPanel pnlTrai = new TheBoGocPanel(new BorderLayout(0, 12), 7, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        pnlTrai.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JPanel pnlHeaderTrai = new JPanel(new BorderLayout(8, 0));
        pnlHeaderTrai.setOpaque(false);

        JLabel lblTieuDeTrai = new JLabel("Việc cần xử lý ngay (Xếp theo độ ưu tiên)");
        lblTieuDeTrai.setFont(ThemeFlatLaf.FONT_TIEU_DE_VUA);
        lblTieuDeTrai.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);

        NhanBoGocLabel lblUuTien = new NhanBoGocLabel(
                "Ưu tiên: Quá hạn → Sắp hẹn → Chờ lâu", 4,
                ThemeFlatLaf.MAU_NEN_APP, ThemeFlatLaf.MAU_CHU_PHU, ThemeFlatLaf.MAU_VIEN, 3, 8);
        lblUuTien.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);

        pnlHeaderTrai.add(lblTieuDeTrai, BorderLayout.WEST);
        pnlHeaderTrai.add(lblUuTien, BorderLayout.EAST);
        pnlTrai.add(pnlHeaderTrai, BorderLayout.NORTH);

        JPanel pnlDanhSachThe = new JPanel();
        pnlDanhSachThe.setLayout(new BoxLayout(pnlDanhSachThe, BoxLayout.Y_AXIS));
        pnlDanhSachThe.setOpaque(false);

        pnlDanhSachThe.add(taoTheViecUuTien(
                true, "QUÁ GIỜ HẸN", ThemeFlatLaf.MAU_DO_NEN, ThemeFlatLaf.MAU_DO_CHU,
                ThemeFlatLaf.MAU_DO_THE_TB, ThemeFlatLaf.MAU_DO_VIEN,
                "Khung mẫu ưu tiên mức Đỏ · Figma " + maFigma,
                "Thay bằng dữ liệu truy vấn SQL thật do " + nguoiPhuTrach + " phụ trách.",
                "Mở xử lý", true));
        pnlDanhSachThe.add(Box.createVerticalStrut(10));
        pnlDanhSachThe.add(taoTheViecUuTien(
                true, "CẢNH BÁO / HÀNG CHỜ", ThemeFlatLaf.MAU_CAM_NEN, ThemeFlatLaf.MAU_CAM_CHU,
                ThemeFlatLaf.MAU_NEN_THE_MOI, ThemeFlatLaf.MAU_CHINH_VIEN,
                "Khung mẫu ưu tiên mức Cam · Sẵn sàng gắn DAO",
                "Tự động sắp xếp hồ sơ chờ lâu hoặc vật tư dưới định mức lên đầu.",
                "Xem chi tiết", true));
        pnlDanhSachThe.add(Box.createVerticalStrut(10));
        pnlDanhSachThe.add(taoTheViecUuTien(
                false, "CHỜ XỬ LÝ", ThemeFlatLaf.MAU_XANH_HUONG_DAN_NEN, ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU,
                Color.WHITE, ThemeFlatLaf.MAU_VIEN,
                "Khung mẫu hồ sơ đang theo dõi bình thường",
                "Nhấn nút bên phải để chuyển nhanh sang màn hình thao tác tương ứng.",
                "Mở màn hình", false));
        pnlDanhSachThe.add(Box.createVerticalGlue());

        pnlTrai.add(pnlDanhSachThe, BorderLayout.CENTER);

        // Cot phai (rong 310px): Tom tat hoat dong hom nay (khong chia ca - Fulltime)
        JPanel pnlPhai = new JPanel();
        pnlPhai.setLayout(new BoxLayout(pnlPhai, BoxLayout.Y_AXIS));
        pnlPhai.setOpaque(false);
        pnlPhai.setPreferredSize(new Dimension(310, 0));

        TheBoGocPanel pnlTomTat = new TheBoGocPanel(null, 7, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        pnlTomTat.setLayout(new BoxLayout(pnlTomTat, BoxLayout.Y_AXIS));
        pnlTomTat.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        pnlTomTat.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblTomTat = new JLabel("Tóm tắt hoạt động hôm nay");
        lblTomTat.setFont(ThemeFlatLaf.FONT_TIEU_DE_VUA);
        lblTomTat.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        lblTomTat.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlTomTat.add(lblTomTat);
        pnlTomTat.add(Box.createVerticalStrut(12));

        pnlTomTat.add(taoDongThongKe("Đang xử lý trong xưởng", "05 xe"));
        pnlTomTat.add(Box.createVerticalStrut(8));
        pnlTomTat.add(taoDongThongKe("Đang ở hàng chờ tự động", "02 xe"));
        pnlTomTat.add(Box.createVerticalStrut(8));
        pnlTomTat.add(taoDongThongKe("Đã hoàn tất hôm nay", "04 xe"));
        pnlTomTat.add(Box.createVerticalStrut(8));
        pnlTomTat.add(taoDongThongKe("Nhân sự Fulltime đang làm", "8 / 8 người"));

        pnlPhai.add(pnlTomTat);
        pnlPhai.add(Box.createVerticalStrut(12));

        TheBoGocPanel pnlGhiChu = new TheBoGocPanel(null, 7, ThemeFlatLaf.MAU_CHINH_NHE, ThemeFlatLaf.MAU_CHINH_VIEN);
        pnlGhiChu.setLayout(new BoxLayout(pnlGhiChu, BoxLayout.Y_AXIS));
        pnlGhiChu.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        pnlGhiChu.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblGhiChuTitle = new JLabel("Sẵn sàng gắn dữ liệu thật");
        lblGhiChuTitle.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        lblGhiChuTitle.setForeground(ThemeFlatLaf.MAU_CHINH);
        lblGhiChuTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblGhiChuSub = new JLabel("<html><body style='width:265px'>"
                + "Phụ trách: <b>" + nguoiPhuTrach + "</b>. Thay thế panel này qua "
                + "<code>mainFrame.dangKyManHinh(...)</code> khi hoàn tất DAO thật.</body></html>");
        lblGhiChuSub.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblGhiChuSub.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        lblGhiChuSub.setAlignmentX(Component.LEFT_ALIGNMENT);

        pnlGhiChu.add(lblGhiChuTitle);
        pnlGhiChu.add(Box.createVerticalStrut(6));
        pnlGhiChu.add(lblGhiChuSub);
        pnlPhai.add(pnlGhiChu);
        pnlPhai.add(Box.createVerticalGlue());

        pnlChinh.add(pnlTrai, BorderLayout.CENTER);
        pnlChinh.add(pnlPhai, BorderLayout.EAST);
        return pnlChinh;
    }

    private JPanel taoNoiDungDanhSachChuan(String maFigma, String tieuDe, String nguoiPhuTrach) {
        JPanel pnlWrap = new JPanel(new BorderLayout(0, 10));
        pnlWrap.setOpaque(false);

        // Thanh Tab loc trang thai co so dem giong Figma 01.4 / 03.1
        JPanel pnlTabs = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        pnlTabs.setOpaque(false);

        final String[] tenTabs = {"Tất cả", "Chờ xử lý", "Đang thực hiện", "Hoàn thành"};
        final int[] soDem = {12, 3, 5, 4};
        final List<TheBoGocPanel> dsTabPanel = new ArrayList<>();
        final List<JLabel> dsTabLabel = new ArrayList<>();

        for (int i = 0; i < tenTabs.length; i++) {
            final int idx = i;
            boolean active = (i == 0);
            final TheBoGocPanel tab = new TheBoGocPanel(
                    new FlowLayout(FlowLayout.LEFT, 7, 5), 6,
                    active ? ThemeFlatLaf.MAU_CHINH_NHE : ThemeFlatLaf.MAU_NEN_APP,
                    active ? ThemeFlatLaf.MAU_CHINH_VIEN : ThemeFlatLaf.MAU_VIEN);
            tab.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            tab.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));

            final JLabel lblTen = new JLabel(tenTabs[i]);
            lblTen.setFont(active ? ThemeFlatLaf.FONT_CHU_NHO_DAM : ThemeFlatLaf.FONT_CHU_NHO);
            lblTen.setForeground(active ? ThemeFlatLaf.MAU_CHINH : ThemeFlatLaf.MAU_CHU_PHU);

            NhanBoGocLabel lblSo = new NhanBoGocLabel(
                    String.valueOf(soDem[i]), 4, Color.WHITE, ThemeFlatLaf.MAU_CHU_CHINH, ThemeFlatLaf.MAU_VIEN, 1, 6);
            lblSo.setFont(new Font(ThemeFlatLaf.TEN_FONT, Font.BOLD, 10));

            tab.add(lblTen);
            tab.add(lblSo);
            dsTabPanel.add(tab);
            dsTabLabel.add(lblTen);

            tab.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    for (int j = 0; j < dsTabPanel.size(); j++) {
                        boolean chon = (j == idx);
                        dsTabPanel.get(j).setMauNenBoGoc(chon ? ThemeFlatLaf.MAU_CHINH_NHE : ThemeFlatLaf.MAU_NEN_APP);
                        dsTabPanel.get(j).setMauVienBoGoc(chon ? ThemeFlatLaf.MAU_CHINH_VIEN : ThemeFlatLaf.MAU_VIEN);
                        dsTabLabel.get(j).setFont(chon ? ThemeFlatLaf.FONT_CHU_NHO_DAM : ThemeFlatLaf.FONT_CHU_NHO);
                        dsTabLabel.get(j).setForeground(chon ? ThemeFlatLaf.MAU_CHINH : ThemeFlatLaf.MAU_CHU_PHU);
                    }
                }
            });
            pnlTabs.add(tab);
        }
        pnlWrap.add(pnlTabs, BorderLayout.NORTH);

        // The bang bo goc chuan Figma 01.4
        TheBoGocPanel pnlBangCard = new TheBoGocPanel(
                new BorderLayout(0, 0), 7, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        pnlBangCard.setBorder(BorderFactory.createEmptyBorder(1, 1, 1, 1));

        JPanel pnlLoc = new JPanel(new BorderLayout(10, 0));
        pnlLoc.setOpaque(false);
        pnlLoc.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, ThemeFlatLaf.MAU_VIEN),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)
        ));

        JTextField txtTim = ThemeFlatLaf.taoOTimKiem("Gõ biển số, SĐT hoặc mã phiếu để lọc ngay...", 28);
        txtTim.setPreferredSize(new Dimension(310, 34));
        pnlLoc.add(txtTim, BorderLayout.WEST);

        JPanel pnlCombo = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlCombo.setOpaque(false);
        pnlCombo.add(new JComboBox<>(new String[]{"Thời gian: Hôm nay", "7 ngày qua", "Tháng này"}));
        pnlCombo.add(new JComboBox<>(new String[]{"Sắp xếp: Quá hạn lên đầu", "Mới nhất", "Mã hồ sơ"}));
        pnlLoc.add(pnlCombo, BorderLayout.EAST);

        pnlBangCard.add(pnlLoc, BorderLayout.NORTH);

        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"MÃ FIGMA", "MÀN HÌNH / HẠNG MỤC", "NGƯỜI PHỤ TRÁCH", "TRẠNG THÁI KHUNG LAYOUT"}, 0
        ) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        model.addRow(new Object[]{
                maFigma,
                tieuDe,
                nguoiPhuTrach,
                "Khung giao diện chuẩn Figma Trang 6 — sẵn sàng gắn DAO thật"
        });

        JTable bang = new JTable(model);
        ThemeFlatLaf.chuanHoaBang(bang);
        JScrollPane scroll = new JScrollPane(bang);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        pnlBangCard.add(scroll, BorderLayout.CENTER);

        PhanTrangPanel phanTrang = new PhanTrangPanel();
        phanTrang.capNhatDuLieu(1, 1);
        pnlBangCard.add(phanTrang, BorderLayout.SOUTH);

        pnlWrap.add(pnlBangCard, BorderLayout.CENTER);
        return pnlWrap;
    }

    private TheBoGocPanel taoTheViecUuTien(boolean coChamDo, String nhanBadge, Color nenBadge, Color chuBadge,
                                           Color nenCard, Color vienCard, String tieuDe, String moTa,
                                           String tenNut, boolean nutChinh) {
        TheBoGocPanel card = new TheBoGocPanel(new BorderLayout(12, 0), 6, nenCard, vienCard);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 66));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JPanel pnlInfo = new JPanel();
        pnlInfo.setLayout(new BoxLayout(pnlInfo, BoxLayout.Y_AXIS));
        pnlInfo.setOpaque(false);

        JPanel pnlRowTop = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 0));
        pnlRowTop.setOpaque(false);
        pnlRowTop.setAlignmentX(Component.LEFT_ALIGNMENT);

        if (coChamDo) {
            pnlRowTop.add(new JLabel(BieuTuongUtil.iconChamTron(8, ThemeFlatLaf.MAU_DO_DAM)));
        }
        pnlRowTop.add(ThemeFlatLaf.taoNhanTrangThai(nhanBadge, nenBadge, chuBadge));

        JLabel lblTd = new JLabel(tieuDe);
        lblTd.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        lblTd.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        pnlRowTop.add(lblTd);

        JLabel lblMt = new JLabel(moTa);
        lblMt.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblMt.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        lblMt.setBorder(BorderFactory.createEmptyBorder(4, 2, 0, 0));
        lblMt.setAlignmentX(Component.LEFT_ALIGNMENT);

        pnlInfo.add(pnlRowTop);
        pnlInfo.add(lblMt);

        JPanel pnlBtnWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 6));
        pnlBtnWrap.setOpaque(false);
        pnlBtnWrap.add(nutChinh ? ThemeFlatLaf.taoNutChinh(tenNut) : ThemeFlatLaf.taoNutPhu(tenNut));

        card.add(pnlInfo, BorderLayout.CENTER);
        card.add(pnlBtnWrap, BorderLayout.EAST);
        return card;
    }

    private JPanel taoDongThongKe(String nhan, String giaTri) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblL = new JLabel(nhan);
        lblL.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        lblL.setForeground(ThemeFlatLaf.MAU_CHU_PHU);

        JLabel lblR = new JLabel(giaTri);
        lblR.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        lblR.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);

        row.add(lblL, BorderLayout.WEST);
        row.add(lblR, BorderLayout.EAST);
        return row;
    }

    private TheBoGocPanel taoTheKpi(String nhan, String giaTri, String ghiChu,
                                    Color nen, Color vien, Color mauSo, Color mauChu) {
        TheBoGocPanel card = new TheBoGocPanel(null, 7, nen, vien);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JLabel lblNhan = new JLabel(nhan);
        lblNhan.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        lblNhan.setForeground(mauChu);

        JLabel lblSo = new JLabel(giaTri);
        lblSo.setFont(new Font(ThemeFlatLaf.TEN_FONT, Font.BOLD, 26));
        lblSo.setForeground(mauSo);

        JLabel lblGhiChu = new JLabel(ghiChu);
        lblGhiChu.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblGhiChu.setForeground(mauChu);

        card.add(lblNhan);
        card.add(Box.createVerticalStrut(4));
        card.add(lblSo);
        card.add(Box.createVerticalStrut(4));
        card.add(lblGhiChu);
        return card;
    }
}
