package ui.component;

import java.awt.Graphics;
import java.awt.Rectangle;
import javax.accessibility.AccessibleContext;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.TableModel;

/** Hiển thị lời nhắc giữa vùng bảng trống, không thêm dòng giả vào dữ liệu. */
public class BangTrangThaiTrong extends JTable {
    private static final long serialVersionUID = 1L;
    private final JLabel lblTrangThaiTrong = new JLabel("", SwingConstants.CENTER);

    public BangTrangThaiTrong(TableModel mau) {
        super(mau);
        lblTrangThaiTrong.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        lblTrangThaiTrong.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        lblTrangThaiTrong.setVerticalAlignment(SwingConstants.CENTER);
        setFillsViewportHeight(true);
        datThongBaoTrong("Không có dữ liệu", "");
    }

    public void datThongBaoTrong(String tieuDe, String huongDan) {
        lblTrangThaiTrong.setText("<html><div style='text-align:center'><b>" + html(tieuDe)
                + "</b>" + (huongDan == null || huongDan.isBlank() ? "" : "<br><br>" + html(huongDan))
                + "</div></html>");
        getAccessibleContext().setAccessibleDescription(tieuDe + (huongDan == null || huongDan.isBlank()
                ? "" : ". " + huongDan));
        repaint();
    }

    @Override protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (getRowCount() != 0 || lblTrangThaiTrong == null) return;
        Rectangle vungNhin = getVisibleRect();
        int dem = 20;
        SwingUtilities.paintComponent(g, lblTrangThaiTrong, this,
                vungNhin.x + dem, vungNhin.y, Math.max(0, vungNhin.width - dem * 2), vungNhin.height);
    }

    @Override public AccessibleContext getAccessibleContext() {
        if (accessibleContext == null) {
            accessibleContext = new AccessibleBangTrangThaiTrong();
        }
        return accessibleContext;
    }

    protected class AccessibleBangTrangThaiTrong extends AccessibleJTable {
        private static final long serialVersionUID = 1L;

        @Override public String getAccessibleDescription() {
            return getRowCount() == 0 ? super.getAccessibleDescription() : null;
        }
    }

    private static String html(String chu) {
        return chu == null ? "" : chu.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}