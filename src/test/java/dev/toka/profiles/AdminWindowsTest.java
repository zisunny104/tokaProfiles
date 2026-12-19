package dev.toka.profiles;

import cn.nukkit.Player;
import cn.nukkit.form.response.FormResponseCustom;
import cn.nukkit.form.window.FormWindowCustom;
import dev.toka.i18n.Messages;
import dev.toka.profiles.model.Profile;
import dev.toka.profiles.storage.ProfileRepository;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import static org.mockito.Mockito.*;

public class AdminWindowsTest {
    @SuppressWarnings("unchecked")
    @Test public void submittedNoteUsesTheInputAfterTheDivider() throws Exception {
        Fixture f = new Fixture();
        f.show();
        f.respond("new note", false);
        verify(f.repository).updateNote(f.id, "old note", Notes.append("old note", "new note"));
    }

    @Test public void revokedPermissionStopsAnAlreadyOpenNoteForm() throws Exception {
        Fixture f = new Fixture();
        f.show();
        when(f.player.hasPermission(AdminWindows.NOTE)).thenReturn(false);
        f.respond("new note", false);
        verify(f.repository, never()).updateNote(any(), anyString(), anyString());
    }

    @SuppressWarnings("unchecked")
    @Test public void clearToggleOpensConfirmationAndRechecksPermission() throws Exception {
        Fixture f = new Fixture();
        f.show();
        f.respond("", true);
        ArgumentCaptor<Consumer<Player>> accepted = ArgumentCaptor.forClass(Consumer.class);
        verify(f.forms).confirm(eq(f.player), any(), any(), any(), any(), accepted.capture(), any());
        when(f.player.hasPermission(AdminWindows.NOTE)).thenReturn(false);
        accepted.getValue().accept(f.player);
        verify(f.repository, never()).updateNote(any(), anyString(), anyString());
    }

    private static class Fixture {
        final UUID id = UUID.randomUUID();
        final Main plugin = mock(Main.class);
        final Forms forms = mock(Forms.class);
        final Player player = mock(Player.class);
        final ProfileRepository repository = mock(ProfileRepository.class);
        final AdminWindows windows;
        final ArgumentCaptor<FormWindowCustom> form = ArgumentCaptor.forClass(FormWindowCustom.class);
        @SuppressWarnings("unchecked") final ArgumentCaptor<Consumer<FormResponseCustom>> handler = ArgumentCaptor.forClass(Consumer.class);
        Fixture() throws Exception {
            when(plugin.messages()).thenReturn(new Messages(getClass().getClassLoader(), Files.createTempDirectory("profiles-ui"), "zh-TW", ignored -> {}));
            when(plugin.profiles()).thenReturn(repository);
            when(player.hasPermission(AdminWindows.NOTE)).thenReturn(true);
            when(repository.find(id)).thenReturn(Optional.of(new Profile(id, "Alice", Set.of(), Map.of("note", "old note"), null)));
            when(repository.updateNote(any(), anyString(), anyString())).thenReturn(new CompletableFuture<>());
            windows = new AdminWindows(plugin, forms, mock(Overview.class));
        }
        void show() throws Exception {
            var notes = AdminWindows.class.getDeclaredMethod("notes", Player.class, UUID.class, String.class);
            notes.setAccessible(true);
            notes.invoke(windows, player, id, null);
            verify(forms).custom(eq(player), form.capture(), handler.capture(), any());
        }
        void respond(String text, boolean clear) {
            form.getValue().setResponse("[null,null,null,null,\"" + text + "\"," + clear + "]");
            handler.getValue().accept(form.getValue().getResponse());
        }
    }
}
