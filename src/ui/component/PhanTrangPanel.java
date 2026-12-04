package ui.component;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Component phan trang chuan Figma Trang 6 (01.4) - co dinh 10 dong/trang, pill bo goc muot.
 */
public class PhanTrangPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    public static final int SO_DONG_MOI_TRANG = 10;

    public interface SuKienChuyenTrang {
        void khiChuyenTrang(int trangMoi);
    }

    private final boolean gon;
    private final boolean luonHienNut;
    private final String tenBanGhiGon;
    private final JPanel pnlDieuKhien;
    private final JLabel lblThongTin;
    private final JButton btnTruoc;
    private final NhanBoGocLabel lblTrang;
    private final JButton btnSau;

    private int trangHienTai = 1;
    private int tongSoTrang = 1;
    private int tongBanGhi = 0;
    private transient SuKienChuyenTrang suKien;

    public PhanTrangPanel() {
        this(false, 14, "hồ sơ");
    }

    public PhanTrangPanel(boolean gon) {
        this(gon, 14, gon ? "phiếu" : "hồ sơ");
    }

    // Cho phép bỏ đệm ngang khi thẻ chứa bảng cũng đã có đệm.
    public PhanTrangPanel(int demNgang) {
        this(false, demNgang, "hồ sơ");
    }

    public PhanTrangPanel(int demNgang, String tenBanGhi) {
        this(false, demNgang, tenBanGhi);
    }

    public PhanTrangPanel(boolean gon, String tenBanGhiGon) {
        this(gon, 14, tenBanGhiGon);
    }

    public PhanTrangPanel(boolean gon, String tenBanGhiGon, boolean luonHienNut) {
        this(gon, 14, tenBanGhiGon, luonHienNut);
    }

    private PhanTrangPanel(boolean gon, int demNgang, String tenBanGhiGon) {
        this(gon, demNgang, tenBanGhiGon, false);
    }

    private PhanTrangPanel(boolean gon, int demNgang, String tenBanGhiGon, boolean luonHienNut) {
        this.gon = gon;
        this.luonHienNut = luonHienNut;
        this.tenBanGhiGon = tenBanGhiGon;
        setLayout(new BorderLayout(8, 0));
        setOpaque(false);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, ThemeFlatLaf.MAU_VIEN),
                BorderFactory.createEmptyBorder(10, demNgang, 10, demNgang)
        ));

        if (gon) {
            setBorder(BorderFactory.createEmptyBorder());
        }

        lblThongTin = new JLabel("Hiển thị 0 trên tổng 0 " + tenBanGhiGon
                + " · Giới hạn: 10 dòng / trang (Truy vấn phân trang SQL)");
        lblThongTin.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblThongTin.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        add(lblThongTin, BorderLayout.WEST);

        pnlDieuKhien = new JPanel(new GridLayout(1, 3, 6, 0));
        pnlDieuKhien.setOpaque(false);

        btnTruoc = ThemeFlatLaf.taoNutPhu("‹ Trước");
        lblTrang = new NhanBoGocLabel("Trang 1 / 1", 6,
                ThemeFlatLaf.MAU_CHINH_NHE, ThemeFlatLaf.MAU_CHINH, ThemeFlatLaf.MAU_CHINH_VIEN, 5, 11);
        lblTrang.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblTrang.setHorizontalAlignment(JLabel.CENTER);
        btnSau = ThemeFlatLaf.taoNutPhu("Sau ›");

        pnlDieuKhien.add(btnTruoc);
        pnlDieuKhien.add(lblTrang);
        pnlDieuKhien.add(btnSau);
        add(pnlDieuKhien, BorderLayout.EAST);

        btnTruoc.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                chuyenDenTrang(trangHienTai - 1);
            }
        });
        btnSau.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                chuyenDenTrang(trangHienTai + 1);
            }
        });

        capNhatTrangThaiNut();
    }

    public void datSuKienChuyenTrang(SuKienChuyenTrang suKien) {
        this.suKien = suKien;
    }

    // Đồng bộ số trang và dải bản ghi đang hiển thị.
    public void capNhatDuLieu(int trangHienTai, int tongBanGhi) {
        this.tongBanGhi = Math.max(0, tongBanGhi);
        this.tongSoTrang = Math.max(1, (int) Math.ceil((double) this.tongBanGhi / SO_DONG_MOI_TRANG));
        this.trangHienTai = Math.max(1, Math.min(trangHienTai, this.tongSoTrang));

        int batDau = this.tongBanGhi == 0 ? 0 : (this.trangHienTai - 1) * SO_DONG_MOI_TRANG + 1;
        int ketThuc = Math.min(this.trangHienTai * SO_DONG_MOI_TRANG, this.tongBanGhi);

        lblThongTin.setText("Hiển thị " + batDau + "–" + ketThuc + " trên tổng " + this.tongBanGhi
                + " " + tenBanGhiGon + " · Giới hạn: " + SO_DONG_MOI_TRANG
                + " dòng / trang (Truy vấn phân trang SQL)");
        if (gon) {
            lblThongTin.setText("Hiển thị " + batDau + "–" + ketThuc + " / " + this.tongBanGhi
                    + " " + tenBanGhiGon + " · Giới hạn: " + SO_DONG_MOI_TRANG + " dòng / trang"
                    + (luonHienNut ? "" : " · Trang " + this.trangHienTai + " / " + this.tongSoTrang));
        }
        lblTrang.setText("Trang " + this.trangHienTai + " / " + this.tongSoTrang);
        capNhatTrangThaiNut();
    }

    public int getTrangHienTai() {
        return trangHienTai;
    }

    private void chuyenDenTrang(int trangMoi) {
        if (trangMoi < 1 || trangMoi > tongSoTrang || trangMoi == trangHienTai) {
            return;
        }
        trangHienTai = trangMoi;
        capNhatDuLieu(trangHienTai, tongBanGhi);
        if (suKien != null) {
            suKien.khiChuyenTrang(trangHienTai);
        }
    }

    private void capNhatTrangThaiNut() {
        pnlDieuKhien.setVisible(luonHienNut || !gon || tongSoTrang > 1);
        btnTruoc.setEnabled(trangHienTai > 1);
        btnSau.setEnabled(trangHienTai < tongSoTrang);
    }
}
