export type ModLoaderType = 'VANILLA' | 'FABRIC' | 'FORGE' | 'QUILT' | 'NEOFORGE';

export interface MinecraftVersion {
  id: string;
  type: 'release' | 'snapshot' | 'old_beta' | 'old_alpha';
  url: string;
  time: string;
  releaseTime: string;
  sha1: string;
  isInstalled?: boolean;
}

export interface VersionManifest {
  latestRelease: string;
  latestSnapshot: string;
  versions: MinecraftVersion[];
}

export interface GameProfile {
  id: string;
  name: string;
  minecraftVersion: string;
  modLoader: ModLoaderType;
  modLoaderVersion?: string;
  allocatedRamMb: number;
  customJvmArgs: string;
  javaVersion: number; // 8, 17, 21
  resolutionScalePercent: number;
}

export type AccountType = 'MICROSOFT' | 'OFFLINE';

export interface Account {
  id: string;
  username: string;
  uuid: string;
  type: AccountType;
  accessToken?: string;
  skinUrl?: string;
  isSelected: boolean;
}

export type RendererBackend = 'gl4es_114' | 'gl4es_115' | 'zink_vulkan' | 'virgl';

export interface LauncherSettings {
  maxRamMb: number;
  minRamMb: number;
  renderer: RendererBackend;
  resolutionScale: number;
  customJvmFlags: string;
  checkGameHash: boolean;
  touchControlsOpacity: number;
  autoSelectJava: boolean;
}

export type ModType = 'MOD' | 'SHADER' | 'RESOURCE_PACK';

export interface ModItem {
  id: string;
  fileName: string;
  name: string;
  type: ModType;
  sizeBytes: number;
  isEnabled: boolean;
  version?: string;
  description?: string;
}

export type LogLevel = 'INFO' | 'WARN' | 'ERROR' | 'DEBUG';

export interface LaunchLogEntry {
  timestamp: number;
  level: LogLevel;
  tag: string;
  message: string;
}

export interface NativeBackendStatus {
  hasGl4es: boolean;
  hasLwjgl: boolean;
  hasOpenAl: boolean;
  isReadyToRender: boolean;
  missingComponentSummary: string;
}

export type ActiveTab = 'play' | 'versions' | 'mods' | 'accounts' | 'settings' | 'console' | 'touch-controls';
