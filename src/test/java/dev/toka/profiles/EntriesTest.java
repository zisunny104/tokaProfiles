package dev.toka.profiles;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Set;
import org.junit.Test;

public class EntriesTest {
    @Test public void discordAdminHasAServerCategoryEntryWithoutPlayerUsePermission() {
        var entries = Entries.shown(Entries.ADMIN, "tokaDiscordLink"::equals, "tokaDiscordLink.admin"::equals);
        assertEquals(1, entries.size());
        assertEquals(Entries.Group.SERVER, entries.getFirst().group());
        assertEquals("discord admin", entries.getFirst().command());
    }
    @Test public void trainManagementIsUnderWorldAndRequiresTrainAdministration() {
        var entries=Entries.shown(Entries.ADMIN,"tokaTrain"::equals,"tokatrain.admin"::equals);
        assertEquals(1,entries.size());assertEquals(Entries.Group.WORLD,entries.getFirst().group());assertEquals("train admin",entries.getFirst().command());
        assertTrue(Entries.shown(Entries.ADMIN,"tokaTrain"::equals,"tokatrain.use"::equals).isEmpty());
    }
    @Test public void onlyRunningPluginsTheReaderMayUse() {
        assertTrue(Entries.shown(Entries.PLAYER, name -> false, node -> true).isEmpty());
        assertEquals(1, Entries.shown(Entries.PLAYER, Set.of("tokaPortal", "tokaShop")::contains, node -> false).size());
        assertEquals(1, Entries.shown(Entries.ADMIN, name -> true, Set.of("tokaShop.none", "tokashop.admin")::contains).size());
    }
}
