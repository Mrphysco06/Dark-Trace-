package ui;

import javax.swing.ImageIcon;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.GridBagLayout;
import java.awt.Graphics;
import java.awt.Image;
import java.net.URL;

public class BackgroundPanel extends JPanel {

    private final Image backgroundImage;

    public BackgroundPanel(String path) {
        URL url = getClass().getResource(path);
        backgroundImage = (url == null) ? null : new ImageIcon(url).getImage();

        setBackground(new Color(18, 18, 18));   // fallback if the image is missing
        setLayout(new GridBagLayout());
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        if (backgroundImage != null)
            g.drawImage(backgroundImage, 0, 0, getWidth(), getHeight(), this);
    }
}
