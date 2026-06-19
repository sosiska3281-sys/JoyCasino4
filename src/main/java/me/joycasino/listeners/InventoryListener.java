package me.joycasino.listeners;

import me.joycasino.JoyCasino;
import me.joycasino.editor.GuiEditorManager;
import me.joycasino.games.CrashGame;
import me.joycasino.games.RacingGame;
import me.joycasino.games.ThimblerigGame;
import me.joycasino.games.TreasureGame;
import me.joycasino.games.WheelGame;
import me.joycasino.menu.BetMenu;
import me.joycasino.menu.CoinflipSideMenu;
import me.joycasino.utils.MessageUtils;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;

/**
 * Слушатель событий инвентаря.
 *
 * Логика приоритетов:
 *  1. Если инвентарь — редактор GUI (GuiEditorManager):
 *       Click  → НЕ отменяем (разрешён свободный перенос предметов)
 *       Drag   → НЕ отменяем (разрешён Drag-and-Drop)
 *       Close  → сохраняем макет в config.yml, применяем изменения
 *  2. Иначе, если инвентарь — обычный casino-инвентарь:
 *       Click  → отменяем, маршрутизируем в нужную игру/меню
 *       Drag   → отменяем
 *       Close  → стандартная логика (blind mode, cancel selection и т.д.)
 */
public class InventoryListener implements Listener {

    private final JoyCasino plugin;

    public InventoryListener(JoyCasino plugin) {
        this.plugin = plugin;
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Click
    // ──────────────────────────────────────────────────────────────────────────

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void onInventoryClick(InventoryClickEvent event) {
        HumanEntity who = event.getWhoClicked();
        if (!(who instanceof Player player)) return;

        Inventory topInv = event.getView().getTopInventory();

        // ── Режим редактора: разрешаем свободное перемещение предметов ────────
        if (plugin.getGuiEditorManager().isEditorInventory(topInv)) {
            // Не отменяем событие — игрок может freely переставлять предметы.
            // Но запрещаем выбрасывание предметов ЗА пределы инвентаря редактора
            // (клики в нижний инвентарь игрока отменяем, чтобы элементы не терялись).
            if (event.getClickedInventory() != null
                    && !event.getClickedInventory().equals(topInv)) {
                event.setCancelled(true);
            }
            return;
        }

        // ── Обычный casino-инвентарь ───────────────────────────────────────────
        if (!plugin.isCasinoInventory(topInv)) return;

        event.setCancelled(true);

        // Обрабатываем только клики по верхнему инвентарю
        if (event.getClickedInventory() == null
                || !event.getClickedInventory().equals(topInv)) return;

        int slot = event.getRawSlot();

        if (plugin.getCrashGame().isGameInventory(player, topInv)) {
            plugin.getCrashGame().handleClick(player, slot);
        } else if (plugin.getThimblerigGame().isGameInventory(player, topInv)) {
            plugin.getThimblerigGame().handleClick(player, slot);
        } else if (plugin.getTreasureGame().isGameInventory(player, topInv)) {
            plugin.getTreasureGame().handleClick(player, slot);
        } else if (plugin.getRacingGame().isSelectionInventory(player, topInv)) {
            plugin.getRacingGame().handleSelectionClick(player, slot);
        } else if (plugin.getCoinflipSideMenu().isMenuInventory(player, topInv)) {
            plugin.getCoinflipSideMenu().handleClick(player, slot);
        } else if (plugin.getBetMenu().isBetMenuInventory(player, topInv)) {
            plugin.getBetMenu().handleClick(player, slot, event.getClick());
        } else if (isMainMenuInventory(topInv)) {
            plugin.getMainMenu().handleClick(player, slot);
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Drag
    // ──────────────────────────────────────────────────────────────────────────

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;

        Inventory topInv = event.getView().getTopInventory();

        // В редакторе разрешаем Drag-and-Drop внутри инвентаря редактора
        if (plugin.getGuiEditorManager().isEditorInventory(topInv)) {
            // Отменяем только если drag захватывает слоты нижнего инвентаря игрока
            boolean touchesBottom = event.getRawSlots().stream()
                    .anyMatch(s -> s >= topInv.getSize());
            if (touchesBottom) {
                event.setCancelled(true);
            }
            return;
        }

        // В обычных casino-инвентарях drag полностью запрещён
        if (plugin.isCasinoInventory(topInv)) {
            event.setCancelled(true);
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Close
    // ──────────────────────────────────────────────────────────────────────────

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClose(InventoryCloseEvent event) {
        HumanEntity who = event.getPlayer();
        if (!(who instanceof Player player)) return;

        Inventory inv = event.getInventory();

        // ── Режим редактора: сохраняем и применяем изменения ─────────────────
        if (plugin.getGuiEditorManager().isEditorInventory(inv)) {
            String menuName = plugin.getGuiEditorManager().getMenuName(inv);
            plugin.getGuiEditorManager().saveAndClose(player, inv);

            // Сообщаем игроку об успешном сохранении
            if (menuName != null) {
                String msg = plugin.getConfigManager().getMsgGuiEditorSaved()
                        .replace("{menu}", menuName);
                MessageUtils.send(player, msg);
            }
            return;
        }

        // ── Обычный casino-инвентарь ───────────────────────────────────────────
        if (!plugin.isCasinoInventory(inv)) return;

        plugin.unregisterCasinoInventory(inv);

        CrashGame crash = plugin.getCrashGame();
        if (crash.hasActiveSession(player)) {
            crash.setBlindMode(player);
            return;
        }

        WheelGame wheel = plugin.getWheelGame();
        if (wheel.hasActiveSession(player)) {
            wheel.setBlindMode(player);
            return;
        }

        ThimblerigGame thimble = plugin.getThimblerigGame();
        if (thimble.hasActiveSession(player)) {
            thimble.setBlindMode(player);
            return;
        }

        TreasureGame treasure = plugin.getTreasureGame();
        if (treasure.hasActiveSession(player)) {
            treasure.setBlindMode(player);
            return;
        }

        if (plugin.getCoinflipGame().hasActiveSession(player)) {
            plugin.getCoinflipGame().setBlindMode(player);
            return;
        }

        RacingGame racing = plugin.getRacingGame();
        if (racing.isSelectionInventory(player, inv)) {
            racing.cancelSelection(player);
            return;
        }
        if (racing.hasActiveSession(player)) {
            racing.setBlindMode(player);
            return;
        }

        CoinflipSideMenu sideMenu = plugin.getCoinflipSideMenu();
        if (sideMenu.isMenuInventory(player, inv)) {
            sideMenu.cancelSelection(player);
            return;
        }

        BetMenu betMenu = plugin.getBetMenu();
        if (betMenu.isBetMenuInventory(player, inv)) {
            betMenu.onClose(player);
            plugin.clearPendingGame(player.getUniqueId());
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Вспомогательные методы
    // ──────────────────────────────────────────────────────────────────────────

    private boolean isMainMenuInventory(Inventory inv) {
        return !plugin.getCrashGame().isAnyGameInventory(inv)
                && !plugin.getWheelGame().isAnyGameInventory(inv)
                && !plugin.getThimblerigGame().isAnyGameInventory(inv)
                && !plugin.getTreasureGame().isAnyGameInventory(inv)
                && !plugin.getRacingGame().isAnyGameInventory(inv)
                && !plugin.getCoinflipGame().isAnyGameInventory(inv)
                && !plugin.getCoinflipSideMenu().isAnyMenuInventory(inv)
                && !plugin.getBetMenu().isBetMenuInventoryRaw(inv);
    }
}
