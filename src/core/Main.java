import java.util.List;
import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        List<String> options = List.of(args);
        System.setProperty("sun.java2d.d3d", "true");
        SwingUtilities.invokeLater(() -> {
            GameAssets assets = new GameAssets();
            GamePanel panel = new GamePanel();
            Save save = Save.load();
            App app = new App(assets, panel, save, new Audio());
            GameWindow window = new GameWindow(panel);
            app.window = window;

            // Developer shortcuts: --level1, --boss, --easy, --windowed.
            if (options.contains("--easy")) save.easy = true;
            boolean toBoss = options.contains("--boss");
            if (options.contains("--level1") || toBoss) {
                app.startLevel1();
                if (toBoss && panel.screen() instanceof LevelScreen level) level.teleport(Level1.ARENA_LEFT - 100);
            } else {
                app.showTitle();
            }
            boolean fullScreen = !options.contains("--windowed") && save.fullScreen;
            window.showGame(fullScreen);
        });
    }
}
