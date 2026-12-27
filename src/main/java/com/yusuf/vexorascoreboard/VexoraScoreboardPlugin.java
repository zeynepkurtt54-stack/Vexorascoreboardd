package com.yusuf.vexorascoreboard;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.ScoreboardManager;
import org.bukkit.scoreboard.Team;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class VexoraScoreboardPlugin extends JavaPlugin implements Listener {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM HH:mm");
    private static final String[] ENTRY_KEYS = {
            "\u00A70", "\u00A71", "\u00A72", "\u00A73", "\u00A74", "\u00A75",
            "\u00A76", "\u00A77", "\u00A78", "\u00A79", "\u00A7a", "\u00A7b"
    };

    private final Set<UUID> hiddenPlayers = new HashSet<>();
    private final Map<UUID, Integer> kills = new HashMap<>();
    private final Map<UUID, Integer> deaths = new HashMap<>();
    private final Map<UUID, Integer> minedBlocks = new HashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Bukkit.getPluginManager().registerEvents(this, this);

        for (Player player : Bukkit.getOnlinePlayers()) {
            applyScoreboard(player);
        }

        Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (!hiddenPlayers.contains(player.getUniqueId())) {
                    applyScoreboard(player);
                }
            }
        }, 40L, 40L);
    }

    @Override
    public void onDisable() {
        ScoreboardManager manager = Bukkit.getScoreboardManager();
        if (manager == null) {
            return;
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.setScoreboard(manager.getMainScoreboard());
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("vscore")) {
            return false;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Bu komut sadece oyuncular icindir.", NamedTextColor.RED));
            return true;
        }

        UUID uuid = player.getUniqueId();
        ScoreboardManager manager = Bukkit.getScoreboardManager();
        if (hiddenPlayers.contains(uuid)) {
            hiddenPlayers.remove(uuid);
            applyScoreboard(player);
            player.sendMessage(Component.text("Vexora Scoreboard acildi.", NamedTextColor.AQUA));
        } else {
            hiddenPlayers.add(uuid);
            if (manager != null) {
                player.setScoreboard(manager.getMainScoreboard());
            }
            player.sendMessage(Component.text("Vexora Scoreboard kapatildi.", NamedTextColor.GRAY));
        }
        return true;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (!hiddenPlayers.contains(player.getUniqueId())) {
            Bukkit.getScheduler().runTaskLater(this, () -> {
                if (player.isOnline()) {
                    applyScoreboard(player);
                }
            }, 10L);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        hiddenPlayers.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        Material type = event.getBlock().getType();
        if (type == Material.DIAMOND_ORE || type == Material.DEEPSLATE_DIAMOND_ORE
                || type == Material.GOLD_ORE || type == Material.DEEPSLATE_GOLD_ORE
                || type == Material.IRON_ORE || type == Material.DEEPSLATE_IRON_ORE
                || type == Material.OBSIDIAN || type == Material.CRYING_OBSIDIAN) {
            UUID uuid = event.getPlayer().getUniqueId();
            minedBlocks.put(uuid, minedBlocks.getOrDefault(uuid, 0) + 1);
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        deaths.put(victim.getUniqueId(), deaths.getOrDefault(victim.getUniqueId(), 0) + 1);

        Player killer = victim.getKiller();
        if (killer != null && !killer.equals(victim)) {
            kills.put(killer.getUniqueId(), kills.getOrDefault(killer.getUniqueId(), 0) + 1);
        }
    }

    private void applyScoreboard(Player player) {
        ScoreboardManager manager = Bukkit.getScoreboardManager();
        if (manager == null) {
            return;
        }

        Scoreboard board = manager.getNewScoreboard();
        Component title = Component.text("VexoraTrap", NamedTextColor.AQUA, TextDecoration.BOLD);

        Objective obj = board.registerNewObjective("vexora_sb", Criteria.DUMMY, title);
        obj.setDisplaySlot(DisplaySlot.SIDEBAR);

        UUID uuid = player.getUniqueId();
        int k = kills.getOrDefault(uuid, 0);
        int d = deaths.getOrDefault(uuid, 0);
        int mined = minedBlocks.getOrDefault(uuid, 0);
        int ping = Math.max(0, player.getPing());
        String dateText = LocalDateTime.now().format(DATE_FORMAT);
        String ipText = getConfig().getString("server-ip", "vexorapvp.gamesrv.top");
        String rankText = getConfig().getString("default-rank", "Kurucu");
        String clanText = getConfig().getString("default-clan", "-");

        List<Component> lines = List.of(
                Component.text("  Network", NamedTextColor.DARK_AQUA, TextDecoration.BOLD),
                Component.text("▬▬▬▬▬▬▬▬▬▬▬▬▬▬", NamedTextColor.DARK_AQUA),
                Component.text("Oyuncu: ", NamedTextColor.GRAY).append(Component.text(player.getName(), NamedTextColor.WHITE)),
                Component.text("Rütbe: ", NamedTextColor.GRAY).append(Component.text(rankText, NamedTextColor.GOLD)),
                Component.text("Klan: ", NamedTextColor.GRAY).append(Component.text(clanText, NamedTextColor.RED)),
                Component.text("▬▬▬▬▬▬▬▬▬▬▬▬▬▬", NamedTextColor.DARK_AQUA),
                Component.text("K/D: ", NamedTextColor.GRAY)
                        .append(Component.text(String.valueOf(k), NamedTextColor.GREEN))
                        .append(Component.text("/", NamedTextColor.DARK_GRAY))
                        .append(Component.text(String.valueOf(d), NamedTextColor.RED)),
                Component.text("Kazılan: ", NamedTextColor.GRAY).append(Component.text(String.valueOf(mined), NamedTextColor.AQUA)),
                Component.text("Ping: ", NamedTextColor.GRAY).append(Component.text(ping + "ms", NamedTextColor.GREEN)),
                Component.text("▬▬▬▬▬▬▬▬▬▬▬▬▬▬", NamedTextColor.DARK_AQUA),
                Component.text("Tarih: ", NamedTextColor.GRAY).append(Component.text(dateText, NamedTextColor.WHITE)),
                Component.text(ipText, NamedTextColor.AQUA)
        );

        int score = lines.size();
        for (int i = 0; i < lines.size(); i++) {
            String entry = ENTRY_KEYS[i % ENTRY_KEYS.length];
            Team team = board.registerNewTeam("line_" + i);
            team.prefix(lines.get(i));
            team.addEntry(entry);
            obj.getScore(entry).setScore(score--);
        }

        player.setScoreboard(board);
    }
}
