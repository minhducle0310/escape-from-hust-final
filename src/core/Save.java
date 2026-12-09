import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// The single save slot and the settings
final class Save {
    static final Path FILE = System.getProperty("jpackage.app-path") == null ? Path.of("save.json")
        : Path.of(System.getenv().getOrDefault("APPDATA", System.getProperty("user.home")), "EscapeFromHUST", "save.json");

    // Progress.
    boolean tutorialDone;
    final Set<Integer> levelsCleared = new TreeSet<>();
    final Map<Integer, Double> bestGrade = new LinkedHashMap<>();
    final Set<Integer> clearedNormal = new TreeSet<>();
    final Set<Integer> clearedPerfect = new TreeSet<>();
    boolean graduated;
    final Map<Integer, Set<Integer>> coinsTaken = new LinkedHashMap<>();
    Loadout loadout = Loadout.starter();
    boolean easy;

    // Settings.
    int musicVolume = 7;
    int sfxVolume = 8;
    boolean fullScreen = true;
    boolean paperFilter = true;
    final Map<Controls.Action, Integer> keys = new LinkedHashMap<>();
    boolean devMode;

    boolean unlocked(Passive p) {
        if (devMode) return true;
        return switch (p) {
            case HOC_BA -> clearedNormal.contains(App.LEVEL_1);
            default -> true;
        };
    }

    String difficultyName() {
        return difficultyName(easy);
    }

    static String difficultyName(boolean easy) {
        return easy ? "Thường" : "Khó";
    }

    List<Passive> availablePassives() {
        List<Passive> out = new ArrayList<>();
        for (Passive p : Passive.values()) if (unlocked(p)) out.add(p);
        return out;
    }

    Set<Integer> coinsTaken(int level) {
        return coinsTaken.computeIfAbsent(level, k -> new TreeSet<>());
    }

    static Save load() {
        Save s = new Save();
        try {
            if (!Files.exists(FILE)) return s;
            Map<String, String> m = parse(Files.readString(FILE, StandardCharsets.UTF_8));
            s.tutorialDone = bool(m, "tutorialDone");
            for (String v : list(m, "levelsCleared")) s.levelsCleared.add(Integer.parseInt(v));
            for (String v : list(m, "bestGrade")) {
                String[] kv = v.split(":");
                s.bestGrade.put(Integer.parseInt(kv[0]), Double.parseDouble(kv[1]));
            }
            for (String v : list(m, "coinsTaken")) {
                String[] kv = v.split(":");
                s.coinsTaken(Integer.parseInt(kv[0])).add(Integer.parseInt(kv[1]));
            }
            for (String v : list(m, "clearedNormal")) s.clearedNormal.add(Integer.parseInt(v));
            for (String v : list(m, "clearedPerfect")) s.clearedPerfect.add(Integer.parseInt(v));
            s.graduated = bool(m, "graduated");
            List<String> equipment = list(m, "loadout");
            if (equipment.size() == 3) s.loadout = readLoadout(equipment);
            s.easy = bool(m, "easy");
            s.devMode = bool(m, "devMode");
            s.musicVolume = integer(m, "musicVolume", 7);
            s.sfxVolume = integer(m, "sfxVolume", 8);
            s.fullScreen = !m.containsKey("fullScreen") || bool(m, "fullScreen");
            s.paperFilter = !m.containsKey("paperFilter") || bool(m, "paperFilter");
            for (String v : list(m, "keys")) {
                String[] kv = v.split(":");
                s.keys.put(Controls.Action.valueOf(kv[0]), Integer.parseInt(kv[1]));
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("Could not read save.json (" + e.getMessage() + "), starting fresh");
            return new Save();
        }
        return s;
    }

    void write() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("tutorialDone", tutorialDone);
        m.put("levelsCleared", new ArrayList<>(levelsCleared));
        List<String> grades = new ArrayList<>();
        bestGrade.forEach((k, v) -> grades.add(k + ":" + v));
        m.put("bestGrade", grades);
        List<String> coins = new ArrayList<>();
        coinsTaken.forEach((k, set) -> set.forEach(i -> coins.add(k + ":" + i)));
        m.put("coinsTaken", coins);
        m.put("clearedNormal", new ArrayList<>(clearedNormal));
        m.put("clearedPerfect", new ArrayList<>(clearedPerfect));
        m.put("graduated", graduated);
        m.put("loadout", List.of(loadout.first(), loadout.second(), loadout.passive()));
        m.put("easy", easy);
        m.put("devMode", devMode);
        m.put("musicVolume", musicVolume);
        m.put("sfxVolume", sfxVolume);
        m.put("fullScreen", fullScreen);
        m.put("paperFilter", paperFilter);
        List<String> k = new ArrayList<>();
        keys.forEach((a, code) -> k.add(a + ":" + code));
        m.put("keys", k);
        StringBuilder sb = new StringBuilder("{\n");
        int i = 0;
        for (Map.Entry<String, Object> e : m.entrySet()) {
            sb.append("  \"").append(e.getKey()).append("\": ").append(json(e.getValue()));
            sb.append(++i < m.size() ? ",\n" : "\n");
        }
        sb.append("}\n");
        try {
            if (FILE.getParent() != null) Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("Could not write save.json: " + e.getMessage());
        }
    }

    private static String json(Object v) {
        if (v instanceof List<?> list) {
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < list.size(); i++) {
                if (i > 0) sb.append(", ");
                sb.append('"').append(list.get(i)).append('"');
            }
            return sb.append(']').toString();
        }
        if (v instanceof String s) return '"' + s + '"';
        return String.valueOf(v);
    }

    private static final Pattern ENTRY = Pattern.compile("\"(\\w+)\"\\s*:\\s*(\\[[^\\]]*\\]|\"[^\"]*\"|[^,}\\s]+)");

    private static Map<String, String> parse(String text) {
        Map<String, String> m = new LinkedHashMap<>();
        Matcher matcher = ENTRY.matcher(text);
        while (matcher.find()) m.put(matcher.group(1), matcher.group(2));
        return m;
    }

    private static Loadout readLoadout(List<String> equipment) {
        Weapon first = savedWeapon(equipment.get(0));
        Weapon second = savedWeapon(equipment.get(1));
        // A removed weapon falls back to a starter weapon, keeping the other slot if possible.
        if (first == null) first = second == Weapon.PLUS ? Weapon.TIMES : Weapon.PLUS;
        if (second == null || second == first) second = first == Weapon.TIMES ? Weapon.PLUS : Weapon.TIMES;
        Passive passive = passive(equipment.get(2));
        return new Loadout(first, second, passive == null ? Passive.NONE : passive);
    }

    private static Weapon savedWeapon(String name) {
        try {
            return Weapon.valueOf(name);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static Passive passive(String name) {
        try {
            return Passive.valueOf(name);
        } catch (IllegalArgumentException e) {
            return null;              // an old charm from before passives
        }
    }

    private static boolean bool(Map<String, String> m, String key) {
        return "true".equals(m.get(key));
    }

    private static int integer(Map<String, String> m, String key, int fallback) {
        try {
            return Integer.parseInt(m.get(key));
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private static List<String> list(Map<String, String> m, String key) {
        List<String> out = new ArrayList<>();
        String v = m.get(key);
        if (v == null || !v.startsWith("[")) return out;
        Matcher q = Pattern.compile("\"([^\"]*)\"").matcher(v);
        while (q.find()) out.add(q.group(1));
        return out;
    }
}
