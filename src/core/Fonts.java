import java.awt.Font;
import java.awt.Graphics2D;

// Shared pixel fonts for in-world text (enemy numerals, signs)
final class Fonts {
    static Font f12 = new Font(Font.MONOSPACED, Font.BOLD, 12);
    static Font f24 = new Font(Font.MONOSPACED, Font.BOLD, 24);
    static Font f36 = new Font(Font.MONOSPACED, Font.BOLD, 36);

    private Fonts() {}

    static void init(GameAssets assets) {
        f12 = assets.pixelFont.deriveFont(12f);
        f24 = assets.pixelFont.deriveFont(24f);
        f36 = assets.pixelFont.deriveFont(36f);
    }

    static void outlined(Graphics2D g, String text, Font font, double cx, double cy, int fill, int outline) {
        LevelText.outlined(g, text, font, cx, cy, fill, outline);
    }
}
