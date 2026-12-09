import java.awt.Graphics2D;

// Anything in a level besides the hero
abstract class Entity {
    double x;
    double y;
    double halfWidth;
    double halfHeight;
    boolean dead;
    boolean shootable;
    boolean specialOnly;
    boolean harmful;
    boolean parryable;
    boolean solid;
    boolean erasable;
    double health;
    // Difficulty scales boss update speed and damage to boss parts.
    boolean boss, bossPart;
    private double flash;

    Entity(double x, double y, double halfWidth, double halfHeight) {
        this.x = x;
        this.y = y;
        this.halfWidth = halfWidth;
        this.halfHeight = halfHeight;
    }

    void update(double dt, World world) {
        flash = Math.max(0, flash - dt);
    }

    abstract void render(Graphics2D g, double cameraX, double clock);

    void damage(double amount, World world) {
        health -= amount;
        flash = 0.06;
        if (health <= 0 && !dead) {
            dead = true;
            destroyed(world);
        }
    }

    void destroyed(World world) {
        world.effect(Effect.Kind.SHATTER, x, y);
    }

    void parried(World world) {
        dead = true;
    }

    void removed(World world) {}

    boolean flashing() {
        return flash > 0;
    }

    boolean overlaps(double cx, double cy, double hw, double hh) {
        return Math.abs(cx - x) < hw + halfWidth && Math.abs(cy - y) < hh + halfHeight;
    }

    boolean overlapsCircle(double cx, double cy, double r) {
        double nx = Math.max(x - halfWidth, Math.min(cx, x + halfWidth));
        double ny = Math.max(y - halfHeight, Math.min(cy, y + halfHeight));
        return (cx - nx) * (cx - nx) + (cy - ny) * (cy - ny) <= r * r;
    }
}
