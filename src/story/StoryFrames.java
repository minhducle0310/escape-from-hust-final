import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;

// A clip stores its first frame and opaque PNG patches for the parts that change.
final class StoryFrames {
    static final int FPS = 15;

    private record Patch(byte[] png, int x, int y) {}
    private static final Patch BASE = new Patch(new byte[0], 0, 0);

    private final BufferedImage base;
    private final Patch[] frames;
    private final int loopStart;
    private Patch current;
    private BufferedImage composed;

    StoryFrames(String name) {
        String file = "art/story/" + name + ".zip";
        try (var zip = new ZipInputStream(GameAssets.open(file))) {
            ZipEntry header = zip.getNextEntry();
            if (header == null || !header.getName().equals("clip.txt")) throw new IOException("Missing clip header");
            String[] spec = new String(zip.readAllBytes(), StandardCharsets.UTF_8).trim().split(" ");
            frames = new Patch[Integer.parseInt(spec[0])];
            loopStart = Integer.parseInt(spec[1]);
            if (loopStart < 0 || loopStart >= frames.length) throw new IOException("Invalid loop start");

            BufferedImage first = null;
            for (ZipEntry entry; (entry = zip.getNextEntry()) != null; ) {
                String[] fields = entry.getName().split("[-.]");
                int index = Integer.parseInt(fields[0]);
                byte[] data = zip.readAllBytes();
                if (index == 0) first = decode(data);
                else frames[index] = data.length == 0 ? BASE
                    : new Patch(data, Integer.parseInt(fields[1]), Integer.parseInt(fields[2]));
            }
            if (first == null) throw new IOException("Missing first frame");
            base = first;
            frames[0] = BASE;
            for (int i = 1; i < frames.length; i++) {
                if (frames[i] == null) frames[i] = frames[i - 1];
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not load " + file, e);
        }
    }

    void draw(Graphics2D g, double seconds, int x, int y, int scale) {
        long index = Math.max(0, (long) Math.floor(seconds * FPS + 1e-8));
        if (index >= frames.length) index = loopStart + (index - loopStart) % (frames.length - loopStart);
        Patch patch = frames[(int) index];
        if (current != patch) {
            if (patch != BASE) {
                if (composed == null) composed = new BufferedImage(base.getWidth(), base.getHeight(), BufferedImage.TYPE_INT_RGB);
                try {
                    BufferedImage overlay = decode(patch.png());
                    Graphics2D frame = composed.createGraphics();
                    frame.drawImage(base, 0, 0, null);
                    frame.drawImage(overlay, patch.x(), patch.y(), null);
                    frame.dispose();
                } catch (IOException e) {
                    throw new UncheckedIOException("Could not decode story frame " + index, e);
                }
            }
            current = patch;
        }
        BufferedImage image = patch == BASE ? base : composed;
        g.drawImage(image, x, y, image.getWidth() * scale, image.getHeight() * scale, null);
    }

    private static BufferedImage decode(byte[] data) throws IOException {
        try (var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(data))) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw new IOException("Invalid PNG frame");
            var reader = readers.next();
            try {
                reader.setInput(input, true, true);
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        }
    }
}
