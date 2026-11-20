package mrkartoshki.rawlands.world.biome;

import mrkartoshki.rawlands.Rawlands;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;

final class BiomeSizeConfig {
    private static final double MIN_SIZE = 0.25;
    private static final double MAX_SIZE = 2.0;
    private static final Map<String, Double> PRESETS = Map.ofEntries(
        Map.entry("alps", 1.15),
        Map.entry("amber_steppe", 1.18),
        Map.entry("azalea_forest", 0.88),
        Map.entry("coral_forest", 0.96),
        Map.entry("dragonblood_woodland", 0.92),
        Map.entry("dune_sea", 1.30),
        Map.entry("flooded_delta", 0.98),
        Map.entry("fungi_forest", 0.92),
        Map.entry("glacial_flats", 1.18),
        Map.entry("gravel_flats", 0.88),
        Map.entry("karst_highlands", 0.80),
        Map.entry("mist_coast", 0.95),
        Map.entry("monsoon_forest", 1.18),
        Map.entry("prairie", 1.20),
        Map.entry("rocky_fields", 0.88),
        Map.entry("rocky_shrubland", 0.93),
        Map.entry("salt_flat", 1.25),
        Map.entry("sequoia_forest", 1.10),
        Map.entry("shrubland", 1.10),
        Map.entry("subalpine_meadow", 0.9),
        Map.entry("temperate_rainforest", 1.15)
    );

    private static final String CONFIG_HEADER = """
        # Relative size of Rawlands biome climate ranges. 1.0 is the normal scale.
        # Smaller values narrow biome patches. Larger values broaden them.
        # Terrain and climate can make the size of individual patches vary.
        # Valid range: 0.25 to 2.0. Restart after editing. Only new chunks are affected.
        biome_size=1.0

        # Built-in presets below are multiplied by biome_size.
        # Uncomment an entry to set that biome's final size directly.
        """;

    private final Properties settings;
    private final double defaultSize;

    private BiomeSizeConfig(Properties settings) {
        this.settings = settings;
        this.defaultSize = readSize("biome_size", 1.0);
    }

    static BiomeSizeConfig load() {
        var path = FabricLoader.getInstance().getConfigDir().resolve("rawlands.properties");
        var settings = new Properties();
        try {
            Files.createDirectories(path.getParent());
            if (Files.notExists(path)) Files.writeString(path, defaultFile(), StandardOpenOption.CREATE_NEW);
            try (var reader = Files.newBufferedReader(path)) {
                settings.load(reader);
            }
        } catch (IOException | IllegalArgumentException error) {
            Rawlands.LOGGER.warn("Could not load {}. Using default biome sizes.", path, error);
            settings.clear();
        }
        return new BiomeSizeConfig(settings);
    }

    double sizeOf(ResourceKey<Biome> biome) {
        String id = biome.identifier().getPath();
        double preset = Math.clamp(defaultSize * PRESETS.getOrDefault(id, 1.0), MIN_SIZE, MAX_SIZE);
        return readSize("biome_size." + id, preset);
    }

    private static String defaultFile() {
        var text = new StringBuilder(CONFIG_HEADER);
        new TreeMap<>(PRESETS).forEach((id, size) -> text.append("# biome_size.").append(id).append('=').append(size).append('\n'));
        return text.toString();
    }

    private double readSize(String key, double fallback) {
        String value = settings.getProperty(key);
        if (value == null) return fallback;
        try {
            double size = Double.parseDouble(value);
            if (size >= MIN_SIZE && size <= MAX_SIZE) return size;
        } catch (NumberFormatException ignored) {
            // Report the same validation message for invalid numbers and out-of-range values.
        }
        Rawlands.LOGGER.warn("Invalid {} in rawlands.properties. Expected 0.25 to 2.0, using {}.", key, fallback);
        return fallback;
    }
}
