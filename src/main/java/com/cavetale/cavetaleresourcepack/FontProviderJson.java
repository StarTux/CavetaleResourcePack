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

    public FontProviderJson withFile(final String newFile) {
        final FontProviderJson json = new FontProviderJson();
        json.type = type;
        json.file = newFile;
        json.ascent = ascent;
        json.height = height;
        json.chars = chars;
        json.advances = advances;
        return json;
    }

    /**
     * The texture without the file extension.
     */
    public PackPath texturePath() {
        return PackPath.fromString(file.substring(0, file.length() - ".png".length()));
    }

    /**
     * All characters which are not blank.
     */
    public List<String> allCharacters() {
        return chars != null
            ? chars.stream().filter(it -> !it.equals("\u0000")).toList()
            : List.copyOf(advances.keySet());
    }

    @Override
    public int compareTo(final FontProviderJson other) {
        return firstCharacter().compareTo(other.firstCharacter());
    }

    private String firstCharacter() {
        return chars != null ? chars.getFirst() : advances.keySet().iterator().next();
    }
}
