package dev.deepwell;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.deepwell.world.Stratum;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;

/** Read once per process. The logical server owns all mechanical decisions. */
public final class Tuning {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public double freeRise = 3.5;
    public double strainPerPulse = 6.0;
    public int restTicks = 30;
    public boolean strictLastDive = false;
    public double[] stratumStrength = {1, 1, 1, 1, 1, 1, 1};
    public double[] pulseDamage = {0, 0, 1, 2, 2, 4, 6};

    static Tuning load() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("deepwell.json");
        try {
            if (Files.notExists(file)) {
                Tuning defaults = new Tuning();
                Files.createDirectories(file.getParent());
                Files.writeString(file, GSON.toJson(defaults) + "\n", StandardOpenOption.CREATE_NEW);
                return defaults;
            }
            Tuning cfg = GSON.fromJson(Files.readString(file), Tuning.class);
            if (cfg == null || !cfg.valid()) throw new IllegalArgumentException("Out-of-range setting or invalid array");
            return cfg;
        } catch (IOException | RuntimeException error) {
            LoggerFactory.getLogger("deepwell").warn("Cannot use {}. Falling back to defaults without overwriting it.", file, error);
            return new Tuning();
        }
    }

    boolean valid() {
        return freeRise >= 0 && freeRise <= 64 && strainPerPulse >= 0.5 && strainPerPulse <= 1000
                && restTicks >= 5 && restTicks <= 1200 && validArray(stratumStrength, 10)
                && validArray(pulseDamage, 100);
    }

    private static boolean validArray(double[] values, double max) {
        if (values == null || values.length != Stratum.values().length) return false;
        for (double value : values) {
            if (!Double.isFinite(value) || value < 0 || value > max) return false;
        }
        return true;
    }
}
