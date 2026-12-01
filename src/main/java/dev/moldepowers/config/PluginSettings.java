package dev.moldepowers.config;

import dev.moldepowers.molde.MoldeSettings;
import dev.moldepowers.molde.MoldeType;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/** Leitura e validacao do config.yml. Imutavel depois de carregado. */
public final class PluginSettings {

    private final int updateIntervalTicks;
    private final int effectDurationTicks;
    private final boolean showParticles;
    private final boolean showIcon;
    private final Map<Material, MoldeSettings> molds;

    private PluginSettings(int interval, int duration, boolean particles, boolean icon,
                           Map<Material, MoldeSettings> molds) {
        this.updateIntervalTicks = interval;
        this.effectDurationTicks = duration;
        this.showParticles = particles;
        this.showIcon = icon;
        this.molds = molds;
    }

    public static PluginSettings load(JavaPlugin plugin) {
        FileConfiguration cfg = plugin.getConfig();

        int interval = Math.max(1, cfg.getInt("update-interval-ticks", 10));
        // Duracao minima: precisa sobreviver com folga entre duas verificacoes.
        int duration = Math.max(interval * 3 + 20, cfg.getInt("effect-duration-ticks", 240));
        boolean particles = cfg.getBoolean("show-particles", false);
        boolean icon = cfg.getBoolean("show-icon", true);

        Map<Material, MoldeSettings> molds = new EnumMap<>(Material.class);
        ConfigurationSection section = cfg.getConfigurationSection("molds");

        for (MoldeType type : MoldeType.values()) {
            ConfigurationSection s = section == null ? null : section.getConfigurationSection(type.configKey());

            boolean enabled = s == null || s.getBoolean("enabled", true);
            String effectName = s == null ? type.defaultEffect() : s.getString("effect", type.defaultEffect());
            int level = s == null ? type.defaultLevel() : s.getInt("level", type.defaultLevel());
            level = Math.min(Math.max(level, 1), 255);

            PotionEffectType effect = resolveEffect(effectName);
            if (effect == null) {
                plugin.getLogger().warning("Efeito invalido '" + effectName + "' no molde '"
                        + type.configKey() + "'. Usando o padrao: " + type.defaultEffect() + ".");
                effect = resolveEffect(type.defaultEffect());
            }
            if (effect == null) {
                plugin.getLogger().severe("Nao foi possivel resolver o efeito padrao do molde '"
                        + type.configKey() + "'. Molde desativado.");
                continue;
            }

            molds.put(type.material(), new MoldeSettings(type, enabled, effect, level - 1));
        }

        return new PluginSettings(interval, duration, particles, icon, molds);
    }

    private static @Nullable PotionEffectType resolveEffect(@Nullable String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String name = raw.trim().toLowerCase(Locale.ROOT);
        NamespacedKey key = name.contains(":") ? NamespacedKey.fromString(name) : NamespacedKey.minecraft(name);
        return key == null ? null : Registry.EFFECT.get(key);
    }

    /** Retorna a configuracao do molde para este material, ou null se nao for um molde. */
    public @Nullable MoldeSettings find(Material material) {
        return molds.get(material);
    }

    public int updateIntervalTicks() {
        return updateIntervalTicks;
    }

    public int effectDurationTicks() {
        return effectDurationTicks;
    }

    /** Quando restar menos que isso, o efeito e renovado. */
    public int refreshThresholdTicks() {
        return updateIntervalTicks * 2;
    }

    public boolean showParticles() {
        return showParticles;
    }

    public boolean showIcon() {
        return showIcon;
    }
}
