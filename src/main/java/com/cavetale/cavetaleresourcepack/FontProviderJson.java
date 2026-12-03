package com.cavetale.cavetaleresourcepack;

import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data @NoArgsConstructor
public final class FontProviderJson implements Comparable<FontProviderJson> {
    String type;
    String file;
    Integer ascent;
    Integer height;
    List<String> chars;
    Map<String, Integer> advances;

    public FontProviderJson(final String type, final String file, final int ascent, final int height, final List<String> chars) {
        this.type = type;
        this.file = file;
        this.ascent = ascent;
        this.height = height;
        this.chars = chars;
    }

    public static FontProviderJson space(final Map<String, Integer> advances) {
        final FontProviderJson json = new FontProviderJson();
        json.type = "space";
        json.advances = advances;
        return json;
    }

    @Override
    public int compareTo(final FontProviderJson other) {
        return firstCharacter().compareTo(other.firstCharacter());
    }

    private String firstCharacter() {
        return chars != null ? chars.getFirst() : advances.keySet().iterator().next();
    }
}
