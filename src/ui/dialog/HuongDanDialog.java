package ui.dialog;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Window;
import java.awt.Rectangle;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.Scrollable;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;

/** Tra cứu quy trình tại chỗ, không chuyển màn hoặc làm mất dữ liệu đang nhập. */
public class HuongDanDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    public HuongDanDialog(Window chu, String vaiTro) {
        super(chu, "Hướng dẫn sử dụng (F1)", ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel pnl = new JPanel(new BorderLayout(0, 10));
        pnl.setBackground(ThemeFlatLaf.MAU_NEN_APP);
        pnl.setBorder(BorderFactory.createEmptyBorder(18, 20, 14, 20));
        pnl.add(taoNoiDung(vaiTro), BorderLayout.CENTER);
        JButton btnDong = ThemeFlatLaf.taoNutChinh("Đóng hướng dẫn");
        btnDong.addActionListener(e -> dispose());
        JPanel pnlNut = new JPanel(new BorderLayout());
        pnlNut.setOpaque(false);
        pnlNut.add(new JLabel("Esc hoặc Enter: đóng hướng dẫn"), BorderLayout.WEST);
        pnlNut.add(btnDong, BorderLayout.EAST);
        pnl.add(pnlNut, BorderLayout.SOUTH);
        setContentPane(pnl);
        getRootPane().setDefaultButton(btnDong);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        setSize(980, 680);
        setMinimumSize(new Dimension(780, 540));
        setLocationRelativeTo(chu);
    }

    /** Nội dung độc lập với database; thẻ vai trò hiện tại được chọn sẵn. */
    public static JPanel taoNoiDung(String vaiTro) {
        JPanel pnl = new JPanel(new BorderLayout(0, 12));
        pnl.setBackground(ThemeFlatLaf.MAU_NEN_APP);
        JPanel pnlDau = new JPanel(new BorderLayout(0, 4));
        pnlDau.setOpaque(false);
        JLabel lbl = new JLabel("Hướng dẫn sử dụng nhanh");
        lbl.setFont(ThemeFlatLaf.FONT_TIEU_DE_LON);
        pnlDau.add(lbl, BorderLayout.NORTH);
        pnlDau.add(new JLabel("Chọn thẻ để xem quy trình chung hoặc công việc theo vai trò."), BorderLayout.SOUTH);
        pnl.add(pnlDau, BorderLayout.NORTH);
        JTabbedPane tab = new JTabbedPane();
        tab.addTab("Quy trình 6 bước", cuon(quyTrinh()));
        tab.addTab("Lễ tân", cuon(vaiTro("Lễ tân · Nhận xe đến bàn giao",
                "1. Tiếp nhận xe", "Tra cứu một phần tên, mã khách hoặc SĐT; chọn khách rồi chọn xe. "
                        + "Chưa có hồ sơ thì tạo tại trang Khách hàng & xe, sau đó quay lại tra cứu để lập phiếu.",
                "2. Đối chiếu và lưu", "Ghi kilomet, yêu cầu, tài sản và hiện trạng cụ thể. Khách xác nhận rồi mới lưu. "
                        + "Hệ thống tự phân người kiểm tra; nếu bận, theo dõi giờ dự kiến trong Hồ sơ tiếp nhận.",
                "3. Thu tiền và giao xe", "Trong Hóa đơn, chọn phiếu đủ điều kiện để lập chứng từ, kiểm tra số phải thu "
                        + "và tiền khách đưa. Chỉ bàn giao khi đã thu đủ hoặc có căn cứ miễn thu hợp lệ. "
                        + "Đối chiếu người nhận, SĐT, hiện trạng và tài sản trước khi xác nhận.",
                "4. Xe quay lại", "Tra lịch sử theo xe, mở hồ sơ gốc đủ điều kiện rồi chọn tiếp nhận quay lại. "
                        + "Lưu lượt mới; việc xác định nguyên nhân và trách nhiệm do kiểm tra/quản lý xử lý.")));
        tab.addTab("NV Kiểm tra", cuon(vaiTro("Nhân viên kiểm tra · Chẩn đoán, tư vấn, nghiệm thu",
                "1. Nhận phiếu được giao", "Mở Phiếu kiểm tra hoặc thông báo mới. Kiểm tra yêu cầu khách và tổng quát; "
                        + "mục chưa kiểm tra phải ghi rõ lý do trước khi hoàn tất báo cáo.",
                "2. Lập và chốt báo giá", "Trong Báo giá, chọn báo cáo hoàn tất, thêm dịch vụ và vật tư đi kèm. "
                        + "Kiểm tra số lượng, giá và thời gian. RCM dựa trên lịch sử dùng vật tư, không bảo đảm tương thích xe. "
                        + "Ghi phản hồi khách; duyệt toàn bộ hoặc tick phần được đồng ý. Điều chỉnh tạo phiên bản mới, giữ bản cũ.",
                "3. Theo dõi phân công", "Chốt giá sẽ giữ chỗ vật tư và tự phân thợ theo kỹ năng. "
                        + "Thợ bận được xếp chờ; thiếu người đủ kỹ năng thì liên hệ quản lý.",
                "4. Nghiệm thu", "Kiểm tra từng hạng mục đã sửa; mục chưa đạt phải ghi lý do và trả đúng mục về thợ. "
                        + "Chỉ khi tất cả mục cần nghiệm thu đạt mới chuyển hồ sơ sang thanh toán.")));
        tab.addTab("NV Sửa chữa", cuon(vaiTro("Nhân viên sửa chữa · Thực hiện đúng phạm vi đã duyệt",
                "1. Chọn việc được giao", "Mở Tổng quan sửa chữa, xem hạng mục mới, đang làm hoặc xếp chờ. "
                        + "Theo dõi giờ dự kiến và chỉ thực hiện đúng công việc được phân.",
                "2. Vật tư và tiến độ", "Cấp vật tư theo phạm vi được duyệt, ghi lượng thực dùng và hoàn phần dư. "
                        + "Đơn vị lít cho phép số lẻ như 3,5; cái, bộ, chai dùng số nguyên.",
                "3. Phát hiện lỗi khác", "Dùng Báo phát sinh để ghi hư hỏng và đề xuất. Chờ người kiểm tra xử lý "
                        + "và khách đồng ý trước khi thực hiện phần ngoài phạm vi cũ.",
                "4. Hoàn tất và sửa lại", "Báo xong hạng mục để chuyển nghiệm thu. Nếu chưa đạt, đọc đúng lý do, "
                        + "sửa lại mục được trả về rồi chuyển nghiệm thu lại. Tra công việc cũ trong Lịch sử làm việc.")));
        tab.addTab("Quản lý", cuon(vaiTro("Quản lý · Nhân sự, kho và vận hành xưởng",
                "1. Theo dõi xưởng", "Xem xe trong xưởng và cảnh báo trễ hẹn; mở hồ sơ để biết bước đang vướng.",
                "2. Nhân sự và kỹ năng", "Duy trì thông tin nhân viên, kỹ năng và tài khoản đang hoạt động. "
                        + "Dữ liệu này là căn cứ để hệ thống tự phân việc cho đúng người.",
                "3. Dịch vụ và kho", "Cập nhật danh mục, giá, thời lượng dịch vụ và ảnh vật tư. Nhập kho theo chứng từ; "
                        + "xem tồn khả dụng và nhật ký nhập/cấp/hoàn để đối chiếu số lượng.",
                "4. Xe quay lại", "Đọc kết quả kiểm tra và hồ sơ gốc, xác định trách nhiệm/chi phí hoặc yêu cầu kiểm tra thêm. "
                        + "Chỉ duyệt miễn thu khi có căn cứ phù hợp.")));
        tab.addTab("Phím tắt & lưu ý", cuon(vaiTro("Thao tác nhanh và các tình huống thường gặp",
                "Phím tắt", "F1: mở hướng dẫn. Ctrl+N: mở tiếp nhận xe (chỉ Lễ tân). "
                        + "Enter: thực hiện nút mặc định của hộp thoại; Esc: đóng hộp thoại. "
                        + "Trong cửa sổ hướng dẫn/giới thiệu, Enter hoặc Esc để đóng.",
                "Chưa thấy hồ sơ", "Kiểm tra tài khoản được phân công và bộ lọc đang chọn, rồi làm mới danh sách. "
                        + "Tìm bằng một phần mã, biển số, tên hoặc SĐT theo ô tìm kiếm của từng màn.",
                "Hàng chờ", "Giờ dự kiến là ước lượng theo công việc hiện có. Khi người phù hợp hoàn tất việc trước, "
                        + "hệ thống tiếp tục giao việc chờ và gửi thông báo.",
                "Lưu thất bại", "Đọc thông báo để sửa đúng ô, giữ nguyên nội dung đang nhập và thử lại. "
                        + "Nếu lỗi kết nối SQL, kiểm tra trạng thái kết nối; không bấm lặp để cố tạo chứng từ.",
                "Chứng từ đã chốt", "Không sửa đè hóa đơn hoặc báo giá đã chốt. Yêu cầu bổ sung/quay lại phải được "
                        + "đối chiếu hồ sơ cũ và xử lý theo bước nghiệp vụ hiện có; không tự ý làm thêm.")));
        int viTri = switch (vaiTro == null ? "" : vaiTro) {
            case "LE_TAN" -> 1;
            case "NHAN_VIEN_KIEM_TRA" -> 2;
            case "NHAN_VIEN_SUA_CHUA" -> 3;
            case "QUAN_LY" -> 4;
            default -> 0;
        };
        tab.setSelectedIndex(viTri);
        pnl.add(tab, BorderLayout.CENTER);
        return pnl;
    }

    private static JPanel quyTrinh() {
        return vaiTro("Một lượt xe · 6 bước phối hợp",
                "1 · Tiếp nhận — Lễ tân", "Chọn khách/xe, ghi yêu cầu và hiện trạng, đối chiếu với khách rồi lưu. "
                        + "Hệ thống tự phân người kiểm tra hoặc xếp hàng chờ.",
                "2 · Kiểm tra và báo giá — NV Kiểm tra", "Hoàn tất kiểm tra, lập giá và ghi đúng phần khách đồng ý. "
                        + "Hệ thống giữ vật tư, tạo lệnh và phân thợ sau khi chốt.",
                "3 · Sửa chữa — NV Sửa chữa", "Thực hiện từng hạng mục được giao; ghi tiến độ, vật tư cấp, thực dùng và hoàn dư.",
                "4 · Nghiệm thu — NV Kiểm tra", "Đối chiếu từng hạng mục; trả đúng phần chưa đạt về sửa lại. "
                        + "Tất cả mục đạt mới chuyển sang lập hóa đơn.",
                "5 · Hóa đơn và thanh toán — Lễ tân", "Lập hóa đơn từ chi phí thực tế theo phạm vi được duyệt. "
                        + "Thu đủ tiền mặt hoặc ghi nhận miễn thu khi đủ căn cứ.",
                "6 · Bàn giao — Lễ tân", "Kiểm tra điều kiện giao, người nhận và tài sản; ghi hiện trạng và giờ giao thực tế.");
    }

    private static JPanel vaiTro(String tieuDe, String... cacMuc) {
        JPanel pnl = new NoiDungCuonPanel();
        pnl.setLayout(new BorderLayout(0, 12));
        pnl.setOpaque(false);
        pnl.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        JLabel lbl = new JLabel(tieuDe);
        lbl.setFont(ThemeFlatLaf.FONT_TIEU_DE_VUA);
        pnl.add(lbl, BorderLayout.NORTH);
        JPanel pnlCacThe = new JPanel(new GridLayout(0, 1, 0, 10));
        pnlCacThe.setOpaque(false);
        for (int i = 0; i < cacMuc.length; i += 2) {
            TheBoGocPanel pnlThe = new TheBoGocPanel(new BorderLayout(0, 6), 8,
                    ThemeFlatLaf.MAU_NEN_THE, ThemeFlatLaf.MAU_VIEN);
            pnlThe.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
            JLabel lblTen = new JLabel(cacMuc[i]);
            lblTen.setFont(ThemeFlatLaf.FONT_CHU_DAM);
            lblTen.setForeground(ThemeFlatLaf.MAU_CHINH);
            JTextArea txa = new JTextArea(cacMuc[i + 1], tieuDe.contains("6 bước") ? 2 : 3, 1);
            txa.setLineWrap(true);
            txa.setWrapStyleWord(true);
            txa.setEditable(false);
            txa.setFocusable(false);
            txa.setOpaque(false);
            txa.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
            pnlThe.add(lblTen, BorderLayout.NORTH);
            pnlThe.add(txa, BorderLayout.CENTER);
            pnlCacThe.add(pnlThe);
        }
        JPanel pnlCanTren = new JPanel(new BorderLayout());
        pnlCanTren.setOpaque(false);
        pnlCanTren.add(pnlCacThe, BorderLayout.NORTH);
        pnl.add(pnlCanTren, BorderLayout.CENTER);
        return pnl;
    }

    private static JScrollPane cuon(JPanel pnl) {
        JScrollPane scr = new JScrollPane(pnl);
        scr.setBorder(null);
        scr.getViewport().setBackground(ThemeFlatLaf.MAU_NEN_APP);
        scr.getVerticalScrollBar().setUnitIncrement(16);
        return scr;
    }

    /** Giữ bề rộng theo cửa sổ để đoạn hướng dẫn luôn xuống dòng, chỉ cuộn dọc. */
    private static class NoiDungCuonPanel extends JPanel implements Scrollable {
        private static final long serialVersionUID = 1L;

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }
        @Override
        public int getScrollableUnitIncrement(Rectangle vung, int huong, int chieu) {
            return 16;
        }
        @Override
        public int getScrollableBlockIncrement(Rectangle vung, int huong, int chieu) {
            return Math.max(16, vung.height - 16);
        }
        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }
        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
}
