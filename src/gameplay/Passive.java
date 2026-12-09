// "Nội tại": one passive worn per level
enum Passive {
    NONE("Không mang", "Không có hiệu ứng"),
    MOT_DEM("1 Đêm là đủ", "Trúng đòn: 50% trúng tủ (không mất máu), 25% lệch tủ (-1 tim), 25% ngủ quên (-2 tim)"),
    HOC_BA("Học bá", "Parry được mọi loại đạn, nhưng chỉ còn 2 tim"),
    XTTN("XTTN 1.3", "4 tim, nhưng sát thương giảm 10%"),
    KHOA_HOC("Học hành khoa học", "6 ô năng lượng; chiêu mạnh nhất chỉ tốn 3 ô"),
    HS_NGHEO("Học sinh nghèo vượt khó", "5 tim, sát thương +25%, nhưng chỉ có 1 lần hồi sinh"),
    NAM_DAU("Năm đầu, cứ chơi đi", "+1 lần hồi sinh; lần thua đầu tiên chỉ \"trượt 7 tín\"");

    final String displayName;
    final String description;

    Passive(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    int maxHealth() {
        return switch (this) {
            case HOC_BA -> 2;
            case XTTN -> 4;
            case HS_NGHEO -> 5;
            default -> 3;
        };
    }

    double damageScale() {
        return switch (this) {
            case XTTN -> 0.9;
            case HS_NGHEO -> 1.25;
            default -> 1.0;
        };
    }

    int respawns() {
        return switch (this) {
            case HS_NGHEO -> 1;
            case NAM_DAU -> 4;
            default -> 3;
        };
    }

    int maxCards() {
        return this == KHOA_HOC ? 6 : 5;
    }

    int poweredCost() {
        return this == KHOA_HOC ? 3 : 5;
    }

    String icon() {
        return switch (this) {
            case NONE -> "-";
            case MOT_DEM -> "1Đ";
            case HOC_BA -> "A+";
            case XTTN -> "1.3";
            case KHOA_HOC -> "6";
            case HS_NGHEO -> "5♥";
            case NAM_DAU -> "N1";
        };
    }
}
