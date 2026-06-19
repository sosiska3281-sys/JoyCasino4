package me.joycasino.utils;

import me.joycasino.JoyCasino;
import org.bukkit.configuration.file.FileConfiguration;

public class ConfigManager {

    private final JoyCasino plugin;
    private FileConfiguration cfg;

    public ConfigManager(JoyCasino plugin) {
        this.plugin = plugin;
        this.cfg = plugin.getConfig();
    }

    public void reload() {
        this.cfg = plugin.getConfig();
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Настройки
    // ──────────────────────────────────────────────────────────────────────────

    public String getPrefix() {
        return cfg.getString("settings.prefix",
                "<gradient:#52b788:#d8f3dc>[JoyCasino]</gradient> ");
    }

    public String getMainMenuTitle() {
        return cfg.getString("settings.main-menu-title",
                "<gradient:#1b4332:#52b788>✦ Игровой зал JoyCasino ✦</gradient>");
    }

    public String getBetMenuTitle() {
        return cfg.getString("settings.bet-menu-title",
                "<gradient:#1b4332:#52b788>✦ Выбор ставки ✦</gradient>");
    }

    public double getDefaultBet() {
        return cfg.getDouble("settings.default-bet", 0.0);
    }

    public double getBetStepSmall() {
        return cfg.getDouble("settings.bet-step-small", 10_000.0);
    }

    public double getBetStepLarge() {
        return cfg.getDouble("settings.bet-step-large", 100_000.0);
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Сообщения — общий доступ
    // ──────────────────────────────────────────────────────────────────────────

    public String getMessage(String key, String defaultVal) {
        return cfg.getString("СООБЩЕНИЯ." + key, defaultVal);
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Сообщения — общие
    // ──────────────────────────────────────────────────────────────────────────

    public String getMsgOnlyPlayers() {
        return getMessage("only-players", "<red>Эта команда только для игроков.");
    }

    public String getMsgNoPermission() {
        return getMessage("no-permission", "<red>У вас нет прав!");
    }

    public String getMsgNoAccess() {
        return getMessage("no-access", "<red>У вас нет доступа к казино.");
    }

    public String getMsgAlreadyInGame() {
        return getMessage("already-in-game", "<red>Вы уже участвуете в игре!");
    }

    public String getMsgConfigReloaded() {
        return getMessage("config-reloaded",
                "<gradient:#52b788:#d8f3dc>Конфигурация успешно перезагружена.</gradient>");
    }

    public String getMsgInsufficientFunds() {
        return getMessage("insufficient-funds", "<red>Недостаточно средств на балансе!");
    }

    public String getMsgMinBet() {
        return getMessage("min-bet", "<red>Минимальная ставка: <white>{min}");
    }

    public String getMsgWithdrawFailed() {
        return getMessage("withdraw-failed", "<red>Не удалось списать ставку.");
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Сообщения — GUI редактор
    // ──────────────────────────────────────────────────────────────────────────

    public String getMsgGuiEditorOpened() {
        return getMessage("gui-editor-opened",
                "<gradient:#52b788:#d8f3dc>Редактор GUI '{menu}' открыт.</gradient> " +
                "<gray>Перетащите предметы, затем закройте окно для сохранения.");
    }

    public String getMsgGuiEditorSaved() {
        return getMessage("gui-editor-saved",
                "<gradient:#52b788:#d8f3dc>Макет '{menu}' сохранён и применён!</gradient>");
    }

    public String getMsgGuiNotFound() {
        return getMessage("gui-not-found",
                "<red>GUI '{menu}' не найден. Доступные: <white>{available}");
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Сообщения — КРАШ
    // ──────────────────────────────────────────────────────────────────────────

    public String getMsgCrashCashoutChat() {
        return getMessage("crash-cashout-chat",
                "<gradient:#52b788:#d8f3dc>Кэшаут!</gradient> <#95d5b2>Множитель: <white>{mult}x <#95d5b2>| Выигрыш: <white>{amount}");
    }

    public String getMsgCrashCashoutTitle() {
        return getMessage("crash-cashout-title", "<gradient:#52b788:#d8f3dc>КЭШАУТ!</gradient>");
    }

    public String getMsgCrashCashoutSub() {
        return getMessage("crash-cashout-sub", "<white>{mult}x ➜ {amount}");
    }

    public String getMsgCrashCrashedChat() {
        return getMessage("crash-crashed-chat",
                "<red>КРАШ! <gray>Множитель: <white>{mult}x <gray>— ставка сгорела.");
    }

    public String getMsgCrashCrashedTitle() {
        return getMessage("crash-crashed-title", "<red>КРАШ!");
    }

    public String getMsgCrashCrashedSub() {
        return getMessage("crash-crashed-sub", "<gray>Ставка сгорела. Множитель: {mult}x");
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Сообщения — КОЛЕСО
    // ──────────────────────────────────────────────────────────────────────────

    public String getMsgWheelWinChat() {
        return getMessage("wheel-win-chat",
                "<gradient:#52b788:#d8f3dc>Победа!</gradient> <#95d5b2>Колесо: {item} <white>({mult}x) <#95d5b2>Выигрыш: <white>{amount}");
    }

    public String getMsgWheelWinTitle() {
        return getMessage("wheel-win-title", "<gradient:#52b788:#d8f3dc>ПОБЕДА!</gradient>");
    }

    public String getMsgWheelWinSub() {
        return getMessage("wheel-win-sub", "{item} <white>➜ {amount}");
    }

    public String getMsgWheelLoseChat() {
        return getMessage("wheel-lose-chat",
                "<red>Проигрыш! <gray>Колесо: {item} — ставка сгорела.");
    }

    public String getMsgWheelLoseTitle() {
        return getMessage("wheel-lose-title", "<red>ПРОИГРЫШ");
    }

    public String getMsgWheelLoseSub() {
        return getMessage("wheel-lose-sub", "{item}");
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Сообщения — НАПЕРСТКИ
    // ──────────────────────────────────────────────────────────────────────────

    public String getMsgThimbleRemember() {
        return getMessage("thimblerig-remember",
                "<gradient:#52b788:#d8f3dc>Запомните котёл с алмазом!</gradient>");
    }

    public String getMsgThimbleChoose() {
        return getMessage("thimblerig-choose",
                "<#d8f3dc>Выберите котёл, под которым спрятан алмаз!");
    }

    public String getMsgThimbleWinChat() {
        return getMessage("thimblerig-win-chat",
                "<gradient:#52b788:#d8f3dc>Верно!</gradient> <#95d5b2>Выигрыш: <white>{amount} <gray>(x{mult})");
    }

    public String getMsgThimbleWinTitle() {
        return getMessage("thimblerig-win-title",
                "<gradient:#52b788:#d8f3dc>УГАДАЛИ!</gradient>");
    }

    public String getMsgThimbleWinSub() {
        return getMessage("thimblerig-win-sub", "<white>Выигрыш: {amount}");
    }

    public String getMsgThimbleLoseChat() {
        return getMessage("thimblerig-lose-chat",
                "<red>Не угадали! <gray>Алмаз был под другим котлом. Ставка сгорела.");
    }

    public String getMsgThimbleLoseTitle() {
        return getMessage("thimblerig-lose-title", "<red>НЕ УГАДАЛИ!");
    }

    public String getMsgThimbleLoseSub() {
        return getMessage("thimblerig-lose-sub", "<gray>Ставка сгорела.");
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Сообщения — СКАЧКИ
    // ──────────────────────────────────────────────────────────────────────────

    public String getMsgRacingBetPlaced() {
        return getMessage("racing-bet-placed",
                "<gradient:#52b788:#d8f3dc>Ставка принята!</gradient> <#95d5b2>Лошадь: {horse} <#95d5b2>| Ставка: <white>{amount}");
    }

    public String getMsgRacingStarted() {
        return getMessage("racing-started",
                "<gradient:#52b788:#d8f3dc>Гонка началась! Вперёд!</gradient>");
    }

    public String getMsgRacingWinChat() {
        return getMessage("racing-win-chat",
                "<gradient:#52b788:#d8f3dc>{horse} — {place}-е место!</gradient> <#95d5b2>x{mult} | Выигрыш: <white>{amount}");
    }

    public String getMsgRacingWinTitle() {
        return getMessage("racing-win-title",
                "<gradient:#52b788:#d8f3dc>{place}-е место!</gradient>");
    }

    public String getMsgRacingWinSub() {
        return getMessage("racing-win-sub", "{horse} <white>➜ {amount}");
    }

    public String getMsgRacingLoseChat() {
        return getMessage("racing-lose-chat",
                "<red>{horse} — {place}-е место. <gray>Ставка сгорела.");
    }

    public String getMsgRacingLoseTitle() {
        return getMessage("racing-lose-title", "<red>{place}-е место");
    }

    public String getMsgRacingLoseSub() {
        return getMessage("racing-lose-sub", "{horse} <gray>➜ проигрыш");
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Сообщения — КЛАД
    // ──────────────────────────────────────────────────────────────────────────

    public String getMsgTreasureClosed() {
        return getMessage("treasure-closed",
                "<red>Вы закрыли инвентарь! <gray>Ставка сгорела.");
    }

    public String getMsgTreasureBoardReveal() {
        return getMessage("treasure-board-reveal", "<gray>Под песком было: {board}");
    }

    public String getMsgTreasureDiamondChat() {
        return getMessage("treasure-diamond-chat",
                "<gradient:#52b788:#d8f3dc>Алмаз!</gradient> <#95d5b2>+{mult}x ➜ Итого: <white>{current}x <#95d5b2>| Потенциал: <white>{amount}");
    }

    public String getMsgTreasureIronChat() {
        return getMessage("treasure-iron-chat",
                "<#95d5b2>Железо! <gray>+{mult}x ➜ Итого: <white>{current}x <gray>| Потенциал: <white>{amount}");
    }

    public String getMsgTreasureTntChat() {
        return getMessage("treasure-tnt-chat",
                "<red>💥 ТНТ! <gray>Ставка сгорела. Множитель был: {current}x");
    }

    public String getMsgTreasureTntTitle() {
        return getMessage("treasure-tnt-title", "<red>ВЗРЫВ!");
    }

    public String getMsgTreasureTntSub() {
        return getMessage("treasure-tnt-sub", "<gray>Ставка {amount} сгорела.");
    }

    public String getMsgTreasureCashoutChat() {
        return getMessage("treasure-cashout-chat",
                "<gradient:#52b788:#d8f3dc>Клад забран!</gradient> <#95d5b2>x{current} | Выигрыш: <white>{amount}");
    }

    public String getMsgTreasureCashoutTitle() {
        return getMessage("treasure-cashout-title",
                "<gradient:#52b788:#d8f3dc>КЛАД НАЙДЕН!</gradient>");
    }

    public String getMsgTreasureCashoutSub() {
        return getMessage("treasure-cashout-sub", "<white>{current}x ➜ {amount}");
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Сообщения — МОНЕТКА
    // ──────────────────────────────────────────────────────────────────────────

    public String getMsgCoinflipWinChat() {
        return getMessage("coinflip-win-chat",
                "<gradient:#ffe259:#ffa751>Монетка!</gradient> <#95d5b2>Выпало: {side} <#95d5b2>| Выигрыш: <white>{amount}");
    }

    public String getMsgCoinflipWinTitle() {
        return getMessage("coinflip-win-title", "<gradient:#ffe259:#ffa751>ПОБЕДА!</gradient>");
    }

    public String getMsgCoinflipWinSub() {
        return getMessage("coinflip-win-sub", "{side} <white>➜ {amount}");
    }

    public String getMsgCoinflipLoseChat() {
        return getMessage("coinflip-lose-chat",
                "<red>Не повезло! <gray>Выпало: {side} — ставка сгорела.");
    }

    public String getMsgCoinflipLoseTitle() {
        return getMessage("coinflip-lose-title", "<red>ПРОИГРЫШ");
    }

    public String getMsgCoinflipLoseSub() {
        return getMessage("coinflip-lose-sub", "{side}");
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Параметры игр
    // ──────────────────────────────────────────────────────────────────────────

    public double getCrashMinBet()          { return cfg.getDouble("games.crash.min-bet", 1000.0); }
    public double getCrashStepChance()      { return cfg.getDouble("games.crash.crash-step-chance", 0.05); }
    public double getCrashMultiplierStep()  { return cfg.getDouble("games.crash.multiplier-step", 0.1); }
    public int    getCrashTickInterval()    { return cfg.getInt("games.crash.tick-interval", 20); }
    public String getCrashSoundTick()       { return cfg.getString("games.crash.sounds.tick",    "entity.experience_orb.pickup"); }
    public String getCrashSoundCashout()    { return cfg.getString("games.crash.sounds.cashout", "entity.player.levelup"); }
    public String getCrashSoundLose()       { return cfg.getString("games.crash.sounds.lose",    "entity.generic.explode"); }

    public double getWheelMinBet()              { return cfg.getDouble("games.wheel.min-bet", 1000.0); }
    public int    getWheelAnimationStartSpeed() { return cfg.getInt("games.wheel.animation-start-speed", 2); }
    public int    getWheelAnimationSteps()      { return cfg.getInt("games.wheel.animation-steps", 40); }
    public double getWheelItemChance(String item)     { return cfg.getDouble("games.wheel.items." + item + ".chance",     0.0); }
    public double getWheelItemMultiplier(String item) { return cfg.getDouble("games.wheel.items." + item + ".multiplier", 0.0); }
    public String getWheelSoundSpin()  { return cfg.getString("games.wheel.sounds.spin", "block.note_block.hat"); }
    public String getWheelSoundWin()   { return cfg.getString("games.wheel.sounds.win",  "entity.player.levelup"); }
    public String getWheelSoundLose()  { return cfg.getString("games.wheel.sounds.lose", "entity.villager.no"); }

    public double getThimblerigMinBet()        { return cfg.getDouble("games.thimblerig.min-bet", 1000.0); }
    public double getThimblerigWinMultiplier() { return cfg.getDouble("games.thimblerig.win-multiplier", 2.0); }
    public int    getThimblerigShuffleSteps()  { return cfg.getInt("games.thimblerig.shuffle-steps", 10); }
    public int    getThimblerigShuffleSpeed()  { return cfg.getInt("games.thimblerig.shuffle-speed", 15); }
    public int    getThimblerigRevealTicks()   { return cfg.getInt("games.thimblerig.reveal-ticks", 60); }
    public String getThimblerigSoundShuffle()  { return cfg.getString("games.thimblerig.sounds.shuffle", "block.barrel.open"); }
    public String getThimblerigSoundReveal()   { return cfg.getString("games.thimblerig.sounds.reveal",  "block.note_block.chime"); }
    public String getThimblerigSoundWin()      { return cfg.getString("games.thimblerig.sounds.win",     "entity.player.levelup"); }
    public String getThimblerigSoundLose()     { return cfg.getString("games.thimblerig.sounds.lose",    "entity.villager.no"); }

    public double getRacingMinBet()      { return cfg.getDouble("games.racing.min-bet", 1000.0); }
    public int    getRacingTickInterval(){ return cfg.getInt("games.racing.race-tick-interval", 10); }

    public double getRacingPlaceMultiplier(int place) {
        return switch (place) {
            case 1 -> cfg.getDouble("games.racing.place-multipliers.first",  2.0);
            case 2 -> cfg.getDouble("games.racing.place-multipliers.second", 1.5);
            case 3 -> cfg.getDouble("games.racing.place-multipliers.third",  1.0);
            case 4 -> cfg.getDouble("games.racing.place-multipliers.fourth", 0.5);
            default -> 0.0;
        };
    }

    public double getRacingHorseStepChance(String colorKey) {
        return cfg.getDouble("games.racing.horses." + colorKey + ".step-chance", 0.4);
    }

    public String getRacingHorseName(String colorKey) {
        return cfg.getString("games.racing.horses." + colorKey + ".display-name", colorKey);
    }

    public String getRacingSoundStart()  { return cfg.getString("games.racing.sounds.start",  "entity.horse.gallop"); }
    public String getRacingSoundFinish() { return cfg.getString("games.racing.sounds.finish", "entity.player.levelup"); }
    public String getRacingSoundLose()   { return cfg.getString("games.racing.sounds.lose",   "entity.villager.no"); }

    public double getTreasureMinBet()          { return cfg.getDouble("games.treasure.min-bet", 1000.0); }
    public int    getTreasureTntCount()        { return cfg.getInt("games.treasure.tnt-count", 2); }
    public int    getTreasureDiamondCount()    { return cfg.getInt("games.treasure.diamond-count", 3); }
    public double getTreasureDiamondMultiplier(){ return cfg.getDouble("games.treasure.diamond-multiplier", 2.0); }
    public double getTreasureIronMultiplier()  { return cfg.getDouble("games.treasure.iron-multiplier", 1.0); }
    public String getTreasureSoundDig()        { return cfg.getString("games.treasure.sounds.dig",       "block.sand.break"); }
    public String getTreasureSoundExplosion()  { return cfg.getString("games.treasure.sounds.explosion", "entity.generic.explode"); }
    public String getTreasureSoundWin()        { return cfg.getString("games.treasure.sounds.win",       "entity.player.levelup"); }

    public double getCoinflipMinBet()        { return cfg.getDouble("games.coinflip.min-bet", 1000.0); }
    public double getCoinflipWinChance()     { return cfg.getDouble("games.coinflip.win-chance", 40.0); }
    public double getCoinflipWinMultiplier() { return cfg.getDouble("games.coinflip.win-multiplier", 2.0); }
    public int    getCoinflipAnimationSteps(){ return cfg.getInt("games.coinflip.flip-animation-steps", 12); }
    public int    getCoinflipAnimationSpeed(){ return cfg.getInt("games.coinflip.flip-speed-ticks", 3); }
    public String getCoinflipSoundSpin()    { return cfg.getString("games.coinflip.sounds.spin", "block.wooden_button.click_on"); }
    public String getCoinflipSoundWin()     { return cfg.getString("games.coinflip.sounds.win",  "entity.player.levelup"); }
    public String getCoinflipSoundLose()    { return cfg.getString("games.coinflip.sounds.lose", "entity.villager.no"); }
    public String getCoinflipHeadsName()    { return cfg.getString("games.coinflip.sides.heads", "<gradient:#52b788:#74c69d>✦ ОРЁЛ ✦</gradient>"); }
    public String getCoinflipTailsName()    { return cfg.getString("games.coinflip.sides.tails", "<gradient:#ffadad:#ffd6a5>✦ РЕШКА ✦</gradient>"); }
}
