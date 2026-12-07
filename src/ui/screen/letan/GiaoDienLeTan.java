package ui.screen.letan;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import ui.component.BangTrangThaiTrong;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;

/** Các bố cục nhỏ dùng trong nhóm màn lễ tân. */
final class GiaoDienLeTan {
    private GiaoDienLeTan() { }

    static JPanel hang(Component... cacThanhPhan) {
        JPanel pnl = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 3));
        pnl.setOpaque(false);
        for (Component c : cacThanhPhan) {
            pnl.add(c);
        }
        return pnl;
    }

    static JPanel the(String tieuDe, Component noiDung) {
        JPanel pnl = new TheBoGocPanel(new BorderLayout(0, 10), 8, ThemeFlatLaf.MAU_NEN_THE, ThemeFlatLaf.MAU_VIEN);
        pnl.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        JLabel lbl = new JLabel(tieuDe);
        lbl.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        pnl.add(lbl, BorderLayout.NORTH);
        pnl.add(noiDung, BorderLayout.CENTER);
        return pnl;
    }

    static JPanel dau(String tieuDe, JButton... nut) {
        JPanel pnl = new JPanel(new BorderLayout(10, 0));
        pnl.setOpaque(false);
        JLabel lbl = new JLabel(tieuDe);
        lbl.setFont(ThemeFlatLaf.FONT_TIEU_DE_LON);
        pnl.add(lbl, BorderLayout.WEST);
        pnl.add(hang(nut), BorderLayout.EAST);
        return pnl;
    }

    static DefaultTableModel mau(String... cot) {
        return new DefaultTableModel(cot, 0) {
            @Override public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
    }

    static JTable bang(DefaultTableModel mau) {
        return chuanHoaBang(new JTable(mau));
    }

    static BangTrangThaiTrong bangTrong(DefaultTableModel mau) {
        BangTrangThaiTrong tbl = new BangTrangThaiTrong(mau);
        chuanHoaBang(tbl);
        return tbl;
    }

    private static JTable chuanHoaBang(JTable tbl) {
        ThemeFlatLaf.chuanHoaBang(tbl);
        tbl.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tbl.setAutoCreateRowSorter(true);
        tbl.setFillsViewportHeight(true);
        return tbl;
    }

    static JScrollPane cuon(Component c) {
        JScrollPane scr = new JScrollPane(c);
        scr.setBorder(null);
        if (c instanceof JTable tbl) {
            scr.setColumnHeaderView(tbl.getTableHeader());
        }
        scr.getVerticalScrollBar().setUnitIncrement(16);
        return scr;
    }

    static String luc(LocalDateTime luc) {
        return luc == null ? "—" : luc.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
    }

    static String html(String chu) {
        return chu == null ? "" : chu.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
    }
}
