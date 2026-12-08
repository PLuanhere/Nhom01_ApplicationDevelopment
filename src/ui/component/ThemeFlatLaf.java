package ui.component;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.FlatLightLaf;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Insets;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.UIManager;
import utils.BieuTuongUtil;

/**
 * He thong mau sac & kieu dang FlatLaf bam sat 100% Figma Trang 6 (00.1).
 * Tong mau chu dao: Xanh thong dam (#142D2E) + Xanh reu (#116653) + Nhan chanh (#D8F38B).
 */
public class ThemeFlatLaf {

    // Khung ung dung & Sidebar toi (Figma 00.1, 00.3, 01.1)
    public static final Color MAU_TITLE_BAR = new Color(13, 30, 31);        // #0D1E1F
    public static final Color MAU_SIDEBAR = new Color(20, 45, 46);          // #142D2E
    public static final Color MAU_SIDEBAR_HOVER = new Color(28, 56, 57);    // Hover nhe
    public static final Color MAU_SIDEBAR_ACTIVE = new Color(35, 69, 70);   // #234546
    public static final Color MAU_SIDEBAR_CHU = new Color(220, 232, 229);   // #DCE8E5
    public static final Color MAU_SIDEBAR_PHU = new Color(137, 164, 163);   // #89A4A3
    public static final Color MAU_LOGO_LIME = new Color(216, 243, 139);     // #D8F38B

    // Mau chinh Xanh reu (Primary / Dat)
    public static final Color MAU_CHINH = new Color(17, 102, 83);           // #116653
    public static final Color MAU_CHINH_NHE = new Color(226, 243, 235);     // #E2F3EB
    public static final Color MAU_CHINH_VIEN = new Color(156, 216, 188);    // #9CD8BC

    // Mau nen & vien chuan Desktop FlatLaf
    public static final Color MAU_NEN_APP = new Color(242, 245, 244);       // #F2F5F4
    public static final Color MAU_NEN_THE = Color.WHITE;                    // #FFFFFF
    public static final Color MAU_NEN_CHI_DOC = new Color(234, 239, 238);   // #EAEFEE
    public static final Color MAU_STATUS_BAR = new Color(230, 238, 236);    // #E6EEEC
    public static final Color MAU_NEN_THE_MOI = new Color(248, 251, 250);   // #F8FBFA
    public static final Color MAU_VIEN = new Color(209, 223, 220);          // #D1DFDC
    public static final Color MAU_VIEN_DAM = new Color(125, 153, 150);      // #7D9996

    // Chu chuan
    public static final Color MAU_CHU_CHINH = new Color(19, 42, 42);        // #132A2A
    public static final Color MAU_CHU_PHU = new Color(78, 101, 100);        // #4E6564
    public static final Color MAU_PLACEHOLDER = new Color(126, 148, 147);   // #7E9493

    // Mau ngu nghia (Semantic Colors - Figma 00.1)
    public static final Color MAU_DO_DAM = new Color(220, 38, 38);          // #DC2626 Cham do / Badge
    public static final Color MAU_DO_CHU = new Color(153, 27, 27);          // #991B1B
    public static final Color MAU_DO_NEN = new Color(254, 226, 226);        // #FEE2E2
    public static final Color MAU_DO_THE_TB = new Color(253, 244, 244);     // #FDF4F4 The thong bao chua doc
    public static final Color MAU_DO_VIEN = new Color(252, 165, 165);       // #FCA5A5

    public static final Color MAU_CAM_DAM = new Color(217, 119, 6);         // #D97706
    public static final Color MAU_CAM_CHU = new Color(146, 64, 14);         // #92400E
    public static final Color MAU_CAM_NEN = new Color(254, 243, 199);       // #FEF3C7
    public static final Color MAU_CAM_VIEN = new Color(252, 211, 77);       // #FCD34D

    public static final Color MAU_XANH_HUONG_DAN_NEN = new Color(224, 242, 254);  // #E0F2FE
    public static final Color MAU_XANH_HUONG_DAN_VIEN = new Color(186, 230, 253); // #BAE6FD
    public static final Color MAU_XANH_HUONG_DAN_CHU = new Color(7, 89, 133);     // #075985

    // Font chu chuan Desktop (ho tro day du dau Tieng Viet)
    public static final String TEN_FONT = "Segoe UI";
    public static final Font FONT_TIEU_DE_LON = new Font(TEN_FONT, Font.BOLD, 19);
    public static final Font FONT_TIEU_DE_VUA = new Font(TEN_FONT, Font.BOLD, 14);
    public static final Font FONT_CHU_THUONG = new Font(TEN_FONT, Font.PLAIN, 12);
    public static final Font FONT_CHU_DAM = new Font(TEN_FONT, Font.BOLD, 12);
    public static final Font FONT_CHU_NHO = new Font(TEN_FONT, Font.PLAIN, 11);
    public static final Font FONT_CHU_NHO_DAM = new Font(TEN_FONT, Font.BOLD, 11);

    private ThemeFlatLaf() {
    }

    public static void caiDat() {
        System.setProperty("flatlaf.useWindowDecorations", "true");
        FlatLightLaf.setup();

        UIManager.put("defaultFont", FONT_CHU_THUONG);
        UIManager.put("Button.arc", 10);
        UIManager.put("Component.arc", 10);
        UIManager.put("TextComponent.arc", 10);
        UIManager.put("ComboBox.arc", 10);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Component.innerFocusWidth", 0);
        UIManager.put("Component.focusColor", MAU_CHINH);
        UIManager.put("Component.borderColor", MAU_VIEN);

        // Thanh cuon manh, muot kieu hien dai
        UIManager.put("ScrollBar.width", 8);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.trackArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));
        UIManager.put("ScrollBar.track", MAU_NEN_APP);
        UIManager.put("ScrollBar.thumb", new Color(185, 204, 200));
        UIManager.put("ScrollBar.hoverThumbColor", MAU_VIEN_DAM);
        UIManager.put("ScrollBar.pressedThumbColor", MAU_CHU_PHU);

        // Bang JTable sac net
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Table.gridColor", MAU_VIEN);
        UIManager.put("Table.rowHeight", 40);
        UIManager.put("Table.cellMargins", new Insets(6, 12, 6, 12));
        UIManager.put("TableHeader.font", FONT_CHU_NHO_DAM);
        UIManager.put("TableHeader.background", MAU_NEN_CHI_DOC);
        UIManager.put("TableHeader.foreground", MAU_CHU_PHU);
        UIManager.put("TableHeader.height", 36);
        UIManager.put("TableHeader.separatorColor", MAU_VIEN);
        UIManager.put("TableHeader.bottomSeparatorColor", MAU_VIEN);
    }

    /**
     * Doi mau thanh tieu de cua so Windows sang xanh den #0D1E1F dong bo Figma Trang 6.
     */
    public static void apDungThanhTieuDeToi(JFrame frame) {
        if (frame != null && frame.getRootPane() != null) {
            frame.getRootPane().putClientProperty("JRootPane.titleBarBackground", MAU_TITLE_BAR);
            frame.getRootPane().putClientProperty("JRootPane.titleBarForeground", MAU_SIDEBAR_CHU);
            AnhThuongHieu.ganBieuTuongCuaSo(frame);
        }
    }

    public static JButton taoNutChinh(String nhan) {
        JButton btn = new JButton(nhan);
        btn.setFont(FONT_CHU_DAM);
        btn.setBackground(MAU_CHINH);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.putClientProperty(FlatClientProperties.STYLE,
                "arc: 10; margin: 7,14,7,14; hoverBackground: #0D5242; pressedBackground: #093F33");
        return btn;
    }

    public static JButton taoNutPhu(String nhan) {
        JButton btn = new JButton(nhan);
        btn.setFont(FONT_CHU_DAM);
        btn.setBackground(Color.WHITE);
        btn.setForeground(MAU_CHU_CHINH);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.putClientProperty(FlatClientProperties.STYLE,
                "arc: 10; margin: 7,13,7,13; borderColor: #D1DFDC; hoverBackground: #F2F5F4; pressedBackground: #E6EEEC");
        return btn;
    }

    public static JButton taoNutCanhBao(String nhan) {
        JButton btn = new JButton(nhan);
        btn.setFont(FONT_CHU_DAM);
        btn.setBackground(MAU_DO_NEN);
        btn.setForeground(MAU_DO_CHU);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.putClientProperty(FlatClientProperties.STYLE,
                "arc: 10; margin: 7,13,7,13; borderColor: #FCA5A5; hoverBackground: #FECACA");
        return btn;
    }

    public static JTextField taoOThongTin(String placeholder, int cot) {
        JTextField tf = new JTextField(cot);
        tf.setFont(FONT_CHU_THUONG);
        tf.setForeground(MAU_CHU_CHINH);
        tf.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, placeholder);
        tf.putClientProperty(FlatClientProperties.STYLE,
                "arc: 10; borderColor: #D1DFDC; focusedBorderColor: #116653; margin: 4,10,4,10");
        return tf;
    }

    public static JTextField taoOTimKiem(String placeholder, int cot) {
        JTextField tf = taoOThongTin(placeholder, cot);
        tf.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON,
                BieuTuongUtil.iconKinhLup(13, MAU_PLACEHOLDER));
        tf.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        return tf;
    }

    public static NhanBoGocLabel taoNhanTrangThai(String chu, Color mauNen, Color mauChu) {
        NhanBoGocLabel lbl = new NhanBoGocLabel(chu, 5, mauNen, mauChu, null, 3, 8);
        lbl.setFont(new Font(TEN_FONT, Font.BOLD, 10));
        return lbl;
    }

    public static NhanBoGocLabel taoChamDoDem(int soLuong) {
        NhanBoGocLabel lbl = new NhanBoGocLabel(String.valueOf(soLuong), 999, MAU_DO_DAM, Color.WHITE, null, 1, 7);
        lbl.setFont(new Font(TEN_FONT, Font.BOLD, 10));
        lbl.setVisible(soLuong > 0);
        return lbl;
    }

    public static void chuanHoaBang(JTable bang) {
        bang.setFont(FONT_CHU_THUONG);
        bang.setForeground(MAU_CHU_CHINH);
        bang.setRowHeight(40);
        bang.setShowHorizontalLines(true);
        bang.setShowVerticalLines(false);
        bang.setGridColor(MAU_VIEN);
        bang.setSelectionBackground(MAU_CHINH_NHE);
        bang.setSelectionForeground(MAU_CHU_CHINH);
        bang.setIntercellSpacing(new java.awt.Dimension(0, 1));
        bang.getTableHeader().setBackground(MAU_NEN_CHI_DOC);
        bang.getTableHeader().setForeground(MAU_CHU_PHU);
        bang.getTableHeader().setFont(FONT_CHU_NHO_DAM);
        bang.getTableHeader().setReorderingAllowed(false);
    }
}
