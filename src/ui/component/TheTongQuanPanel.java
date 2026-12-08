package ui.component;

import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/** Thẻ tổng quan gồm tiêu đề, số liệu và nút mở danh sách liên quan. */
public final class TheTongQuanPanel extends TheBoGocPanel {

    private static final long serialVersionUID = 1L;

    private final JLabel lblTieuDe;
    private final JLabel lblGiaTri;
    private final JButton btnMo;
    private final JPanel pnlNoiDung;

    public TheTongQuanPanel(String tieuDe, JLabel lblGiaTri, String tenNut, Runnable khiMo) {
        super(new BorderLayout(0, 10), 8, ThemeFlatLaf.MAU_NEN_THE, ThemeFlatLaf.MAU_VIEN);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        lblTieuDe = new JLabel(tieuDe);
        lblTieuDe.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        add(lblTieuDe, BorderLayout.NORTH);

        this.lblGiaTri = lblGiaTri;
        lblGiaTri.setFont(ThemeFlatLaf.FONT_TIEU_DE_LON);
        btnMo = ThemeFlatLaf.taoNutPhu(tenNut);
        btnMo.getAccessibleContext().setAccessibleName(tenNut + " – " + tieuDe);
        btnMo.addActionListener(suKien -> khiMo.run());

        pnlNoiDung = new JPanel(new BorderLayout(0, 8));
        pnlNoiDung.setOpaque(false);
        pnlNoiDung.add(lblGiaTri, BorderLayout.CENTER);
        pnlNoiDung.add(btnMo, BorderLayout.SOUTH);
        add(pnlNoiDung, BorderLayout.CENTER);
    }

    public void capNhatMoTa(String moTa) {
        setToolTipText(moTa);
        lblTieuDe.setToolTipText(moTa);
        lblGiaTri.setToolTipText(moTa);
        pnlNoiDung.setToolTipText(moTa);
        btnMo.setToolTipText(moTa);
        btnMo.getAccessibleContext().setAccessibleDescription(moTa);
    }

    public void choPhepBamCaThe() {
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        MouseAdapter bamThe = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent suKien) {
                if (SwingUtilities.isLeftMouseButton(suKien)) {
                    btnMo.doClick(0);
                }
            }
        };
        addMouseListener(bamThe);
        lblTieuDe.addMouseListener(bamThe);
        lblGiaTri.addMouseListener(bamThe);
        pnlNoiDung.addMouseListener(bamThe);
    }
}
