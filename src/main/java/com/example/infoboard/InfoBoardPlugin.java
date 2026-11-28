package com.example.infoboard;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class InfoBoardPlugin extends JavaPlugin implements Listener {

    private static final int MAX_LINES = 15;
    private static final int TEAM_PART_LIMIT = 16; // max prefix/suffix length in 1.12.2

    // Kills and deaths are kept in memory, so they reset when the server restarts
    private final Map<UUID, Integer> kills = new HashMap<>();
    private final Map<UUID, Integer> deaths = new HashMap<>();

    // Null if Essentials is not installed
    private Plugin essentials;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Bukkit.getPluginManager().registerEvents(this, this);

        essentials = Bukkit.getPluginManager().getPlugin("Essentials");
        if (essentials == null) {
            getLogger().info("Essentials not found, {money} will show N/A");
        }

        // Give a board to anyone already online (e.g. after a /reload)
        for (Player player : Bukkit.getOnlinePlayers()) {
            createBoard(player);
        }

        long interval = Math.max(1L, getConfig().getLong("update-interval-ticks", 20L));
        new BukkitRunnable() {
            @Override
            public void run() {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    updateBoard(player);
                }
            }
        }.runTaskTimer(this, 20L, interval);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        createBoard(event.getPlayer());
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        deaths.merge(victim.getUniqueId(), 1, Integer::sum);

        Player killer = victim.getKiller();
        if (killer != null) {
            kills.merge(killer.getUniqueId(), 1, Integer::sum);
        }
    }

    private void createBoard(Player player) {
        Scoreboard board = Bukkit.getScoreboardManager().getNewScoreboard();
        String title = color(getConfig().getString("title", "&6&lSERVER"));

        Objective objective = board.registerNewObjective("infoboard", "dummy");
        objective.setDisplayName(title);
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);

        int count = lineCount();
        for (int i = 0; i < count; i++) {
            Team team = board.registerNewTeam("line" + i);
            String entry = entryFor(i);
            team.addEntry(entry);
            // Higher score sits higher on the sidebar
            objective.getScore(entry).setScore(count - i);
        }

        player.setScoreboard(board);
        updateBoard(player);
    }

    private void updateBoard(Player player) {
        Scoreboard board = player.getScoreboard();
        List<String> lines = getConfig().getStringList("lines");
        int count = lineCount();

        for (int i = 0; i < count; i++) {
            Team team = board.getTeam("line" + i);
            if (team == null) {
                continue;
            }
            setLineText(team, color(fill(lines.get(i), player)));
        }
    }

    // Each line is a team's prefix + suffix, so the text can be longer than 16 characters
    private void setLineText(Team team, String text) {
        if (text.length() <= TEAM_PART_LIMIT) {
            team.setPrefix(text);
            team.setSuffix("");
            return;
        }

        int split = TEAM_PART_LIMIT;
        if (text.charAt(split - 1) == ChatColor.COLOR_CHAR) {
            split--; // don't cut a color code in half
        }

        String prefix = text.substring(0, split);
        String suffix = ChatColor.getLastColors(prefix) + text.substring(split);

        if (suffix.length() > TEAM_PART_LIMIT) {
            suffix = suffix.substring(0, TEAM_PART_LIMIT);
            if (suffix.charAt(suffix.length() - 1) == ChatColor.COLOR_CHAR) {
                suffix = suffix.substring(0, suffix.length() - 1);
            }
        }

        team.setPrefix(prefix);
        team.setSuffix(suffix);
    }

    private String fill(String line, Player player) {
        Location loc = player.getLocation();
        int killCount = kills.getOrDefault(player.getUniqueId(), 0);
        int deathCount = deaths.getOrDefault(player.getUniqueId(), 0);

        return line
                .replace("{server}", getConfig().getString("server-name", "Server"))
                .replace("{name}", player.getName())
                .replace("{health}", String.valueOf((int) Math.ceil(player.getHealth())))
                .replace("{money}", getMoney(player))
                .replace("{world}", player.getWorld().getName())
                .replace("{online}", String.valueOf(Bukkit.getOnlinePlayers().size()))
                .replace("{max}", String.valueOf(Bukkit.getMaxPlayers()))
                .replace("{x}", String.valueOf(loc.getBlockX()))
                .replace("{y}", String.valueOf(loc.getBlockY()))
                .replace("{z}", String.valueOf(loc.getBlockZ()))
                .replace("{kills}", String.valueOf(killCount))
                .replace("{deaths}", String.valueOf(deathCount));
    }

    // Reads the player's balance from Essentials, e.g. "1250.00".
    // Uses reflection so the plugin builds without the Essentials library.
    private String getMoney(Player player) {
        if (essentials == null) {
            return "N/A";
        }
        try {
            Method getUser = essentials.getClass().getMethod("getUser", Player.class);
            Object user = getUser.invoke(essentials, player);
            if (user == null) {
                return "0.00";
            }
            Method getMoney = user.getClass().getMethod("getMoney");
            Object value = getMoney.invoke(user);
            if (value instanceof BigDecimal) {
                return ((BigDecimal) value).setScale(2, RoundingMode.HALF_UP).toPlainString();
            }
            return String.valueOf(value);
        } catch (Exception e) {
            return "N/A";
        }
    }

    // A unique, invisible entry for each line (the color codes themselves)
    private String entryFor(int index) {
        return ChatColor.values()[index].toString();
    }

    private int lineCount() {
        return Math.min(getConfig().getStringList("lines").size(), MAX_LINES);
    }

    private String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }
}