package dev.toka.profiles.plan;
import com.djrapitops.plan.capability.CapabilityService;
import com.djrapitops.plan.extension.*;
import com.djrapitops.plan.extension.annotation.*;
import com.djrapitops.plan.extension.builder.ExtensionDataBuilder;
import com.djrapitops.plan.extension.icon.Color;
import com.djrapitops.plan.extension.icon.Family;
import dev.toka.profiles.storage.ProfileRepository;
import java.util.*;
import java.util.function.Function;

/** Reads only the live repository's immutable index, never staging or name-resolution data. */
@PluginInfo(name="tokaProfiles",iconName="user")
public final class PlanExtension implements DataExtension,AutoCloseable {
 private final ProfileRepository profiles;private final Set<String> fields;private final Function<String,String> text;
 private volatile boolean active=true;private ExtensionService registered;
 public PlanExtension(ProfileRepository profiles,Set<String> fields,Function<String,String> text){
  this.profiles=profiles;this.fields=Set.copyOf(fields);this.text=text;
 }
 public boolean register(){if(!CapabilityService.getInstance().hasCapability("DATA_EXTENSION_BUILDER_API"))return false;
  ExtensionService service=ExtensionService.getInstance();if(service.register(this).isEmpty())return false;registered=service;return true;}
 public record Summary(boolean exists,String title){}
 public Summary snapshot(UUID id){
  if(!active || profiles.state()!=ProfileRepository.State.READY)throw new NotReadyException();
  var profile=profiles.find(id);return new Summary(profile.isPresent(),profile.map(p->p.title()).orElse(""));
 }
 @Override public CallEvents[] callExtensionMethodsOn(){return new CallEvents[]{CallEvents.PLAYER_JOIN,
  CallEvents.PLAYER_LEAVE,CallEvents.PLAYER_PERIODICAL,CallEvents.SERVER_EXTENSION_REGISTER,CallEvents.SERVER_PERIODICAL};}
 @DataBuilderProvider public ExtensionDataBuilder player(UUID id){var value=snapshot(id);var b=newExtensionDataBuilder();
  if(fields.contains("exists"))b.addValue(Boolean.class,b.valueBuilder(text.apply("plan.exists")).icon("id-card",Family.SOLID,Color.BLUE).priority(90).buildBoolean(value.exists()));
  if(fields.contains("title") && value.exists())b.addValue(String.class,b.valueBuilder(text.apply("plan.title")).icon("tag",Family.SOLID,Color.PURPLE).priority(100).showInPlayerTable().buildString(value.title().replaceAll("§.","")));
  return b;}
 @DataBuilderProvider public ExtensionDataBuilder server(){
  if(!active || profiles.state()!=ProfileRepository.State.READY)throw new NotReadyException();var b=newExtensionDataBuilder();
  var all=profiles.snapshot().values();
  if(fields.contains("count"))b.addValue(Long.class,b.valueBuilder(text.apply("plan.count")).icon("id-card",Family.SOLID,Color.BLUE).priority(100).buildNumber((long)all.size()));
  if(fields.contains("titled")){
   long titled=all.stream().filter(p->!p.title().isEmpty()).count();
   b.addValue(Long.class,b.valueBuilder(text.apply("plan.titled")).icon("tag",Family.SOLID,Color.PURPLE).priority(90).buildNumber(titled));
   if(!all.isEmpty())b.addValue(Double.class,b.valueBuilder(text.apply("plan.titledShare")).icon("percent",Family.SOLID,Color.PURPLE).priority(80).buildPercentage((double)titled/all.size()));
  }
  return b;}
 @Override public void close(){active=false;if(registered!=null){registered.unregister(this);registered=null;}}
}
