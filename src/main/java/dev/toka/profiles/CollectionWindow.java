package dev.toka.profiles;

import cn.nukkit.Player;
import java.util.*;

final class CollectionWindow {
    static final String PERMISSION = "tokaProfiles.title.collection";
    private final Main plugin;
    private final Forms forms;
    CollectionWindow(Main plugin, Forms forms) { this.plugin = plugin; this.forms = forms; }
    private String text(String key, Object... args) { return plugin.messages().text("collection." + key, args); }
    private boolean allowed(Player player) {
        if (player.isOnline() && player.hasPermission("tokaProfiles.self") && player.hasPermission(PERMISSION)) return true;
        player.sendMessage(text("denied")); return false;
    }
    void open(Player player) {
        if (!allowed(player)) return;
        try {
            var profile = plugin.profiles().find(player.getUniqueId()).orElseThrow();
            List<Forms.Item> items = new ArrayList<>();
            items.add(Forms.Item.of(text("none"), null, p -> choose(p, "none")));
            TitleCollection.owned(profile).forEach((id, name) -> items.add(Forms.Item.of(name + " [" + id + "]", null, p -> choose(p, id))));
            forms.paged(player, text("title"), text("current", profile.title().isEmpty() ? text("none") : profile.title()), items, 0,
                    Forms.Item.of(text("back"), null, p -> plugin.getServer().dispatchCommand(p, "profile menu")), text("previous"), text("next"), this::allowed);
        } catch (RuntimeException error) { player.sendMessage(text("failed")); }
    }
    void choose(Player player, String id) {
        if (!allowed(player)) return;
        plugin.profiles().selectCollectedTitle(player.getUniqueId(), id).whenComplete((done, error) ->
                plugin.getServer().getScheduler().scheduleTask(plugin, () -> {
                    if (!allowed(player)) return;
                    player.sendMessage(text(error == null ? "selected" : "failed"));
                    player.sendCommandData();
                    open(player);
                }));
    }
}
