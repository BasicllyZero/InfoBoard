package com.example.infoboard;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class InfoBoardPlugin extends JavaPlugin implements Listener {
    private static final int MAX_LINES = 15;
    private static final int TEAM_PART_LIMIT = 16;

    // These counters are intentionally session-only; they reset after a server restart.
    private final Map<UUID, Integer> kills = new HashMap<UUID, Integer>();
    private final Map<UUID, Integer> deaths = new HashMap<UUID, Integer>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Bukkit.getPluginManager().registerEvents(this, this);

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
        UUID victimId = victim.getUniqueId();
        deaths.put(victimId, deaths.containsKey(victimId) ? deaths.get(victimId) + 1 : 1);

        Player killer = victim.getKiller();
        if (killer != null) {
            UUID killerId = killer.getUniqueId();
            kills.put(killerId, kills.containsKey(killerId) ? kills.get(killerId) + 1 : 1);
        }
    }

    private void createBoard(Player player) {
        Scoreboard board = Bukkit.getScoreboardManager().getNewScoreboard();
        String title = color(getConfig().getString("title", "&6&lSERVER"));
        Objective objective = board.registerNewObjective("infoboard", "dummy", title);
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);

        int count = lineCount();
        for (int i = 0; i < count; i++) {
            Team team = board.registerNewTeam("line" + i);
            String entry = entryFor(i);
            team.addEntry(entry);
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
            String line = i < lines.size() ? lines.get(i) : "";
            setLineText(team, color(fill(line, player)));
        }
    }

    private void setLineText(Team team, String text) {
        if (text.length() <= TEAM_PART_LIMIT) {
            team.setPrefix(text);
            team.setSuffix("");
            return;
        }

        int split = TEAM_PART_LIMIT;
        if (text.charAt(split - 1) == ChatColor.COLOR_CHAR) {
            split--;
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
        return line
                .replace("{server}", getConfig().getString("server-name", "Server"))
                .replace("{name}", player.getName())
                .replace("{health}", String.valueOf((int) Math.ceil(player.getHealth())))
                .replace("{world}", player.getWorld().getName())
                .replace("{online}", String.valueOf(Bukkit.getOnlinePlayers().size()))
                .replace("{max}", String.valueOf(Bukkit.getMaxPlayers()))
                .replace("{x}", String.valueOf(loc.getBlockX()))
                .replace("{y}", String.valueOf(loc.getBlockY()))
                .replace("{z}", String.valueOf(loc.getBlockZ()))
                .replace("{kills}", String.valueOf(kills.containsKey(player.getUniqueId()) ? kills.get(player.getUniqueId()) : 0))
                .replace("{deaths}", String.valueOf(deaths.containsKey(player.getUniqueId()) ? deaths.get(player.getUniqueId()) : 0));
    }

    private String entryFor(int index) {
        return ChatColor.values()[index].toString();
    }

    private int lineCount() {
        return Math.min(getConfig().getStringList("lines").size(), MAX_LINES);
    }

    private String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text == null ? "" : text);
    }
}
