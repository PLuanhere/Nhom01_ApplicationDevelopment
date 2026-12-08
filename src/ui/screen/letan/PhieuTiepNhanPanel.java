package ui.screen.letan;

import dao.KhachHangDAO;
import dao.XeDAO;
import dao.PhieuTiepNhanDAO;
import entity.KhachHang;
import entity.Xe;
import entity.PhieuTiepNhan;
import entity.TaiKhoan;
import session.SessionNguoiDung;
import javax.swing.SwingUtilities;
import java.util.List;
import ui.component.ThemeFlatLaf;
import ui.component.TheBoGocPanel;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Dimension;
import java.awt.FlowLayout;
import javax.swing.JComponent;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.Timer;
import java.awt.event.HierarchyEvent;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** Lập phiếu từ hồ sơ có sẵn; khách và xe được quản lý tại trang Khách hàng & xe. */
public class PhieuTiepNhanPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private final JTextField txtTimKhach = ThemeFlatLaf.taoOTimKiem("Tên / mã khách / số điện thoại", 25);
    private final JComboBox<KhachHang> cmbKhach = new JComboBox<>();
    private final JComboBox<Xe> cmbXe = new JComboBox<>();
    private final JTextField txtKm = ThemeFlatLaf.taoOThongTin("Số km hiện tại", 15);
    private final JTextField txtGioNhan = ThemeFlatLaf.taoOThongTin("Tự ghi khi lưu phiếu", 15);
    private final JTextArea txaTinhTrang = new JTextArea(2, 30);
    private final JTextArea txaTaiSan = new JTextArea(2, 30);
    private final JTextArea txaYeuCau = new JTextArea(2, 20);
    private final JCheckBox chkNgoaiThatNguyenVen = new JCheckBox("Không ghi nhận hư hỏng ngoại thất");
    private final JCheckBox chkXacNhan = new JCheckBox("Khách đã đối chiếu và xác nhận thông tin tiếp nhận");
    private final JButton btnLuu = ThemeFlatLaf.taoNutChinh("Lưu phiếu và tự phân kiểm tra");
    private final JButton btnMoi = ThemeFlatLaf.taoNutPhu("Lập phiếu tiếp theo");
    private final JLabel lblTraCuu = new JLabel("Nhập một phần tên, mã khách hoặc số điện thoại để xem gợi ý.");
    private final Timer henTraCuu = new Timer(400, e -> taiKhach());
    private final JLabel lblKetQua = new JLabel("Chưa lưu phiếu.");
    private final JLabel lblHoSo = new JLabel("<html>Chọn khách và xe để đối chiếu hồ sơ.</html>");
    private final Consumer<PhieuTiepNhan> sauKhiLuu;
    private boolean dangLuu;

    public boolean coDangLuu() {
        return dangLuu;
    }
    private long lanKhach;
    private long lanXe;
    private boolean dangTimKhach;
    private boolean canTimKhach;
    private boolean dangTimXe;
    private boolean canTimXe;
    private final java.util.Map<java.awt.Component, Boolean> trangThaiTruocLuu = new java.util.HashMap<>();
    private boolean dangTai;
    private boolean daLuu;
    private JComponent oNhapLoi;
    private PhieuTiepNhan phieuGoc;
    private JPanel pnlChon;
    private final JLabel lblPhieuGoc = new JLabel(" ");

    public PhieuTiepNhanPanel(Runnable quayLai, Runnable sauKhiLuu) {
        this(quayLai, phieu -> sauKhiLuu.run());
    }

    public PhieuTiepNhanPanel(Runnable quayLai, Consumer<PhieuTiepNhan> sauKhiLuu) {
        this.sauKhiLuu = sauKhiLuu;
        setLayout(new BorderLayout(12, 12));
        setBackground(ThemeFlatLaf.MAU_NEN_APP);
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        JPanel pnlDau = new JPanel(new BorderLayout());
        pnlDau.setOpaque(false);
        JLabel lblTieuDe = new JLabel("Lập phiếu tiếp nhận xe");
        lblTieuDe.setFont(ThemeFlatLaf.FONT_TIEU_DE_LON);
        JButton btnQuayLai = ThemeFlatLaf.taoNutPhu("Quay lại hồ sơ");
        btnQuayLai.addActionListener(e -> {
            if (!dangLuu) {
                datLaiForm();
                quayLai.run();
            }
        });
        pnlDau.add(lblTieuDe, BorderLayout.WEST);
        pnlDau.add(btnQuayLai, BorderLayout.EAST);
        pnlDau.add(lblPhieuGoc, BorderLayout.SOUTH);
        add(pnlDau, BorderLayout.NORTH);
        pnlChon = taoKhung("1. Chọn khách hàng & xe có sẵn");
        JButton btnTim = ThemeFlatLaf.taoNutPhu("Tra cứu");
        JPanel pnlChonNoiDung = new JPanel(new GridBagLayout());
        pnlChonNoiDung.setOpaque(false);
        themO(pnlChonNoiDung, 0, 0, 2, oCoNhan("Tra cứu khách · tên / mã khách / SĐT / biển số xe", hang(txtTimKhach, btnTim)));
        lblTraCuu.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        themO(pnlChonNoiDung, 1, 0, 2, lblTraCuu);
        themO(pnlChonNoiDung, 2, 0, 1, oCoNhan("Khách hàng *", cmbKhach));
        themO(pnlChonNoiDung, 2, 1, 1, oCoNhan("Xe của khách đã chọn *", cmbXe));
        themO(pnlChonNoiDung, 3, 0, 2, chuPhu("Chỉ chọn khách và xe đã có hồ sơ. Nếu chưa có, tạo tại trang Khách hàng & xe rồi quay lại tra cứu."));
        pnlChon.add(pnlChonNoiDung, BorderLayout.CENTER);

        JPanel pnlThongTin = taoKhung("2. Thông tin lúc nhận xe · nhập trực tiếp");
        JPanel pnlNhap = new JPanel(new GridBagLayout());
        pnlNhap.setOpaque(false);
        themO(pnlNhap, 0, 0, 1, oCoNhan("Yêu cầu của khách *", cuon(txaYeuCau)));
        themO(pnlNhap, 0, 1, 1, oCoNhan("Tài sản gửi kèm", cuon(txaTaiSan)));
        themO(pnlNhap, 1, 0, 1, goiYNhanh(txaYeuCau, "Thay nhớt", "Kiểm tra máy lạnh",
                "Kiểm tra tổng quát", "Bảo dưỡng định kỳ", "Kiểm tra phanh", "Kiểm tra lốp"));
        themO(pnlNhap, 1, 1, 1, goiYNhanh(txaTaiSan, "1 chìa khóa", "Giấy đăng ký xe",
                "Giấy đăng kiểm", "Camera hành trình"));
        themO(pnlNhap, 2, 0, 1, oCoNhan("Số kilomet hiện tại *", txtKm));
        txtGioNhan.setEditable(false);
        txtGioNhan.setBackground(ThemeFlatLaf.MAU_NEN_CHI_DOC);
        themO(pnlNhap, 2, 1, 1, oCoNhan("Giờ tiếp nhận (tự động)", txtGioNhan));
        JPanel pnlNgoaiThat = new JPanel(new BorderLayout(0, 6));
        pnlNgoaiThat.setOpaque(false);
        pnlNgoaiThat.add(taoChonNgoaiThat(), BorderLayout.NORTH);
        pnlNgoaiThat.add(oCoNhan("Nếu có hư hỏng: ghi rõ vị trí, bên trái/phải và mức độ", cuon(txaTinhTrang)),
                BorderLayout.CENTER);
        themO(pnlNhap, 3, 0, 2, oCoNhan("Hiện trạng khi nhận xe * · xác nhận nguyên vẹn hoặc mô tả cụ thể", pnlNgoaiThat));
        chkXacNhan.setOpaque(false);
        pnlThongTin.add(pnlNhap, BorderLayout.CENTER);

        JPanel pnlTrai = xepDoc(pnlChon, pnlThongTin);
        JLabel lblHuongDan = new JLabel("<html><div style='width:220px'>1. Hệ thống tự chọn nhân viên kiểm tra đang rảnh khi lưu phiếu."
                + "<br><br>2. Nhân viên được giao nhận thông báo mới để mở phiếu kiểm tra."
                + "<br><br>3. Nếu tất cả đều bận, phiếu vào hàng chờ; giờ dự kiến là ước lượng để báo khách.</div></html>");
        JPanel pnlBenPhai = xepDoc(theThongTin("Hồ sơ từ dữ liệu · chỉ đọc", lblHoSo, false),
                theThongTin("Bước tiếp theo sau khi bấm Lưu", lblHuongDan, true));
        JPanel pnlNoiDung = new JPanel(new GridBagLayout());
        pnlNoiDung.setOpaque(false);
        GridBagConstraints gc = new GridBagConstraints();
        gc.anchor = GridBagConstraints.NORTHWEST;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.weightx = 1;
        gc.insets = new Insets(0, 0, 0, 14);
        pnlNoiDung.add(pnlTrai, gc);
        gc.gridx = 1;
        gc.weightx = 0;
        gc.insets = new Insets(0, 0, 0, 0);
        pnlNoiDung.add(pnlBenPhai, gc);
        gc.gridx = 0;
        gc.gridy = 1;
        gc.gridwidth = 2;
        gc.weighty = 1;
        pnlNoiDung.add(new JLabel(), gc);
        JScrollPane scrForm = new JScrollPane(pnlNoiDung);
        scrForm.setBorder(null);
        scrForm.getViewport().setBackground(ThemeFlatLaf.MAU_NEN_APP);
        scrForm.getVerticalScrollBar().setUnitIncrement(16);
        add(scrForm, BorderLayout.CENTER);
        JPanel pnlCuoi = new JPanel(new BorderLayout(12, 8));
        pnlCuoi.setOpaque(false);
        btnMoi.setVisible(false);
        btnMoi.addActionListener(e -> phieuMoi());
        JPanel pnlXacNhan = new JPanel(new BorderLayout(0, 6));
        pnlXacNhan.setOpaque(false);
        pnlXacNhan.add(chkXacNhan, BorderLayout.NORTH);
        pnlXacNhan.add(chuPhu("Kiểm tra ban đầu miễn phí. Đối chiếu nội dung với khách trước khi lưu phiếu."),
                BorderLayout.CENTER);
        JPanel pnlThaoTac = new JPanel(new BorderLayout(12, 0));
        pnlThaoTac.setOpaque(false);
        pnlThaoTac.add(btnMoi, BorderLayout.WEST);
        pnlThaoTac.add(btnLuu, BorderLayout.EAST);
        pnlCuoi.add(lblKetQua, BorderLayout.NORTH);
        pnlCuoi.add(pnlXacNhan, BorderLayout.CENTER);
        pnlCuoi.add(pnlThaoTac, BorderLayout.SOUTH);
        add(pnlCuoi, BorderLayout.SOUTH);
        btnLuu.setEnabled(false);
        cmbKhach.setEnabled(false);
        cmbXe.setEnabled(false);
        cmbKhach.setMaximumRowCount(10);
        cmbXe.setMaximumRowCount(10);
        datGoiYChon(cmbKhach, "Tra cứu khách trước khi chọn");
        datGoiYChon(cmbXe, "Chọn khách trước khi chọn xe");
        chkXacNhan.addActionListener(e -> btnLuu.setEnabled(chkXacNhan.isSelected() && !daLuu && !dangLuu));
        btnTim.addActionListener(e -> taiKhach());
        txtTimKhach.addActionListener(e -> taiKhach());
        henTraCuu.setRepeats(false);
        txtTimKhach.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) {
                henTimKhach();
            }
            @Override public void removeUpdate(DocumentEvent e) {
                henTimKhach();
            }
            @Override public void changedUpdate(DocumentEvent e) {
                henTimKhach();
            }
        });
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && !isShowing()) {
                // CardLayout giữ lại panel: bỏ toàn bộ bản nháp ngay khi rời màn.
                datLaiForm();
            }
        });
        cmbKhach.addActionListener(e -> {
            if (!dangTai) {
                taiXe(); huyXacNhan();
            }
        });
        cmbXe.addActionListener(e -> {
            capNhatHoSo(); huyXacNhan();
        });
        btnLuu.addActionListener(e -> luu());
        DocumentListener khiSua = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) {
                huyXacNhan();
            }
            @Override public void removeUpdate(DocumentEvent e) {
                huyXacNhan();
            }
            @Override public void changedUpdate(DocumentEvent e) {
                huyXacNhan();
            }
        };
        txtKm.getDocument().addDocumentListener(khiSua);
        txaTinhTrang.getDocument().addDocumentListener(khiSua);
        txaTaiSan.getDocument().addDocumentListener(khiSua);
        txaYeuCau.getDocument().addDocumentListener(khiSua);
    }

    private void huyXacNhan() {
        chkXacNhan.setSelected(false);
        btnLuu.setEnabled(false);
    }

    private void datGoiYChon(JComboBox<?> cmb, String goiY) {
        cmb.setToolTipText(goiY);
        cmb.setRenderer(new javax.swing.DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> list, Object value,
                    int index, boolean selected, boolean focus) {
                return super.getListCellRendererComponent(list, value == null ? goiY : value,
                        index, selected, focus);
            }
        });
    }

    private JPanel theThongTin(String tieuDe, JLabel noiDung, boolean huongDan) {
        TheBoGocPanel pnl = new TheBoGocPanel(new BorderLayout(0, 12), 8,
                huongDan ? ThemeFlatLaf.MAU_XANH_HUONG_DAN_NEN : ThemeFlatLaf.MAU_NEN_THE,
                huongDan ? ThemeFlatLaf.MAU_XANH_HUONG_DAN_VIEN : ThemeFlatLaf.MAU_VIEN) {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(320, super.getPreferredSize().height);
            }
        };
        pnl.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        JLabel lblTieuDe = new JLabel(tieuDe);
        lblTieuDe.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        if (huongDan) {
            lblTieuDe.setForeground(ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU);
            noiDung.setForeground(ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU);
        }
        pnl.add(lblTieuDe, BorderLayout.NORTH);
        noiDung.setVerticalAlignment(JLabel.TOP);
        pnl.add(noiDung, BorderLayout.CENTER);
        return pnl;
    }

    private JPanel taoKhung(String tieuDe) {
        TheBoGocPanel pnl = new TheBoGocPanel(new BorderLayout(0, 10), 8,
                ThemeFlatLaf.MAU_NEN_THE, ThemeFlatLaf.MAU_VIEN);
        pnl.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        JLabel lbl = new JLabel(tieuDe);
        lbl.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        pnl.add(lbl, BorderLayout.NORTH);
        return pnl;
    }

    /** Các thẻ giữ chiều cao theo nội dung; khoảng trống còn lại nằm ngoài thẻ. */
    private JPanel xepDoc(JPanel tren, JPanel duoi) {
        JPanel pnl = new JPanel(new BorderLayout(0, 12));
        pnl.setOpaque(false);
        pnl.add(tren, BorderLayout.NORTH);
        pnl.add(duoi, BorderLayout.SOUTH);
        return pnl;
    }

    private JPanel oCoNhan(String nhan, JComponent oNhap) {
        JPanel pnl = new JPanel(new BorderLayout(0, 5));
        pnl.setOpaque(false);
        JLabel lbl = new JLabel("<html>" + anToan(nhan).replace("*", "<font color='#DC2626'>*</font>") + "</html>");
        lbl.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        pnl.add(lbl, BorderLayout.NORTH);
        pnl.add(oNhap, BorderLayout.CENTER);
        return pnl;
    }

    private JTextArea chuPhu(String chu) {
        JTextArea txa = new JTextArea(chu);
        txa.setLineWrap(true);
        txa.setWrapStyleWord(true);
        txa.setEditable(false);
        txa.setOpaque(false);
        txa.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        txa.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        txa.setRows(1);
        return txa;
    }

    private JPanel goiYNhanh(JTextArea dich, String... goiY) {
        JPanel pnl = new JPanel(new java.awt.GridLayout(0, 2, 5, 5));
        pnl.setOpaque(false);
        for (String chu : goiY) {
            JButton btn = ThemeFlatLaf.taoNutPhu("+ " + chu);
            btn.setMargin(new Insets(3, 7, 3, 7));
            btn.addActionListener(e -> {
                if (!dich.getText().contains(chu)) {
                    dich.append((dich.getText().isBlank() ? "" : "; ") + chu);
                }
            });
            pnl.add(btn);
        }
        return pnl;
    }

    private JPanel taoChonNgoaiThat() {
        JPanel pnl = new JPanel(new BorderLayout());
        pnl.setOpaque(false);
        chkNgoaiThatNguyenVen.setOpaque(false);
        chkNgoaiThatNguyenVen.addActionListener(e -> {
            txaTinhTrang.setEnabled(!chkNgoaiThatNguyenVen.isSelected());
            if (!chkNgoaiThatNguyenVen.isSelected()) {
                txaTinhTrang.requestFocusInWindow();
            }
            huyXacNhan();
        });
        pnl.add(chkNgoaiThatNguyenVen, BorderLayout.CENTER);
        return pnl;
    }

    /** Chỉ lưu một trong hai cách xác nhận, tránh ghi tình trạng mâu thuẫn. */
    private String noiDungTinhTrang() {
        return chkNgoaiThatNguyenVen.isSelected() ? chkNgoaiThatNguyenVen.getText()
                : txaTinhTrang.getText().trim();
    }

    private void capNhatHoSo() {
        Xe xe = (Xe) cmbXe.getSelectedItem();
        if (xe == null) {
            lblHoSo.setText("<html>Chọn khách và xe để đối chiếu hồ sơ.</html>");
            return;
        }
        lblHoSo.setText("<html>Chủ xe: " + anToan(xe.getKhachHang().getHoTen()) + "<br><br>SĐT: "
                + anToan(xe.getKhachHang().getSoDienThoai()) + "<br><br>Biển số: " + anToan(xe.getBienSo())
                + "<br><br>Hãng / dòng: " + anToan(xe.ghepTenXe()) + "<br><br>Năm: " + xe.getNamSX() + "</html>");
    }

    private String anToan(String chu) {
        return chu.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private JPanel hang(javax.swing.JComponent trai, javax.swing.JComponent phai) {
        JPanel pnl = new JPanel(new BorderLayout(8, 0));
        pnl.setOpaque(false);
        pnl.add(trai, BorderLayout.CENTER);
        pnl.add(phai, BorderLayout.EAST);
        return pnl;
    }

    private JScrollPane cuon(JTextArea txa) {
        txa.setLineWrap(true);
        txa.setWrapStyleWord(true);
        JScrollPane scr = new JScrollPane(txa);
        scr.getVerticalScrollBar().setUnitIncrement(16);
        return scr;
    }

    private void themO(JPanel pnl, int dong, int cot, int soCot, java.awt.Component oNhap) {
        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = cot;
        gc.gridy = dong;
        gc.gridwidth = soCot;
        gc.anchor = GridBagConstraints.NORTHWEST;
        gc.insets = new Insets(3, 0, 5, cot == 0 && soCot == 1 ? 10 : 0);
        gc.weightx = soCot == 2 ? 1 : 0.5;
        gc.fill = GridBagConstraints.HORIZONTAL;
        pnl.add(oNhap, gc);
    }

    private void taiKhach() {
        henTraCuu.stop();
        if (daLuu || dangLuu) {
            return;
        }
        long lan = ++lanKhach;
        if (dangTimKhach) {
            canTimKhach = true;
            return;
        }
        String tuKhoa = txtTimKhach.getText();
        if (tuKhoa.isBlank()) {
            henTimKhach();
            henTraCuu.stop();
            lblTraCuu.setText("Nhập một phần tên, mã khách hoặc số điện thoại để xem gợi ý.");
            return;
        }
        TaiKhoan taiKhoan = SessionNguoiDung.getTaiKhoanHienTai();
        dangTimKhach = true;
        canTimKhach = false;
        Thread luong = new Thread(() -> {
            List<KhachHang> ds = null;
            Exception loi = null;
            try {
                if (taiKhoan != SessionNguoiDung.getTaiKhoanHienTai()) {
                    throw new IllegalStateException("Phiên đăng nhập đã thay đổi.");
                }
                ds = taoKhachHangDAO().timKiem(tuKhoa);
            } catch (SQLException | RuntimeException ex) {
                loi = ex;
            }
            List<KhachHang> ketQua = ds;
            Exception loiTai = loi;
            SwingUtilities.invokeLater(() -> {
                dangTimKhach = false;
                if (lan == lanKhach && taiKhoan == SessionNguoiDung.getTaiKhoanHienTai()
                        && !daLuu && !dangLuu) {
                    dangTai = true;
                    cmbKhach.removeAllItems();
                    cmbXe.removeAllItems();
                    cmbXe.setEnabled(false);
                    if (loiTai == null) {
                        for (KhachHang khach : ketQua) {
                            cmbKhach.addItem(khach);
                        }
                    }
                    cmbKhach.setSelectedIndex(-1);
                    cmbKhach.setEnabled(loiTai == null && !ketQua.isEmpty());
                    dangTai = false;
                    capNhatHoSo();
                    huyXacNhan();
                    lblTraCuu.setToolTipText(loiTai == null ? null : loiTai.getMessage());
                    datGoiYChon(cmbKhach, cmbKhach.isEnabled()
                            ? "Chọn khách trong kết quả tra cứu" : "Không tìm thấy khách");
                    lblTraCuu.setForeground(loiTai != null ? ThemeFlatLaf.MAU_DO_CHU
                            : ketQua.isEmpty() ? ThemeFlatLaf.MAU_CAM_CHU : ThemeFlatLaf.MAU_CHINH);
                    lblTraCuu.setText(loiTai != null
                            ? "Không thể tra cứu khách. Kiểm tra kết nối hoặc bấm Tra cứu để thử lại."
                            : ketQua.isEmpty()
                            ? "Không tìm thấy khách. Thử từ khóa khác hoặc tạo hồ sơ tại trang Khách hàng & xe."
                            : "Tìm thấy " + ketQua.size() + " khách (tối đa 30). Chọn trong danh sách Khách hàng; có thể nhập thêm để lọc.");
                    if (cmbKhach.isEnabled() && cmbKhach.isShowing()) {
                        cmbKhach.requestFocusInWindow();
                        cmbKhach.showPopup();
                    }
                }
                if (canTimKhach && taiKhoan == SessionNguoiDung.getTaiKhoanHienTai() && !daLuu && !dangLuu) {
                    canTimKhach = false;
                    taiKhach();
                }
            });
        }, "tra-cuu-khach-tiep-nhan");
        luong.setDaemon(true);
        luong.start();
    }

    private void henTimKhach() {
        if (dangTai || daLuu || dangLuu) {
            return;
        }
        lanKhach++;
        lanXe++;
        cmbKhach.hidePopup();
        dangTai = true;
        cmbKhach.removeAllItems();
        cmbXe.removeAllItems();
        cmbKhach.setEnabled(false);
        cmbXe.setEnabled(false);
        datGoiYChon(cmbKhach, "Đang chờ kết quả tra cứu");
        datGoiYChon(cmbXe, "Chọn khách trước khi chọn xe");
        dangTai = false;
        capNhatHoSo();
        huyXacNhan();
        lblTraCuu.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        lblTraCuu.setText("Đang tìm gợi ý theo phần thông tin đã nhập…");
        henTraCuu.restart();
    }

    private void taiXe() {
        long lan = ++lanXe;
        cmbXe.removeAllItems();
        cmbXe.setEnabled(false);
        datGoiYChon(cmbXe, "Chọn khách trước khi chọn xe");
        capNhatHoSo();
        KhachHang khach = (KhachHang) cmbKhach.getSelectedItem();
        if (khach == null || dangLuu || daLuu) {
            canTimXe = false;
            return;
        }
        if (dangTimXe) {
            canTimXe = true;
            return;
        }
        TaiKhoan taiKhoan = SessionNguoiDung.getTaiKhoanHienTai();
        dangTimXe = true;
        canTimXe = false;
        Thread luong = new Thread(() -> {
            List<Xe> ds = null;
            Exception loi = null;
            try {
                if (taiKhoan != SessionNguoiDung.getTaiKhoanHienTai()) {
                    throw new IllegalStateException("Phiên đăng nhập đã thay đổi.");
                }
                ds = taoXeDAO().timKiem(khach, "");
            } catch (SQLException | RuntimeException ex) {
                loi = ex;
            }
            List<Xe> ketQua = ds;
            Exception loiTai = loi;
            SwingUtilities.invokeLater(() -> {
                dangTimXe = false;
                if (lan == lanXe && khach == cmbKhach.getSelectedItem()
                        && taiKhoan == SessionNguoiDung.getTaiKhoanHienTai() && !dangLuu && !daLuu) {
                    if (loiTai == null) {
                        for (Xe xe : ketQua) {
                            cmbXe.addItem(xe);
                        }
                        cmbXe.setSelectedIndex(-1);
                        cmbXe.setEnabled(!ketQua.isEmpty());
                        datGoiYChon(cmbXe, ketQua.isEmpty()
                                ? "Chưa có xe · tạo tại trang Khách hàng & xe" : "Chọn xe của khách");
                        capNhatHoSo();
                    } else {
                        baoLoi(loiTai);
                    }
                }
                if (canTimXe && taiKhoan == SessionNguoiDung.getTaiKhoanHienTai() && !dangLuu && !daLuu) {
                    canTimXe = false;
                    taiXe();
                }
            });
        }, "tai-xe-tiep-nhan");
        luong.setDaemon(true);
        luong.start();
    }

    protected KhachHangDAO taoKhachHangDAO() {
        return new KhachHangDAO();
    }

    protected XeDAO taoXeDAO() {
        return new XeDAO();
    }

    private void luu() {
        if (daLuu || dangLuu) {
            return;
        }
        oNhapLoi = null;
        try {
            if (cmbKhach.getSelectedItem() == null) {
                throw loiNhap(txtTimKhach, "Chưa chọn khách hàng. Hãy tra cứu và chọn đúng hồ sơ khách.");
            }
            if (cmbXe.getSelectedItem() == null) {
                throw loiNhap(cmbXe.isEnabled() ? cmbXe : cmbKhach,
                        "Chưa chọn xe tiếp nhận. Hãy chọn xe đã có; nếu thiếu, tạo tại trang Khách hàng & xe.");
            }
            if (txtKm.getText().isBlank()) {
                throw loiNhap(txtKm, "Chưa nhập số kilomet hiện tại.");
            }
            long km;
            try {
                km = Long.parseLong(txtKm.getText().trim());
            }
            catch (NumberFormatException ex) {
                throw loiNhap(txtKm, "Số kilomet phải là số nguyên không âm và không vượt giới hạn lưu trữ.");
            }
            if (km < 0) {
                throw loiNhap(txtKm, "Số kilomet hiện tại không được âm.");
            }
            String tinhTrang = noiDungTinhTrang();
            if (tinhTrang.isBlank()) {
                throw loiNhap(txaTinhTrang, "Chưa nhập hiện trạng xe. Hãy chọn không ghi nhận hư hỏng ngoại thất hoặc mô tả cụ thể hư hỏng.");
            }
            if (tinhTrang.length() > 1000) {
                throw loiNhap(txaTinhTrang, "Hiện trạng xe tối đa 1000 ký tự.");
            }
            if (txaYeuCau.getText().isBlank()) {
                throw loiNhap(txaYeuCau, "Chưa nhập yêu cầu của khách.");
            }
            if (txaYeuCau.getText().trim().length() > 2000) {
                throw loiNhap(txaYeuCau, "Yêu cầu của khách tối đa 2000 ký tự.");
            }
            if (txaTaiSan.getText().trim().length() > 1000) {
                throw loiNhap(txaTaiSan, "Tài sản gửi kèm tối đa 1000 ký tự.");
            }
            if (!chkXacNhan.isSelected()) {
                throw loiNhap(chkXacNhan, "Khách chưa xác nhận thông tin tiếp nhận.");
            }
            Xe xe = (Xe) cmbXe.getSelectedItem();
            String taiSan = txaTaiSan.getText();
            String yeuCau = txaYeuCau.getText();
            PhieuTiepNhan goc = phieuGoc;
            TaiKhoan taiKhoan = SessionNguoiDung.getTaiKhoanHienTai();
            dangLuu = true;
            lanKhach++;
            lanXe++;
            canTimKhach = false;
            canTimXe = false;
            henTraCuu.stop();
            khoaForm(this);
            Thread luong = new Thread(() -> {
                PhieuTiepNhan ketQua = null;
                Exception loi = null;
                try {
                    if (taiKhoan != SessionNguoiDung.getTaiKhoanHienTai()) {
                        throw new IllegalStateException("Phiên đăng nhập đã thay đổi.");
                    }
                    ketQua = taoPhieuTiepNhanDAO().luu(xe, km, tinhTrang, taiSan, yeuCau, true, goc);
                } catch (SQLException | RuntimeException ex) {
                    loi = ex;
                }
                PhieuTiepNhan phieu = ketQua;
                Exception loiLuu = loi;
                SwingUtilities.invokeLater(() -> {
                    dangLuu = false;
                    moKhoaForm();
                    if (taiKhoan != SessionNguoiDung.getTaiKhoanHienTai()) {
                        return;
                    }
                    if (loiLuu != null) {
                        btnLuu.setEnabled(chkXacNhan.isSelected());
                        baoLoi(loiLuu);
                        return;
                    }
                    daLuu = true;
                    btnLuu.setEnabled(false);
                    try {
                        hienThiDaLuu(phieu);
                    } catch (RuntimeException ex) {
                        JOptionPane.showMessageDialog(this, "Phiếu " + phieu.getMaPhieu()
                                + " đã lưu nhưng chưa hiển thị được kết quả: " + ex.getMessage()
                                + ". Vào Hồ sơ tiếp nhận để tìm lại, không cần tạo phiếu mới.",
                                "Phiếu đã lưu", JOptionPane.WARNING_MESSAGE);
                    }
                });
            }, "luu-phieu-tiep-nhan");
            luong.setDaemon(true);
            luong.start();
        } catch (RuntimeException ex) {
            baoLoi(ex);
            if (oNhapLoi != null) {
                oNhapLoi.scrollRectToVisible(new java.awt.Rectangle(0, 0, oNhapLoi.getWidth(), oNhapLoi.getHeight()));
                oNhapLoi.requestFocusInWindow();
            }
        }
    }

    private void hienThiDaLuu(PhieuTiepNhan phieu) {
        daLuu = true;
        henTraCuu.stop();
        btnMoi.setVisible(true);
        revalidate();
        txtGioNhan.setText(phieu.getThoiGianNhan().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
        boolean cho = "HANG_CHO".equals(phieu.getTrangThaiPhanCong());
        lblKetQua.setForeground(cho ? ThemeFlatLaf.MAU_CAM_CHU : ThemeFlatLaf.MAU_CHINH);
        lblKetQua.setText("<html><b>" + phieu.getMaPhieu() + " · " + anToan(phieu.getXe().getBienSo())
                + " · " + anToan(phieu.getKhachHang().getHoTen())
                + (cho ? " · Đang xếp hàng chờ kiểm tra</b><br>Dự kiến: "
                + phieu.getGioHen().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                + ". Báo giờ ước lượng cho khách; hệ thống tự giao phiếu khi có người rảnh."
                : " · Đã giao: " + anToan(phieu.getNhanVienKiemTra().getHoTen())
                + "</b><br>Nhân viên kiểm tra đã nhận thông báo mới.") + "</html>");
        try {
            sauKhiLuu.accept(phieu);
        } catch (RuntimeException ex) {
            // Giao dịch đã thành công: lỗi điều hướng/in không được báo là lỗi lưu.
            JOptionPane.showMessageDialog(this,
                    "Phiếu " + phieu.getMaPhieu() + " đã lưu thành công nhưng chưa mở được danh sách/in: "
                            + ex.getMessage() + ". Vào Hồ sơ tiếp nhận để tìm và in lại, không cần tạo phiếu mới.",
                    "Phiếu đã lưu", JOptionPane.WARNING_MESSAGE);
        }
        btnLuu.setEnabled(false);
    }

    private void khoaForm(java.awt.Container khung) {
        for (java.awt.Component o : khung.getComponents()) {
            trangThaiTruocLuu.put(o, o.isEnabled());
            o.setEnabled(false);
            if (o instanceof java.awt.Container con) {
                khoaForm(con);
            }
        }
    }

    private void moKhoaForm() {
        for (java.util.Map.Entry<java.awt.Component, Boolean> o : trangThaiTruocLuu.entrySet()) {
            o.getKey().setEnabled(o.getValue());
        }
        trangThaiTruocLuu.clear();
    }

    /** Cho phép kiểm thử luồng lưu trên EDT bằng DAO giả, không ghi dữ liệu thật. */
    protected PhieuTiepNhanDAO taoPhieuTiepNhanDAO() {
        return new PhieuTiepNhanDAO();
    }

    private IllegalArgumentException loiNhap(JComponent oNhap, String thongBao) {
        oNhapLoi = oNhap;
        return new IllegalArgumentException(thongBao);
    }

    private void phieuMoi() {
        if (!daLuu || dangLuu) {
            return;
        }
        datLaiForm();
    }

    /** Trả về form trống cho cả phiếu chưa lưu, đã lưu và lượt xe quay lại. */
    private void datLaiForm() {
        if (dangLuu) {
            return;
        }
        lanKhach++;
        lanXe++;
        canTimKhach = false;
        canTimXe = false;
        phieuGoc = null;
        oNhapLoi = null;
        lblPhieuGoc.setText(" ");
        datChoPhep(pnlChon, true);
        henTraCuu.stop();
        cmbKhach.hidePopup();
        cmbXe.hidePopup();
        dangTai = true;
        txtTimKhach.setText("");
        cmbKhach.removeAllItems();
        cmbXe.removeAllItems();
        cmbKhach.setEnabled(false);
        cmbXe.setEnabled(false);
        datGoiYChon(cmbKhach, "Tra cứu khách trước khi chọn");
        datGoiYChon(cmbXe, "Chọn khách trước khi chọn xe");
        dangTai = false;
        capNhatHoSo();
        lblTraCuu.setToolTipText(null);
        lblTraCuu.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        lblTraCuu.setText("Nhập một phần tên, mã khách hoặc số điện thoại để xem gợi ý.");
        btnMoi.setVisible(false);
        daLuu = false;
        txtKm.setText("");
        txaTinhTrang.setText("");
        txaTaiSan.setText("");
        txaYeuCau.setText("");
        chkNgoaiThatNguyenVen.setSelected(false);
        txaTinhTrang.setEnabled(true);
        txtGioNhan.setText("");
        chkXacNhan.setSelected(false);
        btnLuu.setEnabled(false);
        lblKetQua.setText("Chưa lưu phiếu.");
        lblKetQua.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        revalidate();
        repaint();
    }

    /** Mở màn hình tiếp nhận xe mới, tự đặt lại nếu trước đó đang mở luồng xe quay lại hoặc đã lưu. */
    public boolean moTiepNhanMoi() {
        if (dangLuu) {
            return false;
        }
        if (phieuGoc != null) {
            if (!daLuu && (!txtKm.getText().isBlank() || !txaYeuCau.getText().isBlank()
                    || !txaTaiSan.getText().isBlank() || !txaTinhTrang.getText().isBlank())
                    && JOptionPane.showConfirmDialog(this, "Bỏ phiếu xe quay lại chưa lưu để tiếp nhận xe mới?",
                            "Phiếu đang nhập", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
                return false;
            }
            datLaiForm();
            return true;
        }
        if (daLuu) {
            phieuMoi();
        }
        return true;
    }

    /** Mở lượt mới từ xe/lịch sử; hỏi trước khi thay một phiếu còn đang nhập. */
    public boolean moTiepNhan(Xe xe, PhieuTiepNhan goc) {
        if (dangLuu) {
            return false;
        }
        if (!daLuu && (!txtKm.getText().isBlank() || !txaYeuCau.getText().isBlank()
                || !txaTaiSan.getText().isBlank() || !txaTinhTrang.getText().isBlank() || cmbXe.getSelectedItem() != null)
                && JOptionPane.showConfirmDialog(this, "Bỏ phiếu chưa lưu để mở lượt tiếp nhận khác?", "Phiếu đang nhập",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return false;
        }
        datLaiForm();
        phieuGoc = goc;
        if (xe != null) {
            dangTai = true;
            cmbKhach.addItem(xe.getKhachHang());
            cmbKhach.setSelectedItem(xe.getKhachHang());
            cmbKhach.setEnabled(true);
            cmbXe.addItem(xe);
            cmbXe.setSelectedItem(xe);
            cmbXe.setEnabled(true);
            dangTai = false;
            capNhatHoSo();
        }
        if (goc != null) {
            lblPhieuGoc.setText("Xe quay lại · Hồ sơ gốc: " + goc.getMaPhieu() + " · Nhập rõ lý do quay lại ở Yêu cầu của khách.");
            lblPhieuGoc.setForeground(ThemeFlatLaf.MAU_CAM_CHU);
            datChoPhep(pnlChon, false);
        }
        return true;
    }

    private void datChoPhep(java.awt.Container pnl, boolean choPhep) {
        for (java.awt.Component c : pnl.getComponents()) {
            c.setEnabled(choPhep);
            if (c instanceof java.awt.Container con) {
                datChoPhep(con, choPhep);
            }
        }
    }

    private void baoLoi(Exception ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Tiếp nhận xe", JOptionPane.ERROR_MESSAGE);
    }
}
