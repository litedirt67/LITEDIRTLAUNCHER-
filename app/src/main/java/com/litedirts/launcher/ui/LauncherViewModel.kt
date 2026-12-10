package com.litedirts.launcher.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.litedirts.launcher.auth.DeviceCodeAuth
import com.litedirts.launcher.auth.MicrosoftAuth
import com.litedirts.launcher.controls.ControlButtonSpec
import com.litedirts.launcher.controls.ControlLayout
import com.litedirts.launcher.controls.InputDispatchEvent
import com.litedirts.launcher.core.di.AppContainer
import com.litedirts.launcher.core.model.Account
import com.litedirts.launcher.core.model.GameProfile
import com.litedirts.launcher.core.model.InstallProgress
import com.litedirts.launcher.core.model.LaunchLogEntry
import com.litedirts.launcher.core.model.LauncherSettings
import com.litedirts.launcher.core.model.MinecraftVersion
import com.litedirts.launcher.core.model.ModItem
import com.litedirts.launcher.core.model.ModLoaderType
import com.litedirts.launcher.core.model.ModLoaderVersion
import com.litedirts.launcher.core.model.ModType
import com.litedirts.launcher.core.model.VersionManifest
import com.litedirts.launcher.core.storage.DownloadTask
import com.litedirts.launcher.core.storage.StorageBreakdown
import com.litedirts.launcher.diagnostics.CrashReportSummary
import com.litedirts.launcher.runtime.JavaRuntimeInfo
import com.litedirts.launcher.runtime.NativeBackendStatus
import com.litedirts.launcher.runtime.ProcessLifecycleState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

enum class LauncherTab {
    HOME,
    VERSIONS,
    MODS,
    ACCOUNTS,
    SETTINGS,
    CONSOLE
}

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    val container = AppContainer(application)

    private val _activeTab = MutableStateFlow(LauncherTab.HOME)
    val activeTab: StateFlow<LauncherTab> = _activeTab.asStateFlow()

    val profiles: StateFlow<List<GameProfile>> = container.profileManager.profiles
    val accounts: StateFlow<List<Account>> = container.accountManager.accounts
    val logs: StateFlow<List<LaunchLogEntry>> = container.consoleManager.logs
    val lifecycleState: StateFlow<ProcessLifecycleState> = container.launchSupervisor.lifecycleState
    val downloadTasks: StateFlow<List<DownloadTask>> = container.downloadQueueManager.tasks
    val installProgress: StateFlow<InstallProgress?> = container.downloadQueueManager.activeProgress

    private val _selectedProfileId = MutableStateFlow<String?>(null)
    val selectedProfileId: StateFlow<String?> = _selectedProfileId.asStateFlow()

    private val _settings = MutableStateFlow(LauncherSettings())
    val settings: StateFlow<LauncherSettings> = _settings.asStateFlow()

    private val _manifest = MutableStateFlow<VersionManifest?>(null)
    val manifest: StateFlow<VersionManifest?> = _manifest.asStateFlow()

    private val _installedVersions = MutableStateFlow<Set<String>>(emptySet())
    val installedVersions: StateFlow<Set<String>> = _installedVersions.asStateFlow()

    private val _loaderVersions = MutableStateFlow<List<ModLoaderVersion>>(emptyList())
    val loaderVersions: StateFlow<List<ModLoaderVersion>> = _loaderVersions.asStateFlow()

    private val _mods = MutableStateFlow<List<ModItem>>(emptyList())
    val mods: StateFlow<List<ModItem>> = _mods.asStateFlow()

    private val _shaders = MutableStateFlow<List<ModItem>>(emptyList())
    val shaders: StateFlow<List<ModItem>> = _shaders.asStateFlow()

    private val _resourcePacks = MutableStateFlow<List<ModItem>>(emptyList())
    val resourcePacks: StateFlow<List<ModItem>> = _resourcePacks.asStateFlow()

    private val _crashReports = MutableStateFlow<List<CrashReportSummary>>(emptyList())
    val crashReports: StateFlow<List<CrashReportSummary>> = _crashReports.asStateFlow()

    private val _javaRuntimes = MutableStateFlow<List<JavaRuntimeInfo>>(emptyList())
    val javaRuntimes: StateFlow<List<JavaRuntimeInfo>> = _javaRuntimes.asStateFlow()

    private val _backendStatus = MutableStateFlow<NativeBackendStatus?>(null)
    val backendStatus: StateFlow<NativeBackendStatus?> = _backendStatus.asStateFlow()

    private val _storageBreakdown = MutableStateFlow<StorageBreakdown?>(null)
    val storageBreakdown: StateFlow<StorageBreakdown?> = _storageBreakdown.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _deviceAuth = MutableStateFlow<DeviceCodeAuth?>(null)
    val deviceAuth: StateFlow<DeviceCodeAuth?> = _deviceAuth.asStateFlow()

    private val _controlLayout = MutableStateFlow(container.controlLayoutStore.loadLayout())
    val controlLayout: StateFlow<ControlLayout> = _controlLayout.asStateFlow()

    private var authPollJob: Job? = null

    init {
        viewModelScope.launch {
            container.settingsRepository.settingsFlow.collect { loaded ->
                _settings.value = loaded
                refreshBackendDiagnostics(loaded)
            }
        }
        viewModelScope.launch {
            val loadedProfiles = container.profileManager.loadProfiles()
            if (_selectedProfileId.value == null && loadedProfiles.isNotEmpty()) {
                _selectedProfileId.value = loadedProfiles.first().id
            }
            container.accountManager.loadAccounts()
            refreshInstalledVersions()
            refreshJavaRuntimes()
            refreshModsAndPacks()
            refreshCrashReports()
            refreshStorageBreakdown()
            fetchManifest()
        }
    }

    fun setActiveTab(tab: LauncherTab) {
        _activeTab.value = tab
    }

    fun consumeStatusMessage() {
        _statusMessage.value = null
    }

    fun selectProfile(profileId: String) {
        _selectedProfileId.value = profileId
        refreshModsAndPacks()
        refreshStorageBreakdown()
    }

    fun refreshBackendDiagnostics(currentSettings: LauncherSettings = _settings.value) {
        _backendStatus.value = container.nativeLibraryManager.inspectNativeBackend(currentSettings.renderer)
    }

    fun refreshJavaRuntimes() {
        _javaRuntimes.value = container.javaRuntimeManager.getInstalledRuntimes()
    }

    fun refreshInstalledVersions() {
        _installedVersions.value = container.versionManager.getInstalledVersionIds()
    }

    fun refreshStorageBreakdown() {
        viewModelScope.launch {
            _storageBreakdown.value = container.storageManager.computeStorageBreakdown(resolveActiveGameDir())
        }
    }

    fun fetchManifest() {
        viewModelScope.launch {
            container.consoleManager.info("VersionManager", "Fetching official Mojang version manifest...")
            container.versionManager.fetchManifest()
                .onSuccess {
                    _manifest.value = it
                    container.consoleManager.info("VersionManager", "Loaded ${it.versions.size} versions (Latest: ${it.latestRelease}).")
                }
                .onFailure {
                    _statusMessage.value = "Manifest fetch failed: ${it.message}"
                    container.consoleManager.error("VersionManager", "Manifest fetch failed: ${it.message}")
                }
        }
    }

    fun installMinecraftVersion(version: MinecraftVersion, downloadAssets: Boolean = true) {
        container.downloadQueueManager.enqueue(
            id = "mc-${version.id}",
            title = "Minecraft ${version.id}",
            category = "Version"
        ) { isPaused, onProgress ->
            val result = container.minecraftInstaller.installVersion(
                version = version,
                downloadAssets = downloadAssets,
                verifyChecksums = _settings.value.checkGameHash,
                isPaused = isPaused,
                onProgress = onProgress
            )
            result.onSuccess {
                refreshInstalledVersions()
                refreshStorageBreakdown()
                fetchManifest()
                _statusMessage.value = "Minecraft ${version.id} installed"
            }.onFailure {
                _statusMessage.value = "Install failed: ${it.message}"
            }
            result
        }
        _statusMessage.value = "Queued Minecraft ${version.id} download"
    }

    fun validateInstalledVersion(versionId: String) {
        val report = container.minecraftInstaller.validateInstallation(versionId, _settings.value.checkGameHash)
        val msg = if (report.isValid) {
            "Minecraft $versionId verified (${report.libraryValidation.validCount} libraries + client JAR OK)"
        } else {
            val missingLibs = report.libraryValidation.missingOrCorrupt.size
            "Validation incomplete for $versionId: json=${report.hasVersionJson}, jar=${report.hasClientJar}, missingLibs=$missingLibs, assets=${report.hasAssetIndex}"
        }
        if (report.isValid) {
            container.consoleManager.info("Validator", msg)
        } else {
            container.consoleManager.warn("Validator", msg)
        }
        _statusMessage.value = msg
    }

    fun deleteInstalledVersion(versionId: String) {
        if (container.storageManager.deleteInstalledVersion(versionId)) {
            refreshInstalledVersions()
            refreshStorageBreakdown()
            _statusMessage.value = "Removed version $versionId"
        }
    }

    fun fetchLoaderVersions(gameVersion: String, loaderType: ModLoaderType) {
        if (loaderType == ModLoaderType.VANILLA) {
            _loaderVersions.value = emptyList()
            return
        }
        viewModelScope.launch {
            val res = when (loaderType) {
                ModLoaderType.FABRIC -> container.fabricManager.getSupportedVersions(gameVersion)
                ModLoaderType.QUILT -> container.quiltManager.getSupportedVersions(gameVersion)
                ModLoaderType.FORGE -> container.forgeManager.getSupportedVersions(gameVersion)
                ModLoaderType.NEOFORGE -> container.neoForgeManager.getSupportedVersions(gameVersion)
                ModLoaderType.VANILLA -> Result.success(emptyList())
            }
            res.onSuccess { _loaderVersions.value = it }
                .onFailure {
                    _loaderVersions.value = emptyList()
                    container.consoleManager.warn("ModLoader", "Could not fetch ${loaderType.displayName} versions: ${it.message}")
                }
        }
    }

    fun installModLoader(gameVersion: String, loaderType: ModLoaderType, loaderVersion: String) {
        if (loaderType == ModLoaderType.VANILLA) return
        container.downloadQueueManager.enqueue(
            id = "loader-${loaderType.name}-$gameVersion-$loaderVersion",
            title = "${loaderType.displayName} $loaderVersion (MC $gameVersion)",
            category = "ModLoader"
        ) { isPaused, onProgress ->
            val res: Result<Any> = when (loaderType) {
                ModLoaderType.FABRIC -> container.fabricManager.installFabricProfile(gameVersion, loaderVersion, isPaused, onProgress)
                ModLoaderType.QUILT -> container.quiltManager.installQuiltProfile(gameVersion, loaderVersion, isPaused, onProgress)
                ModLoaderType.FORGE -> container.forgeManager.downloadAndPrepareInstaller(gameVersion, loaderVersion, isPaused, onProgress)
                ModLoaderType.NEOFORGE -> container.neoForgeManager.downloadAndPrepareInstaller(gameVersion, loaderVersion, isPaused, onProgress)
                ModLoaderType.VANILLA -> Result.success(Unit)
            }
            res.onSuccess {
                refreshInstalledVersions()
                refreshStorageBreakdown()
                _statusMessage.value = "${loaderType.displayName} $loaderVersion installed for MC $gameVersion"
            }.onFailure {
                _statusMessage.value = "${loaderType.displayName} setup failed: ${it.message}"
            }
            res
        }
        _statusMessage.value = "Queued ${loaderType.displayName} $loaderVersion"
    }

    fun createProfile(
        name: String,
        minecraftVersion: String,
        modLoader: ModLoaderType,
        modLoaderVersion: String?,
        allocatedRamMb: Int,
        gameDirectory: String = ""
    ) {
        viewModelScope.launch {
            val profile = GameProfile(
                id = "p-${System.currentTimeMillis()}",
                name = name.ifBlank { "$minecraftVersion ${modLoader.displayName}" },
                minecraftVersion = minecraftVersion,
                modLoader = modLoader,
                modLoaderVersion = modLoaderVersion,
                allocatedRamMb = allocatedRamMb,
                gameDirectory = gameDirectory
            )
            val saved = container.profileManager.createOrUpdateProfile(profile)
            _selectedProfileId.value = saved.id
            refreshModsAndPacks()
            _statusMessage.value = "Created profile ${saved.name}"
            container.consoleManager.info("ProfileManager", "Saved profile ${saved.name} (${saved.minecraftVersion})")
        }
    }

    fun updateProfile(profile: GameProfile) {
        viewModelScope.launch {
            val saved = container.profileManager.createOrUpdateProfile(profile)
            _statusMessage.value = "Updated profile ${saved.name}"
            refreshModsAndPacks()
        }
    }

    fun deleteProfile(profile: GameProfile) {
        viewModelScope.launch {
            container.profileManager.deleteProfile(profile)
            val remaining = profiles.value
            if (_selectedProfileId.value == profile.id) {
                _selectedProfileId.value = remaining.firstOrNull()?.id
            }
            _statusMessage.value = "Deleted profile ${profile.name}"
        }
    }

    fun downloadJavaRuntime(majorVersion: Int) {
        container.downloadQueueManager.enqueue(
            id = "jre-$majorVersion",
            title = "OpenJDK $majorVersion",
            category = "Runtime"
        ) { isPaused, onProgress ->
            val res = container.javaRuntimeManager.downloadRuntimePackage(majorVersion, isPaused, onProgress)
            refreshJavaRuntimes()
            refreshStorageBreakdown()
            res.onSuccess {
                _statusMessage.value = "OpenJDK $majorVersion package downloaded"
            }.onFailure {
                _statusMessage.value = "Java download failed: ${it.message}"
            }
            res
        }
        _statusMessage.value = "Queued OpenJDK $majorVersion download"
    }

    fun importJavaRuntimeArchive(uri: Uri, majorVersion: Int) {
        viewModelScope.launch {
            val res = container.javaRuntimeManager.importRuntimeArchive(getApplication(), uri, majorVersion)
            refreshJavaRuntimes()
            refreshStorageBreakdown()
            res.onSuccess {
                _statusMessage.value = "Imported OpenJDK $majorVersion successfully"
            }.onFailure {
                _statusMessage.value = "JRE import failed: ${it.message}"
            }
        }
    }

    fun deleteJavaRuntime(majorVersion: Int) {
        if (container.javaRuntimeManager.deleteRuntime(majorVersion)) {
            refreshJavaRuntimes()
            refreshStorageBreakdown()
            _statusMessage.value = "Removed OpenJDK $majorVersion"
        }
    }

    fun pauseDownloadTask(taskId: String) = container.downloadQueueManager.pauseTask(taskId)
    fun resumeDownloadTask(taskId: String) = container.downloadQueueManager.resumeTask(taskId)
    fun cancelDownloadTask(taskId: String) = container.downloadQueueManager.cancelTask(taskId)
    fun retryDownloadTask(taskId: String) = container.downloadQueueManager.retryTask(taskId)
    fun clearFinishedDownloads() = container.downloadQueueManager.clearFinished()

    fun pruneTempFiles() {
        val count = container.storageManager.pruneTempPartFiles()
        refreshStorageBreakdown()
        _statusMessage.value = "Removed $count incomplete download temp files"
    }

    fun clearAllLogsAndCrashes() {
        container.storageManager.clearLogsAndCrashReports(resolveActiveGameDir())
        container.consoleManager.clear()
        refreshCrashReports()
        refreshStorageBreakdown()
        _statusMessage.value = "Cleared launcher logs and crash reports"
    }

    fun addOfflineAccount(username: String) {
        viewModelScope.launch {
            val acc = container.accountManager.createOfflineAccount(username)
            _statusMessage.value = "Signed in offline as ${acc.username}"
            container.consoleManager.info("AccountManager", "Registered offline account ${acc.username}")
        }
    }

    fun selectAccount(accountId: String) {
        viewModelScope.launch {
            container.accountManager.selectAccount(accountId)
        }
    }

    fun refreshMicrosoftAccount(account: Account) {
        viewModelScope.launch {
            val res = container.accountManager.refreshMicrosoftAccount(account) { msg ->
                _statusMessage.value = msg
            }
            res.onSuccess {
                _statusMessage.value = "Refreshed Microsoft session for ${it.username}"
                container.consoleManager.info("MicrosoftAuth", "Refreshed session for ${it.username}")
            }.onFailure {
                _statusMessage.value = it.message ?: "Session refresh failed"
                container.consoleManager.warn("MicrosoftAuth", it.message ?: "Session refresh failed")
            }
        }
    }

    fun deleteAccount(account: Account) {
        viewModelScope.launch {
            container.accountManager.deleteAccount(account)
            _statusMessage.value = "Logged out ${account.username}"
        }
    }

    fun startMicrosoftAuth() {
        viewModelScope.launch {
            _statusMessage.value = "Requesting Microsoft device login code..."
            MicrosoftAuth.startDeviceCodeFlow()
                .onSuccess { auth ->
                    _deviceAuth.value = auth
                    container.consoleManager.info("MicrosoftAuth", "Enter code ${auth.userCode} at ${auth.verificationUri}")
                    authPollJob?.cancel()
                    authPollJob = viewModelScope.launch {
                        MicrosoftAuth.awaitAndCompleteSignIn(auth) { stageMsg ->
                            _statusMessage.value = stageMsg
                            container.consoleManager.info("MicrosoftAuth", stageMsg)
                        }.onSuccess { msaAccount ->
                            container.accountManager.saveAccount(msaAccount)
                            container.accountManager.selectAccount(msaAccount.id)
                            _deviceAuth.value = null
                            _statusMessage.value = "Signed in with Microsoft as ${msaAccount.username}"
                        }.onFailure { err ->
                            _deviceAuth.value = null
                            _statusMessage.value = err.message ?: "Microsoft sign-in failed"
                            container.consoleManager.error("MicrosoftAuth", err.message ?: "Sign-in failed")
                        }
                    }
                }
                .onFailure { err ->
                    _statusMessage.value = "Microsoft Auth failed: ${err.message}"
                    container.consoleManager.error("MicrosoftAuth", "Failed to start device flow: ${err.message}")
                }
        }
    }

    fun dismissMicrosoftAuth() {
        authPollJob?.cancel()
        _deviceAuth.value = null
    }

    fun refreshModsAndPacks() {
        viewModelScope.launch {
            val activeGameDir = resolveActiveGameDir()
            _mods.value = container.modManager.listMods(activeGameDir)
            _shaders.value = container.shaderManager.listShaders(activeGameDir)
            _resourcePacks.value = container.resourcePackManager.listResourcePacks(activeGameDir)
        }
    }

    fun importPackUri(uri: Uri, type: ModType) {
        viewModelScope.launch {
            val activeGameDir = resolveActiveGameDir()
            val res = when (type) {
                ModType.MOD -> container.modManager.importMod(uri, activeGameDir)
                ModType.SHADER -> container.shaderManager.importShader(uri, activeGameDir)
                ModType.RESOURCE_PACK -> container.resourcePackManager.importResourcePack(uri, activeGameDir)
            }
            refreshModsAndPacks()
            refreshStorageBreakdown()
            res.onSuccess {
                _statusMessage.value = "Imported ${it.name}"
                container.consoleManager.info("ModsManager", "Imported ${it.fileName}")
            }.onFailure {
                _statusMessage.value = "Import failed: ${it.message}"
            }
        }
    }

    fun togglePack(item: ModItem) {
        viewModelScope.launch {
            val activeGameDir = resolveActiveGameDir()
            when (item.type) {
                ModType.MOD -> container.modManager.toggleMod(item, activeGameDir)
                ModType.SHADER -> container.shaderManager.toggleShader(item, activeGameDir)
                ModType.RESOURCE_PACK -> container.resourcePackManager.toggleResourcePack(item, activeGameDir)
            }
            refreshModsAndPacks()
        }
    }

    fun deletePack(item: ModItem) {
        viewModelScope.launch {
            val activeGameDir = resolveActiveGameDir()
            when (item.type) {
                ModType.MOD -> container.modManager.deleteMod(item, activeGameDir)
                ModType.SHADER -> container.shaderManager.deleteShader(item, activeGameDir)
                ModType.RESOURCE_PACK -> container.resourcePackManager.deleteResourcePack(item, activeGameDir)
            }
            refreshModsAndPacks()
            refreshStorageBreakdown()
        }
    }

    fun saveSettings(updated: LauncherSettings) {
        viewModelScope.launch {
            container.settingsRepository.saveSettings(updated)
            _settings.value = updated
            refreshBackendDiagnostics(updated)
            _statusMessage.value = "Launcher settings saved"
        }
    }

    fun launchSelectedProfile() {
        val profile = profiles.value.firstOrNull { it.id == _selectedProfileId.value } ?: profiles.value.firstOrNull()
        val account = accounts.value.firstOrNull { it.isSelected } ?: accounts.value.firstOrNull()
        if (profile == null || account == null) {
            _statusMessage.value = "Select both a profile and an account before launching"
            return
        }

        viewModelScope.launch {
            _activeTab.value = LauncherTab.CONSOLE
            container.profileManager.markPlayed(profile.id)
            val res = container.launchSupervisor.launch(profile, account, _settings.value)
            refreshCrashReports()
            res.onFailure { err ->
                _statusMessage.value = "Launch blocked: missing runtime dependencies (see Console)"
                container.consoleManager.warn("LaunchSupervisor", err.message ?: "Blocked")
            }
        }
    }

    fun terminateGame() {
        container.launchSupervisor.terminateActiveProcess()
    }

    fun refreshCrashReports() {
        viewModelScope.launch {
            _crashReports.value = container.crashReporter.listCrashReports(resolveActiveGameDir())
        }
    }

    fun clearLogs() {
        container.consoleManager.clear()
    }

    fun exportDiagnosticBundle(onExported: (File) -> Unit) {
        viewModelScope.launch {
            val profile = profiles.value.firstOrNull { it.id == _selectedProfileId.value }
            val file = container.crashReporter.exportDiagnosticBundle(
                profile = profile,
                backendStatus = _backendStatus.value,
                javaRuntimes = _javaRuntimes.value,
                consoleLogs = container.consoleManager.exportAsText()
            )
            _statusMessage.value = "Exported ${file.name}"
            onExported(file)
        }
    }

    fun dispatchTouchControl(event: InputDispatchEvent) {
        if (event.isPressed) {
            container.consoleManager.debug(
                "TouchInput",
                "Dispatched ${if (event.isMouseButton) "MOUSE" else "KEY"} ${event.label} (code=${event.keyCode})"
            )
        }
    }

    fun moveTouchControl(buttonId: String, newXPercent: Float, newYPercent: Float) {
        val updated = _controlLayout.value.moveButton(buttonId, newXPercent, newYPercent)
        _controlLayout.value = updated
        container.controlLayoutStore.saveLayout(updated)
    }

    fun addOrUpdateTouchControl(spec: ControlButtonSpec) {
        val updated = _controlLayout.value.addOrUpdateButton(spec)
        _controlLayout.value = updated
        container.controlLayoutStore.saveLayout(updated)
    }

    fun removeTouchControl(buttonId: String) {
        val updated = _controlLayout.value.removeButton(buttonId)
        _controlLayout.value = updated
        container.controlLayoutStore.saveLayout(updated)
    }

    fun resetTouchLayout() {
        _controlLayout.value = container.controlLayoutStore.resetToDefault()
        _statusMessage.value = "Control layout reset to default"
    }

    private fun resolveActiveGameDir(): File {
        val profile = profiles.value.firstOrNull { it.id == _selectedProfileId.value }
        val custom = profile?.gameDirectory?.ifBlank { _settings.value.customGameDirectory }
            ?: _settings.value.customGameDirectory
        return container.storageManager.resolveGameDirectory(custom)
    }
}
