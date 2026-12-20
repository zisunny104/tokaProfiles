package dev.toka.profiles;
import cn.nukkit.Player;
import dev.toka.i18n.Messages;
import org.junit.Test;
import java.nio.file.Files;
import static org.mockito.Mockito.*;
public class RootEntryTest {
 @Test public void rootShowsGuidanceAndOnlyMenuOpensCityPass() throws Exception {
  Main plugin=mock(Main.class,CALLS_REAL_METHODS);
  var messages=new Messages(getClass().getClassLoader(),Files.createTempDirectory("profile-entry"),"zh-TW",ignored->{});
  var field=Main.class.getDeclaredField("messages");field.setAccessible(true);field.set(plugin,messages);
  CityPass pass=mock(CityPass.class);field=Main.class.getDeclaredField("cityPass");field.setAccessible(true);field.set(plugin,pass);
  Player player=mock(Player.class);when(player.hasPermission("tokaProfiles.self")).thenReturn(true);
  plugin.onCommand(player,null,"profile",new String[0]);verifyNoInteractions(pass);
  verify(player).sendMessage(contains("/profile menu"));verify(player).sendMessage(contains("/profile help"));
  plugin.onCommand(player,null,"profile",new String[]{"menu"});verify(pass).menu(player);
  when(player.hasPermission("tokaProfiles.self")).thenReturn(false);
  plugin.onCommand(player,null,"profile",new String[]{"menu"});verify(pass,times(1)).menu(player);
 }
}