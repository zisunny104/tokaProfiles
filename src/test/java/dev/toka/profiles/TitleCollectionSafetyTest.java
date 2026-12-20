package dev.toka.profiles;

import dev.toka.profiles.model.Profile;
import dev.toka.profiles.storage.ProfileRepository;
import dev.toka.storage.*;
import org.junit.Test;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.Assert.*;

public class TitleCollectionSafetyTest {
    @Test public void queuedFieldUpdatesKeepCollectedTitlesAndSelectedTitle() throws Exception {
        for(Backend backend:Backend.values()){
            var path=Files.createTempDirectory("profile-field-safety");UUID id=UUID.randomUUID();
            try(var repository=ProfileRepository.open(new StoreConfig(backend,path,1),16)){
                repository.put(new Profile(id,"Alice",Set.of(),Map.of("note","old"),null)).get(5,TimeUnit.SECONDS);
                var grant=repository.grantCollectedTitle(id,"winner","Winner");
                var select=repository.selectCollectedTitle(id,"winner");
                var identity=repository.change(id,current->current.withPreference("identity","player"));
                var welcome=repository.change(id,current->current.withPreference("welcome","done"));
                var note=repository.updateNote(id,"old","new");
                var rename=repository.change(id,current->current.withName("AliceNew"));
                CompletableFuture.allOf(grant,select,identity,welcome,note,rename).get(5,TimeUnit.SECONDS);
                var current=repository.find(id).orElseThrow();assertEquals("Winner",current.title());assertEquals("Winner",TitleCollection.owned(current).get("winner"));
                assertEquals("new",current.preferences().get("note"));assertEquals("player",current.preferences().get("identity"));assertEquals("done",current.preferences().get("welcome"));
                assertEquals(id,repository.findByName("Alice").orElseThrow().uuid());assertEquals(id,repository.findByName("AliceNew").orElseThrow().uuid());
            }
        }
    }
    @Test public void invalidSelectionCapacityAndIdentityChangesDoNotDisableStorage() throws Exception {
        var path=Files.createTempDirectory("profile-capacity");UUID id=UUID.randomUUID();Map<String,String> preferences=new HashMap<>();
        for(int i=0;i<1000;i++)preferences.put("title.collection.title"+i,"Title "+i);
        try(var repository=ProfileRepository.open(new StoreConfig(Backend.JSON,path,1),16)){
            repository.put(new Profile(id,"Alice",Set.of(),preferences,null)).get(5,TimeUnit.SECONDS);
            try{repository.grantCollectedTitle(id,"overflow","Overflow").get(5,TimeUnit.SECONDS);fail();}catch(ExecutionException expected){assertTrue(expected.getCause() instanceof IllegalArgumentException);}
            try{repository.selectCollectedTitle(id,null).get(5,TimeUnit.SECONDS);fail();}catch(ExecutionException expected){assertTrue(expected.getCause() instanceof IllegalArgumentException);}
            try{repository.change(id,current->new Profile(UUID.randomUUID(),"Other",Set.of(),Map.of(),null)).get(5,TimeUnit.SECONDS);fail();}catch(ExecutionException expected){assertTrue(expected.getCause() instanceof IllegalArgumentException);}
            assertEquals(ProfileRepository.State.READY,repository.state());assertEquals(1,repository.snapshot().size());
        }
    }
}