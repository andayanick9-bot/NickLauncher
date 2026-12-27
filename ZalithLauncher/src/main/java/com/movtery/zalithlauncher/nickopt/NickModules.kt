package com.movtery.zalithlauncher.nickopt

import com.movtery.zalithlauncher.game.addons.modloader.ModLoader
import com.movtery.zalithlauncher.setting.GameUiSettings

enum class Category(val label: String) {
    ENTITY("Entity"), RENDERING("Rendering"), FPS("FPS"), HUD("HUD"), GAMEPLAY("Gameplay")
}

enum class Impact(val label: String) { NONE("No FPS gain"), LOW("Low"), MEDIUM("Medium"), HIGH("High") }

/** A value the user can change from a module's settings button. */
data class Level(val label: String, val range: IntRange, val default: Int)

/** One line of options.txt. [value] receives what the game has now and the module level. */
data class OptKey(
    val key: String,
    val since: String,
    val value: (current: String?, level: Int) -> String
)

data class ModRef(val slug: String, val modId: String)

sealed interface Kind {
    /** Vanilla settings written to options.txt at every launch, and restored when turned off. */
    data class Options(val keys: List<OptKey>) : Kind

    /** A real mod downloaded from Modrinth into the selected version. */
    data class Mod(
        val main: ModRef,
        val companions: List<ModRef> = emptyList(),
        val loaders: Set<ModLoader>,
        val conflicts: Set<String> = emptySet(),
        val warning: String? = null
    ) : Kind

    /** A widget drawn by the launcher over the game. */
    data class Flag(val get: () -> Boolean, val set: (Boolean) -> Unit) : Kind

    /** A launcher setting. The old value is kept and put back when turned off. */
    data class Tweak(val target: Target) : Kind

    /** Listed so the user knows why it cannot be switched on. */
    data class Unavailable(val reason: String) : Kind
}

enum class Target { RESOLUTION, RAM, SUSTAINED, REFRESH, AUTO_PROFILE }

data class NickModule(
    val id: String,
    val category: Category,
    val title: String,
    val description: String,
    val impact: Impact,
    val kind: Kind,
    val level: Level? = null,
    val keywords: String = ""
)

private val FABRIC = setOf(ModLoader.FABRIC, ModLoader.QUILT)
private val FABRIC_NEO = FABRIC + ModLoader.NEOFORGE
private val ALL_LOADERS = FABRIC_NEO + ModLoader.FORGE

private fun flag(setting: () -> Boolean, save: (Boolean) -> Unit) = Kind.Flag(setting, save)

private fun key(name: String, since: String = "1.8", value: (String?, Int) -> String) =
    OptKey(name, since, value)

/** Keeps the quoting style newer versions use for some values. */
private fun quotedLike(current: String?, value: String) =
    if (current?.startsWith("\"") == true) "\"$value\"" else value

object NickModules {
    val all: List<NickModule> by lazy { entity + rendering + fps + hud + gameplay }

    fun byId(id: String) = all.firstOrNull { it.id == id }

    private val entity = listOf(
        NickModule(
            "entityculling", Category.ENTITY, "Entity, Player & Block Entity Culling",
            "Entity Culling mod: skips drawing mobs, players, chests and other block entities hidden behind blocks or off screen.",
            Impact.HIGH,
            Kind.Mod(ModRef("entityculling", "entityculling"), loaders = ALL_LOADERS),
            keywords = "entity culling player culling block entity off-screen occlusion tile"
        ),
        NickModule(
            "entity_distance", Category.ENTITY, "Entity Distance",
            "Vanilla entity distance. Lower values draw mobs and items only when they are closer.",
            Impact.MEDIUM,
            Kind.Options(listOf(key("entityDistanceScaling", "1.16") { _, level -> "${level / 100f}" })),
            Level("Entity distance %", 50..100, 75),
            keywords = "render item armor stand dynamic"
        ),
        NickModule(
            "entity_shadows", Category.ENTITY, "Entity Render: No Shadows",
            "Turns off the round shadows under mobs, players and items.",
            Impact.LOW,
            Kind.Options(listOf(key("entityShadows") { _, _ -> "false" }))
        ),
        NickModule(
            "lithium", Category.ENTITY, "Mob AI Optimization",
            "Lithium mod: faster mob AI and game logic in single player. Does nothing on remote servers.",
            Impact.MEDIUM,
            Kind.Mod(ModRef("lithium", "lithium"), loaders = FABRIC_NEO)
        ),
        NickModule(
            "hide_entities", Category.ENTITY, "Hide Entities",
            "Hide all entities completely.", Impact.NONE,
            Kind.Unavailable("Needs an in-game mod that Nick Launcher does not have yet. Use Entity Distance instead."),
            keywords = "item entity armor stand"
        ),
        NickModule(
            "block_entity_distance", Category.ENTITY, "Tile Entity Distance",
            "Separate draw distance for chests, signs and similar.", Impact.NONE,
            Kind.Unavailable("Vanilla has no such setting. Culling above already skips hidden block entities."),
            keywords = "block entity"
        )
    )

    private val rendering = listOf(
        NickModule(
            "sodium", Category.RENDERING, "Sodium (experimental on Android)",
            "Much faster chunk rendering. Sodium crashes on Android launchers unless Podium is installed, so both are added together.",
            Impact.HIGH,
            Kind.Mod(
                ModRef("sodium", "sodium"),
                companions = listOf(ModRef("podium", "podium")),
                loaders = FABRIC_NEO,
                conflicts = setOf("embeddium", "rubidium", "optifine"),
                warning = "Not supported by the Sodium team on Android. Use the LTW or MobileGlues renderer. Turn this off if the game crashes."
            ),
            keywords = "chunk rendering block face culling"
        ),
        NickModule(
            "embeddium", Category.RENDERING, "Chunk Rendering (Embeddium)",
            "Sodium-based chunk renderer for Forge.",
            Impact.HIGH,
            Kind.Mod(
                ModRef("embeddium", "embeddium"),
                loaders = setOf(ModLoader.FORGE),
                conflicts = setOf("sodium", "rubidium", "optifine"),
                warning = "Test your renderer after enabling."
            ),
            keywords = "forge sodium occlusion"
        ),
        NickModule(
            "immediatelyfast", Category.RENDERING, "ImmediatelyFast",
            "Batches HUD, text, item and entity drawing to use the GPU better.",
            Impact.MEDIUM,
            Kind.Mod(ModRef("immediatelyfast", "immediatelyfast"), loaders = ALL_LOADERS, conflicts = setOf("optifine"))
        ),
        NickModule(
            "moreculling", Category.RENDERING, "More Culling & Block Face Culling",
            "More Culling mod: skips block faces and leaves you cannot see.",
            Impact.MEDIUM,
            Kind.Mod(ModRef("moreculling", "moreculling"), loaders = FABRIC_NEO, conflicts = setOf("optifine"))
        ),
        NickModule(
            "particle_core", Category.RENDERING, "Particle Culling",
            "Particle Core mod: skips particles outside your view.",
            Impact.MEDIUM,
            Kind.Mod(ModRef("particle-core", "particle_core"), loaders = ALL_LOADERS),
            keywords = "frustum particle"
        ),
        NickModule(
            "xodium", Category.RENDERING, "Xodium Optimization",
            "Xodium mod: lowers memory use and stutter. A small, newer mod with builds for very few versions.",
            Impact.LOW,
            Kind.Mod(ModRef("xodium", "xodium"), loaders = setOf(ModLoader.FABRIC)),
            keywords = "xolduim xoldium"
        ),
        NickModule(
            "fast_graphics", Category.RENDERING, "Fast Render",
            "Sets graphics to Fast.", Impact.HIGH,
            Kind.Options(listOf(key("graphicsMode", "1.16") { _, _ -> "0" }))
        ),
        NickModule(
            "resolution", Category.RENDERING, "Render Resolution",
            "Draws the game at a lower resolution. The strongest FPS boost on weak GPUs.",
            Impact.HIGH, Kind.Tweak(Target.RESOLUTION),
            Level("Resolution %", 40..100, 75), keywords = "fast render scale"
        ),
        NickModule(
            "render_distance", Category.RENDERING, "Render Distance",
            "Fixes render distance at launch.", Impact.HIGH,
            Kind.Options(listOf(key("renderDistance") { _, level -> "$level" })),
            Level("Chunks", 2..24, 8), keywords = "dynamic chunk"
        ),
        NickModule(
            "clouds", Category.RENDERING, "Cloud Rendering: Off",
            "Stops drawing clouds.", Impact.LOW,
            Kind.Options(listOf(key("renderClouds") { current, _ -> quotedLike(current, "false") }))
        )
    )

    private val fps = listOf(
        NickModule(
            "ram", Category.FPS, "Memory Management",
            "Sets Java memory to a safe amount for this phone.", Impact.MEDIUM,
            Kind.Tweak(Target.RAM), keywords = "ram heap"
        ),
        NickModule(
            "ferritecore", Category.FPS, "Memory Saver (FerriteCore)",
            "FerriteCore mod: reduces the memory the game uses.", Impact.MEDIUM,
            Kind.Mod(ModRef("ferrite-core", "ferritecore"), loaders = ALL_LOADERS)
        ),
        NickModule(
            "auto_profile", Category.FPS, "Automatic Performance Profile",
            "Chooses memory and render resolution from your phone's specs.", Impact.MEDIUM,
            Kind.Tweak(Target.AUTO_PROFILE), keywords = "low-end high-end device"
        ),
        NickModule(
            "max_fps", Category.FPS, "FPS Stabilizer",
            "Caps FPS so the phone heats less and frame pacing stays even. Turns VSync off.", Impact.MEDIUM,
            Kind.Options(
                listOf(
                    key("maxFps") { _, level -> "$level" },
                    key("enableVsync") { _, _ -> "false" }
                )
            ),
            Level("FPS limit", 30..240, 60), keywords = "smooth gameplay"
        ),
        NickModule(
            "mipmaps", Category.FPS, "Frame Time: No Mipmaps",
            "Turns mipmaps off to lower texture work and memory.", Impact.LOW,
            Kind.Options(
                listOf(
                    key("mipmapLevels") { _, _ -> "0" },
                    key("biomeBlendRadius") { _, _ -> "0" }
                )
            ),
            keywords = "biome blend"
        ),
        NickModule(
            "sustained", Category.FPS, "Sustained Performance",
            "Asks Android for steady clocks in long sessions. Only some phones support it.", Impact.LOW,
            Kind.Tweak(Target.SUSTAINED), keywords = "stabilizer"
        ),
        NickModule(
            "refresh", Category.FPS, "Smooth Display (High Refresh)",
            "Asks for the screen's highest refresh rate in game.", Impact.LOW,
            Kind.Tweak(Target.REFRESH), keywords = "144hz smooth gameplay"
        ),
        NickModule(
            "dynamic_fps", Category.FPS, "Background Task Optimization",
            "Dynamic FPS mod: lowers FPS when the game is not in focus.", Impact.LOW,
            Kind.Mod(ModRef("dynamic-fps", "dynamic_fps"), loaders = ALL_LOADERS),
            keywords = "reduced background processing"
        ),
        NickModule(
            "badoptimizations", Category.FPS, "Extra FPS Fixes",
            "BadOptimizations mod: skips repeated lighting and sky work.", Impact.LOW,
            Kind.Mod(ModRef("badoptimizations", "badoptimizations"), loaders = ALL_LOADERS)
        )
    )

    private val hud = listOf(
        NickModule(
            "hud_fps", Category.HUD, "FPS & Frame Time", "FPS counter with frame time.", Impact.NONE,
            flag({ GameUiSettings.hudFps.getValue() }) { GameUiSettings.hudFps.save(it) }
        ),
        NickModule(
            "hud_cps", Category.HUD, "CPS Counter", "Left and right clicks per second.", Impact.NONE,
            flag({ GameUiSettings.hudCps.getValue() }) { GameUiSettings.hudCps.save(it) }
        ),
        NickModule(
            "hud_keys", Category.HUD, "Keystrokes", "Shows W A S D, space, sneak and mouse buttons as you press them.", Impact.NONE,
            flag({ GameUiSettings.hudKeys.getValue() }) { GameUiSettings.hudKeys.save(it) }
        ),
        NickModule(
            "hud_memory", Category.HUD, "Memory Usage", "Game memory and phone RAM in use.", Impact.NONE,
            flag({ GameUiSettings.hudMemory.getValue() }) { GameUiSettings.hudMemory.save(it) },
            keywords = "ram monitor"
        ),
        NickModule(
            "hud_clock", Category.HUD, "Clock", "Real time of day.", Impact.NONE,
            flag({ GameUiSettings.hudClock.getValue() }) { GameUiSettings.hudClock.save(it) }
        ),
        NickModule(
            "hud_session", Category.HUD, "Session Time", "How long you have been playing.", Impact.NONE,
            flag({ GameUiSettings.hudSession.getValue() }) { GameUiSettings.hudSession.save(it) }
        ),
        NickModule(
            "hud_plus", Category.HUD, "Ping, Coords, Direction, Biome, Armor, Potion",
            "HUD+ mod. These need data from inside the game. Press Right Shift in game to edit it.", Impact.NONE,
            Kind.Mod(ModRef("hud-+", "hud-plus"), loaders = FABRIC_NEO + ModLoader.FORGE),
            keywords = "ping coordinates hud"
        ),
        NickModule(
            "hud_day", Category.HUD, "Day Counter",
            "Simple HUD Enhanced mod: in-game day and time.", Impact.NONE,
            Kind.Mod(ModRef("simple-hud-enhanced", "simplehudenhanced"), loaders = FABRIC_NEO)
        ),
        NickModule(
            "hud_saturation", Category.HUD, "Saturation HUD",
            "AppleSkin mod: shows saturation on the hunger bar.", Impact.NONE,
            Kind.Mod(ModRef("appleskin", "appleskin"), loaders = ALL_LOADERS)
        )
    )

    private val gameplay = listOf(
        NickModule(
            "auto_gg", Category.GAMEPLAY, "GG Button",
            "A button in game that opens chat, types your message and sends it. It is pressed by you, not automatic.",
            Impact.NONE,
            flag({ GameUiSettings.hudGg.getValue() }) { GameUiSettings.hudGg.save(it) },
            keywords = "automatic gg chat shortcut"
        ),
        NickModule(
            "particles", Category.GAMEPLAY, "Fewer Particles",
            "1 = decreased, 2 = minimal.", Impact.MEDIUM,
            Kind.Options(listOf(key("particles") { _, level -> "$level" })),
            Level("Particle level", 1..2, 1), keywords = "hide unnecessary particles"
        ),
        NickModule(
            "visual_effects", Category.GAMEPLAY, "Reduce Visual Effects",
            "Turns off smooth lighting, screen distortion and FOV effects.", Impact.MEDIUM,
            Kind.Options(
                listOf(
                    key("ao") { current, _ -> if (current == "true" || current == "false") "false" else "0" },
                    key("screenEffectScale", "1.16.2") { _, _ -> "0.0" },
                    key("fovEffectScale", "1.16.2") { _, _ -> "0.0" }
                )
            )
        ),
        NickModule(
            "animations", Category.GAMEPLAY, "Optimize Animations",
            "Turns off view bobbing and menu blur. Block texture animations stay.", Impact.LOW,
            Kind.Options(
                listOf(
                    key("bobView") { _, _ -> "false" },
                    key("menuBackgroundBlurriness", "1.20.5") { _, _ -> "0" }
                )
            )
        ),
        NickModule(
            "simulation", Category.GAMEPLAY, "Background Entity Reduction",
            "Lower simulation distance: far mobs and machines stop updating. 1.18 and newer.", Impact.MEDIUM,
            Kind.Options(listOf(key("simulationDistance", "1.18") { _, level -> "$level" })),
            Level("Chunks", 5..16, 8), keywords = "simulation distance"
        ),
        NickModule(
            "chunk_updates", Category.GAMEPLAY, "Smart Chunk Loading",
            "Builds chunks in the background to avoid stutter. 1.18 and newer.", Impact.LOW,
            Kind.Options(listOf(key("prioritizeChunkUpdates", "1.18") { _, _ -> "0" }))
        )
    )
}
