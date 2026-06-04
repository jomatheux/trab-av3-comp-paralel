package wordcounter;

import wordcounter.gui.MainFrame;
import javax.swing.*;
import java.io.File;
import java.nio.file.*;

public class Main {

    public static void main(String[] args) {
        String samplesDir = resolveSamplesDir();

        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        SwingUtilities.invokeLater(() -> new MainFrame(samplesDir));
    }

    private static String resolveSamplesDir() {
        Path rel = Paths.get("samples");
        if (Files.isDirectory(rel)) return rel.toAbsolutePath().toString();

        try {
            String jarPath = Main.class.getProtectionDomain().getCodeSource().getLocation().toURI().getPath();
            Path parent = Paths.get(jarPath).getParent();
            if (parent != null) {
                Path sibling = parent.resolve("samples");
                if (Files.isDirectory(sibling)) return sibling.toString();
                Path two = parent.getParent();
                if (two != null) {
                    Path up = two.resolve("samples");
                    if (Files.isDirectory(up)) return up.toString();
                }
            }
        } catch (Exception ignored) {}

        return System.getProperty("user.home");
    }
}
