package dev.moldepowers.molde;

import org.bukkit.potion.PotionEffectType;

/**
 * Configuracao ja validada de um molde. {@code amplifier} e o nivel - 1 (formato da API).
 */
public record MoldeSettings(MoldeType type, boolean enabled, PotionEffectType effect, int amplifier) {
}
