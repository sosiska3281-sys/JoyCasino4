package me.joycasino.stats;

import me.joycasino.JoyCasino;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.text.DecimalFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class StatsManager {

    private static final int MAX_HISTORY = 50;
    private static final DecimalFormat DF = new DecimalFormat("#,##0.##");
    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("dd.MM HH:mm");

    private final JoyCasino plugin;
    private final File statsFile;
    private YamlConfiguration stats;

    public StatsManager(JoyCasino plugin) {
        this.plugin = plugin;
        statsFile = new File(plugin.getDataFolder(), "stats.yml");
        load();
    }

    private void load() {
        if (!statsFile.exists()) {
            try {
                statsFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().warning("Не удалось создать stats.yml: " + e.getMessage());
            }
        }
        stats = YamlConfiguration.loadConfiguration(statsFile);
    }

    public void save() {
        try {
            stats.save(statsFile);
        } catch (IOException e) {
            plugin.getLogger().warning("Не удалось сохранить stats.yml: " + e.getMessage());
        }
    }

    /**
     * Записывает результат игры.
     *
     * @param player   игрок
     * @param gameName отображаемое название игры (например «Краш»)
     * @param bet      сумма ставки
     * @param won      сумма выигрыша (0 при проигрыше)
     */
    public void recordGame(Player player, String gameName, double bet, double won) {
        String uuid = player.getUniqueId().toString();
        String path = "players." + uuid;

        stats.set(path + ".name", player.getName());

        if (won > 0) {
            stats.set(path + ".wins", stats.getInt(path + ".wins", 0) + 1);
        } else {
            stats.set(path + ".losses", stats.getInt(path + ".losses", 0) + 1);
        }

        stats.set(path + ".total_wagered",
                stats.getDouble(path + ".total_wagered", 0.0) + bet);
        stats.set(path + ".total_won",
                stats.getDouble(path + ".total_won", 0.0) + won);

        String time   = LocalDateTime.now().format(DTF);
        double net    = won - bet;
        String result = (net >= 0 ? "+" : "") + DF.format(net);
        String entry  = time + " | " + gameName
                + " | Ставка: " + DF.format(bet)
                + " | " + result;

        List<String> history = new ArrayList<>(stats.getStringList(path + ".history"));
        history.add(0, entry);
        if (history.size() > MAX_HISTORY) {
            history = history.subList(0, MAX_HISTORY);
        }
        stats.set(path + ".history", history);

        Bukkit.getScheduler().runTaskAsynchronously(plugin, this::save);
    }

    public int    getWins(UUID uuid)          { return stats.getInt("players."    + uuid + ".wins",          0);   }
    public int    getLosses(UUID uuid)        { return stats.getInt("players."    + uuid + ".losses",        0);   }
    public double getTotalWagered(UUID uuid)  { return stats.getDouble("players." + uuid + ".total_wagered", 0.0); }
    public double getTotalWon(UUID uuid)      { return stats.getDouble("players." + uuid + ".total_won",     0.0); }
    public double getNetProfit(UUID uuid)     { return getTotalWon(uuid) - getTotalWagered(uuid); }

    public List<String> getHistory(UUID uuid, int limit) {
        List<String> list = stats.getStringList("players." + uuid + ".history");
        return list.subList(0, Math.min(limit, list.size()));
    }

    public List<TopEntry> getTopByNetProfit(int n) {
        List<TopEntry> result = new ArrayList<>();
        var section = stats.getConfigurationSection("players");
        if (section == null) return result;

        for (String uuid : section.getKeys(false)) {
            String name    = stats.getString("players." + uuid + ".name", uuid);
            int    wins    = stats.getInt("players."    + uuid + ".wins",          0);
            int    losses  = stats.getInt("players."    + uuid + ".losses",        0);
            double wagered = stats.getDouble("players." + uuid + ".total_wagered", 0.0);
            double won     = stats.getDouble("players." + uuid + ".total_won",     0.0);
            result.add(new TopEntry(name, wins, losses, wagered, won - wagered));
        }

        result.sort(Comparator.comparingDouble(TopEntry::netProfit).reversed());
        return result.subList(0, Math.min(n, result.size()));
    }

    public record TopEntry(String name, int wins, int losses, double wagered, double netProfit) {}
}
