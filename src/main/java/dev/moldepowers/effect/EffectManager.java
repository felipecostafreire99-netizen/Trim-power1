package dev.moldepowers.effect;

import dev.moldepowers.config.PluginSettings;
import dev.moldepowers.molde.MoldeSettings;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Aplica e remove os efeitos dos moldes de forma segura.
 *
 * <p>Regras para nao interferir em outros plugins/pocoes:
 * <ul>
 *   <li>O plugin guarda quais efeitos ele mesmo aplicou em cada jogador.</li>
 *   <li>Um efeito e considerado "nosso" apenas se esta registrado, tem o mesmo nivel e
 *       duracao menor ou igual a configurada. Do contrario e tratado como externo.</li>
 *   <li>Efeitos externos nunca sao sobrescritos nem removidos.</li>
 * </ul>
 * Tudo roda na thread principal.
 */
public final class EffectManager {

    private final Plugin plugin;
    private PluginSettings settings;

    /** jogador -> (tipo de efeito -> amplificador aplicado por nos). */
    private final Map<UUID, Map<PotionEffectType, Integer>> owned = new HashMap<>();
    private final Set<UUID> pendingRefresh = new HashSet<>();

    public EffectManager(Plugin plugin, PluginSettings settings) {
        this.plugin = plugin;
        this.settings = settings;
    }

    public void updateSettings(PluginSettings newSettings) {
        this.settings = newSettings;
    }

    public void refreshAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            refresh(player);
        }
    }

    /**
     * Agenda uma verificacao no proximo tick. Necessario porque os eventos de inventario
     * disparam ANTES de o item realmente mudar de lugar.
     */
    public void scheduleRefresh(Player player) {
        UUID id = player.getUniqueId();
        if (!pendingRefresh.add(id)) {
            return;
        }
        Bukkit.getScheduler().runTask(plugin, () -> {
            pendingRefresh.remove(id);
            Player online = Bukkit.getPlayer(id);
            if (online != null) {
                refresh(online);
            }
        });
    }

    public void refresh(Player player) {
        if (!player.isOnline()) {
            return;
        }
        if (player.isDead()) {
            forget(player);
            return;
        }

        Map<PotionEffectType, Integer> desired = computeDesired(player);
        Map<PotionEffectType, Integer> mine = owned.get(player.getUniqueId());

        if (desired.isEmpty() && (mine == null || mine.isEmpty())) {
            return; // caminho rapido: nada a fazer
        }

        // 1) Remover o que nao e mais desejado (somente se ainda for nosso).
        if (mine != null) {
            Iterator<Map.Entry<PotionEffectType, Integer>> it = mine.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<PotionEffectType, Integer> entry = it.next();
                if (!desired.containsKey(entry.getKey())) {
                    removeIfOurs(player, entry.getKey(), entry.getValue());
                    it.remove();
                }
            }
        }

        // 2) Aplicar / renovar o desejado.
        for (Map.Entry<PotionEffectType, Integer> entry : desired.entrySet()) {
            apply(player, entry.getKey(), entry.getValue());
        }

        if (mine != null && mine.isEmpty()) {
            owned.remove(player.getUniqueId());
        }
    }

    /** Efeitos desejados agora: so mao principal e offhand. Mesmo efeito = 1 instancia (maior nivel). */
    private Map<PotionEffectType, Integer> computeDesired(Player player) {
        PlayerInventory inv = player.getInventory();
        Map<PotionEffectType, Integer> result = new HashMap<>(4);
        collect(inv.getItemInMainHand(), result);
        collect(inv.getItemInOffHand(), result);
        return result;
    }

    private void collect(ItemStack stack, Map<PotionEffectType, Integer> result) {
        if (stack == null) {
            return;
        }
        MoldeSettings s = settings.find(stack.getType());
        if (s == null || !s.enabled()) {
            return;
        }
        result.merge(s.effect(), s.amplifier(), Math::max);
    }

    private void apply(Player player, PotionEffectType type, int amplifier) {
        Map<PotionEffectType, Integer> mine = owned.computeIfAbsent(player.getUniqueId(), k -> new HashMap<>());
        PotionEffect current = player.getPotionEffect(type);

        if (current != null && !isOurs(current, mine.get(type))) {
            // Efeito externo ativo: respeitar. Se ele cobriu o nosso, esquecer o registro.
            mine.remove(type);
            return;
        }

        boolean needsApply = current == null
                || current.getAmplifier() != amplifier
                || current.getDuration() <= settings.refreshThresholdTicks();

        if (needsApply) {
            player.addPotionEffect(new PotionEffect(
                    type,
                    settings.effectDurationTicks(),
                    amplifier,
                    false,
                    settings.showParticles(),
                    settings.showIcon()));
        }
        mine.put(type, amplifier);
    }

    private boolean isOurs(PotionEffect effect, Integer ownedAmplifier) {
        return ownedAmplifier != null
                && effect.getAmplifier() == ownedAmplifier
                && effect.getDuration() <= settings.effectDurationTicks();
    }

    private void removeIfOurs(Player player, PotionEffectType type, int amplifier) {
        PotionEffect current = player.getPotionEffect(type);
        if (current != null && isOurs(current, amplifier)) {
            player.removePotionEffect(type);
        }
    }

    /** Esquece o registro sem mexer nos efeitos (usado na morte: o jogo ja limpa os efeitos). */
    public void forget(Player player) {
        owned.remove(player.getUniqueId());
    }

    /** Remove os efeitos que nos aplicamos neste jogador (saida do jogador ou desligamento). */
    public void release(Player player) {
        Map<PotionEffectType, Integer> mine = owned.remove(player.getUniqueId());
        if (mine != null) {
            mine.forEach((type, amp) -> removeIfOurs(player, type, amp));
        }
        pendingRefresh.remove(player.getUniqueId());
    }

    public void releaseAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            release(player);
        }
        owned.clear();
        pendingRefresh.clear();
    }
}
