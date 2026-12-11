package me.rexsystems.rexKoth.config;

import me.rexsystems.rexKoth.koth.Schedule;
import me.rexsystems.rexKoth.util.Money;
import net.kyori.adventure.bossbar.BossBar;

import java.math.BigDecimal;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * One immutable read of config.yml. A reload swaps in a new instance.
 */
public record Settings(
        int captureSeconds,
        int maxDurationMinutes,
        boolean resetOnLeave,
        Set<String> ignoredGameModes,
        boolean compactNumbers,
        String currencyFormat,
        int topSize,
        DateTimeFormatter dateFormat,
        boolean scheduleEnabled,
        ZoneId timezone,
        int minPlayers,
        List<Long> announceBefore,
        Schedule schedule,
        BigDecimal rewardMoney,
        List<String> rewardCommands,
        boolean bossbarEnabled,
        boolean bossbarWorldOnly,
        BossBar.Color bossbarColor,
        BossBar.Color bossbarContestedColor,
        BossBar.Overlay bossbarOverlay,
        String bossbarIdle,
        String bossbarCapturing,
        String bossbarContested,
        boolean actionbarEnabled,
        String actionbarCapper,
        String actionbarContested,
        boolean broadcastCaptureStarted,
        boolean broadcastCaptureLost,
        boolean broadcastContested,
        String wandMaterial,
        String wandName,
        List<String> wandLore,
        Map<String, SoundSpec> sounds,
        Map<String, String> messages,
        List<String> help,
        List<String> adminHelp
) {

    public String money(BigDecimal amount) {
        String number = Money.format(amount, compactNumbers);
        String format = currencyFormat == null || currencyFormat.isBlank() ? "{amount}" : currencyFormat;
        return format.replace("{amount}", number);
    }

    public boolean ignoredGameMode(String mode) {
        return mode != null && ignoredGameModes.contains(mode.toUpperCase(Locale.ROOT));
    }

    public SoundSpec sound(String key) {
        return sounds.get(key.toLowerCase(Locale.ROOT));
    }

    public String message(String path) {
        return messages.getOrDefault(path, "");
    }

    public String prefix() {
        return message("prefix");
    }

    public String prefixed(String path) {
        return withPrefix(message(path));
    }

    public String withPrefix(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("<prefix>", prefix()).replace("{prefix}", prefix());
    }
}
