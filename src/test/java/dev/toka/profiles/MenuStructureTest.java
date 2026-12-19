package dev.toka.profiles;

import dev.toka.i18n.Messages;
import org.junit.Test;
import java.nio.file.Files;
import java.util.*;
import static org.junit.Assert.*;

public class MenuStructureTest {
    @Test public void allAdministrativeLinksHaveACategoryAndFacilitiesStayUnderLand() {
        assertTrue(Entries.ADMIN.stream().allMatch(entry -> entry.group() != null));
        assertEquals(1, Entries.ADMIN.stream().filter(entry -> entry.plugin().equals("tokaLand")).count());
        assertEquals("land menu", Entries.ADMIN.stream().filter(entry -> entry.plugin().equals("tokaLand")).findFirst().orElseThrow().command());
        for (var group : Entries.Group.values())
            assertTrue(Entries.ADMIN.stream().filter(entry -> entry.group() == group).count() <= 8);
        assertTrue(Entries.ADMIN.stream().anyMatch(entry -> entry.plugin().equals("tokaAnchor") && entry.group() == Entries.Group.SERVER));
    }

    @Test public void everyEntryAndCategoryHasBothTranslations() throws Exception {
        for (String language : List.of("zh-TW", "en-US")) {
            var messages = new Messages(getClass().getClassLoader(), Files.createTempDirectory("menu-labels"), language, ignored -> {});
            for (var entry : Entries.ADMIN) assertTrue(language + ": " + entry.key(), messages.has(entry.key()));
            for (var entry : Entries.PLAYER) assertTrue(language + ": " + entry.key(), messages.has(entry.key()));
            for (var group : Entries.Group.values()) assertTrue(messages.has("ui.admin.groups." + group.name()));
            for (String key : List.of("ui.admin.groups.PEOPLE", "ui.entryUnavailable", "ui.previousPage", "ui.nextPage")) assertTrue(language + ": " + key, messages.has(key));
        }
    }
}
