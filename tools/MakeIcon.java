import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import javax.imageio.ImageIO;

// Builds the Windows icon (.ico with PNG images inside) for the packaged game: the hero's head from the sprite sheet on a HUST-red rounded square
public class MakeIcon {
    public static void main(String[] args) throws Exception {
        BufferedImage sheet = ImageIO.read(new File("assets/hero/hust-p1.png"));
        BufferedImage cell = sheet.getSubimage(4 * 64, 1 * 128, 64, 128);
        int[] sizes = {256, 64, 48, 32, 16};
        ByteArrayOutputStream[] pngs = new ByteArrayOutputStream[sizes.length];
        for (int i = 0; i < sizes.length; i++) {
            int s = sizes[i];
            BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(0x14161C));
            g.fillRoundRect(0, 0, s, s, s / 4, s / 4);
            g.setColor(new Color(0xCD1628));
            int b = Math.max(1, s / 32);
            g.fillRoundRect(b, b, s - 2 * b, s - 2 * b, s / 4, s / 4);
            g.setColor(new Color(0xF3C309));
            g.fillRect(b, s - s / 6, s - 2 * b, s / 16);
            // The hero's head and shoulders, pixel-perfect.
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            BufferedImage head = cell.getSubimage(8, 40, 48, 48);
            g.drawImage(head, s / 16, s / 16, s - s / 8, s - s / 8, null);
            g.dispose();
            pngs[i] = new ByteArrayOutputStream();
            ImageIO.write(img, "png", pngs[i]);
        }
        try (DataOutputStream out = new DataOutputStream(new FileOutputStream(args[0]))) {
            out.write(le16(0)); out.write(le16(1)); out.write(le16(sizes.length));
            int offset = 6 + 16 * sizes.length;
            for (int i = 0; i < sizes.length; i++) {
                int s = sizes[i];
                out.write(s >= 256 ? 0 : s); out.write(s >= 256 ? 0 : s); out.write(0); out.write(0);
                out.write(le16(1)); out.write(le16(32));
                out.write(le32(pngs[i].size())); out.write(le32(offset));
                offset += pngs[i].size();
            }
            for (ByteArrayOutputStream p : pngs) out.write(p.toByteArray());
        }
    }

    private static byte[] le16(int v) { return new byte[]{(byte) v, (byte) (v >> 8)}; }

    private static byte[] le32(int v) { return new byte[]{(byte) v, (byte) (v >> 8), (byte) (v >> 16), (byte) (v >> 24)}; }
}
