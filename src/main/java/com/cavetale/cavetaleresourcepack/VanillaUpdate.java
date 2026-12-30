package com.cavetale.cavetaleresourcepack;

import com.cavetale.core.font.DefaultFont;
import com.cavetale.core.font.Font;
import com.cavetale.core.font.VanillaEffects;
import com.cavetale.core.font.VanillaItems;
import com.cavetale.core.font.VanillaPaintings;
import com.cavetale.mytems.Mytems;
import com.google.gson.JsonObject;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import org.bukkit.Art;
import org.bukkit.Material;
import org.bukkit.potion.PotionEffectType;

/**
 * Update everything which depends on the vanilla assets.  Run this
 * once per Minecraft version.  The regular build does not need it.
 *
 * - Add new items, effects, and paintings to the enums in Core.
 * - Set the pack format in pack.mcmeta.
 * - Verify that every vanilla texture used by the fonts exists.
 *
 * Files are written only if the verification succeeds.
 */
public final class VanillaUpdate {
    private static final Path VERSIONS = Path.of(System.getProperty("user.home"), ".minecraft", "versions");
    private static final Path CORE_FONTS = Path.of("../Core/src/main/java/com/cavetale/core/font");
    private static final Path PACK_META = Main.SOURCE.resolve("pack.mcmeta");
    private static final Pattern CONSTANT = Pattern.compile("^    ([A-Z][A-Z0-9_]*)\\(.*");
    private static final int MIN_ITEM_CHARACTER = 0xE400;
    private static final int MIN_CHARACTER = 0xE001;

    private final String version;
    private final Path assets;
    private final Set<Integer> usedCharacters = new HashSet<>();
    private final List<String> errors = new ArrayList<>();

    private VanillaUpdate(final String version, final Path root) {
        this.version = version;
        this.assets = root.resolve("assets/minecraft");
    }

    /**
     * Run the update with the client jar of an installed version.
     */
    public static void run(final String version) throws IOException {
        final Path jar = VERSIONS.resolve(version).resolve(version + ".jar");
        if (!Files.isRegularFile(jar)) {
            throw new IllegalArgumentException("Client not found: " + jar + ". Start this version once in the launcher.");
        }
        if (!Files.isDirectory(CORE_FONTS)) {
            throw new IllegalStateException("Core sources not found: " + CORE_FONTS.toAbsolutePath().normalize());
        }
        try (FileSystem fileSystem = FileSystems.newFileSystem(jar)) {
            final Path root = fileSystem.getPath("/");
            new VanillaUpdate(version, root).update(root.resolve("version.json"));
        }
    }

    private void update(final Path versionJson) throws IOException {
        checkApiVersion();
        findUsedCharacters();
        final Map<Path, String> output = new HashMap<>();
        updateItems(output);
        updateEffects(output);
        updatePaintings(output);
        updatePackFormat(versionJson, output);
        checkFont(DefaultFont.class);
        checkLegacyFont();
        if (!errors.isEmpty()) {
            throw new IllegalStateException(
                errors.size() + " problems with " + version + ", nothing was written:\n  " + String.join("\n  ", errors)
            );
        }
        for (Map.Entry<Path, String> entry : output.entrySet()) {
            final Path path = entry.getKey();
            if (Files.readString(path).equals(entry.getValue())) continue;
            Files.writeString(path, entry.getValue());
            System.out.println("Updated " + path.normalize());
        }
        System.out.println("All vanilla textures used by the fonts exist in " + version);
    }

    /**
     * An outdated Paper API would silently miss the new items.
     */
    private void checkApiVersion() throws IOException {
        for (String key : listNames(assets.resolve("items"), ".json")) {
            if (Material.getMaterial(key.toUpperCase(Locale.ROOT)) == null) errors.add("Not in the Paper API: item " + key);
        }
    }

    private void findUsedCharacters() {
        final List<Font> fonts = new ArrayList<>();
        fonts.addAll(List.of(DefaultFont.values()));
        fonts.addAll(List.of(VanillaEffects.values()));
        fonts.addAll(List.of(VanillaPaintings.values()));
        fonts.addAll(List.of(VanillaItems.values()));
        for (Font font : fonts) {
            usedCharacters.add((int) font.getCharacter());
        }
        for (Mytems mytems : Mytems.values()) {
            usedCharacters.add((int) mytems.character);
            for (Character character : mytems.characters) {
                if (character != null) usedCharacters.add((int) character);
            }
        }
        if (Files.isRegularFile(Main.LEGACY_FONT)) {
            for (FontProviderJson it : Json.load(Main.LEGACY_FONT.toFile(), FontJson.class).getProviders()) {
                for (String character : it.allCharacters()) usedCharacters.add((int) character.charAt(0));
            }
        }
    }

    private int nextCharacter(final int min) {
        int result = min;
        while (!usedCharacters.add(result)) result += 1;
        return result;
    }

    private void updateItems(final Map<Path, String> output) throws IOException {
        final Map<String, String> additions = new TreeMap<>();
        final Map<String, String> replacements = new HashMap<>();
        final TreeMap<String, Material> materials = new TreeMap<>();
        for (Material material : Material.values()) {
            if (material.name().startsWith("LEGACY_")) continue;
            if (material == Material.AIR || material == Material.CAVE_AIR || material == Material.VOID_AIR) continue;
            materials.put(material.name(), material);
        }
        // Item characters must be consecutive
        int maxCharacter = MIN_ITEM_CHARACTER - 1;
        for (VanillaItems it : VanillaItems.values()) {
            maxCharacter = Math.max(maxCharacter, (int) it.getCharacter());
        }
        for (Material material : materials.values()) {
            final VanillaItems vanillaItems = VanillaItems.of(material);
            if (vanillaItems != null && exists(vanillaItems.getFilename())) continue;
            final String texture = findItemTexture(material);
            if (texture == null) {
                if (vanillaItems != null) {
                    errors.add("Missing texture: " + vanillaItems + ": " + vanillaItems.getFilename());
                } else if (Main.verbose && isItem(material)) {
                    System.err.println("No texture found: " + material);
                }
                continue;
            }
            if (vanillaItems != null) {
                System.out.println("Changed: " + vanillaItems + ": " + vanillaItems.getFilename() + " => " + texture);
                replacements.put("\"" + vanillaItems.getFilename() + "\"", "\"" + texture + "\"");
                continue;
            }
            final BufferedImage image = readImage(texture);
            maxCharacter = nextCharacter(maxCharacter + 1);
            additions.put(
                material.name(),
                "    " + material.name() + "(Material." + material.name()
                + ", \"" + texture + "\", 8, 8, " + (image.getHeight() / image.getWidth())
                + ", '\\u" + hex(maxCharacter) + "'),"
            );
        }
        updateEnum("VanillaItems", additions, replacements, output);
    }

    private void updateEffects(final Map<Path, String> output) throws IOException {
        checkFont(VanillaEffects.class);
        final Map<String, String> additions = new TreeMap<>();
        for (String key : listNames(assets.resolve("textures/mob_effect"), ".png")) {
            final String name = key.toUpperCase(Locale.ROOT);
            if (hasConstant(VanillaEffects.class, name)) continue;
            if (!hasConstant(PotionEffectType.class, name)) {
                System.err.println("Texture without a potion effect: " + key);
                continue;
            }
            additions.put(name, "    " + name + "(() -> PotionEffectType." + name + ", 0x" + hex(nextCharacter(MIN_CHARACTER)) + "),");
        }
        updateEnum("VanillaEffects", additions, Map.of(), output);
    }

    private void updatePaintings(final Map<Path, String> output) throws IOException {
        checkFont(VanillaPaintings.class);
        final Map<String, String> additions = new TreeMap<>();
        for (String key : listNames(assets.resolve("textures/painting"), ".png")) {
            if (key.equals("back")) continue;
            final String name = key.toUpperCase(Locale.ROOT);
            if (hasConstant(VanillaPaintings.class, name)) continue;
            if (!hasConstant(Art.class, name)) {
                System.err.println("Texture without a painting: " + key);
                continue;
            }
            final BufferedImage image = readImage("minecraft:painting/" + key);
            final int pixelWidth = 16 * image.getWidth() / image.getHeight();
            additions.put(
                name,
                "    " + name + "(() -> Art." + name
                + ", 0x" + hex(nextCharacter(MIN_CHARACTER)) + ", " + pixelWidth + "),"
            );
        }
        updateEnum("VanillaPaintings", additions, Map.of(), output);
    }

    /**
     * Insert new enum constants at their alphabetical position if the
     * enum is sorted, or else at the end.
     */
    private static void updateEnum(
        final String className,
        final Map<String, String> additions,
        final Map<String, String> replacements,
        final Map<Path, String> output
    ) throws IOException {
        final Path path = CORE_FONTS.resolve(className + ".java");
        final List<String> lines = new ArrayList<>(Files.readAllLines(path));
        final int end = lines.indexOf("    ;");
        if (end < 0) throw new IllegalStateException("End of enum constants not found: " + path);
        final boolean sorted = className.equals("VanillaItems");
        final List<String> result = new ArrayList<>();
        final TreeMap<String, String> remaining = new TreeMap<>(additions);
        for (int i = 0; i < lines.size(); i += 1) {
            String line = lines.get(i);
            if (i < end) {
                final Matcher matcher = CONSTANT.matcher(line);
                if (sorted && matcher.matches()) {
                    while (!remaining.isEmpty() && remaining.firstKey().compareTo(matcher.group(1)) < 0) {
                        result.add(remaining.pollFirstEntry().getValue());
                    }
                }
                for (Map.Entry<String, String> entry : replacements.entrySet()) {
                    line = line.replace(entry.getKey(), entry.getValue());
                }
            } else if (i == end) {
                result.addAll(remaining.values());
            }
            result.add(line);
        }
        System.out.println(className + ": " + additions.size() + " added " + additions.keySet());
        output.put(path, String.join("\n", result) + "\n");
    }

    private static void updatePackFormat(final Path versionJson, final Map<Path, String> output) throws IOException {
        final int format = Json.deserialize(Files.readString(versionJson), JsonObject.class)
            .getAsJsonObject("pack_version")
            .get("resource_major").getAsInt();
        final String meta = Files.readString(PACK_META);
        output.put(PACK_META, meta.replaceAll("(\"(?:pack|min|max)_format\": *)[0-9]+", "$1" + format));
        System.out.println("Pack format: " + format);
    }

    /**
     * Verify that all vanilla textures of a font exist, unless our
     * own pack supplies them.
     */
    private <E extends Enum<E> & Font> void checkFont(final Class<E> fontClass) {
        for (E font : fontClass.getEnumConstants()) {
            final PackPath packPath = PackPath.fromString(font.getFilename());
            if (!packPath.getNamespace().equals("minecraft")) continue;
            if (Files.isRegularFile(Main.SOURCE.resolve(packPath.toPath("textures", ".png")))) continue;
            if (exists(font.getFilename())) continue;
            errors.add("Missing texture: " + fontClass.getSimpleName() + "." + font.name() + ": " + font.getFilename());
        }
    }

    /**
     * Material#isItem requires the server registries.
     */
    private boolean isItem(final Material material) {
        return Files.isRegularFile(assets.resolve("items/" + material.getKey().getKey() + ".json"));
    }

    private void checkLegacyFont() {
        if (!Files.isRegularFile(Main.LEGACY_FONT)) return;
        for (FontProviderJson it : Json.load(Main.LEGACY_FONT.toFile(), FontJson.class).getProviders()) {
            if (it.getFile() == null) continue;
            final PackPath path = it.texturePath();
            if (!path.getNamespace().equals("minecraft") || exists(path.toString())) continue;
            errors.add("Missing texture: " + Main.LEGACY_FONT + ": " + path);
        }
    }

    private String findItemTexture(final Material material) throws IOException {
        final String key = material.getKey().getKey();
        final String preferred = switch (material) {
        case TNT -> "item/tnt_side";
        case CLOCK -> "item/clock_00";
        case COMPASS -> "item/compass_16";
        case RECOVERY_COMPASS -> "item/recovery_compass_16";
        case BRITTLE_ICE -> "block/brittle_ice_0";
        case SMALL_DRIPLEAF -> "block/small_dripleaf_stem_bottom";
        case BIG_DRIPLEAF -> "block/big_dripleaf_top";
        case SMOOTH_RED_SANDSTONE -> "block/red_sandstone_top";
        case SMOOTH_SANDSTONE -> "block/sandstone_top";
        case SMOOTH_QUARTZ -> "block/quartz_block_bottom";
        case STICKY_PISTON -> "block/piston_top_sticky";
        case LECTERN -> "block/lectern_top";
        case SUSPICIOUS_SAND -> "block/suspicious_sand_3";
        case SUSPICIOUS_GRAVEL -> "block/suspicious_gravel_3";
        case TRIAL_SPAWNER -> "block/trial_spawner_side_inactive";
        case DECORATED_POT -> "entity/decorated_pot/decorated_pot_side";
        default -> "item/" + key;
        };
        if (exists(preferred)) {
            final BufferedImage image = readImage(preferred);
            if (image.getWidth() == 16 && image.getHeight() == 16) return "minecraft:" + preferred;
        }
        final List<String> candidates = new ArrayList<>();
        for (String suffix : List.of("", "_front", "_side", "_side0", "_side1", "_top")) {
            candidates.add("block/" + key + suffix);
        }
        candidates.add("item/" + key + "_base");
        if (key.endsWith("_block")) {
            final String sub = key.substring(0, key.length() - "_block".length());
            candidates.add("block/" + sub);
            candidates.add("block/" + sub + "_top");
        }
        for (String candidate : candidates) {
            if (exists(candidate)) return "minecraft:" + candidate;
        }
        return null;
    }

    private Path texturePath(final String filename) {
        final PackPath packPath = PackPath.fromString(filename);
        return assets.resolve("textures/" + packPath.getFolder() + "/" + packPath.getFilename() + ".png");
    }

    private boolean exists(final String filename) {
        return Files.isRegularFile(texturePath(filename));
    }

    private BufferedImage readImage(final String filename) throws IOException {
        try (InputStream inputStream = Files.newInputStream(texturePath(filename))) {
            return ImageIO.read(inputStream);
        }
    }

    private static List<String> listNames(final Path folder, final String suffix) throws IOException {
        try (Stream<Path> files = Files.list(folder)) {
            return files
                .map(path -> path.getFileName().toString())
                .filter(name -> name.endsWith(suffix))
                .map(name -> name.substring(0, name.length() - suffix.length()))
                .sorted()
                .toList();
        }
    }

    /**
     * Look for a public constant without initializing the class,
     * because the registries are only available on a server.
     */
    private static boolean hasConstant(final Class<?> clazz, final String name) {
        try {
            clazz.getField(name);
            return true;
        } catch (NoSuchFieldException nsfe) {
            return false;
        }
    }

    private static String hex(final int character) {
        return Integer.toHexString(character).toUpperCase(Locale.ROOT);
    }
}
