import java.awt.Graphics2D;

// One full-screen state of the game: a menu, a level or a story scene
interface Screen {
    int WIDTH = 960;
    int HEIGHT = 540;

    void update(double seconds, Controls controls);

    void render(Graphics2D canvas);
}
