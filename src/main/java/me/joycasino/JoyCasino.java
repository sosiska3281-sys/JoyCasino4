package me.joycasino;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import me.joycasino.commands.CasinoCommand;
import me.joycasino.commands.GuiCommand;
import me.joycasino.editor.GuiEditorManager;
import me.joycasino.games.CoinflipGame;
import me.joycasino.games.CrashGame;
import me.joycasino.games.RacingGame;
import me.joycasino.games.ThimblerigGame;
import me.joycasino.games.TreasureGame;
import me.joycasino.games.WheelGame;
import me.joycasino.listeners.InventoryListener;
import me.joycasino.menu.BetMenu;
import me.joycasino.menu.CoinflipSideMenu;
import me.joycasino.menu.MainMenu;
import me.joycasino.stats.JoyCasinoExpansion;
import me.joycasino.stats.StatsManager;
import me.joycasino.utils.ConfigManager;
import me.joycasino.utils.EconomyManager;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.plugin.java.JavaPlugin;

public class JoyCasino extends JavaPlugin {

    private static JoyCasino instance;

    private ConfigManager configManager;
    private EconomyManager economyManager;
    private GuiEditorManager guiEditorManager;
    private StatsManager statsManager;

    private MainMenu mainMenu;
    private BetMenu betMenu;
    private CrashGame crashGame;
    private WheelGame wheelGame;
    private ThimblerigGame thimblerigGame;
    private RacingGame racingGame;
    private TreasureGame treasureGame;
    private CoinflipGame coinflipGame;
    private CoinflipSideMenu coinflipSideMenu;

    private final Map<UUID, Double> playerBets = new HashMap<>();
    private final Map<UUID, String> pendingGame = new HashMap<>();
    private final Set<Inventory> casinoInventories =
            Collections.newSetFromMap(new ConcurrentHashMap<>());

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        configManager    = new ConfigManager(this);
        economyManager   = new EconomyManager(this);
        guiEditorManager = new GuiEditorManager(this);
        statsManager     = new StatsManager(this);

        boolean vaultFound = economyManager.setup();
        if (!vaultFound) {
            getLogger().warning(
                "Казино запущено в DEMO-режиме (mock-экономика). " +
                "Установите Vault + экономику для реальных балансов.");
        }

        crashGame        = new CrashGame(this);
        wheelGame        = new WheelGame(this);
        thimblerigGame   = new ThimblerigGame(this);
        racingGame       = new RacingGame(this);
        treasureGame     = new TreasureGame(this);
        coinflipGame     = new CoinflipGame(this);
        coinflipSideMenu = new CoinflipSideMenu(this);
        mainMenu         = new MainMenu(this);
        betMenu          = new BetMenu(this);

        CasinoCommand casinoCmd = new CasinoCommand(this);
        getCommand("casino").setExecutor(casinoCmd);
        getCommand("casino").setTabCompleter(casinoCmd);

        GuiCommand guiCmd = new GuiCommand(this);
        getCommand("gui").setExecutor(guiCmd);
        getCommand("gui").setTabCompleter(guiCmd);

        getServer().getPluginManager().registerEvents(new InventoryListener(this), this);

        // Регистрируем PlaceholderAPI-расширение если PlaceholderAPI установлен
        if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new JoyCasinoExpansion(this).register();
            getLogger().info("PlaceholderAPI обнаружен — плейсхолдеры зарегистрированы.");
        }

        getLogger().info("JoyCasino успешно запущен! " +
            (vaultFound ? "Vault Economy активна." : "Работает без Vault (mock)."));
    }

    @Override
    public void onDisable() {
        if (crashGame      != null) crashGame.cancelAll();
        if (wheelGame      != null) wheelGame.cancelAll();
        if (thimblerigGame != null) thimblerigGame.cancelAll();
        if (racingGame     != null) racingGame.cancelAll();
        if (treasureGame   != null) treasureGame.cancelAll();
        if (coinflipGame   != null) coinflipGame.cancelAll();

        if (statsManager != null) statsManager.save();

        getLogger().info("JoyCasino отключён.");
    }

    public void reload() {
        reloadConfig();
        configManager.reload();

        for (Player player : getServer().getOnlinePlayers()) {
            Inventory topInv = player.getOpenInventory().getTopInventory();
            if (isCasinoInventory(topInv) && !guiEditorManager.isEditorInventory(topInv)) {
                player.closeInventory();
            }
        }
    }

    public static JoyCasino getInstance() { return instance; }

    public ConfigManager    getConfigManager()    { return configManager; }
    public EconomyManager   getEconomyManager()   { return economyManager; }
    public GuiEditorManager getGuiEditorManager() { return guiEditorManager; }
    public StatsManager     getStatsManager()     { return statsManager; }
    public MainMenu         getMainMenu()         { return mainMenu; }
    public BetMenu          getBetMenu()          { return betMenu; }
    public CrashGame        getCrashGame()        { return crashGame; }
    public WheelGame        getWheelGame()        { return wheelGame; }
    public ThimblerigGame   getThimblerigGame()   { return thimblerigGame; }
    public RacingGame       getRacingGame()       { return racingGame; }
    public TreasureGame     getTreasureGame()     { return treasureGame; }
    public CoinflipGame     getCoinflipGame()     { return coinflipGame; }
    public CoinflipSideMenu getCoinflipSideMenu() { return coinflipSideMenu; }

    public double getPlayerBet(UUID uuid) {
        return playerBets.getOrDefault(uuid, configManager.getDefaultBet());
    }
    public void setPlayerBet(UUID uuid, double bet)  { playerBets.put(uuid, bet); }
    public void removePlayerBet(UUID uuid)           { playerBets.remove(uuid); }

    public String getPendingGame(UUID uuid)            { return pendingGame.get(uuid); }
    public void setPendingGame(UUID uuid, String game) { pendingGame.put(uuid, game); }
    public void clearPendingGame(UUID uuid)            { pendingGame.remove(uuid); }

    public void registerCasinoInventory(Inventory inv)   { casinoInventories.add(inv); }
    public void unregisterCasinoInventory(Inventory inv) { casinoInventories.remove(inv); }
    public boolean isCasinoInventory(Inventory inv)      { return inv != null && casinoInventories.contains(inv); }
}
