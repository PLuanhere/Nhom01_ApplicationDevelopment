package ui.component;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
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

/**
 * Khung mau man hinh chuan Figma Trang 6 (01.1 / 01.4 / 02.1 / 03.1 / 04.1).
 * 4 thanh vien dung lam chuan giao dien va thay bang Panel nghiep vu that cua minh.
 */
public class KhungChoManHinhPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    public KhungChoManHinhPanel(String maFigma, String tieuDe, String moTa, String nutChinh,
                                String nguoiPhuTrach, String goiYBuocTiep, boolean laManTongQuan) {
        setLayout(new BorderLayout(0, 14));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(16, 22, 16, 22));

        // 1. Phan dau trang: Tieu de + Mo ta + Nut hanh dong chinh #116653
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
            pnlHeader.add(ThemeFlatLaf.taoNutChinh(nutChinh), BorderLayout.EAST);
        }
        pnlTren.add(pnlHeader);

        // Neu la man Tong quan -> 4 the KPI mau ngu nghia chuan Figma Trang 6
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
            pnlKpi.add(taoTheKpi("Cảnh báo / Hàng chờ", "02", "Chờ thợ rảnh / Sắp hết kho (Cam)",
                    ThemeFlatLaf.MAU_CAM_NEN, ThemeFlatLaf.MAU_CAM_VIEN, ThemeFlatLaf.MAU_CAM_CHU, ThemeFlatLaf.MAU_CAM_CHU));
            pnlTren.add(pnlKpi);
        }

        // Banner xanh duong "Goi y buoc tiep theo" (#E0F2FE)
        pnlTren.add(Box.createVerticalStrut(12));
        JPanel pnlGoiY = new JPanel(new BorderLayout());
        pnlGoiY.setBackground(ThemeFlatLaf.MAU_XANH_HUONG_DAN_NEN);
        pnlGoiY.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemeFlatLaf.MAU_XANH_HUONG_DAN_VIEN, 1),
                BorderFactory.createEmptyBorder(9, 12, 9, 12)
        ));
        JLabel lblGoiY = new JLabel("ⓘ  Gợi ý bước tiếp theo: " + goiYBuocTiep);
        lblGoiY.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblGoiY.setForeground(ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU);
        pnlGoiY.add(lblGoiY, BorderLayout.CENTER);
        pnlTren.add(pnlGoiY);

        add(pnlTren, BorderLayout.NORTH);

        // 2. The bang danh sach chuan Figma 01.4 (bo loc + JTable header #EAEFEE + PhanTrang 10 dong/trang)
        JPanel pnlBangCard = new JPanel(new BorderLayout(0, 0));
        pnlBangCard.setBackground(Color.WHITE);
        pnlBangCard.setBorder(BorderFactory.createLineBorder(ThemeFlatLaf.MAU_VIEN, 1));

        JPanel pnlLoc = new JPanel(new BorderLayout(10, 0));
        pnlLoc.setBackground(Color.WHITE);
        pnlLoc.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, ThemeFlatLaf.MAU_VIEN),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)
        ));

        JTextField txtTim = ThemeFlatLaf.taoOThongTin("Gõ biển số, SĐT hoặc mã phiếu để lọc ngay...", 28);
        pnlLoc.add(txtTim, BorderLayout.WEST);

        JPanel pnlCombo = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlCombo.setOpaque(false);
        pnlCombo.add(new JComboBox<>(new String[]{"Thời gian: Hôm nay", "7 ngày qua", "Tháng này"}));
        pnlCombo.add(new JComboBox<>(new String[]{"Trạng thái: Tất cả", "Ưu tiên / Trễ hạn", "Đang xử lý"}));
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
        pnlBangCard.add(scroll, BorderLayout.CENTER);

        PhanTrangPanel phanTrang = new PhanTrangPanel();
        phanTrang.capNhatDuLieu(1, 1);
        pnlBangCard.add(phanTrang, BorderLayout.SOUTH);

        add(pnlBangCard, BorderLayout.CENTER);
    }

    private JPanel taoTheKpi(String nhan, String giaTri, String ghiChu,
                             Color nen, Color vien, Color mauSo, Color mauChu) {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(nen);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(vien, 1),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)
        ));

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
