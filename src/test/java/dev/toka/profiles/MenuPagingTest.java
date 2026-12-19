package dev.toka.profiles;

import cn.nukkit.Player;
import cn.nukkit.event.player.PlayerFormRespondedEvent;
import cn.nukkit.form.window.FormWindow;
import cn.nukkit.form.window.FormWindowSimple;
import org.junit.Test;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class MenuPagingTest {
    @Test public void everyItemIsReachableAndReturningDoesNotRunAnItem() {
        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        List<FormWindow> shown = new ArrayList<>();
        when(player.showFormWindow(any())).thenAnswer(call -> { shown.add(call.getArgument(0)); return shown.size(); });
        Forms forms = new Forms();
        AtomicInteger chosen = new AtomicInteger(-1), backs = new AtomicInteger();
        List<Forms.Item> rows = new ArrayList<>();
        for (int i = 0; i < 35; i++) { int item = i; rows.add(Forms.Item.of("item " + i, null, p -> chosen.set(item))); }
        forms.paged(player, "title", "", rows, 0, Forms.Item.of("back", null, p -> backs.incrementAndGet()), "prev", "next");
        for (int page = 0; page < 4; page++) {
            FormWindowSimple current = (FormWindowSimple) shown.getLast();
            assertTrue(current.getButtons().size() <= 11);
            assertEquals("next", current.getButtons().getLast().getText());
            answer(forms, player, shown, current.getButtons().size() - 1);
        }
        assertTrue(((FormWindowSimple) shown.getLast()).getTitle().contains("5/5"));
        answer(forms, player, shown, 3);
        assertEquals(34, chosen.get());
        forms.paged(player, "title", "", rows, 999, Forms.Item.of("back", null, p -> backs.incrementAndGet()), "prev", "next");
        answer(forms, player, shown, 0);
        assertEquals(1, backs.get());
        assertEquals(34, chosen.get());
    }

    @Test public void emptyListsStillProvideAWayBack() {
        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        List<FormWindow> shown = new ArrayList<>();
        when(player.showFormWindow(any())).thenAnswer(call -> { shown.add(call.getArgument(0)); return shown.size(); });
        Forms forms = new Forms();
        AtomicInteger backs = new AtomicInteger();
        forms.paged(player, "title", "", List.of(), -1, Forms.Item.of("back", null, p -> backs.incrementAndGet()), "prev", "next");
        assertEquals(1, ((FormWindowSimple) shown.getLast()).getButtons().size());
        answer(forms, player, shown, 0);
        assertEquals(1, backs.get());
    }

    @Test public void revokingPermissionStopsFurtherPages() {
        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        List<FormWindow> shown = new ArrayList<>();
        when(player.showFormWindow(any())).thenAnswer(call -> { shown.add(call.getArgument(0)); return shown.size(); });
        Forms forms = new Forms();
        var allowed = new java.util.concurrent.atomic.AtomicBoolean(true);
        var rows = java.util.stream.IntStream.range(0, 12).mapToObj(i -> Forms.Item.of("item " + i, null, p -> {})).toList();
        forms.paged(player, "title", "", rows, 0, Forms.Item.of("back", null, p -> {}), "prev", "next", p -> allowed.get());
        allowed.set(false);
        answer(forms, player, shown, ((FormWindowSimple) shown.getLast()).getButtons().size() - 1);
        assertEquals(1, shown.size());
    }
    private void answer(Forms forms, Player player, List<FormWindow> shown, int button) {
        FormWindow current = shown.getLast(); int id = shown.size();
        current.setResponse(String.valueOf(button));
        forms.onForm(new PlayerFormRespondedEvent(player, id, current));
    }
}
