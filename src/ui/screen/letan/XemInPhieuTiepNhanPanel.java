package ui.screen.letan;

import dao.HoaDonDAO;
import dao.HoSoLeTanDAO;
import entity.HoSoLeTan;
import entity.ThongTinGarage;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.awt.print.PrinterJob;
import java.text.MessageFormat;
import java.util.concurrent.ExecutionException;
import javax.swing.JButton;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JEditorPane;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingWorker;
import java.util.function.Consumer;
import ui.component.ThemeFlatLaf;

/** Phiếu giao khách giữ; chỉ đọc dữ liệu tiếp nhận, không xác nhận thanh toán/bàn giao. */
public final class XemInPhieuTiepNhanPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private final JEditorPane txtPhieu = new JEditorPane("text/html", "");
    private final JButton btnIn = ThemeFlatLaf.taoNutChinh("In phiếu tiếp nhận");
    private final JButton btnDong = ThemeFlatLaf.taoNutPhu("Quay lại");
    private final String maPhieu;
    private final JScrollPane scrPhieu;

    public XemInPhieuTiepNhanPanel(HoSoLeTan hoSo, ThongTinGarage garage, Runnable dong) {
        super(new BorderLayout(0, 10));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(15, 22, 16, 22));
        maPhieu = hoSo.getPhieu().getMaPhieu();
        txtPhieu.setEditable(false);
        txtPhieu.setBackground(Color.WHITE);
        txtPhieu.setText(taoNoiDung(hoSo, garage));
        txtPhieu.setCaretPosition(0);
        JPanel pnlDau = new JPanel(new BorderLayout());
        pnlDau.setOpaque(false);
        JPanel pnlTieuDe = new JPanel();
        pnlTieuDe.setOpaque(false);
        pnlTieuDe.setLayout(new BoxLayout(pnlTieuDe, BoxLayout.Y_AXIS));
        JLabel lblTieuDe = new JLabel("Xem / In phiếu tiếp nhận");
        lblTieuDe.setFont(ThemeFlatLaf.FONT_TIEU_DE_LON);
        lblTieuDe.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        JLabel lblMoTa = new JLabel("Bản giao khách hàng · Thông tin tiếp nhận chỉ đọc.");
        lblMoTa.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        lblMoTa.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        pnlTieuDe.add(lblTieuDe);
        pnlTieuDe.add(Box.createVerticalStrut(3));
        pnlTieuDe.add(lblMoTa);
        pnlDau.add(pnlTieuDe, BorderLayout.WEST);
        pnlDau.add(btnDong, BorderLayout.EAST);
        add(pnlDau, BorderLayout.NORTH);
        scrPhieu = new JScrollPane(txtPhieu,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrPhieu.setBorder(BorderFactory.createLineBorder(ThemeFlatLaf.MAU_VIEN));
        scrPhieu.getViewport().setBackground(Color.WHITE);
        scrPhieu.getVerticalScrollBar().setUnitIncrement(16);
        // Giới hạn khung xem trước; chỉ nội dung giấy cuộn, không kéo dài cả page.
        JPanel pnlVungXem = new JPanel(null) {
            private static final long serialVersionUID = 1L;
            @Override public void doLayout() {
                int rong = Math.max(0, Math.min(860, getWidth() - 32));
                int cao = Math.max(0, Math.min(600, getHeight() - 32));
                scrPhieu.setBounds((getWidth() - rong) / 2, 16, rong, cao);
            }
        };
        pnlVungXem.setBackground(ThemeFlatLaf.MAU_NEN_APP);
        pnlVungXem.setPreferredSize(new Dimension(900, 632));
        pnlVungXem.add(scrPhieu);
        add(pnlVungXem, BorderLayout.CENTER);
        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        pnlNut.setOpaque(false);
        pnlNut.add(btnIn);
        add(pnlNut, BorderLayout.SOUTH);
        btnDong.addActionListener(e -> dong.run());
        btnIn.addActionListener(e -> inPhieu());
    }

    public Printable taoBanIn() {
        // Dàn ở bề rộng xem trước rồi thu theo giấy, không reflow ở ~523pt của A4.
        // Vẫn dùng bộ phân trang văn bản Swing để tránh cắt ngang dòng chữ.
        Printable noiDung = txtPhieu.getPrintable(null, new MessageFormat("Trang {0}"));
        return (graphics, pageFormat, pageIndex) -> {
            double rongGiay = pageFormat.getImageableWidth();
            double caoGiay = pageFormat.getImageableHeight();
            if (rongGiay <= 0 || caoGiay <= 0 || pageIndex < 0)
                return Printable.NO_SUCH_PAGE;
            double rongBoCuc = 840;
            double tiLe = Math.min(1, rongGiay / rongBoCuc);
            Paper giayBoCuc = new Paper();
            giayBoCuc.setSize(rongGiay / tiLe, caoGiay / tiLe);
            giayBoCuc.setImageableArea(0, 0, rongGiay / tiLe, caoGiay / tiLe);
            PageFormat boCuc = new PageFormat();
            boCuc.setPaper(giayBoCuc);
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.translate(pageFormat.getImageableX(), pageFormat.getImageableY());
                g.clip(new java.awt.geom.Rectangle2D.Double(0, 0, rongGiay, caoGiay));
                g.scale(tiLe, tiLe);
                return noiDung.print(g, boCuc, pageIndex);
            } finally {
                g.dispose();
            }
        };
    }

    public static void mo(Component cha, String maPhieu, JButton nutMo, Runnable quayLai,
                          Consumer<XemInPhieuTiepNhanPanel> moTrang) {
        nutMo.setEnabled(false);
        new SwingWorker<Object[], Void>() {
            @Override protected Object[] doInBackground() throws Exception {
                HoSoLeTan hoSo = new HoSoLeTanDAO().timTheoMa(maPhieu);
                if (hoSo == null)
                    throw new IllegalArgumentException("Hồ sơ không còn tồn tại.");
                if ("DA_HUY".equals(hoSo.getTrangThai())) {
                    throw new IllegalArgumentException("Không in phiếu nhận xe cho hồ sơ đã hủy.");
                }
                return new Object[] {hoSo, new HoaDonDAO().layThongTinGarage()};
            }

            @Override protected void done() {
                try {
                    Object[] duLieu = get();
                    moTrang.accept(new XemInPhieuTiepNhanPanel((HoSoLeTan) duLieu[0],
                            (ThongTinGarage) duLieu[1], quayLai));
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException | RuntimeException ex) {
                    Throwable loi = ex.getCause() == null ? ex : ex.getCause();
                    JOptionPane.showMessageDialog(cha, "Không mở được phiếu tiếp nhận: " + loi.getMessage(),
                            "Phiếu tiếp nhận", JOptionPane.ERROR_MESSAGE);
                } finally {
                    nutMo.setEnabled(true);
                }
            }
        }.execute();
    }

    private void inPhieu() {
        try {
            PrinterJob mayIn = PrinterJob.getPrinterJob();
            mayIn.setJobName("Phieu tiep nhan " + maPhieu);
            mayIn.setPrintable(taoBanIn());
            if (!mayIn.printDialog())
                return;
            btnIn.setEnabled(false);
            btnDong.setEnabled(false);
            btnIn.setText("Đang in...");
            new SwingWorker<Void, Void>() {
                @Override protected Void doInBackground() throws Exception {
                    mayIn.print();
                    return null;
                }

                @Override protected void done() {
                    try {
                        get();
                        JOptionPane.showMessageDialog(XemInPhieuTiepNhanPanel.this,
                                "Đã gửi phiếu " + maPhieu + " đến máy in.");
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                    } catch (ExecutionException ex) {
                        JOptionPane.showMessageDialog(XemInPhieuTiepNhanPanel.this,
                                "Không thể in phiếu: " + ex.getCause().getMessage(),
                                "Lỗi in phiếu", JOptionPane.ERROR_MESSAGE);
                    } finally {
                        btnIn.setEnabled(true);
                        btnDong.setEnabled(true);
                        btnIn.setText("In phiếu tiếp nhận");
                    }
                }
            }.execute();
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, "Không mở được máy in: " + ex.getMessage(),
                    "Lỗi in phiếu", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static String taoNoiDung(HoSoLeTan hoSo, ThongTinGarage garage) {
        var p = hoSo.getPhieu();
        var khach = p.getKhachHang();
        var xe = p.getXe();
        StringBuilder html = new StringBuilder("<html><head><style>"
                + "body {font-family: sans-serif; font-size: 11pt; color: " + mau(ThemeFlatLaf.MAU_CHU_CHINH)
                + "; background-color: #ffffff; margin: 24px;}"
                + "h1 {font-size: 17pt; margin-top: 0; color: " + mau(ThemeFlatLaf.MAU_CHINH) + ";}"
                + "h2 {font-size: 14pt; margin-top: 0;}"
                + "td {padding: 8px; vertical-align: top;} p {margin-top: 8px; margin-bottom: 8px;}"
                + ".phu {color: " + mau(ThemeFlatLaf.MAU_CHU_PHU) + "; font-size: 10pt;}"
                + ".nhan {color: " + mau(ThemeFlatLaf.MAU_CHU_PHU) + "; font-size: 10pt;}"
                + ".thongtin {background-color: " + mau(ThemeFlatLaf.MAU_NEN_THE_MOI)
                // Viền 1px bị làm tròn mất cạnh khi Swing thu xuống ~0,62 trên A4.
                // Dùng 3px để cả bốn cạnh vẫn có độ dày hữu hiệu sau khi thu tỷ lệ.
                + "; border: 3px solid " + mau(ThemeFlatLaf.MAU_VIEN) + ";}"
                + ".muc {background-color: " + mau(ThemeFlatLaf.MAU_NEN_CHI_DOC)
                + "; color: " + mau(ThemeFlatLaf.MAU_CHINH) + "; padding: 8px; font-weight: bold;}"
                + "</style></head><body><table width='100%' cellspacing='0'><tr><td width='50%'>");
        html.append("<h2>").append(chu(garage == null ? "GARAGE" : garage.getTenGarage())).append("</h2>");
        if (garage != null)
            html.append("<p class='phu'>").append(chu(garage.getDiaChi()))
                .append("<br>Điện thoại: ").append(chu(garage.getSoDienThoai())).append("</p>");
        html.append("</td><td align='right'><h1>PHIẾU TIẾP NHẬN XE</h1><b>")
                .append(chu(p.getMaPhieu())).append("</b><p class='phu'>BẢN GIAO KHÁCH HÀNG</p>")
                .append("</td></tr></table><br><table class='thongtin' width='100%' cellspacing='0'>");
        capThongTin(html, "Khách hàng", khach == null ? null : khach.getHoTen(),
                "Số điện thoại", khach == null ? null : khach.getSoDienThoai());
        capThongTin(html, "Biển số", xe == null ? null : xe.getBienSo(),
                "Xe", xe == null ? null : xe.ghepTenXe());
        capThongTin(html, "Ngày nhận", GiaoDienLeTan.luc(p.getThoiGianNhan()),
                "Số km lúc nhận", Long.toString(p.getSoKm()));
        capThongTin(html, "Màu xe", xe == null ? null : xe.getMauXe(), "Mã hồ sơ", p.getMaPhieu());
        html.append("</table><br>");
        if (p.getPhieuGoc() != null)
            them(html, "Hồ sơ gốc (xe quay lại)", p.getPhieuGoc().getMaPhieu());
        html.append("<p class='muc'>NỘI DUNG TIẾP NHẬN</p>");
        them(html, "Tình trạng xe lúc nhận", p.getTinhTrangBanDau());
        them(html, "Tài sản / vật dụng gửi kèm", p.getTaiSanGuiKem());
        them(html, "Yêu cầu của khách hàng", p.getYeuCauKhachHang());
        html.append("<hr><p><b>Vui lòng giữ phiếu này và xuất trình khi nhận lại xe để garage đối chiếu hồ sơ, "
                + "biển số và tài sản gửi kèm.</b></p><p>Phiếu tiếp nhận không phải hóa đơn hoặc chứng từ "
                + "xác nhận đã thanh toán; không thay thế biên bản bàn giao xe.</p>"
                + "<table width='100%'><tr><td width='50%' align='center'><b>KHÁCH HÀNG</b>"
                + "<br>(Ký, ghi rõ họ tên)</td><td align='center'><b>ĐẠI DIỆN GARAGE TIẾP NHẬN</b>"
                + "<br>(Ký, ghi rõ họ tên)</td></tr></table><p>&nbsp;</p><p>&nbsp;</p></body></html>");
        return html.toString();
    }

    private static void them(StringBuilder html, String nhan, String giaTri) {
        html.append("<p><span class='nhan'>").append(nhan).append("</span><br>")
                .append(chu(giaTri)).append("</p>");
    }

    private static void capThongTin(StringBuilder html, String nhanTrai, String trai,
                                    String nhanPhai, String phai) {
        html.append("<tr><td width='50%'><span class='nhan'>").append(nhanTrai)
                .append("</span><br><b>").append(chu(trai))
                .append("</b></td><td width='50%'><span class='nhan'>").append(nhanPhai)
                .append("</span><br><b>").append(chu(phai)).append("</b></td></tr>");
    }

    private static String mau(Color mau) {
        return String.format("#%02x%02x%02x", mau.getRed(), mau.getGreen(), mau.getBlue());
    }

    private static String chu(String giaTri) {
        return giaTri == null || giaTri.isBlank() ? "—" : GiaoDienLeTan.html(giaTri);
    }
}