package com.ludoven.adbtool.viewmodel

import adbtool_desktop.composeapp.generated.resources.Res
import adbtool_desktop.composeapp.generated.resources.dialog_clear_and_restart_success
import adbtool_desktop.composeapp.generated.resources.dialog_export_failed
import adbtool_desktop.composeapp.generated.resources.dialog_export_success
import adbtool_desktop.composeapp.generated.resources.dialog_get_install_path_failed
import adbtool_desktop.composeapp.generated.resources.dialog_no_export_path
import adbtool_desktop.composeapp.generated.resources.dialog_operation_failed
import adbtool_desktop.composeapp.generated.resources.dialog_reset_permissions_and_restart_success
import adbtool_desktop.composeapp.generated.resources.dialog_restart_success
import adbtool_desktop.composeapp.generated.resources.dialog_uninstall_failed
import adbtool_desktop.composeapp.generated.resources.dialog_uninstall_success
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.lifecycle.viewModelScope
import com.ludoven.adbtool.domain.adb.AppIconHelperClient
import com.ludoven.adbtool.entity.AdbFunctionType
import com.ludoven.adbtool.entity.MsgContent
import com.ludoven.adbtool.entity.AppInfoData
import com.ludoven.adbtool.pages.AppInfo
import com.ludoven.adbtool.util.AdbPathManager
import com.ludoven.adbtool.util.AdbTool
import com.ludoven.adbtool.util.FileUtils
import com.ludoven.adbtool.util.l10n
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.jetbrains.skia.Image
import java.io.File
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.zip.ZipFile

sealed class AppIconState {
    object Placeholder : AppIconState()
    object Loading : AppIconState()
    data class Success(
        val imagePath: String,
        val source: String,
        val cacheHit: Boolean,
        val elapsedMs: Long
    ) : AppIconState()
    data class Failed(val reason: String) : AppIconState()
}

/**
 * 批量导出时的可见进度。done 表示已完成（成功 + 失败 + 跳过）的数量。
 */
data class ApkBatchExportState(
    val folderPath: String,
    val total: Int,
    val done: Int,
    val currentApp: String,
    val successCount: Int,
    val failedApps: List<String>,
    val skippedSplitApps: List<String>,
    val isRunning: Boolean,
    val cancelled: Boolean = false
) {
    val finishedCount: Int get() = successCount + failedApps.size + skippedSplitApps.size
    val progress: Float get() = if (total <= 0) 0f else (done.toFloat() / total).coerceIn(0f, 1f)
}

/** 解析 `pm path <pkg>` 的输出，返回全部 apk 路径（含 split）。 */
internal fun apkPathsFromPmPath(output: String): List<String> {
    return output.lineSequence()
        .map { it.trim() }
        .filter { it.startsWith("package:") }
        .map { it.removePrefix("package:").trim() }
        .filter { it.isNotEmpty() }
        .toList()
}

private val invalidApkNameChars = Regex("""[\\/:*?"<>|\u0000-\u001F]""")

/** 把应用名/版本号变成可用的文件名（不含扩展名）。 */
internal fun sanitizeApkFileName(raw: String): String {
    val cleaned = raw.replace(invalidApkNameChars, "_").trim().trimEnd('.', ' ')
    return cleaned.ifBlank { "app" }.take(96)
}

/** 在同一批导出中生成不重名的文件名（大小写不敏感）。 */
internal fun uniqueApkFileName(baseName: String, usedNames: MutableSet<String>): String {
    var candidate = "$baseName.apk"
    var index = 1
    while (usedNames.contains(candidate.lowercase())) {
        candidate = "$baseName ($index).apk"
        index += 1
    }
    usedNames.add(candidate.lowercase())
    return candidate
}

/**
 * 从 `dumpsys package packages` 的全量输出里抽 package -> versionName。
 * 输出形如：
 *   Package [com.foo] (1abc):
 *     ...
 *     versionName=1.2.3
 */
internal fun parsePackageVersionsFromDump(dump: String): Map<String, String> {
    val versions = linkedMapOf<String, String>()
    var currentPackage: String? = null
    for (rawLine in dump.lineSequence()) {
        val line = rawLine.trim()
        if (line.startsWith("Package [")) {
            currentPackage = line.removePrefix("Package [").substringBefore(']').trim()
            continue
        }
        val packageName = currentPackage ?: continue
        if (line.startsWith("versionName=")) {
            val value = line.removePrefix("versionName=").trim()
            if (value.isNotEmpty() && value != "null") {
                versions[packageName] = value
            }
            currentPackage = null
        }
    }
    return versions
}

/**
 * `stat -c '%s %n' path1 path2 ...` 的输出：每行「字节数 路径」。
 * 出错行（stat: cannot stat ...）解析不出来，直接跳过。
 */
internal fun parseStatSizeOutput(output: String): Map<String, Long> {
    val sizes = linkedMapOf<String, Long>()
    for (rawLine in output.lineSequence()) {
        val line = rawLine.trim()
        val separator = line.indexOf(' ')
        if (separator <= 0) continue
        val size = line.substring(0, separator).trim().toLongOrNull() ?: continue
        val path = line.substring(separator + 1).trim()
        if (path.startsWith("/") && size > 0L) sizes[path] = size
    }
    return sizes
}

internal fun parseRunningPackagesFromActivityProcesses(output: String): Set<String> {
    val processPattern = Regex("""ProcessRecord\{[^}]*\s(?:\d+:)?([A-Za-z0-9_.]+(?::[A-Za-z0-9_.-]+)?)/""")
    return output.lineSequence()
        .mapNotNull { line ->
            processPattern.find(line)
                ?.groupValues
                ?.getOrNull(1)
                ?.substringBefore(":")
                ?.takeIf { it.isNotBlank() }
        }
        .toSet()
}

/**
 * `pidof` 只在成功时返回纯数字 PID；失败时 adb shell 返回错误文本或空串。
 * 仅接受纯数字 token，避免把错误信息当成有效 PID 导致误报「运行中」。
 */
internal fun parsePidOfOutput(output: String): String? {
    return output.lineSequence()
        .flatMap { it.trim().split(Regex("\\s+")).asSequence() }
        .firstOrNull { token -> token.isNotEmpty() && token.all { it.isDigit() } }
}

internal fun appListLoadShouldApply(requestedDeviceId: String?, currentDeviceId: String?): Boolean {
    val requested = requestedDeviceId?.trim().orEmpty()
    val current = currentDeviceId?.trim().orEmpty()
    return requested.isNotEmpty() && requested == current
}

/** 列表行懒加载得到的版本 / 大小信息（pm list packages 不提供这两个字段）。 */
internal data class AppMeta(
    val versionName: String,
    val sizeText: String,
    val sizeBytes: Long?
)

private val packageLineRegex = Regex("""package:(.+)=([A-Za-z0-9._]+)""")

internal suspend fun loadInstalledAppsForDevice(): List<AppInfo> = coroutineScope {
    val allAppsDef = async { AdbTool.exec("pm list packages -f") }
    val sysAppsDef = async { AdbTool.exec("pm list packages -s") }
    val disabledAppsDef = async { AdbTool.exec("pm list packages -d") }

    val allApps = allAppsDef.await() ?: return@coroutineScope emptyList()
    val sysApps = sysAppsDef.await() ?: ""
    val disabledApps = disabledAppsDef.await() ?: ""
    val sysPackages = sysApps.lines()
        .mapNotNull { it.substringAfter("package:", "").takeIf { p -> p.isNotEmpty() } }
        .toSet()
    val disabledPackages = disabledApps.lines()
        .mapNotNull { it.substringAfter("package:", "").takeIf { p -> p.isNotEmpty() } }
        .toSet()

    allApps.lines().mapNotNull { line ->
        val match = packageLineRegex.find(line)
        val (apkPath, packageName) = match?.destructured ?: return@mapNotNull null
        val debugHint = packageName.contains("debug", ignoreCase = true) || packageName.endsWith(".dev")
        AppInfo(
            appName = packageName,
            packageName = packageName,
            apkPath = apkPath,
            isSystemApp = sysPackages.contains(packageName),
            isDebuggable = debugHint,
            isDisabled = disabledPackages.contains(packageName)
        )
    }.sortedBy { it.packageName }
}

class AppViewModel : BaseViewModel() {
    companion object {
        private const val VISIBLE_ASSET_LOAD_DEBOUNCE_MS = 120L
        private const val MAX_VISIBLE_ASSET_BATCH = 24
        private const val MAX_VISIBLE_META_BATCH = 24
        private const val VISIBLE_META_CONCURRENCY = 4
        private const val APP_META_CACHE_HEADER = "# qadb-app-meta v1"
        private const val META_SIZE_PATH_CHUNK = 32

        internal fun appPackageShellCommand(vararg args: String): String =
            AdbTool.appShellCommand(*args)

        internal fun appPathShellCommand(vararg args: String): String =
            AdbTool.buildShellCommand(*args)
    }

    private val _appInfo = MutableStateFlow<AppInfoData?>(null)
    val appInfo: StateFlow<AppInfoData?> = _appInfo.asStateFlow()

    private val _appList = MutableStateFlow<List<AppInfo>>(emptyList())
    val appList: StateFlow<List<AppInfo>> = _appList

    private val _searchText = MutableStateFlow("")
    val searchText = _searchText.asStateFlow()

    private val _selectedTab = MutableStateFlow("all")
    val selectedTab = _selectedTab.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    // View mode: true = grid, false = list
    private val _isGridView = MutableStateFlow(false)
    val isGridView = _isGridView.asStateFlow()

    // Icon cache: packageName -> ImageBitmap
    private val _appIcons = MutableStateFlow<Map<String, ImageBitmap>>(emptyMap())
    val appIcons = _appIcons.asStateFlow()

    private val _appIconStates = MutableStateFlow<Map<String, AppIconState>>(emptyMap())
    val appIconStates = _appIconStates.asStateFlow()

    // Label cache: packageName -> app label
    private val _appLabels = MutableStateFlow<Map<String, String>>(emptyMap())
    private val loadingPackages = mutableSetOf<String>()
    private var activeCacheDeviceKey: String = ""
    private var appListLoadDeviceId: String? = null
    private var loadedAppListDeviceId: String? = null
    private var appListLoadJob: Job? = null
    private var iconPrefetchJob: Job? = null
    private var runningStatusJob: Job? = null
    private var visibleAssetsJob: Job? = null

    // 可见行的版本 / 大小懒加载：内存缓存 + 在途去重 + 并发限流
    private val appMetaCache = mutableMapOf<String, AppMeta>()
    private val appMetaInFlight = mutableSetOf<String>()
    private val appMetaLock = Any()
    private val appMetaSemaphore = Semaphore(VISIBLE_META_CONCURRENCY)

    // 版本 / 大小的落盘缓存：~/.qadb/app-meta/<device>.tsv，每台设备一份
    private val appMetaCacheDir = File(System.getProperty("user.home"), ".qadb/app-meta").also { it.mkdirs() }
    private var appMetaRefreshJob: Job? = null

    // 批量导出：勾选状态、Split 探测结果与导出进度
    private val _selectedPackages = MutableStateFlow<Set<String>>(emptySet())
    val selectedPackages = _selectedPackages.asStateFlow()

    private val _splitPackages = MutableStateFlow<Set<String>>(emptySet())
    val splitPackages = _splitPackages.asStateFlow()

    private val _batchExport = MutableStateFlow<ApkBatchExportState?>(null)
    val batchExport = _batchExport.asStateFlow()

    private val splitQueueLock = Any()
    private val splitQueue = ArrayDeque<String>()
    private val splitScannedPackages = mutableSetOf<String>()
    private var splitScanJob: Job? = null
    private var splitScanDeviceId: String? = null
    private val splitScanSemaphore = Semaphore(6)
    private var batchExportJob: Job? = null
    private val iconTraceLock = Any()
    private var iconTraceSessionId = 0L
    private var iconTraceDeviceId = ""
    private var iconTraceStartedAt = 0L
    private var iconTraceListLoadedAt = 0L
    private var iconTraceTotal = 0
    private var iconTraceSuccess = 0
    private var iconTraceFailed = 0
    private val iconTraceCompletedPackages = mutableSetOf<String>()

    // Local persistent cache root, split by device id.
    private val iconCacheRootDir = File(System.getProperty("user.home"), ".qadb/icons").also { it.mkdirs() }
    private val iconHelperClient = AppIconHelperClient(iconCacheRootDir)
    private val iconLoadSemaphore = Semaphore(6)

    fun clearAppInfo() {
        _appInfo.value = null
    }

    fun toggleViewMode() {
        _isGridView.value = !_isGridView.value
    }

    fun setGridView(enabled: Boolean) {
        _isGridView.value = enabled
    }

    fun getAppList(deviceId: String? = AdbTool.selectDeviceId, forceRefresh: Boolean = false) {
        val normalizedDeviceId = deviceId?.trim().orEmpty()
        if (normalizedDeviceId.isBlank()) {
            AdbTool.selectDeviceId = null
            appListLoadJob?.cancel()
            appListLoadJob = null
            appListLoadDeviceId = null
            loadedAppListDeviceId = null
            iconPrefetchJob?.cancel()
            iconPrefetchJob = null
            runningStatusJob?.cancel()
            runningStatusJob = null
            visibleAssetsJob?.cancel()
            visibleAssetsJob = null
            appMetaRefreshJob?.cancel()
            appMetaRefreshJob = null
            _appList.value = emptyList()
            _appIcons.value = emptyMap()
            _appIconStates.value = emptyMap()
            _appLabels.value = emptyMap()
            _isLoading.value = false
            splitScanDeviceId = null
            resetSelectionAndSplitState()
            clearAppMetaCache()
            return
        }
        AdbTool.selectDeviceId = normalizedDeviceId
        if (splitScanDeviceId != normalizedDeviceId) {
            splitScanDeviceId = normalizedDeviceId
            resetSelectionAndSplitState()
            clearAppMetaCache()
        }
        if (!forceRefresh && appListLoadDeviceId == normalizedDeviceId && appListLoadJob?.isActive == true) {
            return
        }
        if (!forceRefresh && loadedAppListDeviceId == normalizedDeviceId && _appList.value.isNotEmpty()) {
            _isLoading.value = false
            return
        }
        appListLoadJob?.cancel()
        iconPrefetchJob?.cancel()
        runningStatusJob?.cancel()
        appListLoadDeviceId = normalizedDeviceId
        val traceSessionId = startIconTrace(normalizedDeviceId)
        appListLoadJob = viewModelScope.launch(Dispatchers.IO) {
            _isLoading.value = true
            val listStartedAt = System.currentTimeMillis()
            logIconTrace(
                "appListStart",
                "session=$traceSessionId device=$normalizedDeviceId"
            )
            try {
                refreshCacheContextIfNeeded()
                val list = loadInstalledAppsForDevice()
                if (!appListLoadShouldApply(normalizedDeviceId, appListLoadDeviceId)) return@launch
                loadedAppListDeviceId = normalizedDeviceId
                _appList.value = list
                hydrateCachedLabels(list)
                hydrateCachedAppMeta()
                val hasDiskCache = synchronized(appMetaLock) { appMetaCache.isNotEmpty() }
                scheduleAppMetaRefresh(includeSystemApps = !hasDiskCache)
                markAppListLoaded(traceSessionId, list.size, listStartedAt)
                if (isFullIconPrefetchEnabled()) {
                    scheduleAllIconPrefetch(traceSessionId, normalizedDeviceId, list)
                }
            } finally {
                if (appListLoadShouldApply(normalizedDeviceId, appListLoadDeviceId)) {
                    _isLoading.value = false
                }
            }
        }
    }

    fun cancelPageLoads() {
        appListLoadJob?.cancel()
        appListLoadJob = null
        iconPrefetchJob?.cancel()
        iconPrefetchJob = null
        runningStatusJob?.cancel()
        runningStatusJob = null
        visibleAssetsJob?.cancel()
        visibleAssetsJob = null
        appMetaRefreshJob?.cancel()
        appMetaRefreshJob = null
        splitScanJob?.cancel()
        splitScanJob = null
        synchronized(loadingPackages) {
            loadingPackages.clear()
        }
        _isLoading.value = false
    }

    fun refreshRunningStatusAsync() {
        scheduleRunningStatusRefresh(delayMillis = 0L)
    }

    fun ensureAppAssetsVisible(packageNames: List<String>) {
        val distinctPackages = packageNames.distinct().take(MAX_VISIBLE_ASSET_BATCH)
        if (distinctPackages.isEmpty()) return

        visibleAssetsJob?.cancel()
        visibleAssetsJob = viewModelScope.launch(Dispatchers.IO) {
            delay(VISIBLE_ASSET_LOAD_DEBOUNCE_MS)
            refreshCacheContextIfNeeded()
            val claimedApps = mutableListOf<AppInfo>()
            for (packageName in distinctPackages) {
                val iconState = _appIconStates.value[packageName]
                val iconResolved = _appIcons.value.containsKey(packageName) || iconState is AppIconState.Failed
                if (iconResolved) continue
                if (!claimLoading(packageName)) continue
                val app = _appList.value.firstOrNull { it.packageName == packageName }
                if (app == null) {
                    releaseLoading(packageName)
                } else {
                    claimedApps.add(app)
                }
            }
            if (claimedApps.isEmpty()) return@launch

            try {
                iconLoadSemaphore.withPermit {
                    ensureAppAssetsBatch(claimedApps, "visible", iconTraceSessionId)
                }
            } catch (error: Exception) {
                val reason = error.message ?: "unknown asset load error"
                _appIconStates.value = _appIconStates.value.toMutableMap().apply {
                    claimedApps.forEach { app -> put(app.packageName, AppIconState.Failed(reason)) }
                }
            } finally {
                claimedApps.forEach { releaseLoading(it.packageName) }
            }
        }
    }

    /**
     * 列表可见行的版本 / 大小懒加载。
     *
     * `pm list packages -f` 只返回包名与 apk 路径，版本名要 `dumpsys package`、大小要 `stat` apk，
     * 所以这里按可见行（滚动时随 LazyColumn / LazyGrid 的可见集合变化）小批量补齐，
     * 结果写回 [_appList]，并缓存在内存里避免重复查询。
     */
    fun ensureAppMetaVisible(packageNames: List<String>) {
        val distinctPackages = packageNames.distinct().take(MAX_VISIBLE_META_BATCH)
        if (distinctPackages.isEmpty()) return

        val appsToLoad = mutableListOf<AppInfo>()
        for (packageName in distinctPackages) {
            val claimed = synchronized(appMetaLock) {
                when {
                    appMetaCache.containsKey(packageName) -> false
                    appMetaInFlight.contains(packageName) -> false
                    else -> {
                        appMetaInFlight.add(packageName)
                        true
                    }
                }
            }
            if (!claimed) continue
            val app = _appList.value.firstOrNull { it.packageName == packageName }
            if (app == null) {
                releaseAppMetaClaim(packageName)
                continue
            }
            appsToLoad.add(app)
        }
        if (appsToLoad.isEmpty()) return

        viewModelScope.launch(Dispatchers.IO) {
            val cacheSizeBefore = synchronized(appMetaLock) { appMetaCache.size }
            appsToLoad.map { app ->
                async {
                    try {
                        val meta = appMetaSemaphore.withPermit { loadAppMeta(app) }
                        if (meta != null) {
                            applyAppMeta(app.packageName, meta)
                        } else {
                            releaseAppMetaClaim(app.packageName)
                        }
                    } catch (cancelled: CancellationException) {
                        releaseAppMetaClaim(app.packageName)
                        throw cancelled
                    } catch (_: Exception) {
                        releaseAppMetaClaim(app.packageName)
                    }
                }
            }.awaitAll()
            val cacheSizeAfter = synchronized(appMetaLock) { appMetaCache.size }
            if (cacheSizeAfter > cacheSizeBefore) {
                persistAppMetaCache()
            }
        }
    }

    private fun releaseAppMetaClaim(packageName: String) {
        synchronized(appMetaLock) { appMetaInFlight.remove(packageName) }
    }

    private fun applyAppMeta(packageName: String, meta: AppMeta) {
        synchronized(appMetaLock) {
            appMetaCache[packageName] = meta
            appMetaInFlight.remove(packageName)
        }
        _appList.value = _appList.value.map { app ->
            if (app.packageName == packageName) {
                app.copy(
                    versionName = meta.versionName.ifBlank { app.versionName },
                    size = meta.sizeText.ifBlank { app.size },
                    sizeBytes = meta.sizeBytes ?: app.sizeBytes
                )
            } else {
                app
            }
        }
    }

    private suspend fun loadAppMeta(app: AppInfo): AppMeta? {
        val dumpsys = AdbTool.exec(appPackageShellCommand("dumpsys", "package", app.packageName))
        if (dumpsys.isBlank() || dumpsys.startsWith("Command failed")) return null
        val versionName = parseVersionName(dumpsys) ?: "-"
        val sizeBytes = queryPackageSizeBytes(app.apkPath, app.packageName)
        return AppMeta(
            versionName = versionName,
            sizeText = sizeBytes?.let { formatSize(it) } ?: "-",
            sizeBytes = sizeBytes
        )
    }

    private fun clearAppMetaCache() {
        synchronized(appMetaLock) {
            appMetaCache.clear()
            appMetaInFlight.clear()
        }
    }

    /**
     * 首次连接某台设备时把全部应用的版本 / 大小拉一遍并落盘；
     * 之后再次启动或连接，只重新校验用户应用，系统应用直接用落盘缓存。
     */
    private fun currentAppMetaCacheFile(): File =
        File(appMetaCacheDir, "${currentDeviceCacheKey()}.tsv")

    private fun hydrateCachedAppMeta() {
        val cached = readAppMetaCacheFromDisk()
        if (cached.isEmpty()) return

        synchronized(appMetaLock) { appMetaCache.putAll(cached) }
        _appList.value = _appList.value.map { app ->
            val meta = cached[app.packageName] ?: return@map app
            app.copy(
                versionName = meta.versionName.ifBlank { app.versionName },
                size = meta.sizeText.ifBlank { app.size },
                sizeBytes = meta.sizeBytes ?: app.sizeBytes
            )
        }
    }

    private fun readAppMetaCacheFromDisk(): Map<String, AppMeta> {
        val file = currentAppMetaCacheFile()
        if (!file.isFile) return emptyMap()
        return try {
            file.useLines { lines ->
                lines.mapNotNull { line ->
                    val trimmed = line.trim()
                    if (trimmed.isEmpty() || trimmed.startsWith("#")) return@mapNotNull null
                    val parts = trimmed.split('\t')
                    if (parts.size < 4) return@mapNotNull null
                    val packageName = parts[0].trim()
                    if (packageName.isEmpty()) return@mapNotNull null
                    packageName to AppMeta(
                        versionName = parts[1],
                        sizeText = parts[2],
                        sizeBytes = parts[3].trim().toLongOrNull()?.takeIf { it > 0L }
                    )
                }.toMap()
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun persistAppMetaCache() {
        val snapshot = synchronized(appMetaLock) { appMetaCache.toMap() }
        if (snapshot.isEmpty()) return

        val file = currentAppMetaCacheFile()
        try {
            val temp = File(file.parentFile, file.name + ".tmp")
            val content = buildString {
                append(APP_META_CACHE_HEADER).append('\n')
                snapshot.toSortedMap().forEach { (packageName, meta) ->
                    append(packageName).append('\t')
                        .append(meta.versionName.replace('\t', ' ')).append('\t')
                        .append(meta.sizeText.replace('\t', ' ')).append('\t')
                        .append(meta.sizeBytes ?: -1L).append('\n')
                }
            }
            temp.writeText(content)
            if (file.exists()) file.delete()
            if (!temp.renameTo(file)) {
                temp.copyTo(file, overwrite = true)
                temp.delete()
            }
        } catch (_: Exception) {
            // 缓存写入失败不影响主流程
        }
    }

    private fun scheduleAppMetaRefresh(includeSystemApps: Boolean) {
        appMetaRefreshJob?.cancel()
        appMetaRefreshJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                refreshAppMetaFromDevice(includeSystemApps)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // 刷新失败保留缓存值
            }
        }
    }

    private suspend fun refreshAppMetaFromDevice(includeSystemApps: Boolean) {
        val apps = _appList.value
        if (apps.isEmpty()) return
        val targets = if (includeSystemApps) apps else apps.filter { !it.isSystemApp }
        if (targets.isEmpty()) return

        val versions = fetchAllPackageVersions()
        val sizes = fetchApkSizes(targets.map { it.apkPath }.filter { it.isNotBlank() }.distinct())

        val updates = linkedMapOf<String, AppMeta>()
        for (app in targets) {
            val existing = synchronized(appMetaLock) { appMetaCache[app.packageName] }
            val versionName = versions[app.packageName]
                ?: existing?.versionName?.takeIf { it.isNotBlank() }
                ?: app.versionName
            val sizeBytes = sizes[app.apkPath] ?: existing?.sizeBytes ?: app.sizeBytes
            val sizeText = sizeBytes?.let { formatSize(it) }
                ?: existing?.sizeText?.takeIf { it != "-" }
                ?: app.size
            updates[app.packageName] = AppMeta(
                versionName = versionName.takeIf { it.isNotBlank() } ?: "-",
                sizeText = sizeText.takeIf { it.isNotBlank() } ?: "-",
                sizeBytes = sizeBytes
            )
        }

        applyAppMetaBatch(updates)
        persistAppMetaCache()
    }

    private fun applyAppMetaBatch(updates: Map<String, AppMeta>) {
        if (updates.isEmpty()) return
        synchronized(appMetaLock) {
            appMetaCache.putAll(updates)
            appMetaInFlight.removeAll(updates.keys)
        }
        _appList.value = _appList.value.map { app ->
            val meta = updates[app.packageName] ?: return@map app
            app.copy(
                versionName = meta.versionName.ifBlank { app.versionName },
                size = meta.sizeText.ifBlank { app.size },
                sizeBytes = meta.sizeBytes ?: app.sizeBytes
            )
        }
    }

    private fun fetchAllPackageVersions(): Map<String, String> {
        val dump = AdbTool.exec(appPackageShellCommand("dumpsys", "package", "packages"))
        if (dump.isBlank() || dump.startsWith("Command failed")) return emptyMap()
        return parsePackageVersionsFromDump(dump)
    }

    private fun fetchApkSizes(paths: List<String>): Map<String, Long> {
        if (paths.isEmpty()) return emptyMap()
        val sizes = linkedMapOf<String, Long>()
        paths.chunked(META_SIZE_PATH_CHUNK).forEach { chunk ->
            val output = AdbTool.exec(
                appPathShellCommand("stat", "-c", "%s %n", *chunk.toTypedArray())
            )
            sizes.putAll(parseStatSizeOutput(output))
        }
        return sizes
    }

    private fun refreshCacheContextIfNeeded() {
        val currentKey = currentDeviceCacheKey()
        if (activeCacheDeviceKey == currentKey) return

        activeCacheDeviceKey = currentKey
        _appIcons.value = emptyMap()
        _appLabels.value = emptyMap()
        _appIconStates.value = emptyMap()
        synchronized(loadingPackages) {
            loadingPackages.clear()
        }
    }

    private fun startIconTrace(deviceId: String): Long = synchronized(iconTraceLock) {
        iconTraceSessionId += 1
        iconTraceDeviceId = deviceId
        iconTraceStartedAt = System.currentTimeMillis()
        iconTraceListLoadedAt = 0L
        iconTraceTotal = 0
        iconTraceSuccess = 0
        iconTraceFailed = 0
        iconTraceCompletedPackages.clear()
        iconTraceSessionId
    }

    private fun markAppListLoaded(sessionId: Long, total: Int, listStartedAt: Long) {
        val now = System.currentTimeMillis()
        synchronized(iconTraceLock) {
            if (sessionId != iconTraceSessionId) return
            iconTraceListLoadedAt = now
            iconTraceTotal = total
        }
        logIconTrace(
            "appListLoaded",
            "session=$sessionId device=$iconTraceDeviceId total=$total listElapsedMs=${now - listStartedAt} totalElapsedMs=${now - iconTraceStartedAt}"
        )
    }

    private fun markIconTraceResult(sessionId: Long, packageName: String, success: Boolean) {
        var completed = false
        var successCount = 0
        var failedCount = 0
        var total = 0
        var totalElapsed = 0L
        var iconElapsed = 0L
        synchronized(iconTraceLock) {
            if (sessionId != iconTraceSessionId || iconTraceCompletedPackages.contains(packageName)) return
            iconTraceCompletedPackages.add(packageName)
            if (success) iconTraceSuccess += 1 else iconTraceFailed += 1
            completed = iconTraceTotal > 0 && iconTraceCompletedPackages.size >= iconTraceTotal
            successCount = iconTraceSuccess
            failedCount = iconTraceFailed
            total = iconTraceTotal
            val now = System.currentTimeMillis()
            totalElapsed = now - iconTraceStartedAt
            iconElapsed = if (iconTraceListLoadedAt > 0L) now - iconTraceListLoadedAt else 0L
        }
        if (completed) {
            logIconTrace(
                "allIconsComplete",
                "session=$sessionId device=$iconTraceDeviceId total=$total success=$successCount failed=$failedCount iconElapsedMs=$iconElapsed totalElapsedMs=$totalElapsed"
            )
        }
    }

    private fun isCurrentIconTrace(sessionId: Long, deviceId: String): Boolean = synchronized(iconTraceLock) {
        sessionId == iconTraceSessionId && deviceId == iconTraceDeviceId
    }

    private fun logIconTrace(event: String, message: String) {
        println("QADB app-icon-trace event=$event $message")
    }

    private fun isFullIconPrefetchEnabled(): Boolean =
        System.getProperty("qadb.icon.prefetchAll") == "true"

    private fun isApkFallbackEnabled(): Boolean =
        System.getProperty("qadb.icon.apkFallback") == "true"

    private fun scheduleAllIconPrefetch(sessionId: Long, deviceId: String, apps: List<AppInfo>) {
        iconPrefetchJob?.cancel()
        iconPrefetchJob = viewModelScope.launch(Dispatchers.IO) {
            val total = apps.size
            logIconTrace("iconPrefetchStart", "session=$sessionId device=$deviceId total=$total")
            for (chunk in apps.chunked(16)) {
                if (!isCurrentIconTrace(sessionId, deviceId)) return@launch
                val claimedApps = mutableListOf<AppInfo>()
                for (app in chunk) {
                    val packageName = app.packageName
                    val iconState = _appIconStates.value[packageName]
                    val iconResolved = _appIcons.value.containsKey(packageName) || iconState is AppIconState.Failed
                    if (iconResolved) {
                        markIconTraceResult(sessionId, packageName, iconState !is AppIconState.Failed)
                        continue
                    }
                    if (!claimLoading(packageName)) continue
                    claimedApps.add(app)
                }
                if (claimedApps.isEmpty()) continue
                try {
                    iconLoadSemaphore.withPermit {
                        ensureAppAssetsBatch(claimedApps, "prefetch", sessionId)
                    }
                } catch (error: Exception) {
                    val reason = error.message ?: "unknown asset load error"
                    _appIconStates.value = _appIconStates.value.toMutableMap().apply {
                        claimedApps.forEach { app -> put(app.packageName, AppIconState.Failed(reason)) }
                    }
                    claimedApps.forEach { markIconTraceResult(sessionId, it.packageName, success = false) }
                } finally {
                    claimedApps.forEach { releaseLoading(it.packageName) }
                }
            }
        }
    }

    private fun currentDeviceCacheDir(): File {
        val dir = File(iconCacheRootDir, currentDeviceCacheKey())
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun currentDeviceCacheKey(): String {
        val raw = AdbTool.selectDeviceId?.trim().orEmpty().ifBlank { "default" }
        return raw.replace(Regex("[^A-Za-z0-9._-]"), "_")
    }

    private fun claimLoading(packageName: String): Boolean = synchronized(loadingPackages) {
        if (loadingPackages.contains(packageName)) return@synchronized false
        loadingPackages.add(packageName)
        true
    }

    private fun releaseLoading(packageName: String) = synchronized(loadingPackages) {
        loadingPackages.remove(packageName)
    }

    private fun hydrateCachedLabels(list: List<AppInfo>) {
        val labels = mutableMapOf<String, String>()
        for (app in list) {
            val label = readLabelCache(app.packageName) ?: continue
            labels[app.packageName] = label
        }
        if (labels.isEmpty()) return

        _appLabels.value = _appLabels.value.toMutableMap().apply { putAll(labels) }
        _appList.value = _appList.value.map { app ->
            labels[app.packageName]?.let { label -> app.copy(appName = label) } ?: app
        }
    }

    private suspend fun ensureAppAssets(app: AppInfo) {
        val packageName = app.packageName
        val cacheDir = currentDeviceCacheDir()
        val iconCacheFile = File(cacheDir, AppIconHelperClient.localIconCacheFileName(packageName))
        val labelCacheFile = File(cacheDir, "$packageName.label.txt")

        if (!_appLabels.value.containsKey(packageName)) {
            readLabelCache(packageName)?.let { updateAppLabel(packageName, it) }
        }
        if (!_appIcons.value.containsKey(packageName)) {
            loadIconFromCache(packageName, iconCacheFile)
            if (_appIcons.value.containsKey(packageName)) {
                _appIconStates.value = _appIconStates.value.toMutableMap().apply {
                    put(
                        packageName,
                        AppIconState.Success(
                            imagePath = iconCacheFile.absolutePath,
                            source = "desktopApkCache",
                            cacheHit = true,
                            elapsedMs = 0L
                        )
                    )
                }
            }
        }
        if (_appLabels.value.containsKey(packageName) && _appIcons.value.containsKey(packageName)) return

        val shouldRequestDeviceIcon = !_appIcons.value.containsKey(packageName) &&
            _appIconStates.value[packageName] !is AppIconState.Failed
        if (shouldRequestDeviceIcon) {
            _appIconStates.value = _appIconStates.value.toMutableMap().apply {
                put(packageName, AppIconState.Loading)
            }
            val helperResult = iconHelperClient.fetchIcon(packageName, AdbTool.selectDeviceId)
            helperResult.onSuccess { result ->
                persistHelperLabel(result.packageName, result.label)
                loadIconFromCache(packageName, File(result.localPath))
                _appIconStates.value = _appIconStates.value.toMutableMap().apply {
                    put(
                        packageName,
                        AppIconState.Success(
                            imagePath = result.localPath,
                            source = result.source,
                            cacheHit = result.cacheHit,
                            elapsedMs = result.elapsedMs
                        )
                    )
                }
                println(
                    "QADB icon helper package=$packageName source=${result.source} " +
                        "cache=${if (result.cacheHit) "hit" else "miss"} path=${result.remotePath} elapsedMs=${result.elapsedMs}"
                )
            }.onFailure { error ->
                val reason = error.message ?: "unknown icon helper error"
                _appIconStates.value = _appIconStates.value.toMutableMap().apply {
                    put(packageName, AppIconState.Failed(reason))
                }
                println("QADB icon helper failed package=$packageName reason=$reason")
            }
        }

        if (_appLabels.value.containsKey(packageName) && _appIcons.value.containsKey(packageName)) return
        if (!isApkFallbackEnabled()) return
        if (_appIcons.value.containsKey(packageName)) return
        if (app.apkPath.isBlank()) return
        val tmpApk = File(cacheDir, "$packageName.apk")
        val pulled = AdbTool.pullFile(app.apkPath, tmpApk.absolutePath)
        if (!pulled) {
            tmpApk.delete()
            return
        }

        try {
            if (!_appLabels.value.containsKey(packageName)) {
                extractLabelFromApk(tmpApk)?.let { label ->
                    updateAppLabel(packageName, label)
                    runCatching { labelCacheFile.writeText(label) }
                }
            }

            if (!_appIcons.value.containsKey(packageName)) {
                extractIconFromApk(tmpApk)?.let { iconBytes ->
                    runCatching { iconCacheFile.writeBytes(iconBytes) }
                    loadIconFromCache(packageName, iconCacheFile)
                    if (_appIcons.value.containsKey(packageName)) {
                        _appIconStates.value = _appIconStates.value.toMutableMap().apply {
                            put(
                                packageName,
                                AppIconState.Success(
                                    imagePath = iconCacheFile.absolutePath,
                                    source = "desktopApkFallback",
                                    cacheHit = false,
                                    elapsedMs = 0L
                                )
                            )
                        }
                    }
                }
            }
        } finally {
            tmpApk.delete()
        }
    }

    private suspend fun ensureAppAssetsBatch(apps: List<AppInfo>, trigger: String, traceSessionId: Long) {
        val batchStartedAt = System.currentTimeMillis()
        logIconTrace(
            "iconBatchStart",
            "session=$traceSessionId trigger=$trigger size=${apps.size} packages=${apps.take(5).joinToString(",") { it.packageName }}"
        )
        val packagesNeedingDeviceIcon = mutableListOf<String>()
        val cachedLabels = linkedMapOf<String, String>()
        val loadedIcons = linkedMapOf<String, ImageBitmap>()
        val stateUpdates = linkedMapOf<String, AppIconState>()
        for (app in apps) {
            val packageName = app.packageName
            if (!_appLabels.value.containsKey(packageName)) {
                readLabelCache(packageName)?.let { cachedLabels[packageName] = it }
            }
            if (!_appIcons.value.containsKey(packageName) && !loadedIcons.containsKey(packageName)) {
                val iconCacheFile = File(currentDeviceCacheDir(), AppIconHelperClient.localIconCacheFileName(packageName))
                readIconFromCache(iconCacheFile)?.let { bitmap ->
                    loadedIcons[packageName] = bitmap
                    stateUpdates[packageName] = AppIconState.Success(
                        imagePath = iconCacheFile.absolutePath,
                        source = "desktopApkCache",
                        cacheHit = true,
                        elapsedMs = 0L
                    )
                }
            }
            val shouldRequestDeviceIcon =
                !_appIcons.value.containsKey(packageName) &&
                    !loadedIcons.containsKey(packageName) &&
                    _appIconStates.value[packageName] !is AppIconState.Failed
            if (shouldRequestDeviceIcon) {
                packagesNeedingDeviceIcon.add(packageName)
            }
        }
        applyLabelBatch(cachedLabels)
        applyIconBatch(loadedIcons)
        applyIconStateBatch(stateUpdates)

        if (packagesNeedingDeviceIcon.isNotEmpty()) {
            val helperStartedAt = System.currentTimeMillis()
            applyIconStateBatch(
                packagesNeedingDeviceIcon.associateWith { AppIconState.Loading }
            )
            iconHelperClient.fetchIcons(packagesNeedingDeviceIcon, AdbTool.selectDeviceId)
                .onSuccess { batch ->
                    val helperLabels = linkedMapOf<String, String>()
                    val helperIcons = linkedMapOf<String, ImageBitmap>()
                    val helperStates = linkedMapOf<String, AppIconState>()
                    batch.successes.values.forEach { result ->
                        cleanHelperLabel(result.packageName, result.label)?.let { label ->
                            helperLabels[result.packageName] = label
                            runCatching {
                                File(currentDeviceCacheDir(), "${result.packageName}.label.txt").writeText(label)
                            }
                        }
                        readIconFromCache(File(result.localPath))?.let { bitmap ->
                            helperIcons[result.packageName] = bitmap
                        }
                        helperStates[result.packageName] = AppIconState.Success(
                            imagePath = result.localPath,
                            source = result.source,
                            cacheHit = result.cacheHit,
                            elapsedMs = result.elapsedMs
                        )
                        println(
                            "QADB icon helper package=${result.packageName} source=${result.source} " +
                                "cache=${if (result.cacheHit) "hit" else "miss"} path=${result.remotePath} elapsedMs=${result.elapsedMs}"
                        )
                    }
                    batch.failures.forEach { (packageName, reason) ->
                        helperStates[packageName] = AppIconState.Failed(reason)
                        println("QADB icon helper failed package=$packageName reason=$reason")
                    }
                    applyLabelBatch(helperLabels)
                    applyIconBatch(helperIcons)
                    applyIconStateBatch(helperStates)
                    logIconTrace(
                        "iconHelperBatchEnd",
                        "session=$traceSessionId trigger=$trigger requested=${packagesNeedingDeviceIcon.size} success=${batch.successes.size} failed=${batch.failures.size} elapsedMs=${System.currentTimeMillis() - helperStartedAt}"
                    )
                }
                .onFailure { error ->
                    val reason = error.message ?: "unknown icon helper error"
                    applyIconStateBatch(
                        packagesNeedingDeviceIcon.associateWith { AppIconState.Failed(reason) }
                    )
                    println("QADB icon helper batch failed count=${packagesNeedingDeviceIcon.size} reason=$reason")
                    logIconTrace(
                        "iconHelperBatchEnd",
                        "session=$traceSessionId trigger=$trigger requested=${packagesNeedingDeviceIcon.size} success=0 failed=${packagesNeedingDeviceIcon.size} elapsedMs=${System.currentTimeMillis() - helperStartedAt} reason=$reason"
                    )
                }
        }

        for (app in apps) {
            val packageName = app.packageName
            if (_appIcons.value.containsKey(packageName)) continue
            val state = _appIconStates.value[packageName]
            if (state !is AppIconState.Failed) {
                stateUpdates[packageName] = AppIconState.Failed("device icon helper did not return an icon")
            }
        }
        applyIconStateBatch(stateUpdates)

        var successCount = 0
        var failedCount = 0
        for (app in apps) {
            val packageName = app.packageName
            val state = _appIconStates.value[packageName]
            val success = _appIcons.value.containsKey(packageName) || state is AppIconState.Success
            val failed = state is AppIconState.Failed
            when {
                success -> {
                    successCount += 1
                    markIconTraceResult(traceSessionId, packageName, success = true)
                }
                failed -> {
                    failedCount += 1
                    markIconTraceResult(traceSessionId, packageName, success = false)
                }
            }
        }
        logIconTrace(
            "iconBatchEnd",
            "session=$traceSessionId trigger=$trigger size=${apps.size} success=$successCount failed=$failedCount elapsedMs=${System.currentTimeMillis() - batchStartedAt}"
        )
    }

    private fun readLabelCache(packageName: String): String? {
        val labelCacheFile = File(currentDeviceCacheDir(), "$packageName.label.txt")
        if (!labelCacheFile.exists()) return null
        val text = runCatching { labelCacheFile.readText().trim() }.getOrNull().orEmpty()
        return text.takeIf { it.isNotEmpty() }
    }

    private fun persistHelperLabel(packageName: String, label: String?) {
        val cleanLabel = cleanHelperLabel(packageName, label) ?: return
        applyLabelBatch(mapOf(packageName to cleanLabel))
        runCatching {
            File(currentDeviceCacheDir(), "$packageName.label.txt").writeText(cleanLabel)
        }
    }

    private fun cleanHelperLabel(packageName: String, label: String?): String? {
        return label
            ?.trim()
            ?.takeIf { it.isNotEmpty() && it != packageName }
    }

    private fun loadIconFromCache(packageName: String, iconFile: File) {
        val bitmap = readIconFromCache(iconFile) ?: return
        applyIconBatch(mapOf(packageName to bitmap))
    }

    private fun readIconFromCache(iconFile: File): ImageBitmap? {
        if (!iconFile.exists() || iconFile.length() <= 0L) return null
        return runCatching {
            Image.makeFromEncoded(iconFile.readBytes()).toComposeImageBitmap()
        }.getOrNull()
    }

    private fun applyIconBatch(icons: Map<String, ImageBitmap>) {
        if (icons.isEmpty()) return
        _appIcons.value = _appIcons.value.toMutableMap().apply { putAll(icons) }
    }

    private fun applyIconStateBatch(states: Map<String, AppIconState>) {
        if (states.isEmpty()) return
        _appIconStates.value = _appIconStates.value.toMutableMap().apply { putAll(states) }
    }

    private fun applyLabelBatch(labels: Map<String, String>) {
        if (labels.isEmpty()) return
        val changedLabels = labels.filter { (packageName, label) ->
            label.isNotBlank() && _appLabels.value[packageName] != label
        }
        if (changedLabels.isEmpty()) return

        _appLabels.value = _appLabels.value.toMutableMap().apply { putAll(changedLabels) }
        _appList.value = _appList.value.map { app ->
            changedLabels[app.packageName]?.let { label -> app.copy(appName = label) } ?: app
        }
    }

    private fun updateAppLabel(packageName: String, label: String) {
        val cleanLabel = label.trim()
        if (cleanLabel.isEmpty()) return
        val old = _appLabels.value[packageName]
        if (old == cleanLabel) return

        _appLabels.value = _appLabels.value.toMutableMap().apply { put(packageName, cleanLabel) }
        _appList.value = _appList.value.map { app ->
            if (app.packageName == packageName) app.copy(appName = cleanLabel) else app
        }
    }

    private fun extractLabelFromApk(apkFile: File): String? {
        val output = runAaptBadging(apkFile) ?: return null
        val labelPatterns = listOf(
            Regex("""application-label-zh-CN:'([^']+)'"""),
            Regex("""application-label-zh_CN:'([^']+)'"""),
            Regex("""application-label-zh:'([^']+)'"""),
            Regex("""application-label:'([^']+)'"""),
            Regex("""application-label-[^:]+:'([^']+)'""")
        )

        return labelPatterns.asSequence()
            .mapNotNull { it.find(output)?.groupValues?.getOrNull(1)?.trim() }
            .firstOrNull { it.isNotEmpty() }
    }

    private fun runAaptBadging(apkFile: File): String? {
        val osName = System.getProperty("os.name").lowercase()
        val aaptName = if (osName.contains("windows")) "aapt.exe" else "aapt"
        val candidates = buildList {
            add(aaptName)
            val adbPath = AdbPathManager.currentAdbPath
            if (!adbPath.isNullOrBlank()) {
                val sdkRoot = File(adbPath).parentFile?.parentFile
                val buildToolsDir = sdkRoot?.resolve("build-tools")
                buildToolsDir?.listFiles()
                    ?.filter { it.isDirectory }
                    ?.sortedByDescending { it.name }
                    ?.forEach { dir ->
                        val file = dir.resolve(aaptName)
                        if (file.exists() && file.canExecute()) add(file.absolutePath)
                    }
            }
        }.distinct()

        for (candidate in candidates) {
            val output = runCatching {
                val process = ProcessBuilder(candidate, "dump", "badging", apkFile.absolutePath)
                    .redirectErrorStream(true)
                    .start()
                val text = process.inputStream.bufferedReader().readText()
                process.waitFor()
                if (process.exitValue() == 0) text else null
            }.getOrNull()
            if (!output.isNullOrBlank()) return output
        }
        return null
    }

    private fun extractIconFromApk(apkFile: File): ByteArray? {
        return try {
            ZipFile(apkFile).use { zip ->
                val entries = zip.entries().toList()

                val rasterEntry = entries
                    .filter { entry ->
                    val name = entry.name.lowercase()
                    (name.startsWith("res/mipmap") || name.startsWith("res/drawable")) &&
                    (name.endsWith(".png") || name.endsWith(".webp")) &&
                    (name.contains("ic_launcher") || name.contains("launcher_foreground") || name.contains("app_icon") || name.contains("icon") || name.contains("logo"))
                    }
                    .minByOrNull { entry ->
                    val name = entry.name.lowercase()
                    when {
                        name.contains("ic_launcher.png") -> 0
                        name.contains("launcher_foreground") -> 1
                        name.contains("xxxhdpi") -> 0
                        name.contains("xxhdpi") -> 2
                        name.contains("xhdpi") -> 3
                        name.contains("hdpi") -> 4
                        name.contains("mdpi") -> 5
                        else -> 6
                    }
                }

                if (rasterEntry != null) {
                    return@use zip.getInputStream(rasterEntry).readBytes()
                }

                val adaptiveXml = entries.firstOrNull { entry ->
                    val name = entry.name.lowercase()
                    (name.startsWith("res/mipmap") || name.startsWith("res/drawable")) &&
                    name.endsWith(".xml") &&
                    name.contains("ic_launcher")
                } ?: return@use null

                val xmlContent = zip.getInputStream(adaptiveXml).bufferedReader().use { it.readText() }
                val refRegex = Regex("""android:drawable=\"@((?:mipmap|drawable)/[A-Za-z0-9_]+)\"""")
                val resourceRefs = refRegex.findAll(xmlContent).map { it.groupValues[1] }.toList()
                val densityOrder = listOf("xxxhdpi", "xxhdpi", "xhdpi", "hdpi", "mdpi", "anydpi")

                for (ref in resourceRefs) {
                    val type = ref.substringBefore("/")
                    val name = ref.substringAfter("/")
                    val candidate = densityOrder
                        .asSequence()
                        .mapNotNull { density ->
                            entries.firstOrNull { entry ->
                                val entryName = entry.name.lowercase()
                                entryName.startsWith("res/${type.lowercase()}-$density/$name".lowercase()) &&
                                    (entryName.endsWith(".png") || entryName.endsWith(".webp"))
                            }
                        }
                        .firstOrNull()
                    if (candidate != null) {
                        return@use zip.getInputStream(candidate).readBytes()
                    }
                }
                null
            }
        } catch (_: Exception) { null }
    }

    private fun scheduleRunningStatusRefresh(delayMillis: Long = 500L) {
        runningStatusJob?.cancel()
        runningStatusJob = viewModelScope.launch(Dispatchers.IO) {
            if (delayMillis > 0L) delay(delayMillis)
            refreshRunningStatus()
        }
    }

    private fun refreshRunningStatus() {
        val runningProcesses = AdbTool.exec("dumpsys activity processes")
        val runningPackages = parseRunningPackagesFromActivityProcesses(runningProcesses)

        // 即使解析结果为空也要写回：否则应用全部停止后旧的运行中会一直残留。
        _appList.value = _appList.value.map { app ->
            app.copy(isRunning = runningPackages.contains(app.packageName))
        }
    }

    fun setSearchText(text: String) {
        _searchText.value = text
    }

    fun setSelectedTab(tab: String) {
        _selectedTab.value = tab
    }

    fun executeAdbAction(type: AdbFunctionType, packageName: String) {
        val appName = _appList.value.find { it.packageName == packageName }?.appName ?: packageName
        if (type == AdbFunctionType.APP_INFO) {
            openAppInfo(packageName)
            return
        }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    when (type) {
                        AdbFunctionType.UNINSTALL -> {
                            val result = AdbTool.exec(appPackageShellCommand("pm", "uninstall", packageName))
                            if (result.contains("Success")) {
                                withContext(Dispatchers.Main) {
                                    getAppList(forceRefresh = true)
                                    showTipDialog(MsgContent.Resource(Res.string.dialog_uninstall_success))
                                }
                            } else {
                                showTipDialog(MsgContent.Resource(Res.string.dialog_uninstall_failed))
                            }
                        }
                        AdbFunctionType.LAUNCH -> {
                            AdbTool.exec(
                                appPackageShellCommand(
                                    "monkey",
                                    "-p",
                                    packageName,
                                    "-c",
                                    "android.intent.category.LAUNCHER",
                                    "1"
                                )
                            )
                            _appList.value = _appList.value.map { app ->
                                if (app.packageName == packageName) app.copy(isRunning = true) else app
                            }
                            _appInfo.value?.takeIf { it.packageName == packageName }?.let { info ->
                                _appInfo.value = info.copy(isRunning = true)
                            }
                        }
                        AdbFunctionType.FORCE_STOP -> {
                            AdbTool.exec(appPackageShellCommand("am", "force-stop", packageName))
                            _appList.value = _appList.value.map { app ->
                                if (app.packageName == packageName) app.copy(isRunning = false) else app
                            }
                            _appInfo.value?.takeIf { it.packageName == packageName }?.let { info ->
                                _appInfo.value = info.copy(
                                    isRunning = false,
                                    processId = "-",
                                    memoryUsage = "-",
                                    startTime = "-"
                                )
                            }
                        }
                        AdbFunctionType.DISABLE_APP -> {
                            val result = AdbTool.exec(
                                appPackageShellCommand("pm", "disable-user", "--user", "0", packageName)
                            )
                            val lower = result.lowercase()
                            val succeeded = lower.contains("new state") || lower.contains("disabled") ||
                                (result.isBlank() || lower.contains("command failed").not() && lower.contains("error").not() && lower.contains("unknown").not())
                            if (succeeded) {
                                withContext(Dispatchers.Main) {
                                    _appList.value = _appList.value.map { app ->
                                        if (app.packageName == packageName) app.copy(isDisabled = true, isRunning = false) else app
                                    }
                                    showTipDialog(MsgContent.Text(l10n("已禁用应用", "App disabled")))
                                }
                            } else {
                                showTipDialog(MsgContent.Text(l10n("禁用失败", "Failed to disable app")))
                            }
                        }
                        AdbFunctionType.ENABLE_APP -> {
                            val result = AdbTool.exec(appPackageShellCommand("pm", "enable", packageName))
                            val lower = result.lowercase()
                            val succeeded = lower.contains("new state") || lower.contains("enabled") ||
                                (result.isBlank() || lower.contains("command failed").not() && lower.contains("error").not() && lower.contains("unknown").not())
                            if (succeeded) {
                                withContext(Dispatchers.Main) {
                                    _appList.value = _appList.value.map { app ->
                                        if (app.packageName == packageName) app.copy(isDisabled = false) else app
                                    }
                                    showTipDialog(MsgContent.Text(l10n("已启用应用", "App enabled")))
                                }
                            } else {
                                showTipDialog(MsgContent.Text(l10n("启用失败", "Failed to enable app")))
                            }
                        }
                        AdbFunctionType.CLEAR_DATA -> AdbTool.exec(appPackageShellCommand("pm", "clear", packageName))
                        AdbFunctionType.EXPORT_APK -> {
                            val path = AdbTool.exec(appPackageShellCommand("pm", "path", packageName))
                                .lineSequence()
                                .firstOrNull { it.startsWith("package:") }
                                ?.removePrefix("package:")
                                ?.trim()
                            if (path != null) {
                                val folderPath = withContext(Dispatchers.Main) { FileUtils.selectFolder() }
                                if (folderPath != null) {
                                    val savePath = "$folderPath/${appName}_${System.currentTimeMillis()}.apk"
                                    val success = AdbTool.pullFile(path, savePath)
                                    showTipDialog(MsgContent.Resource(if (success) Res.string.dialog_export_success else Res.string.dialog_export_failed))
                                } else {
                                    showTipDialog(MsgContent.Resource(Res.string.dialog_no_export_path))
                                }
                            } else {
                                showTipDialog(MsgContent.Resource(Res.string.dialog_get_install_path_failed))
                            }
                        }
                        else -> {}
                    }
                }
            } catch (e: Exception) {
                showTipDialog(MsgContent.Resource(Res.string.dialog_operation_failed))
            }
        }
    }

    fun openAppInfo(packageName: String) {
        val app = _appList.value.firstOrNull { it.packageName == packageName }
        // 先同步命中磁盘缓存（名称+图标），与首页当前应用卡片同源；无缓存保持包名/默认图标
        val cachedLabel = readLabelCache(packageName)
        val cachedIconFile = File(currentDeviceCacheDir(), AppIconHelperClient.localIconCacheFileName(packageName))
        val cachedIconPath = cachedIconFile.takeIf { it.isFile && it.length() > 0L }?.absolutePath.orEmpty()
        val displayName = cachedLabel ?: app?.appName?.takeIf { it != packageName } ?: packageName
        _appInfo.value = AppInfoData(
            appName = displayName,
            packageName = packageName,
            versionName = app?.versionName.orEmpty(),
            isSystemApp = app?.isSystemApp == true,
            isRunning = app?.isRunning == true,
            apkPath = app?.apkPath.orEmpty(),
            appSize = app?.size ?: "-",
            totalSize = app?.size ?: "-",
            iconPath = cachedIconPath
        )

        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val dumpsys = AdbTool.exec(appPackageShellCommand("dumpsys", "package", packageName))
                val versionName = parseVersionName(dumpsys) ?: "-"
                val versionCode = Regex("versionCode=([^\\s]+)").find(dumpsys)?.groupValues?.get(1) ?: "-"
                val minSdk = Regex("minSdk=([^\\s]+)").find(dumpsys)?.groupValues?.get(1) ?: "-"
                val targetSdk = Regex("targetSdk=([^\\s]+)").find(dumpsys)?.groupValues?.get(1) ?: "-"
                val uid = Regex("userId=([^\\s]+)").find(dumpsys)?.groupValues?.get(1) ?: "-"
                val firstInstallTime = Regex("firstInstallTime=([^\n]+)").find(dumpsys)?.groupValues?.get(1)?.trim() ?: "-"
                val lastUpdateTime = Regex("lastUpdateTime=([^\n]+)").find(dumpsys)?.groupValues?.get(1)?.trim() ?: "-"
                val supportedAbi = Regex("primaryCpuAbi=([^\n]+)").find(dumpsys)?.groupValues?.get(1)?.trim() ?: "-"
                val isSystemApp = dumpsys.contains("pkgFlags=[") && dumpsys.substringAfter("pkgFlags=[").substringBefore("]").contains("SYSTEM")
                val packagePath = app?.apkPath?.takeIf { it.isNotBlank() }
                    ?: AdbTool.exec(appPackageShellCommand("pm", "path", packageName)).lineSequence()
                        .firstOrNull { it.startsWith("package:") }
                        ?.removePrefix("package:")
                        ?.trim()
                        .orEmpty()
                val sizeBytes = queryPackageSizeBytes(packagePath, packageName) ?: app?.sizeBytes
                val sizeText = app?.size?.takeIf { it != "-" } ?: sizeBytes?.let { formatSize(it) } ?: "-"
                val processId = parsePidOfOutput(AdbTool.exec(appPackageShellCommand("pidof", packageName))) ?: "-"
                val isRunning = processId != "-"
                val permissionStats = parsePermissionStats(dumpsys)
                val permissionDetails = parsePermissionDetails(dumpsys)
                val activityDetails = parseActivityDetails(dumpsys, packageName)
                val serviceDetails = parseServiceDetails(dumpsys, packageName)
                val receiverDetails = parseReceiverDetails(dumpsys, packageName)
                val providerDetails = parseProviderDetails(dumpsys, packageName)
                val signatureDetails = parseSignatureDetails(dumpsys)

                val info = AppInfoData(
                    appName = _appInfo.value?.appName?.takeIf { it != packageName }
                        ?: app?.appName ?: packageName,
                    packageName = packageName,
                    versionName = versionName,
                    versionCode = versionCode,
                    minSdk = minSdk,
                    targetSdk = targetSdk,
                    uid = uid,
                    firstInstallTime = firstInstallTime,
                    lastUpdateTime = lastUpdateTime,
                    supportedAbi = supportedAbi,
                    isSystemApp = isSystemApp,
                    isRunning = isRunning,
                    apkPath = packagePath,
                    dataDir = "/data/user/0/$packageName",
                    installLocation = if (isSystemApp) "系统分区" else "内部存储",
                    appSize = sizeText,
                    totalSize = sizeText,
                    processId = processId,
                    memoryUsage = if (isRunning) "运行中" else "-",
                    startTime = if (isRunning) "已启动" else "-",
                    dangerousPermissionCount = permissionStats.dangerous,
                    privacyPermissionCount = permissionStats.privacy,
                    normalPermissionCount = permissionStats.normal,
                    totalPermissionCount = permissionStats.total,
                    permissionDetails = permissionDetails,
                    activityDetails = activityDetails,
                    serviceDetails = serviceDetails,
                    receiverDetails = receiverDetails,
                    providerDetails = providerDetails,
                    signatureDetails = signatureDetails,
                    iconPath = _appInfo.value?.iconPath ?: ""
                )

                withContext(Dispatchers.Main) {
                    if (app != null) {
                        _appList.value = _appList.value.map { current ->
                            if (current.packageName == packageName) {
                                current.copy(
                                    versionName = versionName,
                                    installTime = firstInstallTime,
                                    size = sizeText,
                                    sizeBytes = sizeBytes,
                                    installTimestamp = parseInstallTimestamp(firstInstallTime),
                                    lastUsedTimestamp = parseInstallTimestamp(lastUpdateTime)
                                        ?: parseInstallTimestamp(firstInstallTime),
                                    isDebuggable = pkgFlagsContainsDebuggable(dumpsys) || current.isDebuggable,
                                    isDisabled = parseDisabledState(dumpsys) || current.isDisabled,
                                    isRunning = isRunning
                                )
                            } else {
                                current
                            }
                        }
                    }
                    _appInfo.value = info
                }
            }.onFailure {
                // Keep initial detail page visible even if deep dumpsys parsing fails.
            }
        }
    }

    private data class PermissionStats(
        val dangerous: Int,
        val privacy: Int,
        val normal: Int,
        val total: Int
    )

    private fun parsePermissionStats(dumpsys: String): PermissionStats {
        val permissions = parsePermissionDetails(dumpsys).toSet()
        val dangerousKeywords = listOf(
            "CAMERA",
            "LOCATION",
            "RECORD_AUDIO",
            "CONTACTS",
            "SMS",
            "PHONE",
            "CALENDAR",
            "BODY_SENSORS",
            "STORAGE",
            "BLUETOOTH"
        )
        val dangerous = permissions.count { permission ->
            dangerousKeywords.any { keyword -> permission.contains(keyword) }
        }
        val privacy = permissions.count { permission ->
            listOf("CAMERA", "LOCATION", "RECORD_AUDIO", "CONTACTS", "SMS", "PHONE").any { keyword ->
                permission.contains(keyword)
            }
        }
        val normal = (permissions.size - dangerous).coerceAtLeast(0)
        return PermissionStats(
            dangerous = dangerous,
            privacy = privacy,
            normal = normal,
            total = permissions.size
        )
    }

    private fun pkgFlagsContainsDebuggable(dumpsys: String): Boolean {
        val flags = Regex("pkgFlags=\\[([^\\]]+)]").find(dumpsys)?.groupValues?.get(1).orEmpty()
        return flags.contains("DEBUGGABLE", ignoreCase = true)
    }

    private fun parseVersionName(dumpsys: String): String? {
        return Regex("""(?m)^\s*versionName=(.*)$""")
            .find(dumpsys)
            ?.groupValues
            ?.getOrNull(1)
            ?.trim()
            ?.takeIf { it.isNotEmpty() && it != "null" }
    }

    private fun parseDisabledState(dumpsys: String): Boolean {
        val enabledToken = Regex("enabled=(\\S+)").find(dumpsys)?.groupValues?.get(1)?.lowercase()
        return enabledToken == "2" ||
            enabledToken == "3" ||
            enabledToken == "4" ||
            enabledToken == "false" ||
            enabledToken == "disabled" ||
            enabledToken == "disabled-user" ||
            enabledToken == "disabled_until_used"
    }

    private fun parsePermissionDetails(dumpsys: String): List<String> {
        val permissionPattern = Regex("""\b(?:[a-zA-Z0-9_]+\.)*permission\.[A-Za-z0-9_\.]+\b""")
        return permissionPattern.findAll(dumpsys)
            .map { it.value.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
            .sorted()
    }

    private fun parseActivityDetails(dumpsys: String, packageName: String): List<String> {
        return parseComponentDetails(dumpsys, packageName, listOf("activity", "launcheractivity", "resumedactivity"))
    }

    private fun parseServiceDetails(dumpsys: String, packageName: String): List<String> {
        return parseComponentDetails(dumpsys, packageName, listOf("service"))
    }

    private fun parseReceiverDetails(dumpsys: String, packageName: String): List<String> {
        return parseComponentDetails(dumpsys, packageName, listOf("receiver"))
    }

    private fun parseProviderDetails(dumpsys: String, packageName: String): List<String> {
        return parseComponentDetails(dumpsys, packageName, listOf("provider", "contentprovider"))
    }

    private fun parseComponentDetails(
        dumpsys: String,
        packageName: String,
        keywords: List<String>
    ): List<String> {
        val pkgEscaped = Regex.escape(packageName)
        val slashPattern = Regex("""\b$pkgEscaped/[A-Za-z0-9_.$]+\b""")
        val classPattern = Regex("""\b$pkgEscaped\.[A-Za-z0-9_.$]+\b""")
        val candidates = linkedSetOf<String>()

        dumpsys.lineSequence().forEach { line ->
            val lower = line.lowercase()
            if (keywords.none { lower.contains(it) }) return@forEach
            slashPattern.findAll(line).forEach { match ->
                normalizeComponentName(packageName, match.value)?.let { candidates.add(it) }
            }
            classPattern.findAll(line).forEach { match ->
                normalizeComponentName(packageName, match.value)?.let { candidates.add(it) }
            }
        }

        return candidates.toList().sorted()
    }

    private fun normalizeComponentName(packageName: String, raw: String): String? {
        val value = raw.trim().trim(',', ';', ')', '(', '[', ']')
        if (value.isEmpty()) return null
        if ('/' !in value) return value

        val classPart = value.substringAfter("/")
        if (classPart.isBlank()) return null
        return if (classPart.startsWith(".")) {
            "$packageName$classPart"
        } else {
            classPart
        }
    }

    private fun parseSignatureDetails(dumpsys: String): List<String> {
        val signatureKeywords = listOf("signature", "signing", "cert", "certificate", "sha-256", "sha1", "md5")
        val lines = dumpsys.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .filter { line ->
                val lower = line.lowercase()
                signatureKeywords.any { lower.contains(it) }
            }
            .toList()

        return if (lines.isEmpty()) emptyList() else lines.distinct().take(50)
    }

    private fun queryPackageSizeBytes(packagePath: String, packageName: String): Long? {
        val paths = packageApkPaths(packagePath, packageName)
        if (paths.isEmpty()) return null

        val statSizes = paths.mapNotNull { path -> queryRemoteFileSizeBytes(path) }
        if (statSizes.isNotEmpty()) return statSizes.sum().takeIf { it > 0L }

        val duSizes = paths.mapNotNull { path -> queryRemoteDuSizeBytes(path) }
        return duSizes.sum().takeIf { it > 0L }
    }

    private fun packageApkPaths(packagePath: String, packageName: String): List<String> {
        val paths = linkedSetOf<String>()
        packagePath.trim().takeIf { it.isNotEmpty() }?.let { paths.add(it) }
        AdbTool.exec(appPackageShellCommand("pm", "path", packageName)).lineSequence()
            .map { it.trim() }
            .filter { it.startsWith("package:") }
            .map { it.removePrefix("package:").trim() }
            .filter { it.isNotEmpty() }
            .forEach { paths.add(it) }
        return paths.toList()
    }

    private fun queryRemoteFileSizeBytes(path: String): Long? {
        return AdbTool.exec(appPathShellCommand("stat", "-c", "%s", path))
            .lineSequence()
            .mapNotNull { it.trim().toLongOrNull() }
            .firstOrNull { it > 0L }
    }

    private fun queryRemoteDuSizeBytes(path: String): Long? {
        val duOutput = AdbTool.exec(appPathShellCommand("du", "-k", path))
        val kb = Regex("""^\s*(\d+)""").find(duOutput)?.groupValues?.getOrNull(1)?.toLongOrNull()
        return kb?.takeIf { it > 0L }?.let { it * 1024L }
    }

    private fun queryPackageRunning(packageName: String): Boolean? {
        val output = AdbTool.exec(appPackageShellCommand("pidof", packageName)).trim()
        if (output.isNotEmpty() && !output.startsWith("Command failed")) return true
        return false
    }

    private fun formatSize(bytes: Long): String {
        if (bytes <= 0L) return "-"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format("%.2f GB", gb)
            mb >= 1.0 -> String.format("%.1f MB", mb)
            kb >= 1.0 -> String.format("%.0f KB", kb)
            else -> "$bytes B"
        }
    }

    fun copyToClipboard(text: String) {
        val copied = try {
            val clipboard = java.awt.Toolkit.getDefaultToolkit().systemClipboard
            clipboard.setContents(java.awt.datatransfer.StringSelection(text), null)
            true
        } catch (_: Exception) {
            false
        }
        showTipDialog(
            MsgContent.Text(if (copied) "已复制到剪贴板" else "复制失败"),
            autoDismiss = copied
        )
    }

    private fun parseInstallTimestamp(raw: String): Long? {
        if (raw.isBlank() || raw == "-") return null
        val normalized = raw.trim()
        val patterns = listOf(
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd HH:mm:ss.SSS",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd'T'HH:mm:ss.SSS"
        )
        for (pattern in patterns) {
            val parsed = runCatching {
                LocalDateTime.parse(normalized, DateTimeFormatter.ofPattern(pattern))
            }.getOrNull() ?: continue
            return parsed.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }
        return null
    }

    // ===================== 批量导出 =====================

    fun toggleSelectedPackage(packageName: String) {
        if (packageName.isBlank()) return
        _selectedPackages.value = _selectedPackages.value.let { selected ->
            if (selected.contains(packageName)) selected - packageName else selected + packageName
        }
    }

    fun setPackagesSelected(packageNames: Collection<String>, selected: Boolean) {
        if (packageNames.isEmpty()) return
        _selectedPackages.value = if (selected) {
            _selectedPackages.value + packageNames.filter { it.isNotBlank() }
        } else {
            _selectedPackages.value - packageNames.toSet()
        }
    }

    fun clearSelectedPackages() {
        _selectedPackages.value = emptySet()
    }

    fun selectUserPackages(apps: Collection<AppInfo>) {
        val userPackages = apps.filter { !it.isSystemApp }.map { it.packageName }
        if (userPackages.isEmpty()) return
        _selectedPackages.value = _selectedPackages.value + userPackages
    }

    fun dismissBatchExport() {
        _batchExport.value = null
    }

    fun cancelBatchExport() {
        batchExportJob?.cancel()
    }

    /**
     * 后台探测哪些应用含 split APK。用户应用优先，结果只用于列表提示，
     * 真正的判断在导出时还会用 pm path 复核一次。
     */
    fun scanAppSplits(apps: List<AppInfo>) {
        if (AdbTool.selectDeviceId.isNullOrBlank()) return
        val ordered = apps.sortedBy { it.isSystemApp }.map { it.packageName }.filter { it.isNotBlank() }
        if (ordered.isEmpty()) return
        synchronized(splitQueueLock) {
            ordered.forEach { packageName ->
                if (!splitScannedPackages.contains(packageName) && !splitQueue.contains(packageName)) {
                    splitQueue.addLast(packageName)
                }
            }
        }
        if (splitScanJob?.isActive == true) return
        splitScanJob = viewModelScope.launch(Dispatchers.IO) {
            while (true) {
                val batch = synchronized(splitQueueLock) {
                    val next = mutableListOf<String>()
                    while (next.size < 16 && splitQueue.isNotEmpty()) {
                        next.add(splitQueue.removeFirst())
                    }
                    next
                }
                if (batch.isEmpty()) break
                val results = coroutineScope {
                    batch.map { packageName ->
                        async {
                            splitScanSemaphore.withPermit {
                                val output = AdbTool.exec(appPackageShellCommand("pm", "path", packageName))
                                packageName to apkPathsFromPmPath(output)
                            }
                        }
                    }.awaitAll()
                }
                synchronized(splitQueueLock) { splitScannedPackages.addAll(batch) }
                val splitOnes = results.filter { it.second.size > 1 }.map { it.first }
                if (splitOnes.isNotEmpty()) {
                    _splitPackages.value = _splitPackages.value + splitOnes
                } else if (results.isNotEmpty()) {
                    // 让 Compose 有机会处理已更新的状态
                    delay(1L)
                }
            }
        }
    }

    fun exportSelectedPackages() {
        if (batchExportJob?.isActive == true) return
        val selected = _selectedPackages.value
        if (selected.isEmpty()) return
        val apps = _appList.value.filter { selected.contains(it.packageName) }
        if (apps.isEmpty()) return

        batchExportJob = viewModelScope.launch {
            val folderPath = withContext(Dispatchers.Main) { FileUtils.selectFolder() }
            if (folderPath.isNullOrBlank()) {
                showTipDialog(MsgContent.Resource(Res.string.dialog_no_export_path))
                return@launch
            }

            var state = ApkBatchExportState(
                folderPath = folderPath,
                total = apps.size,
                done = 0,
                currentApp = "",
                successCount = 0,
                failedApps = emptyList(),
                skippedSplitApps = emptyList(),
                isRunning = true
            )
            _batchExport.value = state
            val usedNames = File(folderPath)
                .listFiles()
                ?.map { it.name.lowercase() }
                ?.toMutableSet()
                ?: mutableSetOf()

            try {
                for ((index, app) in apps.withIndex()) {
                    currentCoroutineContext().ensureActive()
                    val label = displayNameOf(app)
                    state = state.copy(done = index, currentApp = label)
                    _batchExport.value = state
                    val outcome = withContext(Dispatchers.IO) { exportSingleApk(app, folderPath, usedNames) }
                    state = when (outcome) {
                        ApkExportOutcome.Success -> state.copy(successCount = state.successCount + 1)
                        ApkExportOutcome.SkippedSplit -> state.copy(skippedSplitApps = state.skippedSplitApps + label)
                        is ApkExportOutcome.Failed -> state.copy(failedApps = state.failedApps + "$label: ${outcome.reason}")
                    }
                    _batchExport.value = state
                }
                state = state.copy(done = apps.size, currentApp = "", isRunning = false)
                _batchExport.value = state
                showTipDialog(MsgContent.Text(batchExportSummary(state)))
            } catch (cancel: CancellationException) {
                val stopped = state.copy(done = state.finishedCount, currentApp = "", isRunning = false, cancelled = true)
                _batchExport.value = stopped
                showTipDialog(MsgContent.Text(batchExportSummary(stopped)))
                throw cancel
            }
        }
    }

    private sealed interface ApkExportOutcome {
        data object Success : ApkExportOutcome
        data object SkippedSplit : ApkExportOutcome
        data class Failed(val reason: String) : ApkExportOutcome
    }

    private fun exportSingleApk(
        app: AppInfo,
        folderPath: String,
        usedNames: MutableSet<String>
    ): ApkExportOutcome {
        val paths = apkPathsFromPmPath(AdbTool.exec(appPackageShellCommand("pm", "path", app.packageName)))
        if (paths.isEmpty()) {
            return ApkExportOutcome.Failed(l10n("无法获取安装路径", "install path unavailable"))
        }
        if (paths.size > 1) {
            markSplitPackage(app.packageName)
            return ApkExportOutcome.SkippedSplit
        }
        val fileName = uniqueApkFileName(apkBaseName(app), usedNames)
        val target = File(folderPath, fileName)
        val pulled = AdbTool.pullFile(paths.first(), target.absolutePath)
        if (!pulled || !target.exists() || target.length() <= 0L) {
            runCatching { target.delete() }
            return ApkExportOutcome.Failed(l10n("拉取失败", "pull failed"))
        }
        return ApkExportOutcome.Success
    }

    private fun apkBaseName(app: AppInfo): String {
        val label = _appLabels.value[app.packageName]
            ?.takeIf { it.isNotBlank() && it != app.packageName }
            ?: app.appName.takeIf { it.isNotBlank() && it != app.packageName }
            ?: app.packageName
        val version = app.versionName.takeIf { it.isNotBlank() && it != "-" }
        val raw = if (version != null) "${label}_$version" else label
        return sanitizeApkFileName(raw)
    }

    private fun displayNameOf(app: AppInfo): String {
        return _appLabels.value[app.packageName]
            ?.takeIf { it.isNotBlank() && it != app.packageName }
            ?: app.appName.takeIf { it.isNotBlank() }
            ?: app.packageName
    }

    private fun markSplitPackage(packageName: String) {
        if (_splitPackages.value.contains(packageName)) return
        _splitPackages.value = _splitPackages.value + packageName
    }

    private fun batchExportSummary(state: ApkBatchExportState): String {
        val lines = mutableListOf<String>()
        lines += if (state.cancelled) {
            l10n("批量导出已取消", "Batch export cancelled")
        } else {
            l10n("批量导出完成", "Batch export finished")
        }
        lines += l10n(
            "成功 ${state.successCount} 个，失败 ${state.failedApps.size} 个，跳过 ${state.skippedSplitApps.size} 个",
            "Succeeded ${state.successCount}, failed ${state.failedApps.size}, skipped ${state.skippedSplitApps.size}"
        )
        if (state.skippedSplitApps.isNotEmpty()) {
            lines += l10n(
                "含 Split 的应用未导出，请在行内 ⋮ 菜单单独导出。",
                "Split APKs were skipped. Export them individually from the row menu."
            )
            lines += state.skippedSplitApps.take(5).joinToString("、", prefix = "· ")
        }
        if (state.failedApps.isNotEmpty()) {
            lines += l10n("失败：", "Failed:")
            lines += state.failedApps.take(5).joinToString("\n", prefix = "· ")
        }
        lines += l10n("目录：${state.folderPath}", "Folder: ${state.folderPath}")
        return lines.joinToString("\n")
    }

    private fun resetSelectionAndSplitState() {
        splitScanJob?.cancel()
        splitScanJob = null
        synchronized(splitQueueLock) {
            splitQueue.clear()
            splitScannedPackages.clear()
        }
        _selectedPackages.value = emptySet()
        _splitPackages.value = emptySet()
    }
}
