package com.divinedoll.psychosis;

import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class PsyConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.BooleanValue REMAP_DISGUISES;
    public static final ModConfigSpec.BooleanValue IRREVERSIBLE;
    public static final ModConfigSpec.BooleanValue IMMUNO_CALM;
    public static final ModConfigSpec.IntValue STANDARD_CALM_SECONDS;
    public static final ModConfigSpec.IntValue MILITARY_CALM_SECONDS;
    public static final ModConfigSpec.BooleanValue PET_CALM;
    public static final ModConfigSpec.DoubleValue PET_CALM_RANGE;
    public static final ModConfigSpec.BooleanValue PSYCHO_EYES;
    public static final ModConfigSpec.BooleanValue PET_KILL_ILLUSION;
    public static final ModConfigSpec.IntValue ILLUSION_SECONDS;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> AVERAGE_IMPLANTS;
    public static final ModConfigSpec.DoubleValue RECOVERY_START_LOSS;
    public static final ModConfigSpec.DoubleValue RECOVERY_PER_MINUTE;
    public static final ModConfigSpec.DoubleValue RELEASE_AT_HUMANITY;
    public static final ModConfigSpec.BooleanValue SANDE_GIF;
    public static final ModConfigSpec.BooleanValue SANDE_OVERLOAD;
    public static final ModConfigSpec.BooleanValue SANDE_NO_COOLDOWN;
    public static final ModConfigSpec.IntValue OVERLOAD_MIN_USES;
    public static final ModConfigSpec.IntValue OVERLOAD_MAX_USES;
    public static final ModConfigSpec.IntValue OVERLOAD_WINDOW_MINUTES;

    public static final ModConfigSpec.IntValue OVERLOAD_COOLDOWN_SECONDS;
    public static final ModConfigSpec.BooleanValue MANTIS_CLIMB;
    public static final ModConfigSpec.BooleanValue MANTIS_AUTO;
    public static final ModConfigSpec.BooleanValue MANTIS_MARKS;
    public static final ModConfigSpec.BooleanValue ROPES;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("cyberpsychosis");
        REMAP_DISGUISES = b.comment("Durante la cibersicosis: mascotas y animales se ven como mobs hostiles, aldeanos como pillagers.")
                .define("remapDisguises", true);
        IRREVERSIBLE = b.comment("La cibersicosis no se cura con inmunosupresores ni muriendo. Solo quitando el chrome.")
                .define("irreversible", true);
        IMMUNO_CALM = b.comment("Los inmunosupresores calman al cibersicopata un rato (no lo curan).")
                .define("immunosuppressantsCalm", true);
        STANDARD_CALM_SECONDS = b.defineInRange("standardCalmSeconds", 60, 5, 3600);
        MILITARY_CALM_SECONDS = b.defineInRange("militaryCalmSeconds", 180, 5, 3600);
        PET_CALM = b.comment("Tener una mascota propia cerca calma al cibersicopata mientras esta cerca.")
                .define("petCalm", true);
        PET_CALM_RANGE = b.defineInRange("petCalmRange", 6.0, 1.0, 64.0);
        PSYCHO_EYES = b.comment("Con cibersicosis total (sin calmar): ojos de tu skin por toda la pantalla.")
                .define("psychoEyes", true);
        PET_KILL_ILLUSION = b.comment("Al matar a tu propia mascota: ilusion, camara distorsionada y ojos de tu skin en pantalla.")
                .define("petKillIllusion", true);
        ILLUSION_SECONDS = b.defineInRange("illusionSeconds", 25, 5, 300);
        b.pop();

        b.push("recovery");
        AVERAGE_IMPLANTS = b.comment("Implantes permitidos durante la recuperacion (los que tiene la gente normal de Night City).")
                .defineListAllowEmpty("averageImplants",
                        List.of("chromeware:kiroshi_optics", "chromeware:biomonitor",
                                "chromeware:cyber_arm", "chromeware:cyber_leg", "chromeware:cyber_torso"),
                        () -> "chromeware:item", o -> o instanceof String);
        RECOVERY_START_LOSS = b.comment("Perdida de humanidad (%) con la que empieza la recuperacion.")
                .defineInRange("startLossPercent", 90.0, 50.0, 99.0);
        RECOVERY_PER_MINUTE = b.comment("Humanidad recuperada por minuto (%).")
                .defineInRange("recoveryPerMinute", 2.0, 0.1, 100.0);
        RELEASE_AT_HUMANITY = b.comment("Al llegar a esta humanidad (%) la cibersicosis termina del todo.")
                .defineInRange("releaseAtHumanity", 70.0, 10.0, 100.0);
        b.pop();

        b.push("sandevistan");
        SANDE_GIF = b.define("gifOverlay", true);
        SANDE_OVERLOAD = b.define("overload", true);
        SANDE_NO_COOLDOWN = b.comment("Quita el cooldown del Sandevistan: se puede usar seguido hasta que llegue la sobrecarga (3-8 usos).")
                .define("noCooldown", true);
        OVERLOAD_MIN_USES = b.defineInRange("overloadMinUses", 3, 1, 50);
        OVERLOAD_MAX_USES = b.defineInRange("overloadMaxUses", 8, 1, 50);
        OVERLOAD_COOLDOWN_SECONDS = b.comment("Tiempo de espera (segundos) en el que no se puede usar el Sandevistan despues de una sobrecarga. 0 = sin espera.")
                .defineInRange("overloadCooldownSeconds", 90, 0, 3600);
        OVERLOAD_WINDOW_MINUTES = b.defineInRange("overloadWindowMinutes", 20, 1, 240);
        b.pop();
        b.push("mantis");
        MANTIS_CLIMB = b.comment("Escalar paredes con las dos Mantis Blades desplegadas.")
                .define("wallClimb", true);
        MANTIS_AUTO = b.comment("Acercarte a una pared (avanzando) saca las cuchillas solas y te agarra. Agacharte lo evita.")
                .define("autoClimb", true);
        MANTIS_MARKS = b.comment("Las cuchillas dejan marcas de corte en el bloque (solo visuales, en tu pantalla).")
                .define("scratchMarks", true);
        b.pop();
        b.push("ropes");
        ROPES = b.comment("Cable del Monowire: con el Monowire desplegado, la tecla lo lanza a un bloque y te jala hacia el.")
                .define("enabled", true);
        b.pop();
        SPEC = b.build();
    }

    private PsyConfig() {}
}
