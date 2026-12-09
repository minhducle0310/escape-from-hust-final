import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

// Composites the baked shade and cutouts at the current hero and light positions.
final class LevelLighting {
    private static final int CELL = 2;
    private BufferedImage overlay;

    void draw(Graphics2D g, double amount, double heroX, double heroY, double lightX, double lightY) {
        if (amount <= 0) return;
        if (overlay == null) {
            overlay = new BufferedImage(Screen.WIDTH / CELL, Screen.HEIGHT / CELL, BufferedImage.TYPE_INT_ARGB);
        }
        Graphics2D mask = overlay.createGraphics();
        try {
            mask.setComposite(AlphaComposite.Src);
            mask.drawImage(Art.get("level-light/shade"), 0, 0, overlay.getWidth(), overlay.getHeight(), null);
            mask.setComposite(AlphaComposite.DstOut);
            cutout(mask, 100, heroX, heroY);
            cutout(mask, 50, lightX, lightY);
        } finally {
            mask.dispose();
        }

        var previous = g.getComposite();
        if (amount < 0.85) g.setComposite(AlphaComposite.SrcOver.derive((float) (amount / 0.85)));
        g.drawImage(overlay, 0, 0, Screen.WIDTH, Screen.HEIGHT, null);
        g.setComposite(previous);
    }

    private void cutout(Graphics2D g, int radius, double x, double y) {
        // Keep the four-cell dither grid aligned to the screen as either light moves.
        int cx = (int) Math.round((x - 0.5 * CELL) / CELL);
        int cy = (int) Math.round((y - 0.5 * CELL) / CELL);
        Art.draw(g, "level-light/hole-" + radius + "-" + (cx & 3) + "-" + (cy & 3), cx, cy);
    }
}
