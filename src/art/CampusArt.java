import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

// HUST campus backgrounds: six parallax layers per level
final class CampusArt {
    static final int PX = 2;                       // logical units per art pixel
    static final int H = Screen.HEIGHT / PX;       // 270 art pixels tall

    static final double CLOUD_FACTOR = 0.08;
    static final double FAR_FACTOR = 0.22;
    static final double MID_FACTOR = 0.5;
    static final double FOREGROUND_FACTOR = 1.3;

    // The finished layers
    record Layers(BufferedImage sky, BufferedImage clouds, BufferedImage far, BufferedImage mid,
                  BufferedImage near, BufferedImage foreground) {}

    static final int HUST_RED = 0xCD1628, HUST_YELLOW = 0xF3C309;

    static Layers layers(Level.Theme theme) {
        String dir = switch (theme) {
            case CAMPUS -> "bg/nhap-mon-lap-trinh/";
            case LECTURE_HALL -> "bg/huong-dan/";
            case GOAT_OFFICE -> "bg/phong-thay-goat/";
        };
        return new Layers(gpu(Art.get(dir + "sky")), gpu(Art.get(dir + "clouds")), gpu(Art.get(dir + "far")),
            gpu(Art.get(dir + "mid")), gpu(Art.get(dir + "near")), gpu(Art.get(dir + "foreground")));
    }

    private static BufferedImage gpu(BufferedImage source) {
        if (java.awt.GraphicsEnvironment.isHeadless()) return source;
        BufferedImage copy = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice()
            .getDefaultConfiguration().createCompatibleImage(source.getWidth(), source.getHeight(),
                java.awt.Transparency.TRANSLUCENT);
        Graphics2D g = copy.createGraphics();
        g.setComposite(java.awt.AlphaComposite.Src);
        g.drawImage(source, 0, 0, null);
        g.dispose();
        return copy;
    }
}
