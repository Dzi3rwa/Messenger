import gui.LoginFrame;

import javax.swing.*;
import java.io.File;

public class Main {
    public static void main(String[] args) {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception e) {
            System.out.println("Nie udało się ustawić Look & Feel");
        }

        SwingUtilities.invokeLater(LoginFrame::new);
        cleanupOldOnlineFiles();

        new gui.LoginFrame();
    }

    private static void cleanupOldOnlineFiles() {
        File onlineDir = new File("Messenger/data/online");
        if (onlineDir.exists()) {
            File[] files = onlineDir.listFiles();
            if (files != null) {
                long currentTime = System.currentTimeMillis();
                for (File file : files) {

                    if (currentTime - file.lastModified() > 300000) {
                        file.delete();
                    }
                }
            }
        }
    }
}