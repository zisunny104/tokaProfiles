package dev.toka.profiles;

import cn.nukkit.Player;
import cn.nukkit.event.player.PlayerFormRespondedEvent;
import cn.nukkit.form.window.FormWindow;
import dev.toka.profiles.model.Profile;
import dev.toka.profiles.storage.ProfileRepository;
import dev.toka.i18n.Messages;
import org.junit.Test;
import java.nio.file.Files;
import java.util.*;
import static org.mockito.Mockito.*;

public class CollectionPermissionTest {
    @Test public void revokingCollectionPermissionBlocksSelectingFromAnOldWindow() throws Exception {
        Main plugin=mock(Main.class);Player player=mock(Player.class);UUID id=UUID.randomUUID();
        when(player.isOnline()).thenReturn(true);when(player.getUniqueId()).thenReturn(id);
        when(player.hasPermission("tokaProfiles.self")).thenReturn(true);when(player.hasPermission(CollectionWindow.PERMISSION)).thenReturn(true);
        when(plugin.messages()).thenReturn(new Messages(getClass().getClassLoader(),Files.createTempDirectory("collection-ui"),"zh-TW",ignored->{}));
        var repository=mock(ProfileRepository.class);when(plugin.profiles()).thenReturn(repository);
        when(repository.find(id)).thenReturn(Optional.of(new Profile(id,"Player",Set.of(),Map.of(),null)));
        Forms forms=new Forms();new CollectionWindow(plugin,forms).open(player);
        var captor=org.mockito.ArgumentCaptor.forClass(FormWindow.class);verify(player).showFormWindow(captor.capture());
        when(player.hasPermission(CollectionWindow.PERMISSION)).thenReturn(false);
        captor.getValue().setResponse("1");forms.onForm(new PlayerFormRespondedEvent(player,0,captor.getValue()));
        verify(repository,never()).selectCollectedTitle(any(),anyString());
    }
}
