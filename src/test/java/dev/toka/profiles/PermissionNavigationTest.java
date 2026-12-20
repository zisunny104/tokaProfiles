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
            assertTrue(menus.getValue().size() <= 6);
            assertTrue(menus.getValue().size() > 1);
        }
        verify(f.server, never()).dispatchCommand(any(), anyString());
    }
    @Test public void everyCityPassEntryRechecksPluginPermissionAndCommandAvailability() {
        var all=new ArrayList<>(Entries.PLAYER);all.addAll(Entries.ADMIN);
        for(var entry:all){
            Fixture f=new Fixture();f.permissions.addAll(entry.permissions());
            assertEquals(List.of(entry),Entries.shown(List.of(entry),f.player));
            when(f.plugins.get(entry.plugin()).isEnabled()).thenReturn(false);assertTrue(Entries.shown(List.of(entry),f.player).isEmpty());
            when(f.plugins.get(entry.plugin()).isEnabled()).thenReturn(true);
            String root=entry.command().split(" ",2)[0];var command=f.commands.get(root);
            when(command.testPermissionSilent(f.player)).thenReturn(false);assertTrue(Entries.shown(List.of(entry),f.player).isEmpty());
            when(command.testPermissionSilent(f.player)).thenReturn(true);
            f.commands.remove(root);assertTrue(Entries.shown(List.of(entry),f.player).isEmpty());f.commands.put(root,command);
            if(!entry.permissions().isEmpty()){f.permissions.clear();assertTrue(Entries.shown(List.of(entry),f.player).isEmpty());}
        }
    }
    @Test public void oldTrainCommandsAndConflictingPluginCommandsAreNotOffered() {
        Fixture f=new Fixture();f.permissions.add("tokatrain.admin");
        var entry=Entries.ADMIN.stream().filter(value->value.plugin().equals("tokaTrain")).findFirst().orElseThrow();
        assertEquals(List.of(entry),Entries.shown(List.of(entry),f.player));
        var command=f.commands.get("train");when(command.getCommandParameters()).thenReturn(Map.of());
        assertTrue(Entries.shown(List.of(entry),f.player).isEmpty());
        Fixture conflict=new Fixture();conflict.permissions.add("tokatrain.admin");
        when(((cn.nukkit.command.PluginIdentifiableCommand)conflict.commands.get("train")).getPlugin()).thenReturn(mock(Plugin.class));
        assertTrue(Entries.shown(List.of(entry),conflict.player).isEmpty());
    }
    @SuppressWarnings("unchecked")
    @Test public void homeShowsEveryAvailableEntryWithoutCloseOrPageButtons() throws Exception {
        Fixture f=new Fixture();f.permissions.add("tokaProfiles.self");f.permissions.add(CollectionWindow.PERMISSION);f.permissions.add(AdminWindows.NOTE);
        Entries.PLAYER.forEach(entry->f.permissions.addAll(entry.permissions()));
        Main main=mock(Main.class);when(main.getServer()).thenReturn(f.server);
        Forms forms=mock(Forms.class);Messages text=messages();
        new CityPass(main,text,forms,mock(Overview.class),mock(AdminWindows.class)).menu(f.player);
        ArgumentCaptor<List<Forms.Item>> entries=ArgumentCaptor.forClass(List.class);
        verify(forms).menu(eq(f.player),eq(text.text("citypass.main.title")),eq(""),entries.capture());
        assertEquals(12,entries.getValue().size());
        assertEquals(text.text(Entries.PLAYER.getFirst().key()),entries.getValue().getFirst().label());
        for(var item:entries.getValue()){
            assertNotEquals(text.text("citypass.close"),item.label());
            assertNotEquals(text.text("ui.previousPage"),item.label());
            assertNotEquals(text.text("ui.nextPage"),item.label());
        }
    }
    @SuppressWarnings("unchecked")
    @Test public void revokedCityPassPermissionBlocksAnAlreadyOpenHomeEntry() throws Exception {
        Fixture f=new Fixture();f.permissions.add("tokaProfiles.self");Main main=mock(Main.class);when(main.getServer()).thenReturn(f.server);
        Forms forms=mock(Forms.class);
        new CityPass(main,messages(),forms,mock(Overview.class),mock(AdminWindows.class)).menu(f.player);
        ArgumentCaptor<List<Forms.Item>> entries=ArgumentCaptor.forClass(List.class);
        verify(forms).menu(eq(f.player),anyString(),eq(""),entries.capture());
        f.permissions.remove("tokaProfiles.self");entries.getValue().getFirst().action().accept(f.player);
        verify(f.server,never()).dispatchCommand(any(),anyString());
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
                commands.computeIfAbsent(entry.command().split(" ", 2)[0], name -> { cn.nukkit.command.PluginCommand<Plugin> command = mock(cn.nukkit.command.PluginCommand.class); when(command.getPlugin()).thenReturn(plugins.get(entry.plugin())); when(command.testPermissionSilent(player)).thenReturn(true); return command; });
            }
            Map<String,Set<String>> actions=new HashMap<>();
            for(var entry:all){String[] parts=entry.command().split(" ",3);if(parts.length>1)actions.computeIfAbsent(parts[0],ignored->new LinkedHashSet<>()).add(parts[1]);}
            for(var entry:commands.entrySet()){
                var words=new ArrayList<>(actions.getOrDefault(entry.getKey(),Set.of()));
                var parameter=cn.nukkit.command.data.CommandParameter.newEnum("action",new cn.nukkit.command.data.CommandEnum("Fixture_"+entry.getKey(),words));
                when(entry.getValue().getCommandParameters()).thenReturn(Map.of("actions",new cn.nukkit.command.data.CommandParameter[]{parameter}));
            }
            when(manager.getPlugin(anyString())).thenAnswer(call -> plugins.get(call.getArgument(0)));
            when(map.getCommand(anyString())).thenAnswer(call -> commands.get(call.getArgument(0)));
        }
    }
}
