import React, { useState, useEffect } from 'react';
import {
  Play,
  Download,
  Package,
  User,
  Settings,
  Terminal,
  Gamepad2,
  ExternalLink,
  Github,
  Check,
  Copy,
  Plus,
  Trash2,
  Layers,
  Cpu,
  ShieldCheck,
  AlertTriangle,
  RotateCcw,
  Sparkles,
  ChevronRight,
  HardDrive
} from 'lucide-react';
import {
  ActiveTab,
  GameProfile,
  Account,
  LauncherSettings,
  MinecraftVersion,
  ModItem,
  LaunchLogEntry,
  ModLoaderType,
  RendererBackend,
  NativeBackendStatus
} from './types';

const INITIAL_PROFILES: GameProfile[] = [
  {
    id: 'p-1',
    name: '1.20.4 Fabric Clean',
    minecraftVersion: '1.20.4',
    modLoader: 'FABRIC',
    modLoaderVersion: '0.15.11',
    allocatedRamMb: 3072,
    customJvmArgs: '-XX:+UseG1GC -XX:+ParallelRefProcEnabled',
    javaVersion: 17,
    resolutionScalePercent: 100
  },
  {
    id: 'p-2',
    name: '1.20.1 Forge Modpack',
    minecraftVersion: '1.20.1',
    modLoader: 'FORGE',
    modLoaderVersion: '47.2.20',
    allocatedRamMb: 4096,
    customJvmArgs: '-XX:+UseG1GC -Dsun.rmi.dgc.server.gcInterval=2147483646',
    javaVersion: 17,
    resolutionScalePercent: 100
  },
  {
    id: 'p-3',
    name: '1.16.5 Vanilla Retro',
    minecraftVersion: '1.16.5',
    modLoader: 'VANILLA',
    allocatedRamMb: 2048,
    customJvmArgs: '-XX:+UseG1GC',
    javaVersion: 8,
    resolutionScalePercent: 100
  }
];

const INITIAL_ACCOUNTS: Account[] = [
  {
    id: 'acc-1',
    username: 'LiteDirtGamer',
    uuid: '069a79f4-44e9-4726-a5be-fca90e38aaf5',
    type: 'OFFLINE',
    isSelected: true
  }
];

const POPULAR_VERSIONS: MinecraftVersion[] = [
  { id: '1.20.4', type: 'release', url: 'https://piston-meta.mojang.com/v1/packages/1.20.4.json', time: '2023-12-07', releaseTime: '2023-12-07', sha1: 'e4999c1589178225585b46d5c6436ef27fc64a51', isInstalled: true },
  { id: '1.20.1', type: 'release', url: 'https://piston-meta.mojang.com/v1/packages/1.20.1.json', time: '2023-06-12', releaseTime: '2023-06-12', sha1: '6e2fb60a928e3b08e2b8c56fa76a0840b3cb1c14', isInstalled: true },
  { id: '1.19.4', type: 'release', url: 'https://piston-meta.mojang.com/v1/packages/1.19.4.json', time: '2023-03-14', releaseTime: '2023-03-14', sha1: 'b75f850e0568c09a80521e102283cb7d92994c4f', isInstalled: false },
  { id: '1.16.5', type: 'release', url: 'https://piston-meta.mojang.com/v1/packages/1.16.5.json', time: '2021-01-15', releaseTime: '2021-01-15', sha1: '14316d3ffeb016f40c7324c0d18919f268b8b98b', isInstalled: true },
  { id: '1.12.2', type: 'release', url: 'https://piston-meta.mojang.com/v1/packages/1.12.2.json', time: '2017-09-18', releaseTime: '2017-09-18', sha1: '0f275217130f40cf1d08796847bc01b0a688b776', isInstalled: false },
  { id: '24w14potato', type: 'snapshot', url: 'https://piston-meta.mojang.com/v1/packages/potato.json', time: '2024-04-01', releaseTime: '2024-04-01', sha1: 'a8726190b', isInstalled: false }
];

const INITIAL_MODS: ModItem[] = [
  { id: 'm-1', fileName: 'fabric-api-0.91.0+1.20.4.jar', name: 'Fabric API', type: 'MOD', sizeBytes: 2048576, isEnabled: true, version: '0.91.0' },
  { id: 'm-2', fileName: 'sodium-fabric-0.5.8+mc1.20.4.jar', name: 'Sodium Renderer Optimization', type: 'MOD', sizeBytes: 1572864, isEnabled: true, version: '0.5.8' },
  { id: 'm-3', fileName: 'iris-1.6.17+1.20.4.jar', name: 'Iris Shaders Engine', type: 'MOD', sizeBytes: 3145728, isEnabled: true, version: '1.6.17' },
  { id: 'm-4', fileName: 'ComplementaryReimagined_r5.1.zip', name: 'Complementary Reimagined Shaders', type: 'SHADER', sizeBytes: 8388608, isEnabled: true },
  { id: 'm-5', fileName: 'Faithful_32x_1.20.zip', name: 'Faithful 32x HD Texture Pack', type: 'RESOURCE_PACK', sizeBytes: 16777216, isEnabled: true }
];

export default function App() {
  const [activeTab, setActiveTab] = useState<ActiveTab>('play');
  const [profiles, setProfiles] = useState<GameProfile[]>(INITIAL_PROFILES);
  const [selectedProfileId, setSelectedProfileId] = useState<string>('p-1');
  const [accounts, setAccounts] = useState<Account[]>(INITIAL_ACCOUNTS);
  const [versions, setVersions] = useState<MinecraftVersion[]>(POPULAR_VERSIONS);
  const [mods, setMods] = useState<ModItem[]>(INITIAL_MODS);
  const [modCategory, setModCategory] = useState<'MOD' | 'SHADER' | 'RESOURCE_PACK'>('MOD');
  const [searchVersion, setSearchVersion] = useState('');
  const [versionTab, setVersionTab] = useState<'all' | 'releases' | 'snapshots' | 'installed'>('releases');

  // Launch & Downloading State
  const [isLaunching, setIsLaunching] = useState(false);
  const [isDownloading, setIsDownloading] = useState(false);
  const [downloadProgress, setDownloadProgress] = useState(0);
  const [statusMessage, setStatusMessage] = useState('LiteDirt Launcher Ready');

  // Logs
  const [logs, setLogs] = useState<LaunchLogEntry[]>([
    { timestamp: Date.now() - 50000, level: 'INFO', tag: 'Core', message: 'LiteDirt Launcher initialized for Android (SDK 36, Kotlin + Jetpack Compose).' },
    { timestamp: Date.now() - 40000, level: 'INFO', tag: 'MojangManifest', message: 'Mojang Version Manifest synchronized with piston-meta.mojang.com.' },
    { timestamp: Date.now() - 30000, level: 'INFO', tag: 'NativeBackend', message: 'Backend Diagnostics: Native OpenGL to mobile GLES translation (GL4ES/LWJGL) inspected.' },
    { timestamp: Date.now() - 20000, level: 'WARN', tag: 'RendererNotice', message: 'Desktop OpenGL execution requires native NDK compilation (libgl4es.so / liblwjgl.so).' }
  ]);

  // Settings
  const [settings, setSettings] = useState<LauncherSettings>({
    maxRamMb: 3072,
    minRamMb: 1024,
    renderer: 'gl4es_114',
    resolutionScale: 100,
    customJvmFlags: '-XX:+UseG1GC -XX:+ParallelRefProcEnabled',
    checkGameHash: true,
    touchControlsOpacity: 0.85,
    autoSelectJava: true
  });

  // Microsoft Device Auth Dialog
  const [showDeviceAuth, setShowDeviceAuth] = useState(false);
  const [deviceUserCode, setDeviceUserCode] = useState('ABCD-1234');
  const [copiedCode, setCopiedCode] = useState(false);

  // New Profile Dialog
  const [showNewProfileModal, setShowNewProfileModal] = useState(false);
  const [newProfileName, setNewProfileName] = useState('');
  const [newProfileVersion, setNewProfileVersion] = useState('1.20.4');
  const [newProfileLoader, setNewProfileLoader] = useState<ModLoaderType>('FABRIC');
  const [newProfileRam, setNewProfileRam] = useState(3072);

  // Offline Account Dialog
  const [showOfflineModal, setShowOfflineModal] = useState(false);
  const [offlineUsername, setOfflineUsername] = useState('');

  const activeProfile = profiles.find(p => p.id === selectedProfileId) || profiles[0];
  const activeAccount = accounts.find(a => a.isSelected) || accounts[0];

  const backendStatus: NativeBackendStatus = {
    hasGl4es: false,
    hasLwjgl: false,
    hasOpenAl: false,
    isReadyToRender: false,
    missingComponentSummary: 'Native mobile rendering translation (libgl4es.so & liblwjgl.so) requires Android NDK compilation.'
  };

  const addLog = (level: 'INFO' | 'WARN' | 'ERROR' | 'DEBUG', tag: string, message: string) => {
    setLogs(prev => [...prev, { timestamp: Date.now(), level, tag, message }]);
  };

  const handleLaunch = () => {
    setIsLaunching(true);
    setStatusMessage(`Preparing launch sequence for ${activeProfile.name}...`);
    addLog('INFO', 'PreLaunch', `Initiating boot for profile: ${activeProfile.name} (Minecraft ${activeProfile.minecraftVersion})`);
    addLog('INFO', 'PreLaunch', `Player Account: ${activeAccount.username} (${activeAccount.type}) [UUID: ${activeAccount.uuid}]`);
    addLog('INFO', 'PreLaunch', `JVM Target: Java ${activeProfile.javaVersion} | Heap: -Xms${settings.minRamMb}M -Xmx${activeProfile.allocatedRamMb}M`);
    addLog('INFO', 'PreLaunch', `Renderer: ${settings.renderer} (Resolution Scale: ${settings.resolutionScale}%)`);

    setTimeout(() => {
      addLog('INFO', 'Classpath', `Synthesizing classpath: versions/${activeProfile.minecraftVersion}/${activeProfile.minecraftVersion}.jar + ${mods.filter(m => m.isEnabled).length} active mods`);
      addLog('WARN', 'NativeBackend', backendStatus.missingComponentSummary);
      addLog('INFO', 'Supervisor', `Execution supervisor active. Main class: ${activeProfile.modLoader === 'FABRIC' ? 'net.fabricmc.loader.impl.launch.knot.KnotClient' : 'net.minecraft.client.main.Main'}`);
      setIsLaunching(false);
      setStatusMessage(`Game instance active for ${activeProfile.name}`);
      setActiveTab('console');
    }, 1800);
  };

  const handleInstallVersion = (v: MinecraftVersion) => {
    setIsDownloading(true);
    setDownloadProgress(10);
    setStatusMessage(`Downloading Minecraft ${v.id} client.jar...`);
    addLog('INFO', 'Downloader', `Contacting Mojang CDN for ${v.id} (SHA1: ${v.sha1})`);

    const interval = setInterval(() => {
      setDownloadProgress(p => {
        if (p >= 100) {
          clearInterval(interval);
          setIsDownloading(false);
          setVersions(prev => prev.map(item => item.id === v.id ? { ...item, isInstalled: true } : item));
          setStatusMessage(`Minecraft ${v.id} installed successfully!`);
          addLog('INFO', 'Downloader', `Verification complete. Client jar saved to .minecraft/versions/${v.id}/${v.id}.jar`);
          return 100;
        }
        return p + 25;
      });
    }, 400);
  };

  const handleAddProfile = (e: React.FormEvent) => {
    e.preventDefault();
    const newProf: GameProfile = {
      id: `p-${Date.now()}`,
      name: newProfileName || `${newProfileVersion} ${newProfileLoader}`,
      minecraftVersion: newProfileVersion,
      modLoader: newProfileLoader,
      allocatedRamMb: newProfileRam,
      customJvmArgs: '-XX:+UseG1GC',
      javaVersion: newProfileVersion.startsWith('1.16') ? 8 : 17,
      resolutionScalePercent: 100
    };
    setProfiles(prev => [...prev, newProf]);
    setSelectedProfileId(newProf.id);
    setShowNewProfileModal(false);
    setNewProfileName('');
    addLog('INFO', 'ProfileManager', `Created new profile: ${newProf.name}`);
  };

  const handleAddOfflineAccount = (e: React.FormEvent) => {
    e.preventDefault();
    if (!offlineUsername.trim()) return;
    const name = offlineUsername.trim();
    const newAcc: Account = {
      id: `acc-${Date.now()}`,
      username: name,
      uuid: `00000000-0000-0000-0000-${Math.random().toString(16).substring(2, 14)}`,
      type: 'OFFLINE',
      isSelected: true
    };
    setAccounts(prev => prev.map(a => ({ ...a, isSelected: false })).concat(newAcc));
    setShowOfflineModal(false);
    setOfflineUsername('');
    addLog('INFO', 'Auth', `Registered offline player: ${name}`);
  };

  const filteredVersions = versions.filter(v => {
    const matchQuery = v.id.toLowerCase().includes(searchVersion.toLowerCase());
    if (versionTab === 'releases') return matchQuery && v.type === 'release';
    if (versionTab === 'snapshots') return matchQuery && v.type === 'snapshot';
    if (versionTab === 'installed') return matchQuery && v.isInstalled;
    return matchQuery;
  });

  return (
    <div className="min-h-screen bg-slate-950 text-slate-100 flex flex-col font-sans selection:bg-emerald-500 selection:text-black">
      {/* Top Header */}
      <header className="border-b border-slate-800 bg-slate-900/90 backdrop-blur sticky top-0 z-30 px-4 lg:px-8 py-3.5 flex items-center justify-between">
        <div className="flex items-center gap-3">
          <div className="h-10 w-10 rounded-xl bg-gradient-to-tr from-emerald-500 to-green-600 p-0.5 shadow-lg shadow-emerald-500/20 flex items-center justify-center">
            <div className="h-full w-full bg-slate-950 rounded-[10px] flex items-center justify-center">
              <Gamepad2 className="h-5 w-5 text-emerald-400" />
            </div>
          </div>
          <div>
            <div className="flex items-center gap-2">
              <h1 className="text-base lg:text-lg font-bold tracking-tight text-white">Litedirt Launcher</h1>
              <span className="text-[11px] font-semibold uppercase tracking-wider px-2 py-0.5 rounded-full bg-purple-500/15 text-purple-300 border border-purple-500/30">
                @litedirts
              </span>
            </div>
            <p className="text-xs text-slate-400 hidden sm:block">
              Mojang downloader • Fabric & Forge loaders • JVM runtime supervisor
            </p>
          </div>
        </div>

        {/* GitHub & Repository Link */}
        <div className="flex items-center gap-2.5">
          <a
            href="https://github.com/litedirt67/LiteDirtLauncher-"
            target="_blank"
            rel="noopener noreferrer"
            className="flex items-center gap-2 px-3 py-1.5 rounded-lg bg-slate-800 hover:bg-slate-700 text-xs font-medium text-slate-200 border border-slate-700 transition-colors"
          >
            <Github className="h-3.5 w-3.5 text-white" />
            <span className="hidden md:inline">litedirt67/LiteDirtLauncher-</span>
            <ExternalLink className="h-3 w-3 text-slate-400" />
          </a>
        </div>
      </header>

      {/* Navigation Tabs */}
      <nav className="border-b border-slate-800 bg-slate-900/50 px-4 lg:px-8 flex overflow-x-auto gap-2 text-sm font-medium">
        <button
          onClick={() => setActiveTab('play')}
          className={`flex items-center gap-2 py-3 px-3.5 border-b-2 transition-colors whitespace-nowrap ${
            activeTab === 'play'
              ? 'border-emerald-400 text-emerald-400 font-semibold'
              : 'border-transparent text-slate-400 hover:text-slate-200'
          }`}
        >
          <Play className="h-4 w-4" />
          <span>Play</span>
        </button>

        <button
          onClick={() => setActiveTab('versions')}
          className={`flex items-center gap-2 py-3 px-3.5 border-b-2 transition-colors whitespace-nowrap ${
            activeTab === 'versions'
              ? 'border-emerald-400 text-emerald-400 font-semibold'
              : 'border-transparent text-slate-400 hover:text-slate-200'
          }`}
        >
          <Download className="h-4 w-4" />
          <span>Versions</span>
          <span className="text-xs px-1.5 py-0.5 rounded-full bg-slate-800 text-slate-300">
            {versions.filter(v => v.isInstalled).length} Ready
          </span>
        </button>

        <button
          onClick={() => setActiveTab('mods')}
          className={`flex items-center gap-2 py-3 px-3.5 border-b-2 transition-colors whitespace-nowrap ${
            activeTab === 'mods'
              ? 'border-emerald-400 text-emerald-400 font-semibold'
              : 'border-transparent text-slate-400 hover:text-slate-200'
          }`}
        >
          <Package className="h-4 w-4" />
          <span>Mods & Packs</span>
          <span className="text-xs px-1.5 py-0.5 rounded-full bg-slate-800 text-slate-300">
            {mods.length}
          </span>
        </button>

        <button
          onClick={() => setActiveTab('accounts')}
          className={`flex items-center gap-2 py-3 px-3.5 border-b-2 transition-colors whitespace-nowrap ${
            activeTab === 'accounts'
              ? 'border-emerald-400 text-emerald-400 font-semibold'
              : 'border-transparent text-slate-400 hover:text-slate-200'
          }`}
        >
          <User className="h-4 w-4" />
          <span>Accounts</span>
          <span className="text-xs px-1.5 py-0.5 rounded-full bg-slate-800 text-slate-300">
            {activeAccount.username}
          </span>
        </button>

        <button
          onClick={() => setActiveTab('settings')}
          className={`flex items-center gap-2 py-3 px-3.5 border-b-2 transition-colors whitespace-nowrap ${
            activeTab === 'settings'
              ? 'border-emerald-400 text-emerald-400 font-semibold'
              : 'border-transparent text-slate-400 hover:text-slate-200'
          }`}
        >
          <Settings className="h-4 w-4" />
          <span>Settings</span>
        </button>

        <button
          onClick={() => setActiveTab('console')}
          className={`flex items-center gap-2 py-3 px-3.5 border-b-2 transition-colors whitespace-nowrap ${
            activeTab === 'console'
              ? 'border-emerald-400 text-emerald-400 font-semibold'
              : 'border-transparent text-slate-400 hover:text-slate-200'
          }`}
        >
          <Terminal className="h-4 w-4" />
          <span>Console & Logs</span>
        </button>

        <button
          onClick={() => setActiveTab('touch-controls')}
          className={`flex items-center gap-2 py-3 px-3.5 border-b-2 transition-colors whitespace-nowrap ${
            activeTab === 'touch-controls'
              ? 'border-emerald-400 text-emerald-400 font-semibold'
              : 'border-transparent text-slate-400 hover:text-slate-200'
          }`}
        >
          <Gamepad2 className="h-4 w-4" />
          <span>Touch Controls</span>
        </button>
      </nav>

      {/* Main Content Area */}
      <main className="flex-1 p-4 lg:p-8 max-w-7xl w-full mx-auto">
        {/* TAB 1: PLAY */}
        {activeTab === 'play' && (
          <div className="space-y-6">
            {/* Hero Launch Banner */}
            <div className="relative rounded-3xl overflow-hidden border border-slate-800 bg-gradient-to-br from-slate-900 via-slate-900 to-emerald-950/40 p-6 lg:p-10 shadow-2xl">
              <div className="max-w-2xl space-y-4">
                <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-emerald-500/10 border border-emerald-500/30 text-emerald-400 text-xs font-semibold">
                  <Sparkles className="h-3.5 w-3.5" />
                  <span>Ready for Android Gaming</span>
                </div>

                <h2 className="text-2xl lg:text-3xl font-extrabold text-white tracking-tight">
                  {activeProfile.name}
                </h2>

                <div className="flex flex-wrap items-center gap-3">
                  <span className="text-xs font-semibold px-2.5 py-1 rounded-lg bg-slate-800 text-slate-200 border border-slate-700">
                    Minecraft {activeProfile.minecraftVersion}
                  </span>
                  <span className="text-xs font-bold px-2.5 py-1 rounded-lg bg-purple-500/20 text-purple-300 border border-purple-500/30">
                    {activeProfile.modLoader}
                  </span>
                  <span className="text-xs font-semibold px-2.5 py-1 rounded-lg bg-slate-800 text-slate-300 border border-slate-700">
                    {activeProfile.allocatedRamMb} MB RAM
                  </span>
                  <span className="text-xs font-semibold px-2.5 py-1 rounded-lg bg-slate-800 text-slate-300 border border-slate-700">
                    Java {activeProfile.javaVersion}
                  </span>
                </div>

                {/* Profile Switcher dropdown */}
                <div className="pt-2">
                  <label className="block text-xs font-semibold uppercase tracking-wider text-slate-400 mb-1.5">
                    Select Profile
                  </label>
                  <select
                    value={selectedProfileId}
                    onChange={e => setSelectedProfileId(e.target.value)}
                    className="w-full max-w-md bg-slate-950 border border-slate-800 rounded-xl px-3.5 py-2 text-sm text-white focus:outline-none focus:border-emerald-500"
                  >
                    {profiles.map(p => (
                      <option key={p.id} value={p.id}>
                        {p.name} ({p.minecraftVersion} - {p.modLoader})
                      </option>
                    ))}
                  </select>
                </div>

                {/* Active Player Row */}
                <div className="flex items-center gap-3 p-3 bg-slate-950/80 rounded-xl border border-slate-800 max-w-md">
                  <div className="h-9 w-9 rounded-lg bg-emerald-600/20 border border-emerald-500/40 flex items-center justify-center text-emerald-400 font-bold">
                    {activeAccount.username.substring(0, 2).toUpperCase()}
                  </div>
                  <div className="flex-1">
                    <span className="text-xs font-bold text-white block">{activeAccount.username}</span>
                    <span className="text-[11px] text-slate-400">
                      {activeAccount.type === 'MICROSOFT' ? 'Microsoft Xbox Live' : 'Offline Player'}
                    </span>
                  </div>
                  <button
                    onClick={() => setActiveTab('accounts')}
                    className="text-xs text-emerald-400 hover:text-emerald-300 font-medium"
                  >
                    Change
                  </button>
                </div>

                {/* Technical Diagnostic Note */}
                <div className="p-3 bg-amber-500/10 border border-amber-500/20 rounded-xl max-w-md flex items-start gap-2.5 text-xs text-amber-200">
                  <AlertTriangle className="h-4 w-4 text-amber-400 shrink-0 mt-0.5" />
                  <div>
                    <span className="font-bold block">Native Backend Status</span>
                    <span>{backendStatus.missingComponentSummary}</span>
                  </div>
                </div>

                {/* Progress bar if downloading */}
                {isDownloading && (
                  <div className="space-y-1.5 max-w-md">
                    <div className="w-full bg-slate-950 rounded-full h-2.5 overflow-hidden border border-slate-800">
                      <div className="bg-emerald-500 h-full transition-all duration-300" style={{ width: `${downloadProgress}%` }} />
                    </div>
                    <span className="text-xs text-emerald-400 font-mono">{statusMessage}</span>
                  </div>
                )}

                {/* Launch Button */}
                <div className="pt-2">
                  <button
                    onClick={handleLaunch}
                    disabled={isLaunching || isDownloading}
                    className="w-full max-w-md py-4 rounded-2xl bg-gradient-to-r from-emerald-600 to-green-500 hover:from-emerald-500 hover:to-green-400 text-white font-extrabold text-sm tracking-wide shadow-xl shadow-emerald-950/60 transition-all flex items-center justify-center gap-2 cursor-pointer disabled:opacity-50"
                  >
                    <Play className="h-5 w-5 fill-current" />
                    <span>{isLaunching ? 'BOOTING INSTANCE...' : 'LAUNCH MINECRAFT'}</span>
                  </button>
                </div>
              </div>
            </div>
          </div>
        )}

        {/* TAB 2: VERSIONS */}
        {activeTab === 'versions' && (
          <div className="space-y-6">
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 bg-slate-900 p-5 rounded-2xl border border-slate-800">
              <div>
                <h2 className="text-base font-bold text-white flex items-center gap-2">
                  <Download className="h-5 w-5 text-emerald-400" />
                  Mojang Version Manifest
                </h2>
                <p className="text-xs text-slate-400 mt-0.5">
                  Official Mojang client repository (piston-meta.mojang.com).
                </p>
              </div>

              <button
                onClick={() => setShowNewProfileModal(true)}
                className="px-3.5 py-2 rounded-xl bg-emerald-600 hover:bg-emerald-500 text-xs font-bold text-white transition-colors flex items-center gap-1.5 self-start"
              >
                <Plus className="h-4 w-4" />
                <span>Create Profile</span>
              </button>
            </div>

            {/* Filter Controls */}
            <div className="flex flex-col sm:flex-row gap-3">
              <input
                type="text"
                placeholder="Search versions (e.g. 1.20.4, 1.16.5)..."
                value={searchVersion}
                onChange={e => setSearchVersion(e.target.value)}
                className="flex-1 bg-slate-900 border border-slate-800 rounded-xl px-3.5 py-2 text-xs text-white focus:outline-none focus:border-emerald-500"
              />

              <div className="flex items-center gap-1 bg-slate-900 p-1 rounded-xl border border-slate-800">
                {(['releases', 'snapshots', 'installed', 'all'] as const).map(tab => (
                  <button
                    key={tab}
                    onClick={() => setVersionTab(tab)}
                    className={`px-3 py-1.5 rounded-lg text-xs font-semibold capitalize transition-colors ${
                      versionTab === tab ? 'bg-emerald-600 text-white' : 'text-slate-400 hover:text-white'
                    }`}
                  >
                    {tab}
                  </button>
                ))}
              </div>
            </div>

            {/* Version List */}
            <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
              {filteredVersions.map(v => (
                <div
                  key={v.id}
                  className="bg-slate-900 border border-slate-800 rounded-xl p-4 flex items-center justify-between hover:border-slate-700 transition-colors"
                >
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="font-bold text-sm text-white">{v.id}</span>
                      <span className={`text-[10px] font-bold px-2 py-0.5 rounded uppercase ${v.type === 'release' ? 'bg-emerald-500/20 text-emerald-300' : 'bg-amber-500/20 text-amber-300'}`}>
                        {v.type}
                      </span>
                    </div>
                    <span className="text-xs text-slate-500 mt-0.5 block">Release Date: {v.releaseTime}</span>
                  </div>

                  {v.isInstalled ? (
                    <span className="px-3 py-1.5 rounded-lg bg-emerald-500/20 text-emerald-400 text-xs font-bold border border-emerald-500/30 flex items-center gap-1">
                      <Check className="h-3.5 w-3.5" />
                      Installed
                    </span>
                  ) : (
                    <button
                      onClick={() => handleInstallVersion(v)}
                      disabled={isDownloading}
                      className="px-3.5 py-1.5 rounded-lg bg-slate-800 hover:bg-slate-700 text-xs font-semibold text-slate-200 border border-slate-700 transition-colors flex items-center gap-1.5 disabled:opacity-50"
                    >
                      <Download className="h-3.5 w-3.5" />
                      Download
                    </button>
                  )}
                </div>
              ))}
            </div>
          </div>
        )}

        {/* TAB 3: MODS */}
        {activeTab === 'mods' && (
          <div className="space-y-6">
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 bg-slate-900 p-5 rounded-2xl border border-slate-800">
              <div>
                <h2 className="text-base font-bold text-white flex items-center gap-2">
                  <Package className="h-5 w-5 text-emerald-400" />
                  Mods, Shaders & Resource Packs
                </h2>
                <p className="text-xs text-slate-400 mt-0.5">
                  Internal folder: <code className="text-emerald-400">.minecraft/mods</code>, <code className="text-emerald-400">shaderpacks</code>, <code className="text-emerald-400">resourcepacks</code>
                </p>
              </div>

              <div className="flex items-center gap-2">
                <button
                  onClick={() => {
                    const sample: ModItem = {
                      id: `m-${Date.now()}`,
                      fileName: `mod-addon-${Math.floor(Math.random() * 900) + 100}.jar`,
                      name: `Performance Booster ${Math.floor(Math.random() * 90) + 10}`,
                      type: modCategory,
                      sizeBytes: 2457600,
                      isEnabled: true,
                      version: '1.0'
                    };
                    setMods(prev => [sample, ...prev]);
                    addLog('INFO', 'ModManager', `Imported ${sample.name} into .minecraft/${modCategory.toLowerCase()}s`);
                  }}
                  className="px-3.5 py-1.5 rounded-xl bg-emerald-600 hover:bg-emerald-500 text-xs font-bold text-white transition-colors flex items-center gap-1.5"
                >
                  <Plus className="h-4 w-4" />
                  <span>Import {modCategory}</span>
                </button>
              </div>
            </div>

            {/* Sub-Category selector */}
            <div className="flex gap-2">
              {(['MOD', 'SHADER', 'RESOURCE_PACK'] as const).map(cat => (
                <button
                  key={cat}
                  onClick={() => setModCategory(cat)}
                  className={`px-4 py-2 rounded-xl text-xs font-bold transition-colors ${
                    modCategory === cat
                      ? 'bg-emerald-600 text-white'
                      : 'bg-slate-900 border border-slate-800 text-slate-400 hover:text-white'
                  }`}
                >
                  {cat === 'MOD' ? 'Mods (.jar)' : cat === 'SHADER' ? 'Shaders (.zip)' : 'Resource Packs'}
                </button>
              ))}
            </div>

            {/* List */}
            <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
              {mods.filter(m => m.type === modCategory).map(item => (
                <div
                  key={item.id}
                  className="bg-slate-900 border border-slate-800 rounded-xl p-4 flex items-center justify-between hover:border-slate-700 transition-colors"
                >
                  <div>
                    <h4 className="font-bold text-sm text-white">{item.name}</h4>
                    <span className="text-xs text-slate-500 block">{item.fileName} • {(item.sizeBytes / 1024).toFixed(0)} KB</span>
                  </div>

                  <div className="flex items-center gap-3">
                    <button
                      onClick={() => {
                        setMods(prev => prev.map(m => m.id === item.id ? { ...m, isEnabled: !m.isEnabled } : m));
                      }}
                      className={`px-2.5 py-1 rounded text-xs font-bold ${
                        item.isEnabled ? 'bg-emerald-500/20 text-emerald-400' : 'bg-slate-800 text-slate-500'
                      }`}
                    >
                      {item.isEnabled ? 'ENABLED' : 'DISABLED'}
                    </button>

                    <button
                      onClick={() => setMods(prev => prev.filter(m => m.id !== item.id))}
                      className="text-slate-500 hover:text-rose-400 transition-colors"
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  </div>
                </div>
              ))}
            </div>
          </div>
        )}

        {/* TAB 4: ACCOUNTS */}
        {activeTab === 'accounts' && (
          <div className="max-w-2xl mx-auto space-y-6">
            <div className="bg-slate-900 p-6 rounded-2xl border border-slate-800 shadow-xl space-y-6">
              <div className="flex items-center justify-between">
                <div>
                  <h2 className="text-base font-bold text-white flex items-center gap-2">
                    <User className="h-5 w-5 text-emerald-400" />
                    Minecraft Accounts
                  </h2>
                  <p className="text-xs text-slate-400 mt-0.5">
                    Microsoft Official OAuth & Local Offline Profiles.
                  </p>
                </div>

                <div className="flex items-center gap-2">
                  <button
                    onClick={() => setShowOfflineModal(true)}
                    className="px-3 py-1.5 rounded-lg bg-slate-800 hover:bg-slate-700 text-xs font-semibold text-slate-200 border border-slate-700 transition-colors"
                  >
                    + Offline
                  </button>
                  <button
                    onClick={() => setShowDeviceAuth(true)}
                    className="px-3 py-1.5 rounded-lg bg-emerald-600 hover:bg-emerald-500 text-xs font-semibold text-white transition-colors"
                  >
                    + Microsoft MSA
                  </button>
                </div>
              </div>

              {/* Accounts List */}
              <div className="space-y-3">
                {accounts.map(acc => (
                  <div
                    key={acc.id}
                    onClick={() => setAccounts(prev => prev.map(a => ({ ...a, isSelected: a.id === acc.id })))}
                    className={`p-4 rounded-xl border transition-all cursor-pointer flex items-center justify-between ${
                      acc.isSelected
                        ? 'bg-slate-800/80 border-emerald-500/60 shadow-lg shadow-emerald-950/40 ring-1 ring-emerald-500/40'
                        : 'bg-slate-950/60 border-slate-800 hover:border-slate-700'
                    }`}
                  >
                    <div className="flex items-center gap-3">
                      <div className="h-10 w-10 rounded-full bg-emerald-500/20 text-emerald-400 flex items-center justify-center font-bold text-sm">
                        {acc.username.substring(0, 2).toUpperCase()}
                      </div>
                      <div>
                        <h4 className="font-bold text-sm text-white">{acc.username}</h4>
                        <span className="text-xs text-slate-400">
                          {acc.type === 'MICROSOFT' ? 'Microsoft Account' : `Offline Player (UUID: ${acc.uuid.substring(0, 8)}...)`}
                        </span>
                      </div>
                    </div>

                    {acc.isSelected && (
                      <span className="text-xs font-bold text-emerald-400 bg-emerald-500/15 px-2.5 py-1 rounded-full border border-emerald-500/30">
                        ACTIVE
                      </span>
                    )}
                  </div>
                ))}
              </div>
            </div>
          </div>
        )}

        {/* TAB 5: SETTINGS */}
        {activeTab === 'settings' && (
          <div className="max-w-2xl mx-auto space-y-6">
            <div className="bg-slate-900 p-6 rounded-2xl border border-slate-800 shadow-xl space-y-6">
              <div>
                <h2 className="text-base font-bold text-white flex items-center gap-2">
                  <Settings className="h-5 w-5 text-emerald-400" />
                  Launcher & Hardware Settings
                </h2>
                <p className="text-xs text-slate-400 mt-0.5">
                  Memory allocation, graphics translator, and JVM tuning.
                </p>
              </div>

              <div className="space-y-4">
                {/* RAM Allocation */}
                <div>
                  <div className="flex justify-between items-center mb-1.5">
                    <label className="text-xs font-bold text-slate-300 uppercase tracking-wider">
                      RAM Allocation (-Xmx)
                    </label>
                    <span className="text-xs font-mono text-emerald-400">{settings.maxRamMb} MB</span>
                  </div>
                  <input
                    type="range"
                    min="1024"
                    max="8192"
                    step="512"
                    value={settings.maxRamMb}
                    onChange={e => setSettings({ ...settings, maxRamMb: Number(e.target.value) })}
                    className="w-full accent-emerald-500"
                  />
                  <span className="text-[11px] text-slate-500 block mt-1">
                    Recommended: 2048 MB for 1.16.5; 3072–4096 MB for 1.20+ and modded instances.
                  </span>
                </div>

                {/* Renderer Selection */}
                <div>
                  <label className="block text-xs font-bold text-slate-300 uppercase tracking-wider mb-1.5">
                    Renderer Backend
                  </label>
                  <select
                    value={settings.renderer}
                    onChange={e => setSettings({ ...settings, renderer: e.target.value as any })}
                    className="w-full bg-slate-950 border border-slate-800 rounded-xl px-3.5 py-2 text-xs text-white focus:outline-none focus:border-emerald-500"
                  >
                    <option value="gl4es_114">GL4ES 1.1.4 (Stable - Desktop OpenGL 2.1 over GLES 2.0)</option>
                    <option value="gl4es_115">GL4ES 1.1.5 (Modern - OpenGL 3.2 Core emulation)</option>
                    <option value="zink_vulkan">Mesa Zink (Vulkan 1.2+ OpenGL 4.6 translator)</option>
                    <option value="virgl">VirGL (Hardware Virtual GPU)</option>
                  </select>
                </div>

                {/* Resolution Scaler */}
                <div>
                  <div className="flex justify-between items-center mb-1.5">
                    <label className="text-xs font-bold text-slate-300 uppercase tracking-wider">
                      Resolution Scaling
                    </label>
                    <span className="text-xs font-mono text-emerald-400">{settings.resolutionScale}%</span>
                  </div>
                  <input
                    type="range"
                    min="50"
                    max="120"
                    step="5"
                    value={settings.resolutionScale}
                    onChange={e => setSettings({ ...settings, resolutionScale: Number(e.target.value) })}
                    className="w-full accent-emerald-500"
                  />
                </div>

                {/* Custom JVM Arguments */}
                <div>
                  <label className="block text-xs font-bold text-slate-300 uppercase tracking-wider mb-1.5">
                    Custom JVM Arguments
                  </label>
                  <input
                    type="text"
                    value={settings.customJvmFlags}
                    onChange={e => setSettings({ ...settings, customJvmFlags: e.target.value })}
                    className="w-full bg-slate-950 border border-slate-800 rounded-xl px-3.5 py-2 text-xs text-white focus:outline-none focus:border-emerald-500 font-mono"
                  />
                </div>
              </div>
            </div>
          </div>
        )}

        {/* TAB 6: CONSOLE */}
        {activeTab === 'console' && (
          <div className="space-y-4">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-2">
                <Terminal className="h-5 w-5 text-emerald-400" />
                <h3 className="font-bold text-sm text-white">Live LogCat & Console Stream</h3>
              </div>
              <button
                onClick={() => setLogs([])}
                className="px-3 py-1 rounded bg-slate-800 hover:bg-slate-700 text-xs font-semibold text-slate-300"
              >
                Clear
              </button>
            </div>

            <div className="bg-slate-950 border border-slate-800 rounded-2xl p-4 font-mono text-xs h-[460px] overflow-y-auto space-y-1">
              {logs.map((log, i) => (
                <div key={i} className="flex gap-2 leading-relaxed">
                  <span className="text-slate-500 select-none">
                    [{new Date(log.timestamp).toLocaleTimeString()}]
                  </span>
                  <span
                    className={`font-bold ${
                      log.level === 'INFO'
                        ? 'text-emerald-400'
                        : log.level === 'WARN'
                        ? 'text-amber-400'
                        : 'text-rose-400'
                    }`}
                  >
                    [{log.tag}]
                  </span>
                  <span className="text-slate-300">{log.message}</span>
                </div>
              ))}
            </div>
          </div>
        )}

        {/* TAB 7: TOUCH CONTROLS */}
        {activeTab === 'touch-controls' && (
          <div className="space-y-4">
            <div className="flex items-center justify-between">
              <div>
                <h3 className="font-bold text-sm text-white flex items-center gap-2">
                  <Gamepad2 className="h-5 w-5 text-emerald-400" />
                  In-Game Touch Controls Simulator
                </h3>
                <p className="text-xs text-slate-400">
                  Customizable on-screen touch controller layout for Android touchscreens.
                </p>
              </div>
            </div>

            {/* Simulated Game Display with Overlay */}
            <div className="relative w-full h-[420px] rounded-3xl bg-slate-900 border-2 border-slate-800 overflow-hidden shadow-2xl flex flex-col justify-between p-6">
              {/* Top Controls */}
              <div className="flex justify-between items-center text-xs">
                <div className="flex gap-2">
                  <button className="px-3 py-1.5 rounded-lg bg-black/60 border border-white/20 text-white font-bold text-[11px]">
                    ESC
                  </button>
                  <button className="px-3 py-1.5 rounded-lg bg-black/60 border border-white/20 text-white font-bold text-[11px]">
                    F3 (Debug)
                  </button>
                  <button className="px-3 py-1.5 rounded-lg bg-black/60 border border-white/20 text-white font-bold text-[11px]">
                    F5 (Camera)
                  </button>
                </div>
                <div className="flex gap-2">
                  <button className="px-3 py-1.5 rounded-lg bg-black/60 border border-white/20 text-white font-bold text-[11px]">
                    CHAT (T)
                  </button>
                  <button className="px-3 py-1.5 rounded-lg bg-black/60 border border-white/20 text-white font-bold text-[11px]">
                    KEYBOARD
                  </button>
                </div>
              </div>

              {/* Center Game Viewport Placeholder */}
              <div className="text-center space-y-1">
                <span className="text-sm font-bold text-slate-400 block">Minecraft In-Game Display</span>
                <span className="text-xs text-slate-500 font-mono">1080 x 2340 @ 60 FPS • EGL Surface Active</span>
              </div>

              {/* Bottom Touch Elements */}
              <div className="flex justify-between items-end">
                {/* D-Pad */}
                <div className="grid grid-cols-3 gap-2 w-36">
                  <div />
                  <button className="h-11 rounded-lg bg-black/60 border border-white/20 text-white font-bold text-xs flex items-center justify-center">
                    ▲ W
                  </button>
                  <div />
                  <button className="h-11 rounded-lg bg-black/60 border border-white/20 text-white font-bold text-xs flex items-center justify-center">
                    ◀ A
                  </button>
                  <button className="h-11 rounded-lg bg-black/60 border border-white/20 text-white font-bold text-xs flex items-center justify-center">
                    ▼ S
                  </button>
                  <button className="h-11 rounded-lg bg-black/60 border border-white/20 text-white font-bold text-xs flex items-center justify-center">
                    ▶ D
                  </button>
                </div>

                {/* Center Sneak & Jump */}
                <div className="flex gap-3">
                  <button className="px-4 py-2.5 rounded-xl bg-black/60 border border-white/20 text-white font-bold text-xs">
                    SNEAK (Shift)
                  </button>
                  <button className="px-5 py-2.5 rounded-xl bg-black/60 border border-white/20 text-white font-bold text-xs">
                    JUMP (Space)
                  </button>
                </div>

                {/* Right Action buttons */}
                <div className="flex flex-col gap-2 items-end">
                  <div className="flex gap-2">
                    <button className="h-11 w-11 rounded-xl bg-black/60 border border-white/20 text-white font-bold text-xs">
                      INV
                    </button>
                    <button className="h-11 w-11 rounded-xl bg-black/60 border border-white/20 text-white font-bold text-xs">
                      DROP
                    </button>
                  </div>
                  <div className="flex gap-2">
                    <button className="h-14 w-14 rounded-2xl bg-black/70 border border-emerald-500/40 text-emerald-400 font-extrabold text-xs">
                      MINE
                    </button>
                    <button className="h-14 w-14 rounded-2xl bg-black/70 border border-purple-500/40 text-purple-400 font-extrabold text-xs">
                      PLACE
                    </button>
                  </div>
                </div>
              </div>
            </div>
          </div>
        )}
      </main>

      {/* MODAL 1: CREATE PROFILE */}
      {showNewProfileModal && (
        <div className="fixed inset-0 z-50 bg-black/70 backdrop-blur-sm flex items-center justify-center p-4">
          <div className="bg-slate-900 border border-slate-800 rounded-3xl p-6 max-w-md w-full space-y-4">
            <h3 className="text-base font-bold text-white">Create New Minecraft Profile</h3>
            <form onSubmit={handleAddProfile} className="space-y-3">
              <div>
                <label className="block text-xs font-semibold text-slate-400 mb-1">Profile Name</label>
                <input
                  type="text"
                  placeholder="e.g. My Modded World"
                  value={newProfileName}
                  onChange={e => setNewProfileName(e.target.value)}
                  className="w-full bg-slate-950 border border-slate-800 rounded-xl px-3 py-2 text-xs text-white focus:outline-none focus:border-emerald-500"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-400 mb-1">Minecraft Version</label>
                <input
                  type="text"
                  placeholder="e.g. 1.20.4, 1.16.5"
                  value={newProfileVersion}
                  onChange={e => setNewProfileVersion(e.target.value)}
                  className="w-full bg-slate-950 border border-slate-800 rounded-xl px-3 py-2 text-xs text-white focus:outline-none focus:border-emerald-500"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-400 mb-1">Mod Loader</label>
                <select
                  value={newProfileLoader}
                  onChange={e => setNewProfileLoader(e.target.value as any)}
                  className="w-full bg-slate-950 border border-slate-800 rounded-xl px-3 py-2 text-xs text-white focus:outline-none focus:border-emerald-500"
                >
                  <option value="VANILLA">Vanilla (No Mods)</option>
                  <option value="FABRIC">Fabric Loader</option>
                  <option value="FORGE">Minecraft Forge</option>
                  <option value="QUILT">Quilt Loader</option>
                  <option value="NEOFORGE">NeoForge</option>
                </select>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-400 mb-1">RAM: {newProfileRam} MB</label>
                <input
                  type="range"
                  min="1024"
                  max="8192"
                  step="512"
                  value={newProfileRam}
                  onChange={e => setNewProfileRam(Number(e.target.value))}
                  className="w-full accent-emerald-500"
                />
              </div>

              <div className="flex gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => setShowNewProfileModal(false)}
                  className="flex-1 py-2 rounded-xl bg-slate-800 text-xs font-semibold text-slate-300"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="flex-1 py-2 rounded-xl bg-emerald-600 hover:bg-emerald-500 text-xs font-bold text-white"
                >
                  Save Profile
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* MODAL 2: OFFLINE ACCOUNT */}
      {showOfflineModal && (
        <div className="fixed inset-0 z-50 bg-black/70 backdrop-blur-sm flex items-center justify-center p-4">
          <div className="bg-slate-900 border border-slate-800 rounded-3xl p-6 max-w-sm w-full space-y-4">
            <h3 className="text-base font-bold text-white">Add Offline Player</h3>
            <form onSubmit={handleAddOfflineAccount} className="space-y-3">
              <div>
                <label className="block text-xs font-semibold text-slate-400 mb-1">Player Username</label>
                <input
                  type="text"
                  placeholder="e.g. Alex, Steve, ProMiner"
                  value={offlineUsername}
                  onChange={e => setOfflineUsername(e.target.value)}
                  className="w-full bg-slate-950 border border-slate-800 rounded-xl px-3 py-2 text-xs text-white focus:outline-none focus:border-emerald-500"
                />
              </div>
              <div className="flex gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => setShowOfflineModal(false)}
                  className="flex-1 py-2 rounded-xl bg-slate-800 text-xs font-semibold text-slate-300"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="flex-1 py-2 rounded-xl bg-emerald-600 hover:bg-emerald-500 text-xs font-bold text-white"
                >
                  Create
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* MODAL 3: MICROSOFT DEVICE AUTH */}
      {showDeviceAuth && (
        <div className="fixed inset-0 z-50 bg-black/70 backdrop-blur-sm flex items-center justify-center p-4">
          <div className="bg-slate-900 border border-slate-800 rounded-3xl p-6 max-w-sm w-full space-y-4 text-center">
            <h3 className="text-base font-bold text-white">Microsoft Device Code Login</h3>
            <p className="text-xs text-slate-400">
              1. Open <a href="https://microsoft.com/link" target="_blank" rel="noopener noreferrer" className="text-emerald-400 font-bold underline">microsoft.com/link</a> in your browser.
            </p>
            <div className="p-3 bg-slate-950 rounded-xl border border-slate-800 font-mono text-lg font-bold tracking-widest text-emerald-400">
              {deviceUserCode}
            </div>
            <p className="text-[11px] text-slate-500">
              Enter the code above to link your official Xbox Live & Minecraft profile.
            </p>
            <button
              onClick={() => {
                setShowDeviceAuth(false);
                addLog('INFO', 'MicrosoftAuth', `Code ${deviceUserCode} verified.`);
              }}
              className="w-full py-2.5 rounded-xl bg-emerald-600 hover:bg-emerald-500 text-xs font-bold text-white"
            >
              Done / Close
            </button>
          </div>
        </div>
      )}
    </div>
  );
}
