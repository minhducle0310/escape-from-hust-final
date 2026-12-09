import java.awt.event.KeyEvent;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

// Keyboard state mapped to game actions
final class Controls {
    enum Action {
        LEFT, RIGHT, UP, DOWN, JUMP, SHOOT, DASH, LOCK, SPECIAL, SWAP, PAUSE, CONFIRM, BACK, AIM_HIGH
    }

    // The game's controls, for on-screen hints that name the bound keys.
    static Controls active;

    private final Map<Action, Integer> bindings = new EnumMap<>(Action.class);
    private final Set<Integer> held = new HashSet<>();
    private final Set<Integer> pressedThisTick = new HashSet<>();
    private final Set<Action> consumed = EnumSet.noneOf(Action.class);

    Controls() {
        bindings.put(Action.LEFT, KeyEvent.VK_LEFT);
        bindings.put(Action.RIGHT, KeyEvent.VK_RIGHT);
        bindings.put(Action.UP, KeyEvent.VK_UP);
        bindings.put(Action.AIM_HIGH, KeyEvent.VK_V);
        bindings.put(Action.DOWN, KeyEvent.VK_DOWN);
        bindings.put(Action.JUMP, KeyEvent.VK_SPACE);
        bindings.put(Action.SHOOT, KeyEvent.VK_Z);
        bindings.put(Action.DASH, KeyEvent.VK_SHIFT);
        bindings.put(Action.LOCK, KeyEvent.VK_C);
        bindings.put(Action.SPECIAL, KeyEvent.VK_X);
        bindings.put(Action.SWAP, KeyEvent.VK_TAB);
        bindings.put(Action.PAUSE, KeyEvent.VK_ESCAPE);
        bindings.put(Action.CONFIRM, KeyEvent.VK_ENTER);
        bindings.put(Action.BACK, KeyEvent.VK_BACK_SPACE);
    }

    void keyPressed(int code) {
        if (held.add(code)) {
            pressedThisTick.add(code);
        }
    }

    void keyReleased(int code) {
        held.remove(code);
    }

    void endTick() {
        pressedThisTick.clear();
        consumed.clear();
    }

    void clear() {
        held.clear();
        pressedThisTick.clear();
    }

    boolean held(Action action) {
        return held.contains(bindings.get(action));
    }

    boolean pressed(Action action) {
        if (consumed.contains(action)) {
            return false;
        }
        return pressedThisTick.contains(bindings.get(action));
    }

    boolean confirm() {
        return pressed(Action.JUMP) || pressed(Action.CONFIRM) || pressedKey(KeyEvent.VK_SPACE);
    }

    int anyPressedKey() {
        return pressedThisTick.isEmpty() ? -1 : pressedThisTick.iterator().next();
    }

    void restoreDefaults() {
        Controls fresh = new Controls();
        bindings.clear();
        bindings.putAll(fresh.bindings);
    }

    java.util.Map<Action, Integer> bindings() {
        return bindings;
    }

    boolean pressedKey(int keyCode) {
        return pressedThisTick.contains(keyCode);
    }

    void consume(Action action) {
        consumed.add(action);
    }

    int horizontal() {
        return (held(Action.RIGHT) ? 1 : 0) - (held(Action.LEFT) ? 1 : 0);
    }

    int vertical() {
        return (held(Action.DOWN) ? 1 : 0) - (held(Action.UP) ? 1 : 0);
    }

    int keyFor(Action action) {
        return bindings.get(action);
    }

    // Name of the key bound to an action right now (the default if no game is running).
    static String key(Action action) {
        return Ui.keyName((active != null ? active : new Controls()).keyFor(action));
    }

    // Replaces {JUMP}, {SHOOT} and the like with the bound key names.
    static String text(String s) {
        for (Action a : Action.values()) s = s.replace("{" + a + "}", key(a));
        return s;
    }

    void rebind(Action action, int keyCode) {
        bindings.put(action, keyCode);
    }
}
