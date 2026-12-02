package entity;

// Xe được tiếp nhận vào gara.
public class Xe {
    private final String maXe;
    private final String bienSo;
    private final String hangXe;
    private final String model;

    public Xe(String maXe, String bienSo, String hangXe, String model) {
        this.maXe = maXe;
        this.bienSo = bienSo;
        this.hangXe = hangXe;
        this.model = model;
    }

    public String getMaXe() {
        return maXe;
    }
    public String getBienSo() {
        return bienSo;
    }

    // Ghép hãng và mẫu xe để trình bày trên một dòng.
    public String ghepTenXe() {
        return hangXe + " " + model;
    }
}
