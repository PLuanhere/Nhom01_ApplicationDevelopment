package ui.screen.quanly;

import com.formdev.flatlaf.FlatClientProperties;
import dao.TongQuanXuongDAO;
import entity.HoSoNgoaiLeQuayLai;
import entity.HoSoXeTrongXuong;
import entity.PhuTung;
import entity.TongQuanXuong;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import ui.component.NhanBoGocLabel;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import utils.BieuTuongUtil;
import utils.DinhDangUtil;

/** Màn hình Tổng quan vận hành xưởng cho Quản lý (04.1, chỉ thống kê thu tiền mặt). */
public class TongQuanXuongPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final Font FONT_SO_KPI = new Font("Segoe UI", Font.BOLD, 24);
    private static final Font FONT_BADGE_KHAN = new Font("Segoe UI", Font.BOLD, 11);

    /** Callback điều hướng từ Tổng quan sang các màn hình nghiệp vụ liên quan. */
    public interface SuKienDieuHuong {
        void khiMoXeTrongXuong(boolean chiTreHen);
        void khiMoKhoSapHet();
        void khiMoDuyetNgoaiLe(String maUuTien);
        void khiMoThongKeDoanhThu();
        void khiMoNhanVien();
    }

    private final transient TongQuanXuongDAO tongQuanDAO = new TongQuanXuongDAO();
    private final transient SuKienDieuHuong suKienDieuHuong;
    private final transient AtomicLong phienTaiDuLieu = new AtomicLong(0);
    private String dauVanTayKhanCap = "";

    private final JLabel lblTieuDe;
    private final JButton btnLamMoi;

    private final TheBoGocPanel pnlKpiXeXuong;
    private final JLabel lblSoXeXuong;
    private final JLabel lblPhuXeXuong;

    private final TheBoGocPanel pnlKpiTreHen;
    private final JLabel lblSoTreHen;
    private final JLabel lblPhuTreHen;
    private Color mauVienKpiTreHen = ThemeFlatLaf.MAU_DO_VIEN;

    private final TheBoGocPanel pnlKpiQuayLai;
    private final JLabel lblSoQuayLai;
    private final JLabel lblPhuQuayLai;
    private Color mauVienKpiQuayLai = ThemeFlatLaf.MAU_VIEN;

    private final TheBoGocPanel pnlKpiTienMat;
    private final JLabel lblSoTienMat;
    private final JLabel lblPhuTienMat;

    private final PanelCuonTheoChieuRong pnlDanhSachKhanCap;
    private final JLabel lblDemChoKT;
    private final JLabel lblDemDangKT;
    private final JLabel lblDemDangSua;
    private final JLabel lblDemChoGiao;
    private final JLabel lblDemNhanVien;

    /** Khởi tạo màn hình Tổng quan xưởng (04.1). */
    public TongQuanXuongPanel(SuKienDieuHuong suKienDieuHuong) {
        this.suKienDieuHuong = suKienDieuHuong;

        setLayout(new BorderLayout(0, 14));
        setBackground(ThemeFlatLaf.MAU_NEN_APP);
        setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        // Tiêu đề và nút làm mới
        JPanel pnlHeader = new JPanel(new BorderLayout(12, 0));
        pnlHeader.setOpaque(false);

        JPanel pnlTieuDe = new JPanel(new BorderLayout(0, 3));
        pnlTieuDe.setOpaque(false);

        lblTieuDe = new JLabel("Tổng quan vận hành xưởng · Hôm nay " + DinhDangUtil.dinhDangNgay(LocalDate.now()));
        lblTieuDe.setFont(ThemeFlatLaf.FONT_TIEU_DE_LON);
        lblTieuDe.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);

        JLabel lblMoTa = new JLabel("Theo dõi tức thì xe đang xử lý, xe trễ hẹn (màu đỏ), vật tư sắp hết (màu cam) "
                + "và thu tiền mặt trong ngày.");
        lblMoTa.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblMoTa.setForeground(ThemeFlatLaf.MAU_CHU_PHU);

        pnlTieuDe.add(lblTieuDe, BorderLayout.NORTH);
        pnlTieuDe.add(lblMoTa, BorderLayout.SOUTH);

        btnLamMoi = ThemeFlatLaf.taoNutPhu("Làm mới (F5)");
        btnLamMoi.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                lamMoi();
            }
        });
        JPanel pnlNutPhai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 2));
        pnlNutPhai.setOpaque(false);
        pnlNutPhai.add(btnLamMoi);

        pnlHeader.add(pnlTieuDe, BorderLayout.CENTER);
        pnlHeader.add(pnlNutPhai, BorderLayout.EAST);
        add(pnlHeader, BorderLayout.NORTH);

        // Thân chính: 4 thẻ KPI trên + 2 cột nội dung dưới
        JPanel pnlNoiDung = new JPanel(new BorderLayout(0, 14));
        pnlNoiDung.setOpaque(false);

        JPanel pnlHangKpi = new JPanel(new GridLayout(1, 4, 12, 0));
        pnlHangKpi.setOpaque(false);

        lblSoXeXuong = taoNhanSoKpi(ThemeFlatLaf.MAU_CHU_CHINH);
        lblPhuXeXuong = taoNhanPhuKpi("Đã tiếp nhận, chưa bàn giao");
        pnlKpiXeXuong = taoTheKpi("Xe trong xưởng", lblSoXeXuong, lblPhuXeXuong,
                Color.WHITE, ThemeFlatLaf.MAU_VIEN, new Runnable() {
                    @Override
                    public void run() {
                        if (TongQuanXuongPanel.this.suKienDieuHuong != null) {
                            TongQuanXuongPanel.this.suKienDieuHuong.khiMoXeTrongXuong(false);
                        }
                    }
                });

        lblSoTreHen = taoNhanSoKpi(ThemeFlatLaf.MAU_DO_DAM);
        lblPhuTreHen = taoNhanPhuKpi("Quá giờ hẹn — cần điều phối ngay!");
        pnlKpiTreHen = taoTheKpi("Xe trễ hẹn giao", lblSoTreHen, lblPhuTreHen,
                ThemeFlatLaf.MAU_DO_THE_TB, ThemeFlatLaf.MAU_DO_VIEN, new Runnable() {
                    @Override
                    public void run() {
                        if (TongQuanXuongPanel.this.suKienDieuHuong != null) {
                            TongQuanXuongPanel.this.suKienDieuHuong.khiMoXeTrongXuong(true);
                        }
                    }
                });

        lblSoQuayLai = taoNhanSoKpi(ThemeFlatLaf.MAU_CAM_CHU);
        lblPhuQuayLai = taoNhanPhuKpi("Đang kiểm tra hồ sơ chờ duyệt...");
        pnlKpiQuayLai = taoTheKpi("Xe quay lại (30 ngày)", lblSoQuayLai, lblPhuQuayLai,
                Color.WHITE, ThemeFlatLaf.MAU_VIEN, new Runnable() {
                    @Override
                    public void run() {
                        if (TongQuanXuongPanel.this.suKienDieuHuong != null) {
                            TongQuanXuongPanel.this.suKienDieuHuong.khiMoDuyetNgoaiLe(null);
                        }
                    }
                });

        lblSoTienMat = taoNhanSoKpi(ThemeFlatLaf.MAU_CHINH);
        lblPhuTienMat = taoNhanPhuKpi("Thu tiền mặt đã xác nhận");
        pnlKpiTienMat = taoTheKpi("Thu tiền mặt hôm nay", lblSoTienMat, lblPhuTienMat,
                Color.WHITE, ThemeFlatLaf.MAU_VIEN, new Runnable() {
                    @Override
                    public void run() {
                        if (TongQuanXuongPanel.this.suKienDieuHuong != null) {
                            TongQuanXuongPanel.this.suKienDieuHuong.khiMoThongKeDoanhThu();
                        }
                    }
                });

        ganHoverTheKpi(pnlKpiXeXuong, new LayMauVien() {
            @Override
            public Color layMauVienGoc() {
                return ThemeFlatLaf.MAU_VIEN;
            }
        });
        ganHoverTheKpi(pnlKpiTreHen, new LayMauVien() {
            @Override
            public Color layMauVienGoc() {
                return mauVienKpiTreHen;
            }
        });
        ganHoverTheKpi(pnlKpiQuayLai, new LayMauVien() {
            @Override
            public Color layMauVienGoc() {
                return mauVienKpiQuayLai;
            }
        });
        ganHoverTheKpi(pnlKpiTienMat, new LayMauVien() {
            @Override
            public Color layMauVienGoc() {
                return ThemeFlatLaf.MAU_VIEN;
            }
        });

        pnlHangKpi.add(pnlKpiXeXuong);
        pnlHangKpi.add(pnlKpiTreHen);
        pnlHangKpi.add(pnlKpiQuayLai);
        pnlHangKpi.add(pnlKpiTienMat);
        pnlNoiDung.add(pnlHangKpi, BorderLayout.NORTH);

        // Khu vực 2 cột bằng BorderLayout: Trái (CENTER co giãn) + Phải (EAST cố định 332px)
        JPanel pnlHaiCot = new JPanel(new BorderLayout(14, 0));
        pnlHaiCot.setOpaque(false);

        TheBoGocPanel pnlTheTrai = new TheBoGocPanel(new BorderLayout(0, 12), 10, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        pnlTheTrai.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        pnlTheTrai.setPreferredSize(new Dimension(0, 0));
        pnlTheTrai.setMinimumSize(new Dimension(0, 0));

        JLabel lblTieuDeTrai = new JLabel("Cần Quản lý xử lý ngay (Theo độ khẩn cấp)");
        lblTieuDeTrai.setFont(ThemeFlatLaf.FONT_TIEU_DE_VUA);
        lblTieuDeTrai.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        pnlTheTrai.add(lblTieuDeTrai, BorderLayout.NORTH);

        pnlDanhSachKhanCap = new PanelCuonTheoChieuRong();
        pnlDanhSachKhanCap.setLayout(new BoxLayout(pnlDanhSachKhanCap, BoxLayout.Y_AXIS));
        pnlDanhSachKhanCap.setBackground(Color.WHITE);

        JScrollPane scrKhanCap = new JScrollPane(pnlDanhSachKhanCap);
        scrKhanCap.setBorder(null);
        scrKhanCap.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrKhanCap.getViewport().setBackground(Color.WHITE);
        scrKhanCap.getVerticalScrollBar().setUnitIncrement(16);
        pnlTheTrai.add(scrKhanCap, BorderLayout.CENTER);

        TheBoGocPanel pnlThePhai = new TheBoGocPanel(new BorderLayout(0, 12), 10, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        pnlThePhai.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        pnlThePhai.setPreferredSize(new Dimension(332, 0));
        pnlThePhai.setMinimumSize(new Dimension(310, 0));

        JLabel lblTieuDePhai = new JLabel("Phân bổ xe & nhân sự trong xưởng");
        lblTieuDePhai.setFont(ThemeFlatLaf.FONT_TIEU_DE_VUA);
        lblTieuDePhai.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        pnlThePhai.add(lblTieuDePhai, BorderLayout.NORTH);

        PanelCuonTheoChieuRong pnlThongKe = new PanelCuonTheoChieuRong();
        pnlThongKe.setLayout(new BoxLayout(pnlThongKe, BoxLayout.Y_AXIS));
        pnlThongKe.setBackground(Color.WHITE);

        lblDemChoKT = taoNhanGiaTriPhanBo();
        lblDemDangKT = taoNhanGiaTriPhanBo();
        lblDemDangSua = taoNhanGiaTriPhanBo();
        lblDemChoGiao = taoNhanGiaTriPhanBo();
        lblDemNhanVien = taoNhanGiaTriPhanBo();
        lblDemNhanVien.setForeground(ThemeFlatLaf.MAU_CHINH);

        Runnable moXeTrongXuong = new Runnable() {
            @Override
            public void run() {
                if (TongQuanXuongPanel.this.suKienDieuHuong != null) {
                    TongQuanXuongPanel.this.suKienDieuHuong.khiMoXeTrongXuong(false);
                }
            }
        };
        Runnable moNhanVien = new Runnable() {
            @Override
            public void run() {
                if (TongQuanXuongPanel.this.suKienDieuHuong != null) {
                    TongQuanXuongPanel.this.suKienDieuHuong.khiMoNhanVien();
                }
            }
        };

        pnlThongKe.add(taoDongPhanBo("Đang chờ kiểm tra (Hàng chờ)", lblDemChoKT, moXeTrongXuong));
        pnlThongKe.add(taoDongPhanBo("Đang kiểm tra / Chờ khách duyệt", lblDemDangKT, moXeTrongXuong));
        pnlThongKe.add(taoDongPhanBo("Đang sửa chữa trong xưởng", lblDemDangSua, moXeTrongXuong));
        pnlThongKe.add(taoDongPhanBo("Chờ nghiệm thu / Chờ bàn giao", lblDemChoGiao, moXeTrongXuong));
        pnlThongKe.add(Box.createVerticalStrut(6));
        pnlThongKe.add(taoDuongKeNgang());
        pnlThongKe.add(Box.createVerticalStrut(6));
        pnlThongKe.add(taoDongPhanBo("Nhân viên đang làm việc", lblDemNhanVien, moNhanVien));
        pnlThongKe.add(Box.createVerticalStrut(14));
        pnlThongKe.add(taoBannerGoiY());
        pnlThongKe.add(Box.createVerticalGlue());

        JScrollPane scrThongKe = new JScrollPane(pnlThongKe);
        scrThongKe.setBorder(null);
        scrThongKe.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrThongKe.getViewport().setBackground(Color.WHITE);
        scrThongKe.getVerticalScrollBar().setUnitIncrement(16);
        pnlThePhai.add(scrThongKe, BorderLayout.CENTER);

        pnlHaiCot.add(pnlTheTrai, BorderLayout.CENTER);
        pnlHaiCot.add(pnlThePhai, BorderLayout.EAST);

        pnlNoiDung.add(pnlHaiCot, BorderLayout.CENTER);
        add(pnlNoiDung, BorderLayout.CENTER);
    }

    /** Tải lại toàn bộ số liệu tổng quan xưởng từ SQL Server (thủ công, báo lỗi nếu thất bại). */
    public void lamMoi() {
        taiDuLieu(true);
    }

    /** Làm mới ngầm theo chu kỳ 8 giây: không bung hộp thoại lỗi và tránh vẽ lại thừa khi dữ liệu không đổi. */
    public void lamMoiNen() {
        taiDuLieu(false);
    }

    private void taiDuLieu(final boolean hienThongBaoLoi) {
        lblTieuDe.setText("Tổng quan vận hành xưởng · Hôm nay " + DinhDangUtil.dinhDangNgay(LocalDate.now()));
        final long phien = phienTaiDuLieu.incrementAndGet();

        Thread luong = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final TongQuanXuong duLieu = tongQuanDAO.taiTongQuanXuong();
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            if (!isDisplayable() || phien != phienTaiDuLieu.get()) {
                                return;
                            }
                            hienThiDuLieu(duLieu, hienThongBaoLoi);
                        }
                    });
                } catch (final SQLException ex) {
                    if (!hienThongBaoLoi) {
                        return;
                    }
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            if (!isDisplayable() || phien != phienTaiDuLieu.get()) {
                                return;
                            }
                            JOptionPane.showMessageDialog(
                                    TongQuanXuongPanel.this,
                                    "Không tải được dữ liệu tổng quan xưởng: " + ex.getMessage(),
                                    "Lỗi dữ liệu",
                                    JOptionPane.ERROR_MESSAGE
                            );
                        }
                    });
                }
            }
        }, "garage-load-tongquan-ql");
        luong.setDaemon(true);
        luong.start();
    }

    private void hienThiDuLieu(TongQuanXuong tq, boolean buocVeLaiDanhSach) {
        lblSoXeXuong.setText(dinhDangHaiChuSo(tq.getSoXeTrongXuong()));
        lblPhuXeXuong.setText("Đã tiếp nhận, chưa bàn giao");
        lblPhuXeXuong.setToolTipText(lblPhuXeXuong.getText());

        lblSoTreHen.setText(dinhDangHaiChuSo(tq.getSoXeTreHen()));
        if (tq.getSoXeTreHen() > 0) {
            mauVienKpiTreHen = ThemeFlatLaf.MAU_DO_VIEN;
            pnlKpiTreHen.setMauNenBoGoc(ThemeFlatLaf.MAU_DO_THE_TB);
            pnlKpiTreHen.setMauVienBoGoc(mauVienKpiTreHen);
            lblSoTreHen.setForeground(ThemeFlatLaf.MAU_DO_DAM);
            lblPhuTreHen.setForeground(ThemeFlatLaf.MAU_DO_CHU);
            lblPhuTreHen.setText("Quá giờ hẹn — cần điều phối ngay!");
        } else {
            mauVienKpiTreHen = ThemeFlatLaf.MAU_VIEN;
            pnlKpiTreHen.setMauNenBoGoc(Color.WHITE);
            pnlKpiTreHen.setMauVienBoGoc(mauVienKpiTreHen);
            lblSoTreHen.setForeground(ThemeFlatLaf.MAU_CHINH);
            lblPhuTreHen.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
            lblPhuTreHen.setText("Tất cả xe đang đúng tiến độ hẹn");
        }
        lblPhuTreHen.setToolTipText(lblPhuTreHen.getText());

        lblSoQuayLai.setText(dinhDangHaiChuSo(tq.getSoXeQuayLai30Ngay()));
        if (tq.getSoNgoaiLeChoDuyet() > 0) {
            mauVienKpiQuayLai = ThemeFlatLaf.MAU_CAM_VIEN;
            pnlKpiQuayLai.setMauNenBoGoc(ThemeFlatLaf.MAU_CAM_NEN);
            pnlKpiQuayLai.setMauVienBoGoc(mauVienKpiQuayLai);
            lblSoQuayLai.setForeground(ThemeFlatLaf.MAU_CAM_CHU);
            lblPhuQuayLai.setForeground(ThemeFlatLaf.MAU_CAM_CHU);
            lblPhuQuayLai.setText(tq.getSoNgoaiLeChoDuyet() + " hồ sơ cần Quản lý duyệt");
        } else {
            mauVienKpiQuayLai = ThemeFlatLaf.MAU_VIEN;
            pnlKpiQuayLai.setMauNenBoGoc(Color.WHITE);
            pnlKpiQuayLai.setMauVienBoGoc(mauVienKpiQuayLai);
            lblSoQuayLai.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
            lblPhuQuayLai.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
            lblPhuQuayLai.setText("Không có ngoại lệ chờ duyệt");
        }
        lblPhuQuayLai.setToolTipText(lblPhuQuayLai.getText());

        lblSoTienMat.setText(DinhDangUtil.dinhDangTien(tq.getThuTienMatHomNay()));
        lblSoTienMat.setToolTipText(lblSoTienMat.getText());
        lblPhuTienMat.setText("30 ngày: " + DinhDangUtil.dinhDangTien(tq.getThuTienMat30Ngay()));
        lblPhuTienMat.setToolTipText("Tổng thu tiền mặt 30 ngày gần nhất: "
                + DinhDangUtil.dinhDangTien(tq.getThuTienMat30Ngay()));

        lblDemChoKT.setText(tq.getSoChoKiemTraHangCho() + " xe");
        lblDemDangKT.setText(tq.getSoDangKiemTraChoDuyet() + " xe");
        lblDemDangSua.setText(tq.getSoDangSuaChoVatTu() + " xe");
        lblDemChoGiao.setText(tq.getSoChoThuTienBanGiao() + " xe");
        lblDemNhanVien.setText(tq.getSoNhanVienDangLam() + " / " + tq.getTongNhanVien() + " người");

        String dauVanTayMoi = taoDauVanTayKhanCap(tq);
        if (buocVeLaiDanhSach || !dauVanTayMoi.equals(dauVanTayKhanCap)) {
            dauVanTayKhanCap = dauVanTayMoi;
            capNhatDanhSachKhanCap(tq);
        }
    }

    private String taoDauVanTayKhanCap(TongQuanXuong tq) {
        StringBuilder sb = new StringBuilder();
        sb.append(tq.getSoXeTreHen()).append('|');
        for (HoSoXeTrongXuong x : tq.getDanhSachXeTreHen()) {
            sb.append(x.getPhieuTiepNhan().getMaPhieu()).append(':').append(x.getVanDeDangVuong()).append(';');
        }
        sb.append('|');
        for (PhuTung pt : tq.getDanhSachVatTuSapHet()) {
            sb.append(pt.getMaPhuTung()).append(':').append(pt.getSoLuongTon()).append(':').append(pt.getSoLuongGiuCho()).append(';');
        }
        sb.append('|');
        for (HoSoNgoaiLeQuayLai nl : tq.getDanhSachNgoaiLeChoDuyet()) {
            sb.append(nl.getPhieuTiepNhan().getMaPhieu()).append(':').append(nl.getTrangThaiDuyet()).append(';');
        }
        return sb.toString();
    }

    private void capNhatDanhSachKhanCap(TongQuanXuong tq) {
        pnlDanhSachKhanCap.removeAll();
        LocalDateTime hienTai = LocalDateTime.now();
        int soMuc = 0;

        // 1. Khối Đỏ: Xe trễ hẹn giao
        List<HoSoXeTrongXuong> dsTre = tq.getDanhSachXeTreHen();
        if (!dsTre.isEmpty()) {
            StringBuilder dsDayDu = new StringBuilder();
            StringBuilder dsNgan = new StringBuilder();
            int gioiHanHien = Math.min(2, dsTre.size());
            for (int i = 0; i < dsTre.size(); i++) {
                HoSoXeTrongXuong xe = dsTre.get(i);
                String muc = xe.getPhieuTiepNhan().getMaPhieu() + " (" + xe.getPhieuTiepNhan().getXe().getBienSo() + ")";
                if (i > 0) {
                    dsDayDu.append(", ");
                }
                dsDayDu.append(muc);
                if (i < gioiHanHien) {
                    if (i > 0) {
                        dsNgan.append(", ");
                    }
                    dsNgan.append(muc);
                }
            }
            int conLai = tq.getSoXeTreHen() - gioiHanHien;
            if (conLai > 0) {
                dsNgan.append(" +").append(conLai).append(" xe");
            }
            HoSoXeTrongXuong dauTien = dsTre.get(0);
            String tieuDe = tq.getSoXeTreHen() + " xe quá giờ hẹn: " + dsNgan;
            String tieuDeDayDu = tq.getSoXeTreHen() + " xe quá giờ hẹn giao: " + dsDayDu;
            String moTa = dauTien.getPhieuTiepNhan().getMaPhieu() + " (" + dauTien.getChuoiThoiGianTre(hienTai)
                    + ") — " + dauTien.getVanDeDangVuong();
            pnlDanhSachKhanCap.add(taoTheKhanCap(
                    "TRỄ HẸN", ThemeFlatLaf.MAU_DO_DAM, Color.WHITE,
                    ThemeFlatLaf.MAU_DO_THE_TB, ThemeFlatLaf.MAU_DO_VIEN,
                    tieuDe, tieuDeDayDu, moTa, "Xem xe trễ", ThemeFlatLaf.MAU_DO_DAM,
                    new ActionListener() {
                        @Override
                        public void actionPerformed(ActionEvent e) {
                            if (suKienDieuHuong != null) {
                                suKienDieuHuong.khiMoXeTrongXuong(true);
                            }
                        }
                    }
            ));
            pnlDanhSachKhanCap.add(Box.createVerticalStrut(10));
            soMuc++;
        }

        // 2. Khối Cam: Vật tư sắp hết hàng
        for (PhuTung pt : tq.getDanhSachVatTuSapHet()) {
            String tieuDe = "Sắp hết " + pt.getTenPhuTung() + " (" + pt.getMaPhuTung() + ")";
            String moTa = "Có thể cấp: " + DinhDangUtil.dinhDangSoLuong(pt.getTonKhaDung()) + " " + pt.getDonViTinh()
                    + " · Tồn thực tế: " + DinhDangUtil.dinhDangSoLuong(pt.getSoLuongTon())
                    + " · Đang giữ: " + DinhDangUtil.dinhDangSoLuong(pt.getSoLuongGiuCho())
                    + " (Tối thiểu: " + DinhDangUtil.dinhDangSoLuong(pt.getMucToiThieu()) + ")";
            pnlDanhSachKhanCap.add(taoTheKhanCap(
                    "CẦN NHẬP KHO", ThemeFlatLaf.MAU_CAM_DAM, Color.WHITE,
                    ThemeFlatLaf.MAU_CAM_NEN, ThemeFlatLaf.MAU_CAM_VIEN,
                    tieuDe, tieuDe, moTa, "Nhập kho ngay", ThemeFlatLaf.MAU_CAM_DAM,
                    new ActionListener() {
                        @Override
                        public void actionPerformed(ActionEvent e) {
                            if (suKienDieuHuong != null) {
                                suKienDieuHuong.khiMoKhoSapHet();
                            }
                        }
                    }
            ));
            pnlDanhSachKhanCap.add(Box.createVerticalStrut(10));
            soMuc++;
        }

        // 3. Khối Ngoại lệ xe quay lại đang chờ duyệt
        for (final HoSoNgoaiLeQuayLai nl : tq.getDanhSachNgoaiLeChoDuyet()) {
            String maPhieu = nl.getPhieuTiepNhan().getMaPhieu();
            String bienSo = nl.getPhieuTiepNhan().getXe().getBienSo();
            String tenXe = nl.getPhieuTiepNhan().getXe().ghepTenXe();
            String tieuDe = maPhieu + " (" + tenXe + " · " + bienSo + ") cần phê duyệt";
            String moTa = !nl.getKetLuanKiemTra().isEmpty()
                    ? "Kết luận kiểm tra: " + nl.getKetLuanKiemTra()
                    : "Phản ánh khách hàng: " + nl.getPhieuTiepNhan().getYeuCauKhachHang();
            final String maMo = nl.getPheDuyet() != null ? nl.getPheDuyet().getMaPheDuyet() : maPhieu;
            pnlDanhSachKhanCap.add(taoTheKhanCap(
                    "NGOẠI LỆ", ThemeFlatLaf.MAU_CHINH, Color.WHITE,
                    ThemeFlatLaf.MAU_NEN_THE_MOI, ThemeFlatLaf.MAU_CHINH_VIEN,
                    tieuDe, tieuDe, moTa, "Mở duyệt ngay", ThemeFlatLaf.MAU_CHINH,
                    new ActionListener() {
                        @Override
                        public void actionPerformed(ActionEvent e) {
                            if (suKienDieuHuong != null) {
                                suKienDieuHuong.khiMoDuyetNgoaiLe(maMo);
                            }
                        }
                    }
            ));
            pnlDanhSachKhanCap.add(Box.createVerticalStrut(10));
            soMuc++;
        }

        if (soMuc == 0) {
            TheBoGocPanel pnlOnDinh = new TheBoGocPanel(new BorderLayout(10, 0), 8,
                    ThemeFlatLaf.MAU_CHINH_NHE, ThemeFlatLaf.MAU_CHINH_VIEN);
            pnlOnDinh.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
            pnlOnDinh.setAlignmentX(LEFT_ALIGNMENT);
            pnlOnDinh.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
            JLabel lblOn = new JLabel("Xưởng đang vận hành ổn định — không có xe trễ hẹn, vật tư thiếu hay ngoại lệ chờ duyệt.");
            lblOn.setFont(ThemeFlatLaf.FONT_CHU_DAM);
            lblOn.setForeground(ThemeFlatLaf.MAU_CHINH);
            pnlOnDinh.add(lblOn, BorderLayout.CENTER);
            pnlDanhSachKhanCap.add(pnlOnDinh);
        }

        pnlDanhSachKhanCap.add(Box.createVerticalGlue());
        pnlDanhSachKhanCap.revalidate();
        pnlDanhSachKhanCap.repaint();
    }

    private TheBoGocPanel taoTheKpi(String tieuDe, JLabel lblSo, JLabel lblPhu,
                                    Color mauNen, Color mauVien, final Runnable khiBam) {
        TheBoGocPanel pnl = new TheBoGocPanel(new BorderLayout(0, 6), 10, mauNen, mauVien);
        pnl.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        pnl.setPreferredSize(new Dimension(0, 108));
        pnl.setMinimumSize(new Dimension(0, 96));
        pnl.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JLabel lblTen = new JLabel(tieuDe);
        lblTen.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblTen.setForeground(ThemeFlatLaf.MAU_CHU_PHU);

        pnl.add(lblTen, BorderLayout.NORTH);
        pnl.add(lblSo, BorderLayout.CENTER);
        pnl.add(lblPhu, BorderLayout.SOUTH);

        pnl.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (khiBam != null) {
                    khiBam.run();
                }
            }
        });
        return pnl;
    }

    private void ganHoverTheKpi(final TheBoGocPanel pnl, final LayMauVien layMauVien) {
        pnl.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                pnl.setMauVienBoGoc(ThemeFlatLaf.MAU_CHINH);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                pnl.setMauVienBoGoc(layMauVien.layMauVienGoc());
            }
        });
    }

    private TheBoGocPanel taoTheKhanCap(String nhanBadge, Color nenBadge, Color chuBadge,
                                        Color nenThe, Color vienThe, String tieuDe, String tieuDeTooltip,
                                        String moTa, String tenNut, Color mauNut, ActionListener suKienNut) {
        TheBoGocPanel pnl = new TheBoGocPanel(new BorderLayout(12, 0), 8, nenThe, vienThe);
        pnl.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        pnl.setAlignmentX(LEFT_ALIGNMENT);
        pnl.setPreferredSize(new Dimension(0, 78));
        pnl.setMinimumSize(new Dimension(0, 76));
        pnl.setMaximumSize(new Dimension(Integer.MAX_VALUE, 82));
        pnl.setToolTipText(tieuDeTooltip + " — " + moTa);

        JPanel pnlNoiDung = new JPanel(new BorderLayout(0, 5));
        pnlNoiDung.setOpaque(false);
        pnlNoiDung.setMinimumSize(new Dimension(0, 0));
        pnlNoiDung.setPreferredSize(new Dimension(0, 52));

        // Dòng trên dùng BorderLayout để nhãn tiêu đề tự co gọn, không đẩy nút bên phải ra ngoài
        JPanel pnlDongTren = new JPanel(new BorderLayout(8, 0));
        pnlDongTren.setOpaque(false);
        pnlDongTren.setMinimumSize(new Dimension(0, 0));

        NhanBoGocLabel lblBadge = new NhanBoGocLabel(nhanBadge, 6, nenBadge, chuBadge, nenBadge, 3, 8);
        lblBadge.setFont(FONT_BADGE_KHAN);

        JLabel lblTieuDeItem = new JLabel(tieuDe);
        lblTieuDeItem.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        lblTieuDeItem.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        lblTieuDeItem.setMinimumSize(new Dimension(0, 0));
        lblTieuDeItem.setToolTipText(tieuDeTooltip);

        pnlDongTren.add(lblBadge, BorderLayout.WEST);
        pnlDongTren.add(lblTieuDeItem, BorderLayout.CENTER);

        JLabel lblMoTaItem = new JLabel(moTa);
        lblMoTaItem.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblMoTaItem.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        lblMoTaItem.setMinimumSize(new Dimension(0, 0));
        lblMoTaItem.setToolTipText(moTa);

        pnlNoiDung.add(pnlDongTren, BorderLayout.NORTH);
        pnlNoiDung.add(lblMoTaItem, BorderLayout.CENTER);

        JButton btn = new JButton(tenNut);
        btn.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        btn.setBackground(mauNut);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.putClientProperty(FlatClientProperties.STYLE, "arc: 8; margin: 7,14,7,14");
        btn.setPreferredSize(new Dimension(128, 34));
        btn.addActionListener(suKienNut);

        JPanel pnlNut = new JPanel(new GridBagLayout());
        pnlNut.setOpaque(false);
        pnlNut.add(btn);

        pnl.add(pnlNoiDung, BorderLayout.CENTER);
        pnl.add(pnlNut, BorderLayout.EAST);
        return pnl;
    }

    private JPanel taoDongPhanBo(String nhan, JLabel lblGiaTri, final Runnable khiBam) {
        final JPanel pnl = new JPanel(new BorderLayout(8, 0));
        pnl.setOpaque(false);
        pnl.setAlignmentX(LEFT_ALIGNMENT);
        pnl.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        pnl.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        pnl.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        pnl.setToolTipText("Bấm để mở chi tiết");

        final JLabel lblTen = new JLabel(nhan);
        lblTen.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        lblTen.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        lblTen.setMinimumSize(new Dimension(0, 0));

        pnl.add(lblTen, BorderLayout.CENTER);
        pnl.add(lblGiaTri, BorderLayout.EAST);

        pnl.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                lblTen.setForeground(ThemeFlatLaf.MAU_CHINH);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                lblTen.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (khiBam != null) {
                    khiBam.run();
                }
            }
        });
        return pnl;
    }

    private JPanel taoDuongKeNgang() {
        JPanel pnl = new JPanel();
        pnl.setBackground(ThemeFlatLaf.MAU_VIEN);
        pnl.setAlignmentX(LEFT_ALIGNMENT);
        pnl.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        pnl.setPreferredSize(new Dimension(100, 1));
        return pnl;
    }

    private TheBoGocPanel taoBannerGoiY() {
        TheBoGocPanel pnl = new TheBoGocPanel(new BorderLayout(8, 0), 8,
                ThemeFlatLaf.MAU_XANH_HUONG_DAN_NEN, ThemeFlatLaf.MAU_XANH_HUONG_DAN_VIEN) {
            private static final long serialVersionUID = 1L;

            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        pnl.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        pnl.setAlignmentX(LEFT_ALIGNMENT);

        JLabel lblIcon = new JLabel(BieuTuongUtil.iconThongTin(16, ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU));
        lblIcon.setVerticalAlignment(SwingConstants.TOP);

        JLabel lbl = new JLabel("<html>Bấm trực tiếp vào thẻ KPI hoặc các nút xử lý bên trái "
                + "để tháo gỡ điểm nghẽn trong xưởng ngay.</html>");
        lbl.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lbl.setForeground(ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU);

        pnl.add(lblIcon, BorderLayout.WEST);
        pnl.add(lbl, BorderLayout.CENTER);
        return pnl;
    }

    private JLabel taoNhanSoKpi(Color mau) {
        JLabel lbl = new JLabel("00");
        lbl.setFont(FONT_SO_KPI);
        lbl.setForeground(mau);
        lbl.setMinimumSize(new Dimension(0, 0));
        return lbl;
    }

    private JLabel taoNhanPhuKpi(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lbl.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        lbl.setMinimumSize(new Dimension(0, 0));
        return lbl;
    }

    private JLabel taoNhanGiaTriPhanBo() {
        JLabel lbl = new JLabel("0", SwingConstants.RIGHT);
        lbl.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        lbl.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        return lbl;
    }

    private String dinhDangHaiChuSo(int so) {
        return so < 10 ? "0" + so : String.valueOf(so);
    }

    private interface LayMauVien {
        Color layMauVienGoc();
    }

    /** Panel khóa chiều rộng theo viewport của JScrollPane để tránh tràn ngang. */
    private static class PanelCuonTheoChieuRong extends JPanel implements Scrollable {
        private static final long serialVersionUID = 1L;

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 64;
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
