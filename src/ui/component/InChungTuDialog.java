package ui.component;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.print.Book;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.PrinterAbortException;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.awt.print.Printable;
import java.text.ParseException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.CancellationException;
import java.util.function.Supplier;
import java.util.List;
import javax.print.PrintService;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.KeyStroke;
import javax.swing.SwingWorker;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import utils.BanInChungTu;

/** Preview và bản in dùng chung Printable; không gọi driver máy in trên EDT. */
public class InChungTuDialog extends JDialog {
    private static final long serialVersionUID = 1L;
    private static final double DIEM_MOI_MM = 72.0 / 25.4;
    private static final int ZOOM_NHO_NHAT = 25;
    private static final int ZOOM_LON_NHAT = 300;
    private static final int BUOC_ZOOM = 25;
    private final BanInChungTu banA4;
    private final String tenTacVu;
    private final String tenChungTu;
    private Printable banXemTruoc;
    private int soTrangDangXem;
    private final Supplier<PrinterJob> taoTacVu;
    private final Supplier<PrintService[]> timMayIn;
    private final JComboBox<PrintService> cmbMayIn = new JComboBox<>();
    private final JComboBox<String> cmbHuongGiay = new JComboBox<>(new String[] {"Dọc", "Ngang"});
    private final SoNguyenSpinner spnSoBan = new SoNguyenSpinner(1, 1, 99);
    private final SoNguyenSpinner spnLeGiay = new SoNguyenSpinner(10, 5, 30);
    private final JLabel lblHuongGiay = new JLabel("Hướng giấy");
    private final JLabel lblLeGiay = new JLabel("Lề mỗi cạnh (mm)");
    private final JLabel lblSoTrang = new JLabel();
    private final JLabel lblTrangThai = new JLabel();
    private final JLabel lblLoiSoBan = new JLabel(" ");
    private final JButton btnIn = ThemeFlatLaf.taoNutChinh("In hóa đơn");
    private final JButton btnDong = ThemeFlatLaf.taoNutPhu("Hủy");
    private final JButton btnTrangTruoc = ThemeFlatLaf.taoNutPhu("‹");
    private final JButton btnTrangSau = ThemeFlatLaf.taoNutPhu("›");
    private final JButton btnThuNho = ThemeFlatLaf.taoNutPhu("−");
    private final JButton btnPhongTo = ThemeFlatLaf.taoNutPhu("+");
    private final JButton btnZoomMacDinh = ThemeFlatLaf.taoNutPhu("100%");
    private final XemTruocPanel pnlXemTruoc = new XemTruocPanel();
    private final JScrollPane scrXemTruoc = new JScrollPane(pnlXemTruoc);
    private final Timer henCapNhat = new Timer(180, e -> capNhatXemTruoc());
    private final ExecutorService luongKiemTra = Executors.newSingleThreadExecutor(r -> {
        Thread luong = new Thread(r, "garage-kiem-tra-kho-in");
        luong.setDaemon(true);
        return luong;
    });
    private SwingWorker<?, ?> kiemTraDangChay;
    private BanInChungTu banDangXem;
    private PageFormat dinhDangTrang;
    private PrinterJob tacVuSanSang;
    private PrinterJob tacVuDangIn;
    private int trangHienTai;
    private int mucZoom = 100;
    private int phienCauHinh;
    private volatile boolean dangIn;
    private boolean dangTaiMayIn = true;
    private boolean dangKiemTra;
    private volatile boolean daHuyIn;

    public InChungTuDialog(Window chuSoHuu, String tenChungTu, String maChungTu, String tenTacVu,
            BanInChungTu banA4) {
        this(chuSoHuu, tenChungTu, maChungTu, tenTacVu, banA4,
                PrinterJob::getPrinterJob, PrinterJob::lookupPrintServices);
    }

    /** Cùng component cho mọi chứng từ; khung in không phụ thuộc entity hay layout cụ thể. */
    protected InChungTuDialog(Window chuSoHuu, String tenChungTu, String maChungTu, String tenTacVu,
            BanInChungTu banA4,
            Supplier<PrinterJob> taoTacVu, Supplier<PrintService[]> timMayIn) {
        super(chuSoHuu, "In " + tenChungTu + " " + maChungTu, ModalityType.APPLICATION_MODAL);
        this.tenTacVu = tenTacVu;
        this.tenChungTu = tenChungTu;
        this.taoTacVu = taoTacVu;
        this.timMayIn = timMayIn;
        this.banA4 = java.util.Objects.requireNonNull(banA4);
        btnIn.setText("In " + tenChungTu);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setContentPane(taoNoiDung());
        getRootPane().setDefaultButton(btnIn);
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "dong");
        getRootPane().getActionMap().put("dong", new AbstractAction() {
            private static final long serialVersionUID = 1L;
            @Override public void actionPerformed(ActionEvent e) { dongDialog(); }
        });
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { dongDialog(); }
        });
        henCapNhat.setRepeats(false);
        btnDong.addActionListener(e -> dongDialog());
        btnIn.addActionListener(e -> inChungTu());
        cmbHuongGiay.addActionListener(e -> henXemTruoc());
        cmbMayIn.addActionListener(e -> { if (!dangTaiMayIn) henXemTruoc(); });
        theoDoiNhap(spnLeGiay, true);
        theoDoiNhap(spnSoBan, false);
        btnTrangTruoc.addActionListener(e -> chuyenTrang(-1));
        btnTrangSau.addActionListener(e -> chuyenTrang(1));
        btnThuNho.addActionListener(e -> doiZoom(mucZoom - BUOC_ZOOM));
        btnPhongTo.addActionListener(e -> doiZoom(mucZoom + BUOC_ZOOM));
        btnZoomMacDinh.addActionListener(e -> doiZoom(100));
        dangKyPhimZoom("phongTo", BUOC_ZOOM,
                KeyStroke.getKeyStroke(KeyEvent.VK_EQUALS, InputEvent.CTRL_DOWN_MASK),
                KeyStroke.getKeyStroke(KeyEvent.VK_EQUALS, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK),
                KeyStroke.getKeyStroke(KeyEvent.VK_PLUS, InputEvent.CTRL_DOWN_MASK),
                KeyStroke.getKeyStroke(KeyEvent.VK_ADD, InputEvent.CTRL_DOWN_MASK));
        dangKyPhimZoom("thuNho", -BUOC_ZOOM,
                KeyStroke.getKeyStroke(KeyEvent.VK_MINUS, InputEvent.CTRL_DOWN_MASK),
                KeyStroke.getKeyStroke(KeyEvent.VK_SUBTRACT, InputEvent.CTRL_DOWN_MASK));
        dangKyPhimZoom("zoomMacDinh", 0,
                KeyStroke.getKeyStroke(KeyEvent.VK_0, InputEvent.CTRL_DOWN_MASK),
                KeyStroke.getKeyStroke(KeyEvent.VK_NUMPAD0, InputEvent.CTRL_DOWN_MASK));
        pack();
        Rectangle vung = getGraphicsConfiguration().getBounds();
        int rong = Math.min(1180, vung.width - 60), cao = Math.min(780, vung.height - 80);
        setMinimumSize(new Dimension(Math.min(900, rong), Math.min(580, cao)));
        setSize(rong, cao);
        setLocationRelativeTo(chuSoHuu);
        capNhatXemTruoc();
        taiMayIn();
    }

    private JPanel taoNoiDung() {
        JPanel pnl = new JPanel(new BorderLayout(20, 0));
        pnl.setBackground(ThemeFlatLaf.MAU_NEN_APP);
        pnl.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        JPanel pnlTrai = new JPanel(new BorderLayout(0, 12));
        pnlTrai.setOpaque(false);
        JLabel lblTieuDe = new JLabel("Xem trước bản in");
        lblTieuDe.setFont(ThemeFlatLaf.FONT_TIEU_DE_LON);
        JPanel pnlDau = new JPanel(new BorderLayout(8, 0));
        pnlDau.setOpaque(false);
        pnlDau.add(lblTieuDe, BorderLayout.CENTER);
        JPanel pnlZoom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        pnlZoom.setOpaque(false);
        btnThuNho.setToolTipText("Thu nhỏ bản xem trước (Ctrl − khi chuột ở vùng preview)");
        btnPhongTo.setToolTipText("Phóng to bản xem trước (Ctrl + khi chuột ở vùng preview)");
        btnZoomMacDinh.setToolTipText("Về mức mặc định vừa chiều rộng (Ctrl 0); không đổi tỷ lệ in");
        btnThuNho.getAccessibleContext().setAccessibleName("Thu nhỏ bản xem trước");
        btnPhongTo.getAccessibleContext().setAccessibleName("Phóng to bản xem trước");
        pnlZoom.add(btnThuNho);
        pnlZoom.add(btnZoomMacDinh);
        pnlZoom.add(btnPhongTo);
        pnlDau.add(pnlZoom, BorderLayout.EAST);
        pnlTrai.add(pnlDau, BorderLayout.NORTH);
        scrXemTruoc.setBorder(BorderFactory.createLineBorder(ThemeFlatLaf.MAU_VIEN));
        scrXemTruoc.getVerticalScrollBar().setUnitIncrement(16);
        scrXemTruoc.getHorizontalScrollBar().setUnitIncrement(16);
        pnlTrai.add(scrXemTruoc, BorderLayout.CENTER);
        JPanel pnlTrang = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        pnlTrang.setOpaque(false);
        pnlTrang.add(btnTrangTruoc);
        pnlTrang.add(lblSoTrang);
        pnlTrang.add(btnTrangSau);
        pnlTrai.add(pnlTrang, BorderLayout.SOUTH);
        pnl.add(pnlTrai, BorderLayout.CENTER);
        pnl.add(taoTuyChinh(), BorderLayout.EAST);
        return pnl;
    }

    private void dangKyPhimZoom(String ten, int buoc, KeyStroke... phim) {
        for (KeyStroke phimTat : phim) {
            getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(phimTat, ten);
        }
        getRootPane().getActionMap().put(ten, new AbstractAction() {
            private static final long serialVersionUID = 1L;
            @Override public boolean isEnabled() {
                return dinhDangTrang != null && scrXemTruoc.getViewport().getMousePosition(true) != null;
            }
            @Override public void actionPerformed(ActionEvent e) {
                if (isEnabled()) doiZoom(buoc == 0 ? 100 : mucZoom + buoc);
            }
        });
    }

    /** Chỉ đổi tỷ lệ vẽ trên màn hình, không đổi PageFormat hay cấu hình gửi máy in. */
    private void doiZoom(int giaTri) {
        if (dinhDangTrang == null) return;
        int moi = Math.max(ZOOM_NHO_NHAT, Math.min(ZOOM_LON_NHAT, giaTri));
        if (moi == mucZoom) return;
        Rectangle vung = scrXemTruoc.getViewport().getViewRect();
        double tyLeCu = pnlXemTruoc.tyLeXem();
        double leTraiCu = Math.max(16, (pnlXemTruoc.getWidth() - dinhDangTrang.getWidth() * tyLeCu) / 2);
        double tamX = (vung.getCenterX() - leTraiCu) / tyLeCu;
        double tamY = (vung.getCenterY() - 16) / tyLeCu;
        mucZoom = moi;
        capNhatNutZoom();
        pnlXemTruoc.revalidate();
        scrXemTruoc.validate();
        double tyLeMoi = pnlXemTruoc.tyLeXem();
        Dimension kichThuoc = scrXemTruoc.getViewport().getExtentSize();
        double leTraiMoi = Math.max(16, (pnlXemTruoc.getWidth() - dinhDangTrang.getWidth() * tyLeMoi) / 2);
        int x = (int) Math.round(leTraiMoi + tamX * tyLeMoi - kichThuoc.width / 2.0);
        int y = (int) Math.round(16 + tamY * tyLeMoi - kichThuoc.height / 2.0);
        scrXemTruoc.getViewport().setViewPosition(new Point(
                Math.max(0, Math.min(x, pnlXemTruoc.getWidth() - kichThuoc.width)),
                Math.max(0, Math.min(y, pnlXemTruoc.getHeight() - kichThuoc.height))));
        pnlXemTruoc.repaint();
    }

    private void capNhatNutZoom() {
        btnZoomMacDinh.setText(mucZoom + "%");
        btnZoomMacDinh.setEnabled(dinhDangTrang != null);
        btnThuNho.setEnabled(dinhDangTrang != null && mucZoom > ZOOM_NHO_NHAT);
        btnPhongTo.setEnabled(dinhDangTrang != null && mucZoom < ZOOM_LON_NHAT);
    }

    private JPanel taoTuyChinh() {
        JPanel pnlPhai = new JPanel(new BorderLayout(0, 16));
        pnlPhai.setBackground(Color.WHITE);
        pnlPhai.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        pnlPhai.setPreferredSize(new Dimension(310, 0));
        JPanel pnlForm = new FormTuyChinhPanel();
        pnlForm.setLayout(new BoxLayout(pnlForm, BoxLayout.Y_AXIS));
        pnlForm.setOpaque(false);
        JLabel lblTieuDe = new JLabel("Tùy chỉnh in");
        lblTieuDe.setFont(ThemeFlatLaf.FONT_TIEU_DE_LON);
        lblTieuDe.setAlignmentX(LEFT_ALIGNMENT);
        pnlForm.add(lblTieuDe);
        pnlForm.add(Box.createVerticalStrut(22));
        cmbMayIn.setRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean selected, boolean focus) {
                return super.getListCellRendererComponent(list,
                        value instanceof PrintService mayIn ? mayIn.getName() : "Chưa có máy in",
                        index, selected, focus);
            }
        });
        themTruong(pnlForm, new JLabel("Máy in"), cmbMayIn);
        themTruong(pnlForm, new JLabel("Số bản (1–99)"), spnSoBan);
        lblLoiSoBan.setForeground(ThemeFlatLaf.MAU_DO_CHU);
        lblLoiSoBan.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblLoiSoBan.setAlignmentX(LEFT_ALIGNMENT);
        pnlForm.add(lblLoiSoBan);
        themTruong(pnlForm, lblHuongGiay, cmbHuongGiay);
        themTruong(pnlForm, lblLeGiay, spnLeGiay);
        lblTrangThai.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblTrangThai.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        lblTrangThai.setAlignmentX(LEFT_ALIGNMENT);
        lblTrangThai.setMaximumSize(new Dimension(Integer.MAX_VALUE, 140));
        pnlForm.add(lblTrangThai);
        JScrollPane scr = new JScrollPane(pnlForm);
        scr.setBorder(BorderFactory.createEmptyBorder());
        scr.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scr.getVerticalScrollBar().setUnitIncrement(16);
        pnlPhai.add(scr, BorderLayout.CENTER);
        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNut.setOpaque(false);
        pnlNut.add(btnDong);
        pnlNut.add(btnIn);
        pnlPhai.add(pnlNut, BorderLayout.SOUTH);
        return pnlPhai;
    }

    private void themTruong(JPanel pnl, JLabel lbl, JComponent truong) {
        JPanel pnlTruong = new JPanel();
        pnlTruong.setLayout(new BoxLayout(pnlTruong, BoxLayout.Y_AXIS));
        pnlTruong.setOpaque(false);
        pnlTruong.setAlignmentX(LEFT_ALIGNMENT);
        lbl.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        lbl.setLabelFor(truong);
        lbl.setAlignmentX(LEFT_ALIGNMENT);
        truong.setAlignmentX(LEFT_ALIGNMENT);
        truong.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        pnlTruong.add(lbl);
        pnlTruong.add(Box.createVerticalStrut(6));
        pnlTruong.add(truong);
        pnlTruong.setBorder(BorderFactory.createEmptyBorder(0, 0, 18, 0));
        pnl.add(pnlTruong);
    }

    private void theoDoiNhap(SoNguyenSpinner spn, boolean doiKhoGiay) {
        ((JSpinner.DefaultEditor) spn.getEditor()).getTextField().getDocument()
                .addDocumentListener(new DocumentListener() {
                    @Override public void insertUpdate(DocumentEvent e) { doi(); }
                    @Override public void removeUpdate(DocumentEvent e) { doi(); }
                    @Override public void changedUpdate(DocumentEvent e) { doi(); }
                    private void doi() {
                        if (doiKhoGiay) henXemTruoc();
                        else capNhatNut();
                    }
                });
    }

    private void taiMayIn() {
        new SwingWorker<PrintService[], Void>() {
            @Override protected PrintService[] doInBackground() { return timMayIn.get(); }
            @Override protected void done() {
                if (!isDisplayable()) return;
                try {
                    for (PrintService mayIn : get()) cmbMayIn.addItem(mayIn);
                    dangTaiMayIn = false;
                    henXemTruoc();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    loiTimMayIn();
                } catch (ExecutionException ex) { loiTimMayIn(); }
            }
        }.execute();
    }

    private void loiTimMayIn() {
        dangTaiMayIn = false;
        capNhatNut();
        trangThai("Không tìm được máy in. Bạn vẫn có thể xem trước; đóng rồi mở lại để thử lại.");
    }

    private void henXemTruoc() {
        if (dangIn) return;
        phienCauHinh++;
        if (kiemTraDangChay != null) kiemTraDangChay.cancel(true);
        tacVuSanSang = null;
        dangKiemTra = true;
        capNhatNut();
        henCapNhat.restart();
    }

    private void capNhatXemTruoc() {
        if (dangIn) return;
        final int phien = ++phienCauHinh;
        banDangXem = banA4;
        final BanInChungTu ban = banDangXem;
        if (ban.canChuanBiNen()) {
            capNhatBanNen(phien, ban);
            return;
        }
        final PageFormat yeuCau;
        try {
            yeuCau = taoA4(spnLeGiay.docGiaTriNhap());
            ban.demSoTrang(yeuCau);
        } catch (ParseException | IllegalArgumentException ex) {
            dangKiemTra = false;
            dinhDangTrang = null;
            tacVuSanSang = null;
            trangThai(ex.getMessage());
            capNhatNut();
            pnlXemTruoc.repaint();
            return;
        }
        dinhDangTrang = yeuCau;
        banXemTruoc = ban.layBanXemTruoc(yeuCau);
        soTrangDangXem = ban.demSoTrang(yeuCau);
        trangHienTai = 0;
        tacVuSanSang = null;
        final PrintService mayIn = (PrintService) cmbMayIn.getSelectedItem();
        dangKiemTra = mayIn != null;
        trangThai(dangTaiMayIn ? "Đang tìm máy in..." : mayIn == null
                ? "Chưa có máy in. Bạn vẫn có thể xem trước bản A4."
                : "Đang kiểm tra khổ giấy với máy in...");
        capNhatNut();
        pnlXemTruoc.revalidate();
        pnlXemTruoc.repaint();
        if (mayIn == null) return;
        if (kiemTraDangChay != null) kiemTraDangChay.cancel(true);
        kiemTraDangChay = new SwingWorker<PrinterJob, Void>() {
            private PageFormat hopLe;
            @Override protected PrinterJob doInBackground() throws PrinterException {
                PrinterJob job = taoTacVu.get();
                job.setPrintService(mayIn);
                hopLe = job.validatePage(yeuCau);
                if (Math.abs(hopLe.getWidth() - yeuCau.getWidth()) > DIEM_MOI_MM
                        || Math.abs(hopLe.getHeight() - yeuCau.getHeight()) > DIEM_MOI_MM) {
                    throw new PrinterException("Máy in không nhận đúng khổ giấy A4. "
                            + "Hãy cấu hình khổ giấy trong driver hoặc đổi máy in.");
                }
                ban.demSoTrang(hopLe);
                return job;
            }
            @Override protected void done() {
                if (!isDisplayable() || phien != phienCauHinh) return;
                dangKiemTra = false;
                try {
                    tacVuSanSang = get();
                    dinhDangTrang = hopLe;
                    banXemTruoc = ban.layBanXemTruoc(hopLe);
                    soTrangDangXem = ban.demSoTrang(hopLe);
                    trangHienTai = Math.min(trangHienTai, soTrangDangXem - 1);
                    boolean doiLe = Math.abs(hopLe.getImageableWidth() - yeuCau.getImageableWidth()) > 1
                            || Math.abs(hopLe.getImageableHeight() - yeuCau.getImageableHeight()) > 1;
                    trangThai(doiLe ? "Sẵn sàng in. Preview đã áp dụng lề thực tế của máy in."
                            : "Sẵn sàng in A4.");
                } catch (CancellationException ex) {
                    trangThai("Đã bỏ qua cấu hình in cũ.");
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    trangThai("Kiểm tra máy in bị gián đoạn.");
                } catch (ExecutionException ex) { trangThai(ex.getCause().getMessage()); }
                capNhatNut();
                pnlXemTruoc.revalidate();
                pnlXemTruoc.repaint();
            }
        };
        luongKiemTra.execute(kiemTraDangChay);
    }

    private void capNhatBanNen(int phien, BanInChungTu ban) {
        final PageFormat yeuCau;
        try { yeuCau = taoA4(spnLeGiay.docGiaTriNhap()); }
        catch (ParseException ex) {
            dangKiemTra = false;
            dinhDangTrang = null;
            banXemTruoc = null;
            soTrangDangXem = 0;
            tacVuSanSang = null;
            trangThai(ex.getMessage());
            capNhatNut();
            pnlXemTruoc.revalidate();
            pnlXemTruoc.repaint();
            return;
        }
        if (kiemTraDangChay != null) kiemTraDangChay.cancel(true);
        PrintService mayIn = (PrintService) cmbMayIn.getSelectedItem();
        dangKiemTra = true;
        tacVuSanSang = null;
        trangThai("Đang dựng bản xem trước " + tenChungTu + "...");
        capNhatNut();
        kiemTraDangChay = new SwingWorker<KetQuaXemTruoc, KetQuaXemTruoc>() {
            private boolean daKetThuc;
            @Override protected KetQuaXemTruoc doInBackground() throws PrinterException {
                int soTrang = ban.demSoTrang(yeuCau);
                KetQuaXemTruoc xem = new KetQuaXemTruoc(yeuCau, ban.layBanXemTruoc(yeuCau), soTrang, null);
                publish(xem);
                if (mayIn == null || isCancelled()) return xem;
                PrinterJob job = taoTacVu.get();
                job.setPrintService(mayIn);
                PageFormat hopLe = job.validatePage(yeuCau);
                if (Math.abs(hopLe.getWidth() - yeuCau.getWidth()) > DIEM_MOI_MM
                        || Math.abs(hopLe.getHeight() - yeuCau.getHeight()) > DIEM_MOI_MM) {
                    throw new PrinterException("Máy in không nhận đúng khổ giấy A4. Hãy cấu hình driver hoặc đổi máy in.");
                }
                int soTrangHopLe = ban.demSoTrang(hopLe);
                return new KetQuaXemTruoc(hopLe, ban.layBanXemTruoc(hopLe), soTrangHopLe, job);
            }
            @Override protected void process(List<KetQuaXemTruoc> cacBan) {
                if (!isDisplayable() || phien != phienCauHinh || isCancelled() || daKetThuc) return;
                apDung(cacBan.get(cacBan.size() - 1));
            }
            private void apDung(KetQuaXemTruoc ketQua) {
                dinhDangTrang = ketQua.giay;
                banXemTruoc = ketQua.banXem;
                soTrangDangXem = ketQua.soTrang;
                trangHienTai = Math.max(0, Math.min(trangHienTai, soTrangDangXem - 1));
                capNhatNut();
                pnlXemTruoc.revalidate();
                pnlXemTruoc.repaint();
            }
            @Override protected void done() {
                if (!isDisplayable() || phien != phienCauHinh) return;
                daKetThuc = true;
                dangKiemTra = false;
                try {
                    KetQuaXemTruoc ketQua = get();
                    apDung(ketQua);
                    tacVuSanSang = ketQua.job;
                    boolean doiLe = Math.abs(ketQua.giay.getImageableWidth() - yeuCau.getImageableWidth()) > 1
                            || Math.abs(ketQua.giay.getImageableHeight() - yeuCau.getImageableHeight()) > 1;
                    trangThai(dangTaiMayIn ? "Đang tìm máy in..." : mayIn == null
                            ? "Chưa có máy in. Bạn vẫn có thể xem trước bản A4."
                            : doiLe ? "Sẵn sàng in. Preview đã áp dụng lề thực tế của máy in." : "Sẵn sàng in " + tenChungTu + " A4.");
                } catch (CancellationException ex) {
                    trangThai("Đã bỏ qua cấu hình in cũ.");
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    trangThai("Dựng bản xem trước bị gián đoạn.");
                } catch (ExecutionException ex) {
                    trangThai("Không thể chuẩn bị bản in: " + ex.getCause().getMessage());
                }
                capNhatNut();
            }
        };
        luongKiemTra.execute(kiemTraDangChay);
    }

    private record KetQuaXemTruoc(PageFormat giay, Printable banXem, int soTrang, PrinterJob job) { }

    private int demTrangDangXem() {
        if (dinhDangTrang == null) return 0;
        return soTrangDangXem;
    }

    private PageFormat taoA4(int leMm) {
        double le = leMm * DIEM_MOI_MM;
        Paper giay = new Paper();
        giay.setSize(210 * DIEM_MOI_MM, 297 * DIEM_MOI_MM);
        giay.setImageableArea(le, le, giay.getWidth() - 2 * le, giay.getHeight() - 2 * le);
        PageFormat f = new PageFormat();
        f.setPaper(giay);
        f.setOrientation(cmbHuongGiay.getSelectedIndex() == 0 ? PageFormat.PORTRAIT : PageFormat.LANDSCAPE);
        return f;
    }

    private void trangThai(String chu) {
        String anToan = String.valueOf(chu).replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        lblTrangThai.setText("<html><body style='width:175px'>" + anToan + "</body></html>");
    }

    private void capNhatNut() {
        int soTrang = demTrangDangXem();
        boolean soBanHopLe;
        try {
            spnSoBan.docGiaTriNhap();
            soBanHopLe = true;
            lblLoiSoBan.setText(" ");
        } catch (ParseException ex) {
            soBanHopLe = false;
            lblLoiSoBan.setText("Nhập số nguyên từ 1 đến 99.");
        }
        lblSoTrang.setText("Trang " + (soTrang == 0 ? 0 : trangHienTai + 1) + " / " + soTrang);
        btnTrangTruoc.setEnabled(trangHienTai > 0 && !dangIn);
        btnTrangSau.setEnabled(trangHienTai + 1 < soTrang && !dangIn);
        btnIn.setEnabled(!dangIn && !dangTaiMayIn && !dangKiemTra && tacVuSanSang != null
                && soTrang > 0 && soBanHopLe);
        btnIn.setText(dangIn ? "Đang in..." : "In " + tenChungTu);
        btnDong.setText(dangIn ? "Hủy in" : "Hủy");
        cmbMayIn.setEnabled(!dangIn && !dangTaiMayIn);
        cmbHuongGiay.setEnabled(!dangIn);
        spnSoBan.setEnabled(!dangIn);
        spnLeGiay.setEnabled(!dangIn);
        capNhatNutZoom();
    }

    private void chuyenTrang(int buoc) {
        if (dinhDangTrang == null) return;
        trangHienTai = Math.max(0, Math.min(demTrangDangXem() - 1, trangHienTai + buoc));
        capNhatNut();
        pnlXemTruoc.repaint();
    }

    private void inChungTu() {
        if (dangIn || !btnIn.isEnabled() || tacVuSanSang == null) return;
        final int soBan;
        try { soBan = spnSoBan.docGiaTriNhap(); }
        catch (ParseException ex) {
            trangThai(ex.getMessage());
            capNhatNut();
            return;
        }
        final PrinterJob job = tacVuSanSang;
        Book taiLieu = new Book();
        taiLieu.append(banDangXem, dinhDangTrang, demTrangDangXem());
        job.setJobName(tenTacVu);
        job.setPageable(taiLieu);
        job.setCopies(soBan);
        tacVuDangIn = job;
        dangIn = true;
        daHuyIn = false;
        capNhatNut();
        trangThai("Đang gửi " + tenChungTu + " tới máy in...");
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws PrinterException {
                if (!daHuyIn) job.print();
                return null;
            }
            @Override protected void done() {
                dangIn = false;
                tacVuDangIn = null;
                tacVuSanSang = null;
                if (!isDisplayable()) return;
                capNhatNut();
                try {
                    get();
                    if (!daHuyIn) JOptionPane.showMessageDialog(InChungTuDialog.this,
                            "Đã gửi " + tenChungTu + " đến máy in.", "In " + tenChungTu, JOptionPane.INFORMATION_MESSAGE);
                    dispose();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    trangThai("Tác vụ in bị gián đoạn. Đóng rồi mở lại để thử lại.");
                } catch (ExecutionException ex) {
                    if (daHuyIn || ex.getCause() instanceof PrinterAbortException) dispose();
                    else {
                        trangThai("Không thể in: " + ex.getCause().getMessage());
                        henXemTruoc();
                    }
                }
            }
        }.execute();
    }

    private void dongDialog() {
        if (dangIn && tacVuDangIn != null) {
            int chon = JOptionPane.showConfirmDialog(this,
                    "Yêu cầu dừng in và đóng cửa sổ?\nCác trang đã gửi tới máy in có thể vẫn được in.",
                    "Hủy in", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (chon != JOptionPane.YES_OPTION) return;
            daHuyIn = true;
            PrinterJob job = tacVuDangIn;
            Thread luongHuy = new Thread(() -> {
                // Driver có thể chưa nhận print() khi người dùng hủy; giữ yêu cầu tới khi tác vụ kết thúc.
                while (dangIn) {
                    job.cancel();
                    try { Thread.sleep(100); }
                    catch (InterruptedException ex) { Thread.currentThread().interrupt(); return; }
                }
            }, "garage-huy-in-chung-tu");
            luongHuy.setDaemon(true);
            luongHuy.start();
        }
        dispose();
    }

    @Override public void dispose() {
        henCapNhat.stop();
        phienCauHinh++;
        if (kiemTraDangChay != null) kiemTraDangChay.cancel(true);
        luongKiemTra.shutdownNow();
        super.dispose();
    }

    private final class XemTruocPanel extends JPanel implements Scrollable {
        private static final long serialVersionUID = 1L;
        private XemTruocPanel() { setBackground(ThemeFlatLaf.MAU_NEN_CHI_DOC); }
        @Override public Dimension getPreferredSize() {
            if (dinhDangTrang == null) return new Dimension(480, 580);
            double tyLe = tyLeXem();
            return new Dimension((int) Math.ceil(dinhDangTrang.getWidth() * tyLe) + 32,
                    (int) Math.ceil(dinhDangTrang.getHeight() * tyLe) + 32);
        }
        private double tyLeXem() {
            double rong = getParent() == null ? 480 : getParent().getWidth();
            return Math.max(0.1, Math.min(1.25, (Math.max(240, rong) - 32) / dinhDangTrang.getWidth()))
                    * mucZoom / 100.0;
        }
        @Override public Dimension getPreferredScrollableViewportSize() { return new Dimension(480, 580); }
        @Override public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) { return 16; }
        @Override public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
            return Math.max(16, (orientation == SwingConstants.VERTICAL ? visible.height : visible.width) - 16);
        }
        @Override public boolean getScrollableTracksViewportWidth() {
            return getParent() != null && getPreferredSize().width <= getParent().getWidth();
        }
        @Override public boolean getScrollableTracksViewportHeight() {
            return getParent() != null && getPreferredSize().height <= getParent().getHeight();
        }
        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (dinhDangTrang == null) return;
            Graphics2D g2 = (Graphics2D) graphics.create();
            try {
                double tyLe = tyLeXem();
                g2.translate(Math.max(16, (getWidth() - dinhDangTrang.getWidth() * tyLe) / 2), 16);
                g2.scale(tyLe, tyLe);
                g2.setColor(Color.WHITE);
                g2.fill(new java.awt.geom.Rectangle2D.Double(0, 0,
                        dinhDangTrang.getWidth(), dinhDangTrang.getHeight()));
                if (banXemTruoc != null) banXemTruoc.print(g2, dinhDangTrang, trangHienTai);
            } catch (PrinterException ex) {
                g2.setColor(ThemeFlatLaf.MAU_DO_CHU);
                g2.drawString("Không render được bản in.", 12, 24);
            } finally { g2.dispose(); }
        }
    }

    private static final class FormTuyChinhPanel extends JPanel implements Scrollable {
        private static final long serialVersionUID = 1L;
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) { return 16; }
        @Override public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
            return Math.max(16, orientation == SwingConstants.VERTICAL ? visible.height - 16 : visible.width - 16);
        }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }
}