// The maths weapons
enum Weapon {
    PLUS("Phép cộng", "Đạn thẳng", "Cộng khổng lồ", Glyphs.PLUS, 0xFFF4C8, 0xE8A21C, 0.11),
    TIMES("Phép nhân", "Đạn tỏa ba hướng", "Bom nhân ba", Glyphs.TIMES, 0xFFD6A8, 0xE0532A, 0.14),
    INTEGRAL("Tích phân", "Đạn tự tìm mục tiêu", "Miền tích phân", Glyphs.INTEGRAL, 0xC9F4FF, 0x2C9AC4, 0.10),
    PI("Số Pi", "Đạn xuyên và quay về", "Vòng tròn π", Glyphs.PI, 0xF1D6FF, 0x8E4FC8, 0.30);

    final String displayName;
    final String shotDescription;
    final String specialName;
    final String[] glyph;
    final int core;
    final int glow;
    final double interval;

    Weapon(String displayName, String shotDescription, String specialName, String[] glyph, int core, int glow, double interval) {
        this.displayName = displayName;
        this.shotDescription = shotDescription;
        this.specialName = specialName;
        this.glyph = glyph;
        this.core = core;
        this.glow = glow;
        this.interval = interval;
    }
}
