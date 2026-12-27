package com.movtery.zalithlauncher.nickopt

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.movtery.zalithlauncher.game.addons.modloader.ModLoader
import com.movtery.zalithlauncher.game.launch.MCOptions
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.utils.isLowerVer
import com.movtery.zalithlauncher.setting.GameSettings
import com.movtery.zalithlauncher.setting.LauncherSettings
import com.movtery.zalithlauncher.setting.PerformanceChoice
import com.movtery.zalithlauncher.setting.RendererSettings
import com.movtery.zalithlauncher.setting.applyPerformanceChoice
import com.movtery.zalithlauncher.utils.device.Architecture
import com.movtery.zalithlauncher.utils.logging.Logger
import com.movtery.zalithlauncher.utils.platform.bytesToMB
import com.movtery.zalithlauncher.utils.platform.getFreeMemory
import com.movtery.zalithlauncher.utils.platform.getMaxMemoryForSettings
import com.movtery.zalithlauncher.utils.platform.getTotalMemory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import nick.performance.DeviceProfiler
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

private const val TAG = "NickOptimizer"
private const val BACKUP_FILE = "nick_optimizer_backup.json"

/** What a module can do for the selected version. */
data class Status(
    val on: Boolean,
    /** null when the switch can be used */
    val blocked: String?,
    val label: String
)

object NickOptimizer {
    /** Changes on every edit so screens read the new state. */
    var revision by mutableIntStateOf(0)
        private set

    private fun readState(): JSONObject =
        runCatching { JSONObject(LauncherSettings.nickOptState.getValue()) }.getOrElse { JSONObject() }

    private fun JSONObject.set(name: String): MutableSet<String> {
        val array = optJSONArray(name) ?: return mutableSetOf()
        return (0 until array.length()).mapTo(mutableSetOf()) { array.getString(it) }
    }

    private fun JSONObject.map(name: String): JSONObject =
        optJSONObject(name) ?: JSONObject().also { put(name, it) }

    private fun edit(block: (JSONObject) -> Unit) {
        val state = readState()
        block(state)
        LauncherSettings.nickOptState.save(state.toString())
        revision++
    }

    fun level(module: NickModule): Int {
        val spec = module.level ?: return 0
        return (readState().optJSONObject("levels")?.optInt(module.id, spec.default) ?: spec.default)
            .coerceIn(spec.range.first, spec.range.last)
    }

    fun setLevel(module: NickModule, value: Int) {
        edit { it.map("levels").put(module.id, value) }
        //launcher values take effect right away when the module is already on
        val kind = module.kind
        if (kind is Kind.Tweak && kind.target == Target.RESOLUTION && module.id in readState().set("on")) {
            RendererSettings.resolutionRatio.save(value)
        }
    }

    private fun minecraft(version: Version?) = version?.getVersionInfo()?.minecraftVersion

    fun loaderOf(version: Version?): ModLoader? =
        version?.getVersionInfo()?.loaderInfos?.map { it.loader }?.firstOrNull {
            it == ModLoader.FABRIC || it == ModLoader.FORGE || it == ModLoader.NEOFORGE || it == ModLoader.QUILT
        }

    /** Reads the real state: a mod is only "on" when its file is in the mods folder. */
    fun status(module: NickModule, version: Version?, mods: InstalledMods): Status {
        val state = readState()
        return when (val kind = module.kind) {
            is Kind.Unavailable -> Status(false, kind.reason, "Not available")
            is Kind.Flag -> Status(kind.get(), null, "Built in")
            is Kind.Tweak -> Status(module.id in state.set("on"), null, "Built in")
            is Kind.Options -> {
                val mc = minecraft(version)
                val on = module.id in state.set("on")
                if (mc != null && kind.keys.all { mc.isLowerVer(it.since) }) {
                    Status(on, "Needs Minecraft ${kind.keys.minOf { it.since }} or newer", "Not for $mc")
                } else Status(on, null, "Game setting, applied at launch")
            }
            is Kind.Mod -> {
                val ours = NickMods.ownFiles(version, module.id).isNotEmpty()
                val present = kind.main.modId in mods.ids
                val loader = loaderOf(version)
                val conflict = kind.conflicts.firstOrNull { it in mods.ids }
                    ?: "optifine".takeIf { "optifine" in kind.conflicts && hasOptiFine(version) }
                when {
                    version == null -> Status(false, "Select a version first", "Mod")
                    ours -> Status(true, null, "Mod installed")
                    present -> Status(true, "You added this mod yourself, manage it in Mods", "Already installed")
                    loader == null -> Status(false, "Needs ${names(kind.loaders)}", "Needs a mod loader")
                    loader !in kind.loaders -> Status(false, "Needs ${names(kind.loaders)}", "Not for ${loader.displayName}")
                    conflict != null -> Status(false, "Conflicts with $conflict", "Conflict")
                    else -> Status(false, null, "Downloads from Modrinth")
                }
            }
        }
    }

    private fun names(loaders: Set<ModLoader>) = loaders.joinToString(" or ") { it.displayName }

    private fun hasOptiFine(version: Version?) =
        version?.getVersionInfo()?.loaderInfos?.any { it.loader == ModLoader.OPTIFINE } == true

    /** Turns a module on or off. Returns a message when it could not be done. */
    suspend fun setEnabled(
        context: Context,
        module: NickModule,
        version: Version?,
        enable: Boolean
    ): String? {
        val status = status(module, version, NickMods.scan(version))
        if (status.on == enable) return null
        if (enable && status.blocked != null) return status.blocked
        val result = runCatching {
            when (val kind = module.kind) {
                is Kind.Unavailable -> error(kind.reason)
                is Kind.Flag -> kind.set(enable)
                is Kind.Options -> Unit
                is Kind.Tweak -> tweak(context, module, kind.target, enable)
                is Kind.Mod -> {
                    val target = version ?: error("Select a version first")
                    if (enable) NickMods.install(target, module.id, kind, loaderOf(target) ?: error("No mod loader"))
                    else if (NickMods.ownFiles(target, module.id).isEmpty()) error("This mod was not added by the optimizer")
                    else NickMods.disable(target, module.id)
                }
            }
        }
        result.exceptionOrNull()?.let {
            Logger.warning(TAG, "Module ${module.id} failed", it)
            return it.message ?: "Failed"
        }
        edit { state ->
            val on = state.set("on")
            val mine = state.set("mine")
            if (enable) {
                on.add(module.id)
                mine.add(module.id)
            } else {
                on.remove(module.id)
                mine.remove(module.id)
            }
            state.put("on", JSONArray(on.toList()))
            state.put("mine", JSONArray(mine.toList()))
        }
        return null
    }

    private fun tweak(context: Context, module: NickModule, target: Target, enable: Boolean) {
        if (enable) {
            val old = when (target) {
                Target.RESOLUTION -> "${RendererSettings.resolutionRatio.getValue()}"
                Target.RAM -> "${GameSettings.ramAllocation.getValue() ?: 0}"
                Target.SUSTAINED -> "${RendererSettings.sustainedPerformance.getValue()}"
                Target.REFRESH -> "${RendererSettings.requestMaxRefreshRate.getValue()}"
                Target.AUTO_PROFILE ->
                    "${GameSettings.ramAllocation.getValue() ?: 0},${RendererSettings.resolutionRatio.getValue()}"
            }
            edit { it.map("old").put(module.id, old) }
            when (target) {
                Target.RESOLUTION -> RendererSettings.resolutionRatio.save(level(module))
                Target.RAM -> GameSettings.ramAllocation.save(recommendedHeap(context))
                Target.SUSTAINED -> RendererSettings.sustainedPerformance.save(true)
                Target.REFRESH -> RendererSettings.requestMaxRefreshRate.save(true)
                Target.AUTO_PROFILE -> applyPerformanceChoice(context, PerformanceChoice.AUTO)
            }
        } else {
            val old = readState().optJSONObject("old")?.optString(module.id).orEmpty()
            if (old.isEmpty()) return
            fun ram(value: String) {
                value.toIntOrNull()?.takeIf { it > 0 }?.let { GameSettings.ramAllocation.save(it) }
            }
            when (target) {
                Target.RESOLUTION -> old.toIntOrNull()?.let { RendererSettings.resolutionRatio.save(it) }
                Target.RAM -> ram(old)
                Target.SUSTAINED -> RendererSettings.sustainedPerformance.save(old.toBoolean())
                Target.REFRESH -> RendererSettings.requestMaxRefreshRate.save(old.toBoolean())
                Target.AUTO_PROFILE -> {
                    ram(old.substringBefore(','))
                    old.substringAfter(',').toIntOrNull()?.let { RendererSettings.resolutionRatio.save(it) }
                }
            }
        }
    }

    private fun recommendedHeap(context: Context): Int {
        val settings = DeviceProfiler.recommend(
            getTotalMemory(context).bytesToMB().toInt(),
            getFreeMemory(context).bytesToMB().toInt(),
            Runtime.getRuntime().availableProcessors(),
            Architecture.is64BitsDevice,
            null
        )
        return minOf(settings.heapMb, getMaxMemoryForSettings(context))
    }

    /** Turns off everything the optimizer turned on, including presets. */
    suspend fun restoreDefaults(context: Context, version: Version?): List<String> {
        val problems = mutableListOf<String>()
        readState().set("mine").mapNotNull { NickModules.byId(it) }.forEach { module ->
            setEnabled(context, module, version, false)?.let { problems.add("${module.title}: $it") }
        }
        edit {
            it.remove("levels")
            it.put("byPreset", JSONArray())
        }
        LauncherSettings.nickOptPreset.save("")
        return problems
    }

    // ---- presets ----

    fun recommendedPreset(context: Context): NickPreset {
        val profile = DeviceProfiler.detect(
            getTotalMemory(context).bytesToMB().toInt(),
            Runtime.getRuntime().availableProcessors(),
            Architecture.is64BitsDevice
        )
        return when (profile) {
            DeviceProfiler.Profile.LOW_END -> NickPresets.builtIn[0]
            DeviceProfiler.Profile.BALANCED -> NickPresets.builtIn[1]
            DeviceProfiler.Profile.HIGH_PERFORMANCE -> NickPresets.builtIn[2]
        }
    }

    private fun custom(): JSONObject =
        runCatching { JSONObject(LauncherSettings.nickOptCustom.getValue()) }.getOrElse { JSONObject() }

    private fun parse(id: String, name: String, description: String, data: JSONObject): NickPreset {
        val modules = data.optJSONObject("modules") ?: JSONObject()
        return NickPreset(
            id, name, description, data.optString("info", "Your own selection."),
            modules.keys().asSequence().associateWith { modules.getInt(it) }
        )
    }

    /** Built in presets, with the user's changes, followed by the user's own. */
    fun presets(): List<NickPreset> {
        val saved = custom()
        val base = NickPresets.builtIn.map { preset ->
            saved.optJSONObject(preset.id)?.let {
                parse(preset.id, preset.name, preset.description, it).copy(info = preset.info)
            } ?: preset
        }
        val own = saved.keys().asSequence()
            .filter { key -> NickPresets.builtIn.none { it.id == key } }
            .sorted()
            .map { parse(it, it, "Your preset", saved.getJSONObject(it)) }
        return base + own
    }

    fun savePreset(id: String, modules: Map<String, Int>) {
        val saved = custom()
        saved.put(id, JSONObject().put("modules", JSONObject().also { json ->
            modules.forEach { (key, value) -> json.put(key, value) }
        }))
        LauncherSettings.nickOptCustom.save(saved.toString())
        revision++
    }

    /** Removes a user preset, or resets a built in one. */
    fun removePreset(id: String) {
        val saved = custom()
        saved.remove(id)
        LauncherSettings.nickOptCustom.save(saved.toString())
        revision++
    }

    /** The modules that are on now, for saving as a preset. */
    fun currentSelection(version: Version?): Map<String, Int> {
        val mods = NickMods.scan(version)
        return NickModules.all
            .filter { status(it, version, mods).on }
            .associate { it.id to level(it) }
    }

    /** What applying a preset would change, as lines for the user to read. */
    fun preview(preset: NickPreset, version: Version?): List<String> {
        val mods = NickMods.scan(version)
        val previous = readState().set("byPreset")
        val lines = mutableListOf<String>()
        preset.modules.forEach { (id, value) ->
            val module = NickModules.byId(id) ?: return@forEach
            val status = status(module, version, mods)
            val detail = module.level?.let { " (${it.label}: $value)" }.orEmpty()
            lines += when {
                status.on -> "= ${module.title}$detail"
                status.blocked != null -> "\u00d7 ${module.title}: ${status.blocked}"
                module.kind is Kind.Mod -> "+ ${module.title} (download)"
                else -> "+ ${module.title}$detail"
            }
        }
        (previous - preset.modules.keys).mapNotNull { NickModules.byId(it) }.forEach {
            lines += "\u2212 ${it.title} (turned off)"
        }
        return lines
    }

    /**
     * Applies a preset. Only modules an earlier preset turned on are switched off;
     * anything the user enabled or installed alone stays.
     */
    suspend fun apply(
        context: Context,
        preset: NickPreset,
        version: Version?,
        progress: (String) -> Unit
    ): List<String> {
        val report = mutableListOf<String>()
        val previous = readState().set("byPreset")
        val turnedOn = previous.intersect(preset.modules.keys).toMutableSet()

        (previous - preset.modules.keys).mapNotNull { NickModules.byId(it) }.forEach { module ->
            progress(module.title)
            val error = setEnabled(context, module, version, false)
            report += if (error == null) "\u2212 ${module.title}" else "\u00d7 ${module.title}: $error"
        }
        preset.modules.forEach { (id, value) ->
            val module = NickModules.byId(id) ?: return@forEach
            progress(module.title)
            if (module.level != null) setLevel(module, value)
            val wasOn = status(module, version, NickMods.scan(version)).on
            val error = setEnabled(context, module, version, true)
            report += when {
                wasOn -> "= ${module.title}"
                error == null -> {
                    turnedOn.add(id)
                    "+ ${module.title}"
                }
                else -> "\u00d7 ${module.title}: $error"
            }
        }
        edit { it.put("byPreset", JSONArray(turnedOn.toList())) }
        LauncherSettings.nickOptPreset.save(preset.id)
        revision++
        return report
    }

    // ---- launch ----

    /**
     * Writes the enabled game settings into options.txt before the game starts, and puts
     * the player's own values back for modules that were turned off.
     */
    fun applyOptions(version: Version) {
        runCatching {
            val mc = minecraft(version) ?: return
            val state = readState()
            val on = state.set("on")
            val wanted = linkedMapOf<String, String>()
            NickModules.all.forEach { module ->
                val kind = module.kind
                if (kind is Kind.Options && module.id in on) {
                    kind.keys.forEach { option ->
                        if (MCOptions.containsKey(option.key) || !mc.isLowerVer(option.since)) {
                            wanted[option.key] = option.value(MCOptions.get(option.key), level(module))
                        }
                    }
                }
            }

            val file = File(version.getGameDir(), BACKUP_FILE)
            val backup = runCatching { JSONObject(file.readText()) }.getOrElse { JSONObject() }
            backup.keys().asSequence().toList().filter { it !in wanted }.forEach { name ->
                if (backup.isNull(name)) MCOptions.remove(name)
                else MCOptions.set(name, backup.getString(name))
                backup.remove(name)
            }
            wanted.forEach { (name, value) ->
                if (!backup.has(name)) backup.put(name, MCOptions.get(name) ?: JSONObject.NULL)
                MCOptions.set(name, value)
            }
            if (backup.length() == 0) file.delete() else file.writeText(backup.toString())
        }.onFailure {
            Logger.warning(TAG, "Failed to apply optimizer settings", it)
        }
    }

    suspend fun scan(version: Version?): InstalledMods = withContext(Dispatchers.IO) { NickMods.scan(version) }
}
