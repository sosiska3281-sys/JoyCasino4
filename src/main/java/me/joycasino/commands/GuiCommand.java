package me.joycasino.commands;

import me.joycasino.JoyCasino;
import me.joycasino.utils.MessageUtils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Обрабатывает команду /gui.
 *
 * Синтаксис:
 *   /gui editor <название_меню>  — открыть визуальный редактор конкретного GUI
 *
 * Tab-Complete на /gui editor <TAB> — динамически считывает ключи из секции
 * "guis" в config.yml и предлагает их как подсказки.
 *
 * Требует разрешения joycasino.admin.
 */
public class GuiCommand implements CommandExecutor, TabCompleter {

    private static final String SUB_EDITOR = "editor";

    private final JoyCasino plugin;

    public GuiCommand(JoyCasino plugin) {
        this.plugin = plugin;
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Обработка команды
    // ──────────────────────────────────────────────────────────────────────────

    @Override
    public boolean onCommand(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String label,
            @NotNull String[] args
    ) {
        // Только для игроков
        if (!(sender instanceof Player player)) {
            sender.sendMessage(MessageUtils.parse(plugin.getConfigManager().getMsgOnlyPlayers()));
            return true;
        }

        // Проверка прав
        if (!player.hasPermission("joycasino.admin")) {
            MessageUtils.send(player, plugin.getConfigManager().getMsgNoPermission());
            return true;
        }

        // /gui editor <название_меню>
        if (args.length >= 2 && args[0].equalsIgnoreCase(SUB_EDITOR)) {
            String menuName = args[1];
            boolean opened = plugin.getGuiEditorManager().openEditor(player, menuName);

            if (!opened) {
                Set<String> available = plugin.getGuiEditorManager().getAvailableMenuNames();
                String availableStr = available.isEmpty() ? "<нет>" : String.join(", ", available);
                String msg = plugin.getConfigManager().getMsgGuiNotFound()
                        .replace("{menu}", menuName)
                        .replace("{available}", availableStr);
                MessageUtils.send(player, msg);
            } else {
                String msg = plugin.getConfigManager().getMsgGuiEditorOpened()
                        .replace("{menu}", menuName);
                MessageUtils.send(player, msg);
            }
            return true;
        }

        // Неверный синтаксис
        MessageUtils.send(player, "<yellow>Использование: <white>/gui editor <название_меню>");
        return true;
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Tab-Complete
    // ──────────────────────────────────────────────────────────────────────────

    @Override
    public List<String> onTabComplete(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String label,
            @NotNull String[] args
    ) {
        if (!sender.hasPermission("joycasino.admin")) return List.of();

        return switch (args.length) {
            // /gui <TAB> → предложить "editor"
            case 1 -> filterByPrefix(Stream.of(SUB_EDITOR), args[0]);

            // /gui editor <TAB> → динамически считать ключи guis.* из config.yml
            case 2 -> {
                if (!args[0].equalsIgnoreCase(SUB_EDITOR)) yield List.of();
                Set<String> menus = plugin.getGuiEditorManager().getAvailableMenuNames();
                yield filterByPrefix(menus.stream(), args[1]);
            }

            default -> List.of();
        };
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Утилиты
    // ──────────────────────────────────────────────────────────────────────────

    private List<String> filterByPrefix(Stream<String> candidates, String partial) {
        String lowerPartial = partial.toLowerCase();
        return candidates
                .filter(s -> s.toLowerCase().startsWith(lowerPartial))
                .sorted()
                .toList();
    }
}
