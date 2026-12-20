package dev.toka.profiles;

import dev.toka.profiles.model.Profile;
import java.util.*;

public final class TitleCollection {
    private static final String PREFIX = "title.collection.";
    private TitleCollection() {}

    public static Map<String, String> owned(Profile profile) {
        Map<String, String> result = new TreeMap<>();
        profile.preferences().forEach((key, value) -> { if (key.startsWith(PREFIX)) result.put(key.substring(PREFIX.length()), value); });
        return Collections.unmodifiableMap(result);
    }

    public static Profile grant(Profile profile, String id, String text) {
        if (id == null || !id.matches("[a-z0-9][a-z0-9_-]{0,47}") || id.equals("none") || text == null || text.isBlank()
                || text.length() > 255 || text.chars().anyMatch(Character::isISOControl)) throw new IllegalArgumentException("Invalid collectible title");
        var owned = owned(profile);
        if (owned.containsKey(id)) {
            if (!owned.get(id).equals(text)) throw new IllegalArgumentException("Title ID has different content");
            return profile;
        }
        if (owned.size() >= 1000) throw new IllegalArgumentException("Title collection full");
        return profile.withPreference(PREFIX + id, text);
    }

    public static Profile select(Profile profile, String id) {
        if(id==null)throw new IllegalArgumentException("Title ID required");
        var owned = owned(profile);
        if (!id.equals("none") && !owned.containsKey(id)) throw new IllegalArgumentException("Title not owned");
        if (!profile.title().isBlank() && !owned.containsValue(profile.title())) {
            String legacy = "legacy";
            for (int i = 1; owned.containsKey(legacy); i++) legacy = "legacy-" + i;
            profile = grant(profile, legacy, profile.title());
        }
        return profile.withTitle(id.equals("none") ? "" : owned.get(id));
    }
}
