package dev.toka.profiles;

import dev.toka.profiles.model.Profile;
import dev.toka.profiles.storage.ProfileRepository;
import dev.toka.storage.*;
import org.junit.Test;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.Assert.*;

public class TitleCollectionTest {
    @Test public void collectionLabelsExistInBothLanguagesWithoutDuplicateKeys() throws Exception {
        Map<?,?> previous=null;
        for(String language:List.of("zh-TW","en-US")){
            var options=new org.yaml.snakeyaml.LoaderOptions();options.setAllowDuplicateKeys(false);
            try(var stream=getClass().getClassLoader().getResourceAsStream("lang/"+language+".yml")){
                Map<?,?> root=new org.yaml.snakeyaml.Yaml(new org.yaml.snakeyaml.constructor.SafeConstructor(options)).load(stream);
                var labels=(Map<?,?>)root.get("collection");assertNotNull(labels);
                if(previous!=null)assertEquals(previous.keySet(),labels.keySet());
                for(var value:labels.values())assertFalse(String.valueOf(value).isBlank());previous=labels;
            }
        }
    }
    @Test public void collectingDoesNotEquipAndSelectionPreservesLegacyTitleAndOtherData() {
        UUID id = UUID.randomUUID();
        var old = new Profile(id, "Alice", Set.of("OldAlice"), Map.of("note", "keep"), null, "Old title");
        var granted = TitleCollection.grant(old, "winner", "Winner");
        assertEquals("Old title", granted.title());
        var selected = TitleCollection.select(granted, "winner");
        assertEquals("Winner", selected.title()); assertEquals("Old title", TitleCollection.owned(selected).get("legacy"));
        assertEquals("keep", selected.preferences().get("note")); assertEquals(old.aliases(), selected.aliases());
        assertEquals("", TitleCollection.select(selected, "none").title());
        assertEquals("Old title", TitleCollection.select(selected, "legacy").title());
        assertEquals(selected, TitleCollection.grant(selected, "winner", "Winner"));
        try { TitleCollection.select(selected, "not-owned"); fail(); } catch (IllegalArgumentException expected) {}
        try { TitleCollection.grant(selected, "winner", "Changed"); fail(); } catch (IllegalArgumentException expected) {}
    }
    @Test public void collectionSurvivesAllBackendsAndSerializedGrantsDoNotOverwriteEachOther() throws Exception {
        for (Backend backend : Backend.values()) {
            var path = Files.createTempDirectory("collected-titles"); UUID id = UUID.randomUUID();
            try (var repo = ProfileRepository.open(new StoreConfig(backend, path, 1), 16)) {
                repo.put(new Profile(id, "Alice", Set.of(), Map.of("note", "keep"), null)).get(5, TimeUnit.SECONDS);
                var first = repo.grantCollectedTitle(id, "first", "First"); var second = repo.grantCollectedTitle(id, "second", "Second");
                CompletableFuture.allOf(first, second).get(5, TimeUnit.SECONDS);
                repo.selectCollectedTitle(id, "second").get(5, TimeUnit.SECONDS);
            }
            try (var repo = ProfileRepository.open(new StoreConfig(backend, path, 1), 16)) {
                var profile = repo.find(id).orElseThrow(); assertEquals(2, TitleCollection.owned(profile).size()); assertEquals("Second", profile.title());
                assertEquals("keep", profile.preferences().get("note"));
                try { repo.selectCollectedTitle(id, "third").get(5, TimeUnit.SECONDS); fail(); } catch (ExecutionException expected) {}
                assertEquals(ProfileRepository.State.READY, repo.state());
            }
        }
    }
}
