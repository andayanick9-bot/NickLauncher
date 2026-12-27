package com.movtery.zalithlauncher.nickopt

/** [modules] maps a module id to its level (0 when it has none). */
data class NickPreset(
    val id: String,
    val name: String,
    val description: String,
    val info: String,
    val modules: Map<String, Int>
)

object NickPresets {
    val builtIn = listOf(
        NickPreset(
            "ultra", "Ultra Smooth", "Low-end phones: stable FPS first.",
            "Biggest gain. Looks simpler: 70% resolution, 6 chunks, minimal particles.",
            mapOf(
                "fast_graphics" to 0, "resolution" to 70, "render_distance" to 6, "simulation" to 5,
                "entity_distance" to 50, "entity_shadows" to 0, "particles" to 2, "clouds" to 0,
                "visual_effects" to 0, "animations" to 0, "mipmaps" to 0, "chunk_updates" to 0,
                "max_fps" to 60, "ram" to 0, "sustained" to 0, "entityculling" to 0,
                "immediatelyfast" to 0, "ferritecore" to 0, "lithium" to 0, "dynamic_fps" to 0
            )
        ),
        NickPreset(
            "balanced", "Balanced", "Everyday play: good looks, smooth frames.",
            "Medium gain. 8 chunks, fewer particles, 90 FPS limit.",
            mapOf(
                "render_distance" to 8, "simulation" to 8, "entity_distance" to 75, "particles" to 1,
                "max_fps" to 90, "chunk_updates" to 0, "ram" to 0, "entityculling" to 0,
                "immediatelyfast" to 0, "ferritecore" to 0, "lithium" to 0
            )
        ),
        NickPreset(
            "performance", "Performance+", "High-end phones: high refresh, full looks.",
            "Keeps quality. 12 chunks, 144 FPS limit, culling mods.",
            mapOf(
                "render_distance" to 12, "simulation" to 10, "max_fps" to 144, "refresh" to 0,
                "chunk_updates" to 0, "ram" to 0, "entityculling" to 0, "immediatelyfast" to 0,
                "moreculling" to 0, "lithium" to 0, "ferritecore" to 0
            )
        ),
        NickPreset(
            "pvp", "PvP Mode", "Responsive controls and a clear view.",
            "Few particles, no bobbing, FPS / CPS / keystrokes HUD, ping through HUD+.",
            mapOf(
                "particles" to 2, "clouds" to 0, "entity_shadows" to 0, "animations" to 0,
                "visual_effects" to 0, "max_fps" to 144, "refresh" to 0, "entityculling" to 0,
                "immediatelyfast" to 0, "hud_fps" to 0, "hud_cps" to 0, "hud_keys" to 0,
                "hud_plus" to 0, "auto_gg" to 0
            )
        )
    )
}
