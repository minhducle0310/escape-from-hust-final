// What the hero carries into a level: two weapons (swap with Tab) and one passive
record Loadout(Weapon first, Weapon second, Passive passive) {
    static Loadout starter() {
        return new Loadout(Weapon.PLUS, Weapon.TIMES, Passive.NONE);
    }
}
