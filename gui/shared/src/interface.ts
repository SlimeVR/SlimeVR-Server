import {
  OpenDialogOptions,
  OpenDialogReturnValue,
  SaveDialogOptions,
  SaveDialogReturnValue,
} from 'electron';
import { ErrorReportingConsent, LogLevel, LogSource } from 'solarxr-protocol';

export interface GuiLogEvent {
  source: LogSource;
  timeMs: number;
  level: LogLevel;
  logger: string;
  message: string;
  stackTrace: string | null;
}

export interface GuiLogFile {
  source: LogSource;
  name: string;
  size: number;
  modifiedMs: number;
  current: boolean;
}

export type OSStats = {
  type: 'linux' | 'windows' | 'macos' | 'unknown';
};

export interface CrossStorage {
  set(key: string, value: unknown): Promise<void>;
  get<T>(key: string): Promise<T | undefined>;
  delete(key: string): Promise<boolean>;
  save(): Promise<boolean>;
}

export type GHGet = { type: 'fw-releases' } | { type: 'asset'; url: string };
export type GHReturn = {
  asset: [number, string][] | null;
  ['fw-releases']:
    | {
        assets: { browser_download_url: string; name: string; digest: string }[];
        prerelease: boolean;
        tag_name: string;
        body: string;
      }[]
    | null;
};

export type DiscordPresence =
  | { enable: false }
  | { enable: true; activity: string; iconText: string | undefined };

/** Which crash screen the user sent a report from */
export type CrashReportKind = 'timeout' | 'connection_lost';

export interface ErrorReportingState {
  consent: ErrorReportingConsent;
  userId: string;
  sessionId: string;
}

export interface IElectronAPI {
  openUrl: (url: string) => Promise<void>;
  osStats: () => Promise<OSStats>;
  close: () => void;
  minimize: () => void;
  toggleMaximize: () => void;
  hide: () => void;
  showDecorations: (decorations: boolean) => void;
  log: (type: 'info' | 'error' | 'warn', ...args: unknown[]) => void;
  openDialog: (options: OpenDialogOptions) => Promise<OpenDialogReturnValue>;
  saveDialog: (options: SaveDialogOptions) => Promise<SaveDialogReturnValue>;
  i18nOverride: () => Promise<string | false>;
  setTranslations: (translations: Record<string, string>) => void;
  getStorage: (type: 'settings' | 'cache') => Promise<CrossStorage>;
  getInstallDir: () => Promise<string>;
  openFile: (path: string) => void;
  openLogsFolder: () => Promise<void>;
  openConfigFolder: () => Promise<void>;
  ghGet: <T extends GHGet>(options: T) => Promise<GHReturn[T['type']]>;
  setPresence: (options: DiscordPresence) => void;
  isSteam: () => Promise<boolean>;
  setKeybindRecording: (recording: boolean) => void;
  setErrorReporting: (state: ErrorReportingState) => void;
  sendCrashReport: (kind: CrashReportKind) => Promise<boolean>;
  onGuiLogEvents: (cb: (events: GuiLogEvent[], backlog: boolean) => void) => () => void;
  guiLogFiles: () => Promise<GuiLogFile[]>;
  readGuiLogFile: (name: string) => Promise<Uint8Array | null>;
  onCrowdinPopupClosed: (cb: () => void) => () => void;
}

declare global {
  interface Window {
    electronAPI: IElectronAPI;
  }
}
