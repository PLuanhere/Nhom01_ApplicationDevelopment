package utils;

import java.awt.print.PageFormat;
import java.awt.print.Printable;

/** Hợp đồng bản in cho khung preview chung; từng chứng từ tự giữ layout riêng. */
public interface BanInChungTu extends Printable {
    int demSoTrang(PageFormat giay);

    /** Renderer Swing cần chuẩn bị ngoài EDT, renderer vector có thể xem trực tiếp. */
    default boolean canChuanBiNen() { return false; }

    /** Bản vẽ preview đã sẵn sàng, không dựng lại nội dung trong paintComponent. */
    default Printable layBanXemTruoc(PageFormat giay) { return this; }

}