import controller.EncryptionController;

import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                new EncryptionController();
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }
}