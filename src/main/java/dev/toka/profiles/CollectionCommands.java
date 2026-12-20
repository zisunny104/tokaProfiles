package dev.toka.profiles;

import cn.nukkit.Player;
import cn.nukkit.command.data.*;
import java.util.*;

final class CollectionCommands {
    static CommandDataVersions prepare(Player player, CommandDataVersions data, Main plugin) {
        if (data == null) return null;
        Set<String> words = new HashSet<>(List.of("help"));
        if (player.hasPermission("tokaProfiles.self")) words.add("menu");
        if (player.hasPermission("tokaProfiles.title.self")) words.add("mytitle");
        if (player.hasPermission("tokaProfiles.title.admin")) words.addAll(List.of("title", "titles"));
        if (player.hasPermission("tokaProfiles.note")) words.add("note");
        if (player.hasPermission("tokaProfiles.legacy")) words.add("legacy");
        if (player.hasPermission("tokaProfiles.admin")) words.add("plan");
        if (AdminWindows.allowed(player)) words.add("admin");
        boolean collection = player.hasPermission(CollectionWindow.PERMISSION);
        if (collection) words.addAll(List.of("collection", "select"));
        for (var version : data.versions) {
            Map<String, CommandOverload> fresh = new LinkedHashMap<>();
            version.overloads.forEach((key, overload) -> {
                var p = overload.input.parameters;
                if (p.length == 0) { fresh.put(key, overload); return; }
                if (p[0].enumData == null) { if (player.hasPermission("tokaProfiles.note")) fresh.put(key, overload); return; }
                if (p[0].enumData.getValues().stream().anyMatch(words::contains)) fresh.put(key, overload);
            });
            if (collection) {
                List<String> ids = new ArrayList<>(); ids.add("none");
                try { plugin.profiles().find(player.getUniqueId()).ifPresent(profile -> ids.addAll(TitleCollection.owned(profile).keySet())); } catch (IllegalStateException ignored) {}
                var overload = new CommandOverload(); overload.input.parameters = new CommandParameter[]{
                        CommandParameter.newEnum("action", new CommandEnum("TokaProfileSelect", List.of("select"))),
                        CommandParameter.newEnum("ID", new CommandEnum("TokaProfileOwnedTitles", ids))};
                fresh.put("ownedTitles", overload);
            }
            version.overloads = fresh;
        }
        return data;
    }
}
