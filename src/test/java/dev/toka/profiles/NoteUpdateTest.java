package dev.toka.profiles;

import dev.toka.profiles.model.Profile;
import dev.toka.profiles.storage.ProfileRepository;
import dev.toka.storage.Backend;
import dev.toka.storage.StoreConfig;
import org.junit.Test;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.Assert.*;

public class NoteUpdateTest {
    @Test public void notesPreserveOtherEditsAndRejectAnOutdatedNote() throws Exception {
        var path = Files.createTempDirectory("profile-note").resolve("data");
        try (var repository = ProfileRepository.open(new StoreConfig(Backend.YAML, path, 1), 8)) {
            UUID id = UUID.randomUUID();
            repository.put(new Profile(id, "Alice", Set.of(), Map.of("note", "old"), null)).get(5, TimeUnit.SECONDS);
            repository.updateTitle(id, "new title").get(5, TimeUnit.SECONDS);
            repository.updateNote(id, "old", "first edit").get(5, TimeUnit.SECONDS);
            assertEquals("new title", repository.find(id).orElseThrow().title());
            try {
                repository.updateNote(id, "old", "stale edit").get(5, TimeUnit.SECONDS);
                fail("An old window must not overwrite a newer note");
            } catch (ExecutionException expected) {
                assertTrue(expected.getCause() instanceof IllegalArgumentException);
            }
            assertEquals("first edit", repository.find(id).orElseThrow().preferences().get("note"));
            assertEquals(ProfileRepository.State.READY, repository.state());
        }
    }
}
