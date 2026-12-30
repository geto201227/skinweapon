package dev.skinweapon;

public enum WeaponBase {
    SWORD("Меч"), AXE("Топор"), CROSSBOW("Арбалет"), CUSTOM("Своё");

    public final String title;

    WeaponBase(String title) { this.title = title; }
}
