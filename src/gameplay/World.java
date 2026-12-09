import java.util.List;

// What entities and shots may see and change in the running level
interface World {
    Hero hero();

    Level level();

    List<Entity> entities();

    void addEntity(Entity entity);

    void addShot(Shot shot);

    void gainCards(double cards);

    void effect(Effect.Kind kind, double x, double y);

    double clock();

    double cameraX();

    void lockCamera(double left);

    void unlockCamera();

    void announce(String text);

    void banner(String text, double seconds);

    boolean easy();

    void bossDefeated();

    void positivePoint(double x);

    void playMusic(Audio.Song song);

    void setDarkness(double amount, double lightX, double lightY);

    void finishLevel();
}
