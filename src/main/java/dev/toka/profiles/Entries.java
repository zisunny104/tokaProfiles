package dev.toka.profiles;

import cn.nukkit.Player;
import java.util.List;

/** The city pass entries that lead to other plugins: each shows only while its plugin runs and the player may use it. */
final class Entries {
    enum Group { WORLD, ECONOMY, DISPLAY, SERVER }

    /** permissions: any one is enough; none means everyone. */
    record Entry(String key, String icon, String plugin, String command, List<String> permissions, Group group) {}

    static final List<Entry> PLAYER = List.of(
            entry("citypass.main.teleport", "textures/items/compass_item", "tokaPortal", "portal"),
            entry("citypass.main.wallet", "textures/items/gold_ingot", "tokaEconomy", "balance", "tokaEconomy.balance"),
            entry("citypass.main.shop", "textures/items/emerald", "tokaShop", "shop", "tokashop.use"),
            entry("citypass.main.land", "textures/items/map_filled", "tokaLand", "land menu", "tokaland.use"),
            entry("citypass.main.rewards", "textures/items/nether_star", "tokaRewards", "reward", "tokaRewards.use"),
            entry("citypass.main.discord", "textures/items/paper", "tokaDiscordLink", "discord", "tokaDiscordLink.use"),
            entry("citypass.main.signs", "textures/items/sign", "tokaSigns", "sign guide", "tokaSigns.guide"));

    static final List<Entry> ADMIN = List.of(
            entry(Group.WORLD, "ui.admin.btnRegions", "textures/items/map_filled", "tokaRegions", "region menu", "tokaregions.admin"),
            entry(Group.WORLD, "ui.admin.btnProtect", "textures/items/iron_chestplate", "tokaProtect", "protect menu", "tokaprotect.admin", "toka.identity.admin"),
            entry(Group.WORLD, "ui.admin.btnLand", "textures/items/map_filled", "tokaLand", "land menu", "tokaland.admin"),
            entry(Group.DISPLAY, "ui.admin.btnSigns", "textures/items/sign", "tokaSigns", "sign menu", "tokaSigns.manage", "tokaSigns.admin"),
            entry(Group.DISPLAY, "ui.admin.btnBoards", "textures/items/sign", "tokaSigns", "sign boards", "tokaSigns.boards", "tokaSigns.admin"),
            entry(Group.DISPLAY, "ui.admin.btnAnnounce", "textures/items/paper", "tokaDisplay", "display", "tokaDisplay.broadcast.manage", "tokaDisplay.motd.manage"),
            entry(Group.ECONOMY, "ui.admin.btnEconomy", "textures/items/gold_ingot", "tokaEconomy", "economy menu", "tokaEconomy.admin"),
            entry(Group.ECONOMY, "ui.admin.btnRewards", "textures/items/nether_star", "tokaRewards", "reward admin", "tokaRewards.admin"),
            entry(Group.ECONOMY, "ui.admin.btnShop", "textures/items/emerald", "tokaShop", "shop admin", "tokashop.admin"),
            entry(Group.WORLD, "ui.admin.btnWorlds", "textures/items/compass_item", "tokaWorlds", "world menu", "tokaWorlds.admin"),
            entry(Group.SERVER, "menuDiscordAdmin", "textures/items/paper", "tokaDiscordLink", "discord status", "tokaDiscordLink.admin"),
            entry(Group.SERVER, "ui.admin.btnServer", "textures/items/clock_item", "tokaAnchor", "anchor", "tokaanchor.admin"));

    private Entries() {}

    private static Entry entry(String key, String icon, String plugin, String command, String... permissions) {
        return new Entry(key, icon, plugin, command, List.of(permissions), null);
    }

    private static Entry entry(Group group, String key, String icon, String plugin, String command, String... permissions) {
        return new Entry(key, icon, plugin, command, List.of(permissions), group);
    }

    static List<Entry> shown(Group group, Player player) {
        return shown(ADMIN, player).stream().filter(entry -> entry.group() == group).toList();
    }

    static List<Entry> shown(List<Entry> entries, java.util.function.Predicate<String> running, java.util.function.Predicate<String> may) {
        return entries.stream().filter(e -> running.test(e.plugin()) && (e.permissions().isEmpty() || e.permissions().stream().anyMatch(may))).toList();
    }

    static List<Entry> shown(List<Entry> entries, Player player) {
        var plugins = player.getServer().getPluginManager();
        return shown(entries, name -> {
            var found = plugins.getPlugin(name);
            return found != null && found.isEnabled();
        }, player::hasPermission).stream().filter(entry -> {
            var command = player.getServer().getCommandMap().getCommand(entry.command().split(" ", 2)[0]);
            return command != null && command.testPermissionSilent(player);
        }).toList();
    }
}
