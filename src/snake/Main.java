package snake;

import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import snake.render.GamePanel;
import snake.resources.Assets;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Snake");
            GamePanel panel = new GamePanel();
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosing(WindowEvent e) { panel.saveAll(); }
            });
            setIcon(frame);
            frame.add(panel);
            frame.pack();
            frame.setResizable(false);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
            panel.requestFocusInWindow();
        });
    }

    private static void setIcon(JFrame frame) {
        try {
            BufferedImage icon = Assets.read("icon.png");
            if (icon != null) frame.setIconImage(icon);
        } catch (IOException e) {
            System.err.println("Could not load icon.png (" + e.getMessage() + "), using the default icon.");
        }
    }
}
