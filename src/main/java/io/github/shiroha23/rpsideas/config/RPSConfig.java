package io.github.shiroha23.rpsideas.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Configuration.
 * <ul>
 * <li>{@link #SERVER}: balance values. Per world, synced to clients and applied live.</li>
 * <li>{@link #STARTUP}: content toggles, read once at startup. A disabled feature loses its recipes;
 * its items still exist so worlds that contain them keep working.</li>
 * </ul>
 */
public final class RPSConfig {

    public static final Server SERVER;
    public static final ModConfigSpec SERVER_SPEC;
    public static final Startup STARTUP;
    public static final ModConfigSpec STARTUP_SPEC;

    static {
        var server = new ModConfigSpec.Builder().configure(Server::new);
        SERVER = server.getLeft();
        SERVER_SPEC = server.getRight();
        var startup = new ModConfigSpec.Builder().configure(Startup::new);
        STARTUP = startup.getLeft();
        STARTUP_SPEC = startup.getRight();
    }

    private RPSConfig() {}

    /** A SERVER value, or its default while no world is loaded (e.g. spells compiled before joining). */
    public static int get(ModConfigSpec.IntValue value) {
        return SERVER_SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    public static final class Server {
        public final ModConfigSpec.IntValue gaussShotCost;
        public final ModConfigSpec.IntValue gaussBulletShotCost;
        public final ModConfigSpec.IntValue conjuredTextMaxTicks;
        public final ModConfigSpec.IntValue silenceMaxRadius;
        public final ModConfigSpec.IntValue silenceMaxTicks;

        Server(ModConfigSpec.Builder builder) {
            builder.push("gauss_rifle");
            gaussShotCost = builder.comment("Psi used by a Gauss Rifle shot without a Gauss Round.")
                    .defineInRange("shot_cost", 625, 0, 100_000);
            gaussBulletShotCost = builder.comment("Psi used by a Gauss Rifle shot with a Gauss Round.")
                    .defineInRange("bullet_shot_cost", 200, 0, 100_000);
            builder.pop();

            builder.push("tricks");
            conjuredTextMaxTicks = builder.comment("Longest time, in ticks, conjured text stays.")
                    .defineInRange("conjured_text_max_ticks", 3600, 20, 72_000);
            silenceMaxRadius = builder.comment("Largest radius Trick: Silence can use.")
                    .defineInRange("silence_max_radius", 16, 1, 32);
            silenceMaxTicks = builder.comment("Longest time, in ticks, an area stays silenced.")
                    .defineInRange("silence_max_ticks", 4800, 20, 72_000);
            builder.pop();
        }
    }

    public static final class Startup {
        public final ModConfigSpec.BooleanValue cadCases;
        public final ModConfigSpec.BooleanValue magazine;
        public final ModConfigSpec.BooleanValue inlineCaster;
        public final ModConfigSpec.BooleanValue cuffs;
        public final ModConfigSpec.BooleanValue flowGear;
        public final ModConfigSpec.BooleanValue gaussRifle;

        Startup(ModConfigSpec.Builder builder) {
            builder.comment("Turning a feature off removes its crafting recipes.").push("features");
            cadCases = builder.define("cad_cases", true);
            magazine = builder.define("spell_magazine", true);
            inlineCaster = builder.define("inline_caster", true);
            cuffs = builder.define("psi_cuffs", true);
            flowGear = builder.comment("Ebony and ivory Flow tools and exosuits.").define("flow_gear", true);
            gaussRifle = builder.define("gauss_rifle", true);
            builder.pop();
        }

        public boolean isEnabled(String feature) {
            return switch (feature) {
                case "cad_cases" -> cadCases.get();
                case "spell_magazine" -> magazine.get();
                case "inline_caster" -> inlineCaster.get();
                case "psi_cuffs" -> cuffs.get();
                case "flow_gear" -> flowGear.get();
                case "gauss_rifle" -> gaussRifle.get();
                default -> true;
            };
        }
    }
}
