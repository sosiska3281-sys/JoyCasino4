package me.joycasino.stats;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.joycasino.JoyCasino;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.text.DecimalFormat;

/**
 * PlaceholderAPI-расширение для JoyCasino.
 *
 * Доступные плейсхолдеры:
 *   %joycasino_wins%          — количество побед
 *   %joycasino_losses%        — количество поражений
 *   %joycasino_games%         — всего игр
 *   %joycasino_total_wagered% — всего поставлено (с форматированием)
 *   %joycasino_total_won%     — всего выиграно (с форматированием)
 *   %joycasino_net%           — чистая прибыль/убыток (+/-)
 */
public class JoyCasinoExpansion extends PlaceholderExpansion {

    private static final DecimalFormat DF = new DecimalFormat("#,##0.##");

    private final JoyCasino plugin;

    public JoyCasinoExpansion(JoyCasino plugin) {
        this.plugin = plugin;
    }

    @Override public @NotNull String getIdentifier() { return "joycasino"; }
    @Override public @NotNull String getAuthor()     { return "JoyCasino"; }
    @Override public @NotNull String getVersion()    { return plugin.getDescription().getVersion(); }
    @Override public boolean persist()               { return true; }

    @Override
    public @Nullable String onPlaceholderRequest(Player player, @NotNull String params) {
        if (player == null) return "";
        StatsManager sm  = plugin.getStatsManager();
        var          uid = player.getUniqueId();

        return switch (params.toLowerCase()) {
            case "wins"          -> String.valueOf(sm.getWins(uid));
            case "losses"        -> String.valueOf(sm.getLosses(uid));
            case "games"         -> String.valueOf(sm.getWins(uid) + sm.getLosses(uid));
            case "total_wagered" -> DF.format(sm.getTotalWagered(uid));
            case "total_won"     -> DF.format(sm.getTotalWon(uid));
            case "net"           -> (sm.getNetProfit(uid) >= 0 ? "+" : "") + DF.format(sm.getNetProfit(uid));
            default              -> null;
        };
    }
}
