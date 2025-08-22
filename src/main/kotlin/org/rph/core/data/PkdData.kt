package org.rph.core.data

import com.google.gson.Gson
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.file.*
import java.security.MessageDigest
import java.util.*
import java.util.zip.ZipInputStream
import kotlin.io.path.*

object PkdData {

    data class PkdConfig(
        val folderOverride: Path,
        val cacheDir: Path,
        val githubOwner: String,
        val githubRepo: String = "pkd-data",
        val useLatest: Boolean = true,
        val tag: String? = null
    )

    data class Point3(val x: Int, val y: Int, val z: Int)
    data class RoomMeta(
        val width: Int,
        val height: Int,
        val length: Int,
        val frontDoor: Point3,
        val backDoor: Point3,
        val checkpoints: List<Point3> = emptyList(),
        val deathPlane: Int?
    )

    data class RoomAsset(
        val name: String,
        val map: String,
        val room: String,
        val schem: Path,
        val metaPath: Path?,
        val meta: RoomMeta?
    )

    data class DoorSchematic(
        val map: String,
        val front: Boolean,
        val schem: Path
    )

    private val gson = Gson()

    private lateinit var root: Path
    private var version: String = "unknown"

    private val byName = mutableMapOf<String, RoomAsset>()
    private val byMap = mutableMapOf<String, MutableList<String>>()
    private val doors = mutableMapOf<String, MutableList<DoorSchematic>>()

    fun init(cfg: PkdConfig) {
        if (Files.isDirectory(cfg.folderOverride)) {
            root = cfg.folderOverride
            version = readStringIfExists(cfg.folderOverride.resolve("pkd-data.version")) ?: "local"
            buildIndex()
            return
        }

        val cacheRoot = cfg.cacheDir.resolve("pkd-data") // expected to contain schematics/ room-meta/ pkd-data.version
        Files.createDirectories(cfg.cacheDir)
        val cachedVersion = readStringIfExists(cacheRoot.resolve("pkd-data.version"))

        val base = "https://github.com/${cfg.githubOwner}/${cfg.githubRepo}/releases" +
                (if (cfg.useLatest) "/latest" else "/download/${cfg.tag ?: error("tag required when useLatest=false")}")
        val verUrl = "$base/download/pkd-data.version"
        val zipUrl = "$base/download/pkd-data.zip"
        val shaUrl = "$base/download/pkd-data.sha256"

        val remoteVersion = httpGetText(verUrl)?.trim()
        val needUpdate = remoteVersion.isNullOrBlank() || remoteVersion != cachedVersion

        if (!Files.isDirectory(cacheRoot) || needUpdate) {
            val tmpDir = Files.createTempDirectory(cfg.cacheDir, "dl-")
            val zipPath = tmpDir.resolve("pkd-data.zip")
            val shaPath = tmpDir.resolve("pkd-data.sha256")

            httpDownload(zipUrl, zipPath)
            httpDownload(shaUrl, shaPath)
            verifySha256(zipPath, shaPath)

            val unpackDir = tmpDir.resolve("unpack")
            unzip(zipPath, unpackDir)
            require(Files.isDirectory(unpackDir.resolve("schematics"))) { "ZIP missing schematics/" }
            require(Files.isDirectory(unpackDir.resolve("room-meta"))) { "ZIP missing room-meta/" }

            val backup = cfg.cacheDir.resolve("pkd-data.bak")
            if (Files.exists(cacheRoot)) Files.move(cacheRoot, backup, StandardCopyOption.REPLACE_EXISTING)
            Files.move(unpackDir, cacheRoot, StandardCopyOption.ATOMIC_MOVE)
            if (Files.exists(backup)) backup.toFile().deleteRecursively()
            tmpDir.toFile().deleteRecursively()
        }

        root = cacheRoot
        version = readStringIfExists(root.resolve("pkd-data.version")) ?: "cache"
        buildIndex()
    }

    fun where(): String = "root=$root (version=$version)"
    fun maps(): Set<String> = byMap.keys
    fun rooms(map: String = "All"): List<String> = byMap[map] ?: emptyList()
    fun get(name: String): RoomAsset? = byName[name]
    fun openSchematic(name: String): InputStream? = get(name)?.let { Files.newInputStream(it.schem) }
    fun doors(map: String): MutableList<DoorSchematic> = doors[map] ?: mutableListOf()

    fun find(query: String): List<String> {
        val q = query.lowercase()
        val keys = byName.keys
        val starts = keys.filter { it.lowercase().startsWith(q) }
        return starts.ifEmpty { keys.filter { it.lowercase().contains(q) } }
    }

    // http
    private fun httpGetText(url: String): String? =
        http(url)?.use { it.reader().readText() }

    private fun httpDownload(url: String, dest: Path) {
        http(url)?.use { input ->
            Files.createDirectories(dest.parent)
            Files.newOutputStream(dest, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING).use { out ->
                input.copyTo(out)
            }
        } ?: error("Failed to download $url")
    }

    private fun http(url: String): InputStream? {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 15000
        conn.readTimeout = 60000
        conn.setRequestProperty("Accept", "application/octet-stream")
        return if (conn.responseCode in 200..299) conn.inputStream else null
    }

    // other
    private fun buildIndex() {
        byName.clear(); byMap.clear(); doors.clear()

        val schemRoot = root.resolve("schematics")
        require(Files.isDirectory(schemRoot)) { "Missing schematics/ in $root" }

        Files.list(schemRoot).use { maps ->
            maps.filter { Files.isDirectory(it) }.forEach { mapDir ->
                val mapName = mapDir.fileName.toString()
                Files.list(mapDir).use { files ->
                    files.filter { Files.isRegularFile(it) && it.fileName.toString().endsWith(".schematic", true) }
                        .forEach { schem ->
                            val base = schem.fileName.toString().removeSuffix(".schematic")
                            val expectedPrefix = "${mapName}_"
                            if (!base.startsWith(expectedPrefix)) return@forEach
                            val room = base.substring(expectedPrefix.length)

                            val metaPath = root.resolve("room-meta").resolve(mapName).resolve("$base.json")
                            val meta = if (Files.exists(metaPath))
                                Files.newBufferedReader(metaPath).use { gson.fromJson(it, RoomMeta::class.java) }
                            else null

                            val asset = RoomAsset(base, mapName, room, schem, if (Files.exists(metaPath)) metaPath else null, meta)
                            byName[base] = asset
                            byMap.getOrPut(mapName) { mutableListOf() }.add(base)
                            byMap.getOrPut("All") { mutableListOf() }.add(base)
                        }
                }
            }
        }
        byMap.values.forEach { it.sort() }
        println("Loaded ${byName.size} room assets across ${byMap.size} maps.")

        val doorRoot = root.resolve("doors")
        require(Files.isDirectory(doorRoot)) { "Missing doors/ in $root" }

        Files.list(doorRoot).use { maps ->
            maps.filter { Files.isDirectory(it) }.forEach { mapDir ->
                val mapName = mapDir.fileName.toString()
                Files.list(mapDir).use { files ->
                    files.filter { Files.isRegularFile(it) && it.fileName.toString().endsWith(".schematic", true) }
                        .forEach { schem ->
                            doors.getOrPut(mapName) { mutableListOf() }.add(DoorSchematic(mapName, "door_front" in schem.fileName.toString(), schem))
                        }
                }
            }
        }
    }

    private fun verifySha256(zipPath: Path, shaFile: Path) {
        val expected = readStringIfExists(shaFile)?.trim()?.lowercase()
            ?: error("Missing SHA256 file: $shaFile")
        val md = MessageDigest.getInstance("SHA-256")
        Files.newInputStream(zipPath).use { input ->
            val buf = ByteArray(8192)
            var r: Int
            while (true) {
                r = input.read(buf)
                if (r == -1) break
                md.update(buf, 0, r)
            }
        }
        val got = md.digest().joinToString("") { "%02x".format(it) }
        require(got == expected) { "pkd-data.zip checksum mismatch (got=$got expected=$expected)" }
    }

    private fun unzip(zipPath: Path, outDir: Path) {
        Files.createDirectories(outDir)
        ZipInputStream(Files.newInputStream(zipPath)).use { zis ->
            var e = zis.nextEntry
            while (e != null) {
                val target = outDir.resolve(e.name).normalize()
                require(target.startsWith(outDir)) { "Zip slip blocked: ${e.name}" }
                if (e.isDirectory) {
                    Files.createDirectories(target)
                } else {
                    Files.createDirectories(target.parent)
                    Files.newOutputStream(target, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING).use {
                        zis.copyTo(it)
                    }
                }
                e = zis.nextEntry
            }
        }
    }

    // helpers
    private fun readStringIfExists(p: Path): String? =
        if (Files.exists(p)) Files.newBufferedReader(p).use { it.readText() } else null
}