import java.text.ParseException;
import java.util.Locale;
import javax.swing.JFormattedTextField;
import javax.swing.JSpinner;
import javax.swing.SwingUtilities;
import ui.component.SoNguyenSpinner;

/** Strict integer input regression tests; no DB, printer or third-party test framework. */
public final class InvoicePrintOptionsSmoke {
    private static int assertions;

    public static void main(String[] args) {
        int exit = 0;
        Locale original = Locale.getDefault();
        try {
            for (Locale locale : new Locale[] {Locale.US, Locale.forLanguageTag("vi-VN")}) {
                Locale.setDefault(locale);
                SwingUtilities.invokeAndWait(() -> {
                    verify(locale, 1, 99, 1);
                    verify(locale, 5, 30, 10);
                });
            }
            System.out.println("PASS InvoicePrintOptionsSmoke: " + assertions + " assertions; Java "
                    + System.getProperty("java.version"));
        } catch (Throwable failure) {
            failure.printStackTrace();
            exit = 1;
        } finally {
            Locale.setDefault(original);
        }
        System.exit(exit);
    }

    private static void verify(Locale locale, int min, int max, int initial) {
        SoNguyenSpinner spinner = new SoNguyenSpinner(initial, min, max);
        JFormattedTextField text = ((JSpinner.DefaultEditor) spinner.getEditor()).getTextField();
        String context = locale + " [" + min + "," + max + "] ";
        check(text.getHorizontalAlignment() == JFormattedTextField.LEFT,
                context + "print option numbers must be left aligned");
        check(text.getFocusLostBehavior() == JFormattedTextField.PERSIST,
                context + "focus loss must preserve invalid input");
        for (int valid : new int[] {min, initial, max}) {
            text.setText(Integer.toString(valid));
            try {
                check(spinner.docGiaTriNhap() == valid, context + "valid integer " + valid);
                spinner.commitEdit();
                check(((Number) spinner.getValue()).intValue() == valid, context + "commit " + valid);
            } catch (ParseException ex) {
                throw new AssertionError(context + "rejected valid input", ex);
            }
        }
        for (String invalid : new String[] {"1.5", "1,5", "2abc", "10mm", "", " ", " 10", "10 ",
                "-1", "+10", "1e1", "1,000", "1.000", "NaN", "2147483648", "99999999999999999999",
                Integer.toString(min - 1), Integer.toString(max + 1)}) {
            Object oldValue = spinner.getValue();
            text.setText(invalid);
            try {
                spinner.docGiaTriNhap();
                throw new AssertionError(context + "accepted invalid input: '" + invalid + "'");
            } catch (ParseException expected) {
                check(expected.getMessage() != null && !expected.getMessage().isBlank(),
                        context + "invalid input has explanatory message");
            }
            check(invalid.equals(text.getText()), context + "read retains '" + invalid + "'");
            try {
                spinner.commitEdit();
                throw new AssertionError(context + "committed invalid input: '" + invalid + "'");
            } catch (ParseException expected) {
                check(invalid.equals(text.getText()), context + "failed commit retains '" + invalid + "'");
            }
            check(oldValue.equals(spinner.getValue()), context + "invalid input cannot mutate model");
        }
        text.setText(Integer.toString(min));
        try {
            spinner.commitEdit();
            check(spinner.docGiaTriNhap() == min, context + "correction recovers after invalid input");
        } catch (ParseException ex) {
            throw new AssertionError(context + "correction failed", ex);
        }
        System.out.println("PASS strict spinner " + context);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        assertions++;
    }
}