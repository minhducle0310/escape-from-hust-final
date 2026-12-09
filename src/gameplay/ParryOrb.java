import java.awt.Graphics2D;

// A pink "=" sphere floating in the air
final class ParryOrb extends Entity {
    private final double baseY;
    private double hidden;

    ParryOrb(double x, double y) {
        super(x, y, 18, 18);
        baseY = y;
        parryable = true;
    }

    @Override
    void update(double dt, World world) {
        super.update(dt, world);
        hidden = Math.max(0, hidden - dt);
        parryable = hidden == 0;
        y = baseY + Math.sin(world.clock() * 2.4 + x) * 6;
    }

    @Override
    void parried(World world) {
        hidden = 1.4;
    }

    @Override
    void render(Graphics2D g, double cameraX, double clock) {
        int cx = (int) Math.round(x - cameraX), cy = (int) Math.round(y);
        if (hidden > 0) {
            // A faint ring shows where it will come back.
            if (hidden < 0.6) {
                int r = (int) (18 * (1 - hidden / 0.6));
                Art.draw(g, "parry-orb-ring-" + r, cx, cy);
            }
            return;
        }
        Art.draw(g, "parry-orb", cx, cy);
        Glyphs.draw(g, Glyphs.EQUALS, cx, cy + 1, 3, 0xFFFFFF, -1);
    }
}
