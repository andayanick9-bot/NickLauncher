package com.movtery.zalithlauncher.nickopt

import com.movtery.zalithlauncher.game.addons.modloader.ModLoader
import com.movtery.zalithlauncher.game.version.installed.Version
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.ZipFile

/** The mod ids found in a version's mods folder. */
data class InstalledMods(val ids: Set<String>)

/**
 * Adds optimizer mods from Modrinth and turns them off again. Only files recorded as
 * added here are ever renamed; the player's own mods are never touched.
 */
object NickMods {
    private const val RECORD = "nick_optimizer_mods.json"
    private val client by lazy { OkHttpClient() }
    private val idCache = ConcurrentHashMap<String, List<String>>()

    private fun folder(version: Version) = File(version.getGameDir(), "mods")

    private fun record(version: Version): JSONObject =
        runCatching { JSONObject(File(version.getGameDir(), RECORD).readText()) }.getOrElse { JSONObject() }

    private fun save(version: Version, record: JSONObject) {
        version.getGameDir().mkdirs()
        File(version.getGameDir(), RECORD).writeText(record.toString())
    }

    /** Recorded files of a module that are still present and enabled. */
    fun ownFiles(version: Version?, moduleId: String): List<File> {
        val target = version ?: return emptyList()
        val names = record(target).optJSONArray(moduleId) ?: return emptyList()
        return (0 until names.length())
            .map { File(folder(target), names.getString(it)) }
            .filter { it.isFile }
    }

    fun scan(version: Version?): InstalledMods {
        val target = version ?: return InstalledMods(emptySet())
        val jars = folder(target).listFiles { file -> file.isFile && file.name.endsWith(".jar") }
        return InstalledMods(jars.orEmpty().flatMapTo(mutableSetOf()) { idsOf(it) })
    }

    private fun idsOf(jar: File): List<String> =
        idCache.getOrPut("${jar.path}:${jar.length()}:${jar.lastModified()}") {
            runCatching {
                ZipFile(jar).use { zip ->
                    fun text(name: String) = zip.getEntry(name)?.let { entry ->
                        zip.getInputStream(entry).bufferedReader().use { it.readText() }
                    }
                    val json = text("fabric.mod.json")
                    val toml = text("META-INF/neoforge.mods.toml") ?: text("META-INF/mods.toml")
                    buildList {
                        json?.let { add(JSONObject(it).getString("id")) }
                        toml?.let { content ->
                            //the first modId after [[mods]] is the mod itself, later ones are dependencies
                            Regex("modId\\s*=\\s*[\"']([^\"']+)")
                                .find(content.substringAfter("[[mods]]"))
                                ?.let { add(it.groupValues[1]) }
                        }
                    }
                }
            }.getOrDefault(emptyList())
        }

    private class Download(val projectId: String, val name: String, val url: String, val sha1: String, val dependencies: List<String>)

    private fun get(url: String): String {
        val request = Request.Builder().url(url).header("User-Agent", "NickLauncher/1.0").build()
        return client.newCall(request).execute().use { response ->
            check(response.isSuccessful) { "Modrinth: HTTP ${response.code}" }
            response.body.string()
        }
    }

    private fun find(project: String, mc: String, loader: ModLoader): Download? {
        //Quilt also runs Fabric builds
        val loaders = if (loader == ModLoader.QUILT) "[\"quilt\",\"fabric\"]"
        else "[\"${loader.displayName.lowercase()}\"]"
        val url = "https://api.modrinth.com/v2/project".toHttpUrl().newBuilder()
            .addPathSegment(project)
            .addPathSegment("version")
            .addQueryParameter("loaders", loaders)
            .addQueryParameter("game_versions", "[\"$mc\"]")
            .build()
        val list = JSONArray(get(url.toString()))
        val versions = (0 until list.length()).map { list.getJSONObject(it) }
        val chosen = versions.firstOrNull { it.optString("version_type") == "release" }
            ?: versions.firstOrNull() ?: return null
        val files = chosen.getJSONArray("files")
        val all = (0 until files.length()).map { files.getJSONObject(it) }
        val file = all.firstOrNull { it.optBoolean("primary") } ?: all.first()
        val dependencies = chosen.optJSONArray("dependencies") ?: JSONArray()
        return Download(
            projectId = chosen.getString("project_id"),
            name = File(file.getString("filename")).name,
            url = file.getString("url"),
            sha1 = file.getJSONObject("hashes").getString("sha1"),
            dependencies = (0 until dependencies.length())
                .map { dependencies.getJSONObject(it) }
                .filter { it.optString("dependency_type") == "required" && !it.isNull("project_id") }
                .map { it.getString("project_id") }
        )
    }

    /** Downloads to a temporary file and checks it before it becomes a mod. */
    private fun fetch(download: Download, folder: File): File {
        val temp = File(folder, "${download.name}.part")
        val request = Request.Builder().url(download.url).header("User-Agent", "NickLauncher/1.0").build()
        try {
            client.newCall(request).execute().use { response ->
                check(response.isSuccessful) { "Download failed: HTTP ${response.code}" }
                temp.outputStream().use { response.body.byteStream().copyTo(it) }
            }
            val hash = MessageDigest.getInstance("SHA-1").digest(temp.readBytes())
                .joinToString("") { "%02x".format(it) }
            check(hash.equals(download.sha1, ignoreCase = true)) { "Download was damaged" }
            return temp
        } catch (e: Exception) {
            temp.delete()
            throw e
        }
    }

    suspend fun install(
        version: Version,
        moduleId: String,
        kind: Kind.Mod,
        loader: ModLoader
    ) = withContext(Dispatchers.IO) {
        val mc = version.getVersionInfo()?.minecraftVersion ?: error("Unknown Minecraft version")
        val folder = folder(version).apply { mkdirs() }
        val present = scan(version).ids
        val added = mutableListOf<File>()

        //resolve every main file first, so nothing is left half installed
        val wanted = (listOf(kind.main) + kind.companions)
            .filter { it.modId !in present }
            .map { ref -> find(ref.slug, mc, loader) ?: error("No ${ref.slug} build for $mc ${loader.displayName}") }

        val libraries = linkedMapOf<String, Download>()
        val queue = ArrayDeque(wanted.flatMap { it.dependencies })
        val seen = wanted.mapTo(mutableSetOf()) { it.projectId }
        while (queue.isNotEmpty() && seen.size < 12) {
            val project = queue.removeFirst()
            if (!seen.add(project)) continue
            val library = find(project, mc, loader) ?: error("A required library has no build for $mc")
            libraries[project] = library
            queue.addAll(library.dependencies)
        }

        try {
            libraries.values.forEach { library ->
                if (File(folder, library.name).exists()) return@forEach
                val temp = fetch(library, folder)
                if (idsOf(temp).any { it in present }) temp.delete()
                else check(temp.renameTo(File(folder, library.name))) { "Could not save ${library.name}" }
            }
            wanted.forEach { download ->
                val file = File(folder, download.name)
                check(!file.exists()) { "${download.name} is already in the mods folder" }
                File(folder, "${download.name}.disabled").delete()
                check(fetch(download, folder).renameTo(file)) { "Could not save ${download.name}" }
                added.add(file)
            }
        } catch (e: Exception) {
            added.forEach { it.delete() }
            throw e
        }

        val record = record(version)
        record.put(moduleId, JSONArray(added.map { it.name }))
        save(version, record)
    }

    fun disable(version: Version, moduleId: String) {
        ownFiles(version, moduleId).forEach {
            val disabled = File(it.parentFile, "${it.name}.disabled")
            disabled.delete()
            check(it.renameTo(disabled)) { "Could not turn off ${it.name}" }
        }
        val record = record(version)
        record.remove(moduleId)
        save(version, record)
    }
}
