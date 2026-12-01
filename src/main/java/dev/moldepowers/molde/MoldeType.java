package dev.moldepowers.molde;

import org.bukkit.Material;

/**
 * Os quatro moldes suportados, identificados pelos Material IDs oficiais do Minecraft.
 * Nivel padrao em numero normal (II = 2, III = 3...).
 */
public enum MoldeType {

    SENTRY("sentry", Material.SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE, "strength", 2),
    VEX("vex", Material.VEX_ARMOR_TRIM_SMITHING_TEMPLATE, "speed", 3),
    RIB("rib", Material.RIB_ARMOR_TRIM_SMITHING_TEMPLATE, "fire_resistance", 2),
    SILENCE("silence", Material.SILENCE_ARMOR_TRIM_SMITHING_TEMPLATE, "resistance", 1);

    private final String configKey;
    private final Material material;
    private final String defaultEffect;
    private final int defaultLevel;

    MoldeType(String configKey, Material material, String defaultEffect, int defaultLevel) {
        this.configKey = configKey;
        this.material = material;
        this.defaultEffect = defaultEffect;
        this.defaultLevel = defaultLevel;
    }

    public String configKey() {
        return configKey;
    }

    public Material material() {
        return material;
    }

    public String defaultEffect() {
        return defaultEffect;
    }

    public int defaultLevel() {
        return defaultLevel;
    }
}
