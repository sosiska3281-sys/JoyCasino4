package me.joycasino.commands;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import me.joycasino.JoyCasino;
import me.joycasino.stats.StatsManager;
import me.joycasino.utils.MessageUtils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * /casino                      — открыть главное меню
 * /casino reload               — перезагрузить конфиг (joycasino.admin)
 * /casino top                  — топ-10 по чистой прибыли
 * /casino history [игрок]      — история последних 10 игр
 * /casino stats [игрок]        — личная статистика
 */
public class CasinoCommand implements CommandExecutor, TabCompleter {

    private static final DecimalFormat DF = new DecimalFormat("#,##0.##");
    private static final MiniMessage MM  = MiniMessage.miniMessage();

    private final JoyCasino plugin;

    public CasinoCommand(JoyCasino plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String label,
            @NotNull String[] args
    ) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(MessageUtils.parse(plugin.getConfigManager().getMsgOnlyPlayers()));
            return true;
        }

        if (args.length > 0) {
            return switch (args[0].toLowerCase()) {
                case "reload"  -> handleReload(player);
                case "top"     -> handleTop(player);
                case "history" -> handleHistory(player, args);
                case "stats"   -> handleStats(player, args);
                default        -> openMenu(player);
            };
        }

        return openMenu(player);
    }

    // ─── /casino reload ──────────────────────────────────────────────────────

    private boolean handleReload(Player player) {
        if (!player.hasPermission("joycasino.admin")) {
            MessageUtils.send(player, plugin.getConfigManager().getMsgNoPermission());
            return true;
        }
        plugin.reload();
        MessageUtils.send(player, plugin.getConfigManager().getMsgConfigReloaded());
        return true;
    }

    // ─── /casino top ─────────────────────────────────────────────────────────

    private boolean handleTop(Player player) {
        List<StatsManager.TopEntry> top = plugin.getStatsManager().getTopByNetProfit(10);

        player.sendMessage(MM.deserialize(
                "<gradient:#52b788:#d8f3dc><bold>══════ ТОП КАЗИНО ══════</bold></gradient>"));

        if (top.isEmpty()) {
            player.sendMessage(MM.deserialize("<gray>Данных пока нет."));
            return true;
        }

        for (int i = 0; i < top.size(); i++) {
            StatsManager.TopEntry e = top.get(i);
            String medal = switch (i) {
                case 0 -> "<gold>❶";
                case 1 -> "<gray>❷";
                case 2 -> "<#cd7f32>❸";
                default -> "<white>" + (i + 1) + ".";
            };
            String netStr = (e.netProfit() >= 0 ? "<green>+" : "<red>") + DF.format(e.netProfit()) + "</green>";
            player.sendMessage(MM.deserialize(
                    medal + " <white>" + e.name()
                    + " <gray>| П/П: <white>" + e.wins() + "/" + e.losses()
                    + " <gray>| Прибыль: " + netStr));
        }

        player.sendMessage(MM.deserialize(
                "<gradient:#52b788:#d8f3dc>════════════════════════</gradient>"));
        return true;
    }

    // ─── /casino history [игрок] ─────────────────────────────────────────────

    private boolean handleHistory(Player player, String[] args) {
        OfflinePlayer target = resolveTarget(player, args, 1);
        if (target == null) return true;

        List<String> history = plugin.getStatsManager().getHistory(target.getUniqueId(), 10);
        String header = target.getUniqueId().equals(player.getUniqueId())
                ? "Ваша история" : "История: " + target.getName();

        player.sendMessage(MM.deserialize(
                "<gradient:#52b788:#d8f3dc><bold>══ " + header + " ══</bold></gradient>"));

        if (history.isEmpty()) {
            player.sendMessage(MM.deserialize("<gray>Игр пока не было."));
        } else {
            for (int i = 0; i < history.size(); i++) {
                String entry = history.get(i);
                String color = entry.contains(" | +") ? "<green>" : "<red>";
                player.sendMessage(MM.deserialize(
                        "<gray>" + (i + 1) + ". " + color + entry));
            }
        }

        player.sendMessage(MM.deserialize(
                "<gradient:#52b788:#d8f3dc>══════════════════════════</gradient>"));
        return true;
    }

    // ─── /casino stats [игрок] ───────────────────────────────────────────────

    private boolean handleStats(Player player, String[] args) {
        OfflinePlayer target = resolveTarget(player, args, 1);
        if (target == null) return true;

        StatsManager sm  = plugin.getStatsManager();
        var          uid = target.getUniqueId();

        int    wins    = sm.getWins(uid);
        int    losses  = sm.getLosses(uid);
        double wagered = sm.getTotalWagered(uid);
        double won     = sm.getTotalWon(uid);
        double net     = sm.getNetProfit(uid);
        int    total   = wins + losses;
        int    wr      = total > 0 ? (int) Math.round(wins * 100.0 / total) : 0;

        String name = target.getName() != null ? target.getName() : target.getUniqueId().toString();
        String netStr = (net >= 0 ? "<green>+" : "<red>") + DF.format(net);

        player.sendMessage(MM.deserialize(
                "<gradient:#52b788:#d8f3dc><bold>═══ Статистика: " + name + " ═══</bold></gradient>"));
        player.sendMessage(MM.deserialize(
                "<#95d5b2>Игр сыграно: <white>" + total
                + " <gray>(<green>" + wins + " побед</green> / <red>" + losses + " поражений</red>)"));
        player.sendMessage(MM.deserialize(
                "<#95d5b2>Процент побед: <white>" + wr + "%"));
        player.sendMessage(MM.deserialize(
                "<#95d5b2>Всего поставлено: <white>" + DF.format(wagered)));
        player.sendMessage(MM.deserialize(
                "<#95d5b2>Всего выиграно:  <white>" + DF.format(won)));
        player.sendMessage(MM.deserialize(
                "<#95d5b2>Чистая прибыль:  " + netStr));
        player.sendMessage(MM.deserialize(
                "<gradient:#52b788:#d8f3dc>═══════════════════════════</gradient>"));
        return true;
    }

    // ─── Открыть меню ────────────────────────────────────────────────────────

    private boolean openMenu(Player player) {
        if (!player.hasPermission("joycasino.use")) {
            MessageUtils.send(player, plugin.getConfigManager().getMsgNoAccess());
            return true;
        }

        boolean inGame = plugin.getCrashGame().hasActiveSession(player)
                || plugin.getWheelGame().hasActiveSession(player)
                || plugin.getThimblerigGame().hasActiveSession(player)
                || plugin.getRacingGame().hasActiveSession(player)
                || plugin.getTreasureGame().hasActiveSession(player)
                || plugin.getCoinflipGame().hasActiveSession(player);

        if (inGame) {
            MessageUtils.send(player, plugin.getConfigManager().getMsgAlreadyInGame());
            return true;
        }

        plugin.getMainMenu().open(player);
        return true;
    }

    // ─── Вспомогательные методы ───────────────────────────────────────────────

    @SuppressWarnings("deprecation")
    private OfflinePlayer resolveTarget(Player sender, String[] args, int idx) {
        if (args.length > idx) {
            if (!sender.hasPermission("joycasino.admin")) {
                MessageUtils.send(sender, plugin.getConfigManager().getMsgNoPermission());
                return null;
            }
            return Bukkit.getOfflinePlayer(args[idx]);
        }
        return sender;
    }

    @Override
    public List<String> onTabComplete(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String label,
            @NotNull String[] args
    ) {
        if (args.length == 1) {
            List<String> subs = new ArrayList<>(List.of("top", "history", "stats"));
            if (sender.hasPermission("joycasino.admin")) subs.add("reload");
            return subs.stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .toList();
        }
        if (args.length == 2
                && (args[0].equalsIgnoreCase("history") || args[0].equalsIgnoreCase("stats"))
                && sender.hasPermission("joycasino.admin")) {
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(n -> n.toLowerCase().startsWith(args[1].toLowerCase()))
                    .toList();
        }
        return List.of();
    }
}
