package dev.moldepowers;

import dev.moldepowers.config.PluginSettings;
import dev.moldepowers.effect.EffectManager;
import dev.moldepowers.listener.MoldeListener;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public final class MoldePowersPlugin extends JavaPlugin {

    private EffectManager effectManager;
    private BukkitTask checkTask;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        PluginSettings settings = PluginSettings.load(this);
        this.effectManager = new EffectManager(this, settings);

        getServer().getPluginManager().registerEvents(new MoldeListener(effectManager), this);
        startTask(settings);

        // Cobre /reload e jogadores ja online.
        effectManager.refreshAll();
    }

    @Override
    public void onDisable() {
        if (checkTask != null) {
            checkTask.cancel();
        }
        if (effectManager != null) {
            effectManager.releaseAll();
        }
    }

    private void startTask(PluginSettings settings) {
        if (checkTask != null) {
            checkTask.cancel();
        }
        long interval = settings.updateIntervalTicks();
        this.checkTask = getServer().getScheduler()
                .runTaskTimer(this, effectManager::refreshAll, interval, interval);
    }

    private void reloadAll() {
        reloadConfig();
        PluginSettings settings = PluginSettings.load(this);
        effectManager.updateSettings(settings);
        startTask(settings);
        effectManager.refreshAll();
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            reloadAll();
            sender.sendMessage(Component.text("MoldePowers recarregado.", NamedTextColor.GREEN));
            return true;
        }
        sender.sendMessage(Component.text("Uso: /" + label + " reload", NamedTextColor.YELLOW));
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String alias, @NotNull String[] args) {
        return args.length == 1 ? List.of("reload") : List.of();
    }
}
