package ui.component;

import java.text.ParseException;
import javax.swing.JFormattedTextField;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.text.DefaultFormatterFactory;

/** Ô số nguyên không parse lỏng theo locale; giữ nguyên nội dung sai để người dùng sửa. */
public class SoNguyenSpinner extends JSpinner {
    private static final long serialVersionUID = 1L;

    public SoNguyenSpinner(int giaTri, int nhoNhat, int lonNhat) {
        super(new SpinnerNumberModel(giaTri, nhoNhat, lonNhat, 1));
        JFormattedTextField txt = ((DefaultEditor) getEditor()).getTextField();
        txt.setHorizontalAlignment(JFormattedTextField.LEFT);
        txt.setFocusLostBehavior(JFormattedTextField.PERSIST);
        txt.setFormatterFactory(new DefaultFormatterFactory(new JFormattedTextField.AbstractFormatter() {
            private static final long serialVersionUID = 1L;
            @Override
            public Object stringToValue(String chuoi) throws ParseException {
                if (chuoi == null || !chuoi.matches("[0-9]{1,9}")) {
                    throw new ParseException("Chỉ nhập số nguyên từ " + nhoNhat + " đến " + lonNhat + ".", 0);
                }
                int so = Integer.parseInt(chuoi);
                if (so < nhoNhat || so > lonNhat) {
                    throw new ParseException("Giá trị phải từ " + nhoNhat + " đến " + lonNhat + ".", 0);
                }
                return so;
            }
            @Override
            public String valueToString(Object value) {
                return value == null ? "" : value.toString();
            }
        }));
        txt.setValue(giaTri);
    }

    public int docGiaTriNhap() throws ParseException {
        JFormattedTextField txt = ((DefaultEditor) getEditor()).getTextField();
        return ((Number) txt.getFormatter().stringToValue(txt.getText())).intValue();
    }
}