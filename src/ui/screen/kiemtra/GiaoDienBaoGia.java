package ui.screen.kiemtra;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;

/** Các bố cục gọn dùng chung cho lập, chốt và chọn vật tư báo giá. */
public final class GiaoDienBaoGia {
    private GiaoDienBaoGia() { }
    public static JPanel hang(Component... cacO) {
        JPanel pnl = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 4));
        pnl.setOpaque(false);
        for (Component o : cacO) {
            pnl.add(o);
        }
        return pnl;
    }
    public static JPanel the(String ten, Component con) {
        JPanel pnl = new TheBoGocPanel(new BorderLayout(0, 8), 8, ThemeFlatLaf.MAU_NEN_THE, ThemeFlatLaf.MAU_VIEN);
        pnl.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        JLabel lbl = new JLabel(ten);
        lbl.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        pnl.add(lbl, BorderLayout.NORTH);
        pnl.add(con, BorderLayout.CENTER);
        return pnl;
    }
    public static JScrollPane cuon(Component con) {
        JScrollPane scr = new JScrollPane(con);
        scr.setBorder(null);
        if (con instanceof JTable tbl) {
            scr.setColumnHeaderView(tbl.getTableHeader());
        }
        scr.getVerticalScrollBar().setUnitIncrement(16);
        return scr;
    }
    public static String tien(long so) {
        return String.format(java.util.Locale.forLanguageTag("vi-VN"), "%,d đ", so);
    }
    public record TongTien(long truocThue, long vat, long tong) { }

    /** Chỉ cộng tiền từng dòng đã được entity làm tròn, dùng chung cho các cách hiển thị. */
    public static TongTien tinhTongTien(java.util.List<entity.ChiTietBaoGia> cacDong) {
        long truocThue = 0;
        long vat = 0;
        long tong = 0;
        for (entity.ChiTietBaoGia d : cacDong) {
            truocThue = Math.addExact(truocThue, d.getTienTruocThue());
            vat = Math.addExact(vat, d.getTienVAT());
            tong = Math.addExact(tong, d.getThanhTien());
        }
        return new TongTien(truocThue, vat, tong);
    }

    public static String tongTien(java.util.List<entity.ChiTietBaoGia> cacDong) {
        TongTien tien = tinhTongTien(cacDong);
        return "Trước thuế: " + tien(tien.truocThue()) + " · VAT: " + tien(tien.vat()) + " · Tổng: " + tien(tien.tong());
    }

    public static String thueSuat(long so) {
        return entity.TinhTienVAT.dinhDangThueSuat(so) + "%";
    }
}
