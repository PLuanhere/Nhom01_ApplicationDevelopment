package ui.dialog.suachua;

import dao.ThucHienHangMucDAO;
import entity.ChiTietSuaChua;
import entity.NhanVien;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.SwingWorker;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import utils.BieuTuongUtil;

// Màn 05.5 ghi nhận lỗi ngoài phạm vi đã được khách duyệt.
public class BaoPhatSinhDialog extends JDialog {

    private static final long serialVersionUID = 1L;
    private final JTextArea txtNoiDung = taoVanBan("", false);
    private final JButton btnGui = ThemeFlatLaf.taoNutChinh("Gửi NV Kiểm tra báo giá bổ sung");
    private final JButton btnHuy = ThemeFlatLaf.taoNutPhu("Hủy");
    private final JButton btnDong = new JButton(BieuTuongUtil.iconDong(12, ThemeFlatLaf.MAU_SIDEBAR_CHU));
    private boolean dangGui;
    private String maDaGui;

    public BaoPhatSinhDialog(Window chuSoHuu, ChiTietSuaChua hangMuc, NhanVien nguoiKiemTra,
            ThucHienHangMucDAO dao) {
        super(chuSoHuu, "Ghi nhận phát sinh", ModalityType.APPLICATION_MODAL);
        setUndecorated(true);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setResizable(false);
        String maPhieu = hangMuc.getPhieuSuaChua().getPhieuTiepNhan().getMaPhieu();
        JPanel khung = new JPanel(new BorderLayout());
        khung.setBorder(BorderFactory.createLineBorder(ThemeFlatLaf.MAU_VIEN_DAM));
        khung.setBackground(Color.WHITE);
        khung.add(taoTieuDe(maPhieu), BorderLayout.NORTH);
        khung.add(taoNoiDung(nguoiKiemTra), BorderLayout.CENTER);
        setContentPane(khung);
        btnGui.setEnabled(nguoiKiemTra != null);
        btnGui.addActionListener(suKien -> guiDeXuat(dao, hangMuc));
        btnHuy.addActionListener(suKien -> huy());
        btnDong.addActionListener(suKien -> huy());
        getRootPane().registerKeyboardAction(suKien -> huy(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        pack();
        setSize(Math.max(560, getWidth()), Math.max(410, getHeight()));
        setLocationRelativeTo(chuSoHuu);
    }

    public String getMaDaGui() {
        return maDaGui;
    }

    // Dùng thanh tiêu đề tối và nút đóng của ứng dụng.
    private JPanel taoTieuDe(String maPhieu) {
        JPanel thanh = new JPanel(new BorderLayout(8, 0));
        thanh.setBackground(ThemeFlatLaf.MAU_TITLE_BAR);
        thanh.setBorder(BorderFactory.createEmptyBorder(7, 14, 7, 10));
        thanh.add(taoNhan("JDialog — Ghi nhận phát sinh / Yêu cầu sửa thêm · " + maPhieu,
                ThemeFlatLaf.FONT_CHU_DAM, ThemeFlatLaf.MAU_SIDEBAR_CHU));
        btnDong.getAccessibleContext().setAccessibleName("Đóng");
        btnDong.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        btnDong.setContentAreaFilled(false);
        thanh.add(btnDong, BorderLayout.EAST);
        return thanh;
    }

    // Dựng biểu mẫu theo thứ tự đọc trong thiết kế.
    private JPanel taoNoiDung(NhanVien nguoiKiemTra) {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        GridBagConstraints o = new GridBagConstraints();
        o.gridx = 0;
        o.gridy = 0;
        o.weightx = 1;
        o.fill = GridBagConstraints.HORIZONTAL;
        o.anchor = GridBagConstraints.NORTHWEST;

        TheBoGocPanel thongTin = new TheBoGocPanel(new BorderLayout(8, 0), 5,
                ThemeFlatLaf.MAU_XANH_HUONG_DAN_NEN, ThemeFlatLaf.MAU_XANH_HUONG_DAN_VIEN);
        thongTin.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        thongTin.add(new JLabel(BieuTuongUtil.iconThongTin(14, ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU)),
                BorderLayout.WEST);
        JTextArea huongDan = taoVanBan("Quy tắc bất biến hóa đơn: Hóa đơn chính được giữ nguyên. "
                + "Phần sửa thêm cần qua báo giá bổ sung, khách duyệt, nghiệm thu rồi lập hóa đơn bổ sung riêng.", true);
        huongDan.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        huongDan.setForeground(ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU);
        huongDan.setPreferredSize(new Dimension(456, 43));
        thongTin.add(huongDan);
        themDong(form, o, thongTin, 0);

        themDong(form, o, taoNhanMuc("Nguồn yêu cầu phát sinh"), 11);
        themDong(form, o, bocO(taoVanBan("Thợ phát hiện lỗi mới trong lúc sửa chữa", true), false, 32), 4);
        JLabel nhanNhap = taoNhanMuc("Nội dung phát sinh / Hạng mục muốn làm thêm *");
        nhanNhap.setLabelFor(txtNoiDung);
        themDong(form, o, nhanNhap, 11);
        JScrollPane cuon = new JScrollPane(txtNoiDung);
        cuon.setBorder(BorderFactory.createEmptyBorder());
        cuon.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        themDong(form, o, bocO(cuon, true, 55), 4);

        themDong(form, o, taoNhanMuc("Bước chuyển xử lý tự động"), 11);
        String xuLy = nguoiKiemTra == null ? "Phiếu chưa được phân công nhân viên kiểm tra."
                : "Chuyển " + nguoiKiemTra.getHoTen() + " lập báo giá bổ sung và xin khách duyệt trước khi sửa.";
        themDong(form, o, bocO(taoVanBan(xuLy, true), false, 43), 4);
        JPanel nut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        nut.setOpaque(false);
        nut.add(btnHuy);
        nut.add(btnGui);
        themDong(form, o, nut, 12);
        o.weighty = 1;
        themDong(form, o, new JLabel(), 0);
        return form;
    }

    // Lưu trên luồng nền và giữ lại nội dung để thợ thử lại nếu có lỗi.
    private void guiDeXuat(ThucHienHangMucDAO dao, ChiTietSuaChua hangMuc) {
        String noiDung = txtNoiDung.getText().strip();
        if (noiDung.isEmpty() || noiDung.length() > 1000) {
            JOptionPane.showMessageDialog(this, "Nhập nội dung phát sinh từ 1 đến 1.000 ký tự.",
                    getTitle(), JOptionPane.WARNING_MESSAGE);
            txtNoiDung.requestFocusInWindow();
            return;
        }
        khoaForm(true);
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                return dao.baoPhatSinh(hangMuc.getMaChiTietSC(), hangMuc.getPhieuSuaChua().getMaPhieuSC(), noiDung);
            }

            @Override
            protected void done() {
                try {
                    maDaGui = get();
                    dispose();
                } catch (InterruptedException loi) {
                    Thread.currentThread().interrupt();
                    hienLoi("Đã gián đoạn khi nhận kết quả gửi. Vui lòng kiểm tra lại đề xuất.");
                } catch (ExecutionException loi) {
                    hienLoi(loi.getCause().getMessage());
                }
            }
        }.execute();
    }

    private void khoaForm(boolean khoa) {
        dangGui = khoa;
        btnGui.setEnabled(!khoa);
        btnHuy.setEnabled(!khoa);
        btnDong.setEnabled(!khoa);
        txtNoiDung.setEditable(!khoa);
    }

    private void hienLoi(String loi) {
        khoaForm(false);
        JOptionPane.showMessageDialog(this, loi, getTitle(), JOptionPane.WARNING_MESSAGE);
    }

    private void huy() {
        if (!dangGui) {
            dispose();
        }
    }

    private void themDong(JPanel form, GridBagConstraints o, JComponent noiDung, int demTren) {
        o.insets = new Insets(demTren, 0, 0, 0);
        form.add(noiDung, o);
        o.gridy++;
    }

    private JPanel bocO(JComponent noiDung, boolean nhap, int cao) {
        if (noiDung instanceof JTextArea vanBan) {
            vanBan.setOpaque(false);
        }
        TheBoGocPanel khung = new TheBoGocPanel(new BorderLayout(), 5,
                nhap ? Color.WHITE : ThemeFlatLaf.MAU_NEN_CHI_DOC,
                ThemeFlatLaf.MAU_VIEN);
        khung.setBorder(BorderFactory.createEmptyBorder(7, 10, 6, 10));
        khung.setPreferredSize(new Dimension(0, cao));
        khung.add(noiDung);
        if (nhap) {
            txtNoiDung.addFocusListener(new java.awt.event.FocusAdapter() {
                @Override
                public void focusGained(java.awt.event.FocusEvent e) {
                    khung.setMauVienBoGoc(ThemeFlatLaf.MAU_CHINH);
                }

                @Override
                public void focusLost(java.awt.event.FocusEvent e) {
                    khung.setMauVienBoGoc(ThemeFlatLaf.MAU_VIEN);
                }
            });
        }
        return khung;
    }

    private JLabel taoNhanMuc(String chu) {
        return taoNhan(chu, ThemeFlatLaf.FONT_CHU_NHO_DAM, ThemeFlatLaf.MAU_CHU_PHU);
    }

    private JLabel taoNhan(String chu, Font font, Color mau) {
        JLabel nhan = new JLabel(chu);
        nhan.setFont(font);
        nhan.setForeground(mau);
        return nhan;
    }

    private static JTextArea taoVanBan(String chu, boolean chiDoc) {
        JTextArea vanBan = new JTextArea(chu);
        vanBan.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        vanBan.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        vanBan.setLineWrap(true);
        vanBan.setWrapStyleWord(true);
        vanBan.setEditable(!chiDoc);
        vanBan.setFocusable(!chiDoc);
        vanBan.setOpaque(!chiDoc);
        return vanBan;
    }
}
