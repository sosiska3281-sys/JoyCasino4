package me.joycasino.editor;

import me.joycasino.JoyCasino;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.*;

/**
 * Управляет сессиями редактора GUI.
 * Хранит активные сессии по инвентарю и UUID игрока.
 * Использует PersistentDataContainer (Paper API) для хранения
 * логического ID в каждом предмете — без NMS/CraftBukkit.
 */
public class GuiEditorManager {

    /** NamespacedKey для хранения логического ID предмета в PDC */
    public static final NamespacedKey EDITOR_ID_KEY = new NamespacedKey("joycasino", "editor_id");

    private static final MiniMessage MM = MiniMessage.miniMessage();

    private final JoyCasino plugin;

    /**
     * Карта: инвентарь редактора → данные сессии
     * (menuName + кэш оригинального описания предметов по id)
     */
    private final Map<Inventory, EditorSession> editorSessions = new IdentityHashMap<>();

    /** Карта UUID игрока → открытый инвентарь редактора (для быстрой проверки) */
    private final Map<UUID, Inventory> playerInventories = new HashMap<>();

    public GuiEditorManager(JoyCasino plugin) {
        this.plugin = plugin;
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Открыть редактор
    // ──────────────────────────────────────────────────────────────────────────

    /**
     * Открывает редактор для указанного GUI.
     *
     * @return true — успешно, false — секция guis.{menuName} не найдена
     */
    public boolean openEditor(Player player, String menuName) {
        ConfigurationSection guiSection = plugin.getConfig().getConfigurationSection("guis." + menuName);
        if (guiSection == null) return false;

        // Закрыть предыдущую сессию игрока, если была
        closeSessionSilently(player);

        String titleStr = guiSection.getString("title", menuName);
        int size = guiSection.getInt("size", 54);

        // Заголовок содержит пометку [РЕДАКТОР] для визуальной индикации
        Inventory inv = Bukkit.createInventory(
                null, size,
                MM.deserialize("<gray>[<yellow>РЕДАКТОР<gray>] <!italic>" + titleStr)
        );

        // Кэш оригинальных данных предметов: id -> {material, name, lore}
        Map<String, ItemData> itemDataById = new LinkedHashMap<>();

        ConfigurationSection slotsSection = guiSection.getConfigurationSection("slots");
        if (slotsSection != null) {
            for (String slotKey : slotsSection.getKeys(false)) {
                int slot;
                try { slot = Integer.parseInt(slotKey); } catch (NumberFormatException e) { continue; }
                if (slot < 0 || slot >= size) continue;

                ConfigurationSection itemSec = slotsSection.getConfigurationSection(slotKey);
                if (itemSec == null) continue;

                String id       = itemSec.getString("id", "deco_" + slot);
                String matStr   = itemSec.getString("material", "STONE");
                String name     = itemSec.getString("name", " ");
                List<String> lore = itemSec.getStringList("lore");

                Material material;
                try {
                    material = Material.valueOf(matStr.toUpperCase(Locale.ROOT));
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warning("Неизвестный материал '" + matStr + "' в слоте " + slot + " (gui: " + menuName + ")");
                    continue;
                }

                // Сохраняем оригинальные данные только один раз для каждого уникального id
                itemDataById.putIfAbsent(id, new ItemData(id, material, name, lore));

                ItemStack item = buildEditorItem(material, name, lore, id);
                inv.setItem(slot, item);
            }
        }

        // Регистрируем сессию
        EditorSession session = new EditorSession(menuName, itemDataById);
        editorSessions.put(inv, session);
        playerInventories.put(player.getUniqueId(), inv);

        // Регистрируем как casino-инвентарь (для общей системы)
        plugin.registerCasinoInventory(inv);
        player.openInventory(inv);
        return true;
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Сохранение и завершение
    // ──────────────────────────────────────────────────────────────────────────

    /**
     * Сохраняет новый макет в config.yml и применяет изменения.
     * Вызывается из InventoryCloseEvent.
     */
    public void saveAndClose(Player player, Inventory inv) {
        EditorSession session = editorSessions.get(inv);
        if (session == null) return;

        String menuName = session.menuName();
        ConfigurationSection guiSection = plugin.getConfig().getConfigurationSection("guis." + menuName);
        if (guiSection == null) {
            cleanup(player, inv);
            return;
        }

        // Очищаем старую секцию слотов
        guiSection.set("slots", null);
        ConfigurationSection newSlots = guiSection.createSection("slots");

        // Сканируем текущее содержимое инвентаря
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack item = inv.getItem(i);
            if (item == null || item.getType() == Material.AIR) continue;

            ItemMeta meta = item.getItemMeta();
            if (meta == null) continue;

            String id = meta.getPersistentDataContainer().get(EDITOR_ID_KEY, PersistentDataType.STRING);
            if (id == null) continue;

            // Восстанавливаем оригинальные данные из кэша сессии
            ItemData data = session.itemDataById().get(id);
            if (data == null) continue;

            ConfigurationSection slotSec = newSlots.createSection(String.valueOf(i));
            slotSec.set("id", data.id());
            slotSec.set("material", data.material().name());
            slotSec.set("name", data.name());
            slotSec.set("lore", data.lore());
        }

        // Сохраняем на диск
        plugin.saveConfig();

        cleanup(player, inv);

        plugin.getLogger().info("[GUI-Editor] Макет '" + menuName + "' сохранён игроком " + player.getName());
    }

    /**
     * Удаляет сессию без сохранения (например, если игрок был кикнут).
     */
    public void discardAndClose(Player player, Inventory inv) {
        cleanup(player, inv);
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Проверки
    // ──────────────────────────────────────────────────────────────────────────

    public boolean isEditorInventory(Inventory inv) {
        return inv != null && editorSessions.containsKey(inv);
    }

    public String getMenuName(Inventory inv) {
        EditorSession session = editorSessions.get(inv);
        return session != null ? session.menuName() : null;
    }

    /** Возвращает все доступные названия GUI из config (ключи guis.*) */
    public Set<String> getAvailableMenuNames() {
        ConfigurationSection guis = plugin.getConfig().getConfigurationSection("guis");
        return guis != null ? guis.getKeys(false) : Set.of();
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Внутренние вспомогательные методы
    // ──────────────────────────────────────────────────────────────────────────

    private ItemStack buildEditorItem(Material material, String name, List<String> lore, String id) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        meta.displayName(MM.deserialize("<!italic>" + name));

        if (!lore.isEmpty()) {
            List<net.kyori.adventure.text.Component> loreComponents = new ArrayList<>(lore.size());
            for (String line : lore) {
                loreComponents.add(MM.deserialize("<!italic>" + line));
            }
            meta.lore(loreComponents);
        }

        // Сохраняем логический ID в PersistentDataContainer (Paper API, без NMS)
        meta.getPersistentDataContainer().set(EDITOR_ID_KEY, PersistentDataType.STRING, id);

        item.setItemMeta(meta);
        return item;
    }

    private void cleanup(Player player, Inventory inv) {
        editorSessions.remove(inv);
        playerInventories.remove(player.getUniqueId());
        plugin.unregisterCasinoInventory(inv);
    }

    private void closeSessionSilently(Player player) {
        Inventory old = playerInventories.remove(player.getUniqueId());
        if (old != null) {
            editorSessions.remove(old);
            plugin.unregisterCasinoInventory(old);
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Вспомогательные record-типы (Java 21)
    // ──────────────────────────────────────────────────────────────────────────

    private record EditorSession(String menuName, Map<String, ItemData> itemDataById) {}

    private record ItemData(String id, Material material, String name, List<String> lore) {}
}
