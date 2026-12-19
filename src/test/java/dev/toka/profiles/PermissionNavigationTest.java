package dev.toka.profiles;

import cn.nukkit.Player;
import cn.nukkit.Server;
import cn.nukkit.command.Command;
import cn.nukkit.command.SimpleCommandMap;
import cn.nukkit.plugin.Plugin;
import cn.nukkit.plugin.PluginManager;
import dev.toka.i18n.Messages;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import java.nio.file.Files;
import java.util.*;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class PermissionNavigationTest {
    @Test public void ordinaryAndLimitedAdministratorsSeeOnlyUsableLinks() {
        Fixture f = new Fixture();
        f.permissions.addAll(Set.of("tokaEconomy.balance", "tokashop.use", "tokaland.use", "tokaRewards.use", "tokaDiscordLink.use", "tokaSigns.guide"));
        assertEquals(7, Entries.shown(Entries.PLAYER, f.player).size());
        assertTrue(Entries.shown(Entries.ADMIN, f.player).isEmpty());
        f.permissions.add("tokashop.admin");
        assertEquals(List.of("shop admin"), Entries.shown(Entries.ADMIN, f.player).stream().map(Entries.Entry::command).toList());
        when(f.plugins.get("tokaShop").isEnabled()).thenReturn(false);
        assertTrue(Entries.shown(Entries.ADMIN, f.player).isEmpty());
        when(f.plugins.get("tokaShop").isEnabled()).thenReturn(true);
        f.commands.remove("shop");
        assertTrue(Entries.shown(Entries.ADMIN, f.player).isEmpty());
    }

    @SuppressWarnings("unchecked")
    @Test public void aLimitedAdminCanNavigateTheirCategoryButRevocationStopsTheAction() throws Exception {
        Fixture f = new Fixture(); f.permissions.add("tokashop.admin");
        Main main = mock(Main.class); when(main.getServer()).thenReturn(f.server);
        when(main.messages()).thenReturn(messages());
        Forms forms = mock(Forms.class);
        AdminWindows windows = new AdminWindows(main, forms, mock(Overview.class));
        windows.open(f.player);
        ArgumentCaptor<List<Forms.Item>> menus = ArgumentCaptor.forClass(List.class);
        verify(forms).menu(eq(f.player), anyString(), anyString(), menus.capture());
        assertEquals(2, menus.getValue().size());
        menus.getValue().get(1).action().accept(f.player);
        verify(forms, times(2)).menu(eq(f.player), anyString(), anyString(), menus.capture());
        var category = menus.getValue(); assertEquals(2, category.size());
        f.permissions.clear(); category.get(1).action().accept(f.player);
        verify(f.server, never()).dispatchCommand(any(), anyString());
    }

    @Test public void denyingTheProfilePermissionAlsoBlocksTheCompassEntry() throws Exception {
        Player player = mock(Player.class);
        Forms forms = mock(Forms.class);
        CityPass pass = new CityPass(mock(Main.class), messages(), forms, null, null);
        pass.menu(player); pass.ensureItem(player);
        verifyNoInteractions(forms);
        verify(player, never()).getInventory();
    }

    @SuppressWarnings("unchecked")
    @Test public void fullAdministratorsHaveShortReachableCategories() throws Exception {
        Fixture f = new Fixture();
        Entries.ADMIN.forEach(entry -> f.permissions.addAll(entry.permissions()));
        f.permissions.addAll(Set.of(AdminWindows.NOTE, AdminWindows.LEGACY));
        Main main = mock(Main.class); when(main.getServer()).thenReturn(f.server); when(main.messages()).thenReturn(messages());
        Forms forms = mock(Forms.class);
        new AdminWindows(main, forms, mock(Overview.class)).open(f.player);
        ArgumentCaptor<List<Forms.Item>> menus = ArgumentCaptor.forClass(List.class);
        verify(forms).menu(eq(f.player), anyString(), anyString(), menus.capture());
        var root = menus.getValue(); assertEquals(6, root.size());
        for (var item : root.subList(1, root.size())) {
            item.action().accept(f.player);
            verify(forms, atLeastOnce()).menu(eq(f.player), anyString(), anyString(), menus.capture());
            assertTrue(menus.getValue().size() <= 5);
            assertTrue(menus.getValue().size() > 1);
        }
        verify(f.server, never()).dispatchCommand(any(), anyString());
    }
    private Messages messages() throws Exception {
        return new Messages(getClass().getClassLoader(), Files.createTempDirectory("menu-permissions"), "zh-TW", ignored -> {});
    }

    private static class Fixture {
        final Player player = mock(Player.class);
        final Server server = mock(Server.class);
        final Set<String> permissions = new HashSet<>();
        final Map<String, Plugin> plugins = new HashMap<>();
        final Map<String, Command> commands = new HashMap<>();
        Fixture() {
            var manager = mock(PluginManager.class); var map = mock(SimpleCommandMap.class);
            when(player.getServer()).thenReturn(server); when(server.getPluginManager()).thenReturn(manager); when(server.getCommandMap()).thenReturn(map);
            when(player.hasPermission(anyString())).thenAnswer(call -> permissions.contains(call.getArgument(0)));
            var all = new ArrayList<>(Entries.PLAYER); all.addAll(Entries.ADMIN);
            for (var entry : all) {
                plugins.computeIfAbsent(entry.plugin(), name -> { var plugin = mock(Plugin.class); when(plugin.isEnabled()).thenReturn(true); return plugin; });
                commands.computeIfAbsent(entry.command().split(" ", 2)[0], name -> { var command = mock(Command.class); when(command.testPermissionSilent(player)).thenReturn(true); return command; });
            }
            when(manager.getPlugin(anyString())).thenAnswer(call -> plugins.get(call.getArgument(0)));
            when(map.getCommand(anyString())).thenAnswer(call -> commands.get(call.getArgument(0)));
        }
    }
}
