package me.joycasino.menu;

import me.joycasino.JoyCasino;
import me.joycasino.utils.GuiUtils;
import me.joycasino.utils.MessageUtils;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Locale;

/**
 * Главное меню казино.
 *
 * Макет полностью читается из секции guis.main в config.yml.
 * Это позволяет изменять расположение кнопок через /gui editor main
 * и сразу применять изменения без перезапуска сервера.
 *
 * Кнопки игр идентифицируются по полю "id" в конфиге:
 *   crash | wheel | thimblerig | racing | treasure | coinflip
 * Декоративные элементы имеют id начинающийся с "deco_".
 *
 * При отсутствии секции guis.main используется встроенный макет по умолчанию
 * (fallback) — плагин не упадёт даже с пустым конфигом.
 */
public class MainMenu {

    private static final MiniMessage MM = MiniMessage.miniMessage();

    /** Набор логических ID, которые являются игровыми кнопками */
    private static final java.util.Set<String> GAME_IDS = java.util.Set.of(
            "crash", "wheel", "thimblerig", "racing", "treasure", "coinflip"
    );

    // ── Fallback-константы (используются если guis.main нет в конфиге) ──────
    private static final int DEFAULT_SIZE  = 54;
    private static final int SLOT_CRASH    = 20;
    private static final int SLOT_WHEEL    = 22;
    private static final int SLOT_THIMBLE  = 24;
    private static final int SLOT_RACING   = 29;
    private static final int SLOT_TREASURE = 31;
    private static final int SLOT_COINFLIP = 33;

    private final JoyCasino plugin;

    public MainMenu(JoyCasino plugin) {
        this.plugin = plugin;
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Открытие меню
    // ──────────────────────────────────────────────────────────────────────────

    public void open(Player player) {
        ConfigurationSection guiSection = plugin.getConfig().getConfigurationSection("guis.main");

        Inventory inv;
        if (guiSection != null) {
            inv = buildFromConfig(guiSection);
        } else {
            // Fallback: хардкодный макет (совместимость со старым конфигом)
            inv = buildFallback();
        }

        plugin.registerCasinoInventory(inv);
        player.openInventory(inv);
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Обработка кликов
    // ──────────────────────────────────────────────────────────────────────────

    /**
     * Определяет, какая игра закреплена за кликнутым слотом,
     * читая текущий конфиг (секция guis.main.slots).
     * Поскольку макет динамический, метод работает корректно
     * после любого изменения через редактор GUI.
     */
    public void handleClick(Player player, int slot) {
        String game = resolveGameId(slot);
        if (game == null) return;

        plugin.setPendingGame(player.getUniqueId(), game);
        player.closeInventory();
        plugin.setPlayerBet(player.getUniqueId(), plugin.getConfigManager().getDefaultBet());
        plugin.getBetMenu().open(player, game);
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Внутренние методы
    // ──────────────────────────────────────────────────────────────────────────

    /** Строит инвентарь по данным из config.yml → guis.main */
    private Inventory buildFromConfig(ConfigurationSection guiSection) {
        String titleStr = guiSection.getString("title",
                plugin.getConfigManager().getMainMenuTitle());
        int size = guiSection.getInt("size", DEFAULT_SIZE);

        Inventory inv = Bukkit.createInventory(null, size, MM.deserialize(titleStr));

        ConfigurationSection slotsSection = guiSection.getConfigurationSection("slots");
        if (slotsSection == null) return inv;

        for (String slotKey : slotsSection.getKeys(false)) {
            int slotIndex;
            try { slotIndex = Integer.parseInt(slotKey); }
            catch (NumberFormatException e) { continue; }
            if (slotIndex < 0 || slotIndex >= size) continue;

            ConfigurationSection itemSec = slotsSection.getConfigurationSection(slotKey);
            if (itemSec == null) continue;

            String matStr = itemSec.getString("material", "STONE");
            Material material;
            try {
                material = Material.valueOf(matStr.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("[MainMenu] Неизвестный материал: " + matStr);
                continue;
            }

            String name       = itemSec.getString("name", " ");
            List<String> lore = itemSec.getStringList("lore");

            ItemStack item = GuiUtils.createItem(material, name, lore);
            inv.setItem(slotIndex, item);
        }

        return inv;
    }

    /**
     * Определяет логический ID игры по номеру слота.
     * Читает текущую конфигурацию, поэтому реагирует на изменения в реальном времени.
     */
    private String resolveGameId(int slot) {
        ConfigurationSection slotsSection =
                plugin.getConfig().getConfigurationSection("guis.main.slots");

        if (slotsSection != null) {
            ConfigurationSection slotSec = slotsSection.getConfigurationSection(String.valueOf(slot));
            if (slotSec != null) {
                String id = slotSec.getString("id", "");
                return GAME_IDS.contains(id) ? id : null;
            }
            return null;
        }

        // Fallback: хардкодные слоты
        return switch (slot) {
            case SLOT_CRASH    -> "crash";
            case SLOT_WHEEL    -> "wheel";
            case SLOT_THIMBLE  -> "thimblerig";
            case SLOT_RACING   -> "racing";
            case SLOT_TREASURE -> "treasure";
            case SLOT_COINFLIP -> "coinflip";
            default            -> null;
        };
    }

    /** Запасной хардкодный макет (если guis.main отсутствует в конфиге) */
    private Inventory buildFallback() {
        Inventory inv = Bukkit.createInventory(null, DEFAULT_SIZE,
                MM.deserialize(plugin.getConfigManager().getMainMenuTitle()));

        fillBackground(inv);
        setFallbackGameItems(inv);
        return inv;
    }

    private void setFallbackGameItems(Inventory inv) {
        inv.setItem(SLOT_CRASH,    GuiUtils.createItem(Material.TNT,
                "<gradient:#52b788:#d8f3dc><bold>✦ КРАШ ✦</bold></gradient>",
                List.of("<#95d5b2>Коэффициент растёт — заберите",
                        "<#95d5b2>ставку до взрыва!", "",
                        "<gradient:#A8E6CF:#d8f3dc>➜ Нажмите для выбора ставки")));

        inv.setItem(SLOT_WHEEL,    GuiUtils.createItem(Material.EMERALD,
                "<gradient:#52b788:#d8f3dc><bold>✦ КОЛЕСО ФОРТУНЫ ✦</bold></gradient>",
                List.of("<#95d5b2>Крутите колесо и испытайте удачу!",
                        "<#52b788>Выпадет нужный предмет — вы богаты.", "",
                        "<gradient:#A8E6CF:#d8f3dc>➜ Нажмите для выбора ставки")));

        inv.setItem(SLOT_THIMBLE,  GuiUtils.createItem(Material.CAULDRON,
                "<gradient:#52b788:#d8f3dc><bold>✦ НАПЕРСТКИ ✦</bold></gradient>",
                List.of("<#95d5b2>Следите за котлом с алмазом",
                        "<#52b788>и угадайте, где он спрятан!", "",
                        "<gradient:#A8E6CF:#d8f3dc>➜ Нажмите для выбора ставки")));

        inv.setItem(SLOT_RACING,   GuiUtils.createItem(Material.LEATHER_HORSE_ARMOR,
                "<gradient:#52b788:#d8f3dc><bold>✦ КОННЫЕ СКАЧКИ ✦</bold></gradient>",
                List.of("<#95d5b2>Поставьте на лошадь и болейте",
                        "<#52b788>за неё до самого финиша!", "",
                        "<gradient:#A8E6CF:#d8f3dc>➜ Нажмите для выбора ставки")));

        inv.setItem(SLOT_TREASURE, GuiUtils.createItem(Material.DIAMOND,
                "<gradient:#52b788:#d8f3dc><bold>✦ КЛАД ✦</bold></gradient>",
                List.of("<#95d5b2>Раскапывайте блоки песка.",
                        "<#52b788>Найдите алмазы — но не ТНТ!", "",
                        "<gradient:#A8E6CF:#d8f3dc>➜ Нажмите для выбора ставки")));

        inv.setItem(SLOT_COINFLIP, GuiUtils.createItem(Material.SUNFLOWER,
                "<gradient:#ffe259:#ffa751><bold>✦ МОНЕТКА ✦</bold></gradient>",
                List.of("<gold>Брось монетку и испытай удачу!",
                        "<yellow>Угадай — Орёл или Решка?",
                        "<gold>Шанс удвоить ставку за секунду.", "",
                        "<gradient:#ffe259:#ffa751>➜ Нажмите для выбора ставки")));
    }

    private void fillBackground(Inventory inv) {
        GuiUtils.fillShimmerRow(inv, 0);
        GuiUtils.fillShimmerRow(inv, 45);
        fillInnerRow(inv, 9);
        fillInnerRow(inv, 36);

        inv.setItem(18, GuiUtils.limePane());
        inv.setItem(19, GuiUtils.blackPane());
        inv.setItem(21, GuiUtils.blackPane());
        inv.setItem(23, GuiUtils.blackPane());
        inv.setItem(25, GuiUtils.blackPane());
        inv.setItem(26, GuiUtils.limePane());
        inv.setItem(27, GuiUtils.limePane());
        inv.setItem(28, GuiUtils.blackPane());
        inv.setItem(30, GuiUtils.blackPane());
        inv.setItem(32, GuiUtils.blackPane());
        inv.setItem(34, GuiUtils.blackPane());
        inv.setItem(35, GuiUtils.limePane());
    }

    private void fillInnerRow(Inventory inv, int rowStart) {
        inv.setItem(rowStart, GuiUtils.limePane());
        for (int i = 1; i <= 7; i++) {
            inv.setItem(rowStart + i, GuiUtils.blackPane());
        }
        inv.setItem(rowStart + 8, GuiUtils.limePane());
    }
}
