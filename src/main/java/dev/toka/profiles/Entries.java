package dev.toka.profiles;

import cn.nukkit.Player;
import java.util.List;

/** The city pass entries that lead to other plugins: each shows only while its plugin runs and the player may use it. */
final class Entries {
    enum Group { WORLD, ECONOMY, DISPLAY, SERVER }

    /** permissions: any one is enough; none means everyone. */
    record Entry(String key, String icon, String plugin, String command, List<String> permissions, Group group) {}

    static final List<Entry> PLAYER = List.of(
            entry("citypass.main.teleport", "textures/items/compass_item", "tokaPortal", "portal menu"),
            entry("citypass.main.wallet", "textures/items/gold_ingot", "tokaEconomy", "balance", "tokaEconomy.balance"),
            entry("citypass.main.shop", "textures/items/emerald", "tokaShop", "shop menu", "tokashop.use"),
            entry("citypass.main.land", "textures/items/map_filled", "tokaLand", "land menu", "tokaland.use"),
            entry("citypass.main.rewards", "textures/items/nether_star", "tokaRewards", "reward menu", "tokaRewards.use"),
            entry("citypass.main.discord", "textures/items/paper", "tokaDiscordLink", "discord menu", "tokaDiscordLink.use"),
            entry("citypass.main.signs", "textures/items/sign", "tokaSigns", "sign menu", "tokaSigns.guide"));

    static final List<Entry> ADMIN = List.of(
            entry(Group.WORLD, "ui.admin.btnRegions", "textures/items/map_filled", "tokaRegions", "region menu", "tokaregions.admin"),
            entry(Group.WORLD, "ui.admin.btnProtect", "textures/items/iron_chestplate", "tokaProtect", "protect admin", "tokaprotect.admin", "toka.identity.admin"),
            entry(Group.WORLD, "ui.admin.btnLand", "textures/items/map_filled", "tokaLand", "land menu", "tokaland.admin"),
            entry(Group.DISPLAY, "ui.admin.btnSigns", "textures/items/sign", "tokaSigns", "sign admin", "tokaSigns.manage", "tokaSigns.admin"),
            entry(Group.DISPLAY, "ui.admin.btnBoards", "textures/items/sign", "tokaSigns", "sign boards", "tokaSigns.boards", "tokaSigns.admin"),
            entry(Group.DISPLAY, "ui.admin.btnAnnounce", "textures/items/paper", "tokaDisplay", "display admin", "tokaDisplay.broadcast.manage", "tokaDisplay.motd.manage"),
            entry(Group.ECONOMY, "ui.admin.btnEconomy", "textures/items/gold_ingot", "tokaEconomy", "economy admin", "tokaEconomy.admin"),
            entry(Group.ECONOMY, "ui.admin.btnRewards", "textures/items/nether_star", "tokaRewards", "reward admin", "tokaRewards.admin"),
            entry(Group.ECONOMY, "ui.admin.btnShop", "textures/items/emerald", "tokaShop", "shop admin", "tokashop.admin"),
            entry(Group.WORLD, "ui.admin.btnWorlds", "textures/items/compass_item", "tokaWorlds", "world admin", "tokaWorlds.admin"),
            entry(Group.WORLD, "trainManagementEntry", "textures/items/minecart_normal", "tokaTrain", "train admin", "tokatrain.admin"),
            entry(Group.SERVER, "menuDiscordAdmin", "textures/items/paper", "tokaDiscordLink", "discord admin", "tokaDiscordLink.admin"),
            entry(Group.SERVER, "ui.admin.btnServer", "textures/items/clock_item", "tokaAnchor", "anchor admin", "tokaanchor.admin"));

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
            if (command == null || !command.testPermissionSilent(player)) return false;
            var owner = plugins.getPlugin(entry.plugin());
            if (owner == null || !owner.isEnabled()) return false;
            if (command instanceof cn.nukkit.command.PluginIdentifiableCommand identified) {
                if (identified.getPlugin() != owner) return false;
            } else if (command.getClass().getClassLoader() != owner.getClass().getClassLoader()) return false;
            String[] parts = entry.command().split(" ", 3);
            if (parts.length == 1) return true;
            return command.getCommandParameters().values().stream().anyMatch(parameters -> parameters.length > 0
                    && parameters[0].enumData != null && parameters[0].enumData.getValues().contains(parts[1]));
        }).toList();
    }
}
