import { ComponentProps, ReactNode, useContext, useState } from 'react';
import { NavLink, useMatch } from 'react-router-dom';
import {
  RpcMessage,
  ServerInfosRequestT,
  ServerInfosResponseT,
  TrackerStatus,
  SkeletonProportionsResponseT,
  TrackingChecklistStepId,
  SkeletonSettingsResponseT,
} from 'solarxr-protocol';
import { useWebsocketAPI } from '@/hooks/websocket-api';
import { CloseIcon } from './commons/icon/CloseIcon';
import { MaximiseIcon } from './commons/icon/MaximiseIcon';
import { MinimiseIcon } from './commons/icon/MinimiseIcon';
import { SlimeVRIcon } from './commons/icon/SimevrIcon';
import { ProgressBar } from './commons/ProgressBar';
import { Tooltip } from './commons/Tooltip';
import { Typography } from './commons/Typography';
import { DownloadIcon } from './commons/icon/DownloadIcon';
import { DOCS_SITE, GH_REPO, VersionContext } from '@/App';
import classNames from 'classnames';
import { QuestionIcon } from './commons/icon/QuestionIcon';
import { IconButton } from './commons/IconButton';
import { useBreakpoint } from '@/hooks/breakpoint';
import { GearIcon } from './commons/icon/GearIcon';
import { SearchIcon } from './commons/icon/SearchIcon';
import { useQuickSearch } from './settings/QuickSearch';
import { TrackersStillOnModal } from './TrackersStillOnModal';
import { useConfig } from '@/hooks/config';
import { TrayOrExitModal } from './TrayOrExitModal';
import { useAtomValue } from 'jotai';
import { connectedIMUTrackersAtom } from '@/store/app-store';
import { useElectron } from '@/hooks/electron';
import { openUrl } from '@/hooks/crossplatform';
import { ProfileQuickSwitch } from './ProfileQuickSwitch';
import { Clickable } from './commons/Clickable';
import { useVRCConfig } from '@/hooks/vrc-config';
import { EYE_HEIGHT_TO_HEIGHT_RATIO } from '@/hooks/height';
import { useLocaleConfig } from '@/i18n/config';
import { useTrackingChecklist } from '@/hooks/tracking-checklist';
import {
  useStayAlignedSettings,
  useStayAlignedStatus,
} from '@/hooks/stay-aligned';
import { useResetsSettings } from '@/hooks/resets-settings';

// Title bar buttons share one round hit target.
const TITLE_BAR_BUTTON_CLASS =
  'flex items-center justify-center hover:bg-background-60 rounded-full w-7 h-7 cursor-pointer';

function TitleBarButton({
  className,
  ...props
}: ComponentProps<typeof IconButton>) {
  return (
    <IconButton
      {...props}
      className={classNames(TITLE_BAR_BUTTON_CLASS, className)}
    />
  );
}

export function VersionTag() {
  const url = `https://github.com/${GH_REPO}/releases`;

  return (
    <Tooltip
      preferedDirection="bottom"
      content={<span className="text-xs">{__COMMIT_HASH__}</span>}
    >
      <a
        href={url}
        className={classNames(
          'flex justify-around flex-col text-standard-bold',
          'text-status-success bg-status-success bg-opacity-20 rounded-lg',
          'px-3 select-text cursor-pointer shrink-0 whitespace-nowrap'
        )}
        onClick={(e) => {
          e.preventDefault();
          openUrl(url);
        }}
      >
        {(__VERSION_TAG__ || __COMMIT_HASH__) + (__GIT_CLEAN__ ? '' : '-dirty')}
      </a>
    </Tooltip>
  );
}

export function TopBar({
  progress,
  actions,
  profiles = true,
}: {
  children?: ReactNode;
  progress?: number;
  actions?: ReactNode;
  profiles?: boolean;
}) {
  const electron = useElectron();
  const quickSearch = useQuickSearch();
  const { isMobile } = useBreakpoint('mobile');
  const { useRPCPacket, sendRPCPacket, useConnectedEffect } = useWebsocketAPI();
  const connectedIMUTrackers = useAtomValue(connectedIMUTrackersAtom);
  const { config, setConfig, saveConfig } = useConfig();
  const version = useContext(VersionContext);
  const [localIp, setLocalIp] = useState<string | null>(null);
  const [showConnectedTrackersWarning, setConnectedTrackerWarning] =
    useState(false);
  const [showTrayOrExitModal, setShowTrayOrExitModal] = useState(false);
  const doesMatchSettings = useMatch({
    path: '/settings/*',
  });
  const { state } = useVRCConfig();
  const [displayHeight, setDisplayHeight] = useState('');
  const [serverSettings, setServerSettings] =
    useState<SkeletonSettingsResponseT | null>();
  const { currentLocales } = useLocaleConfig();
  const { steps } = useTrackingChecklist();
  const settings = useStayAlignedSettings();
  const status = useStayAlignedStatus();
  const { resetsSettings: resetSettings } = useResetsSettings();

  const meterFormat = Intl.NumberFormat(currentLocales, {
    style: 'unit',
    unit: 'meter',
    maximumFractionDigits: 2,
  });

  const degreeFormat = Intl.NumberFormat(currentLocales, {
    style: 'unit',
    unit: 'degree',
    unitDisplay: 'narrow',
    minimumFractionDigits: 1,
    maximumFractionDigits: 1,
  });

  useRPCPacket(
    RpcMessage.SkeletonProportionsResponse,
    (settings: SkeletonProportionsResponseT) => {
      const displayHeight =
        settings.skeletonHeight / EYE_HEIGHT_TO_HEIGHT_RATIO; //convert hmdHeight to real height
      const roundedHeight = Math.round(displayHeight * 10000) / 10000; // round to 4 digits
      const formattedHeight = meterFormat.format(roundedHeight); //format in meters
      setDisplayHeight(formattedHeight);
    }
  );

  useRPCPacket(
    RpcMessage.SkeletonSettingsResponse,
    (settings: SkeletonSettingsResponseT) => {
      setServerSettings(settings);
    }
  );

  const copyInfo = () => {
    if (!state || !state.isSupported || !serverSettings || !status) {
      //"state" is VRC settings and "settings" as well as "status" is stay Aligned settings
      return;
    }

    navigator.clipboard.writeText(`
      ### SlimeVR setup information
      Calibration-
      Lock: ${state.state.spineMode}
      AM: ${state.state.avatarMeasurementType}
      VRCH: ${state.state.userHeight}
      SVRH: ${displayHeight}*

      Tracking-
      HMD:  //whether HMD is connected
      Smooth: ${serverSettings.ratios?.smoothingStrength} //smoothing setting
      Predict: ${serverSettings.ratios?.predictionStrength} //prediction setting
      SkateC: ${serverSettings.toggles?.skatingCorrection} //skating correction
      FloorC: ${serverSettings.toggles?.floorClip} //floor clip
      FloorP: ${serverSettings.toggles?.footPlant} //foot plant(?)
      Limits: ${serverSettings.toggles?.enforceConstraints} //skeletal limits
      Mounting: ${resetSettings?.mountingMethod}, ${resetSettings?.armsMountingResetMode} //pose is which type, T pose is bottom one
      StayAligned: ${settings.settings?.enabled}, ${degreeFormat.format(status.largestCorrection?.degrees ?? 0)} //state and largest correction
      Versions: ${(__VERSION_TAG__ || __COMMIT_HASH__) + (__GIT_CLEAN__ ? '' : '-dirty')} //add driver version too

      Network-
      IP1: ${localIp}
      firewall: ${
        steps
          .map((step) => step.id)
          .includes(TrackingChecklistStepId.NETWORK_PROFILE_PUBLIC)
          ? 'private'
          : 'public'
      }
    `);
  };

  const closeApp = async () => {
    if (!electron.isElectron) throw 'no electron';

    await saveConfig();
    electron.api.close();
  };

  const tryCloseApp = async (dontTray = false) => {
    if (!electron.isElectron) throw 'no electron';

    if (config?.useTray === null) {
      setShowTrayOrExitModal(true);
      return;
    }

    if (config?.useTray && !dontTray) {
      electron.api.hide();
    } else if (
      config?.connectedTrackersWarning &&
      connectedIMUTrackers.filter(
        (t) =>
          t.tracker.status !== TrackerStatus.TIMED_OUT &&
          t.tracker.status !== TrackerStatus.SLEEPING
      ).length > 0
    ) {
      setConnectedTrackerWarning(true);
    } else {
      await closeApp();
    }
  };

  useConnectedEffect(() => {
    sendRPCPacket(RpcMessage.ServerInfosRequest, new ServerInfosRequestT());
  }, []);

  useRPCPacket(
    RpcMessage.ServerInfosResponse,
    ({ localIp }: ServerInfosResponseT) => {
      if (localIp) setLocalIp(localIp.toString());
    }
  );

  return (
    <>
      <div className="flex gap-0 flex-col">
        <div className="h-[3px]" />
        <div className="flex gap-2 h-[38px] z-49">
          <div className="flex px-2 py-2 justify-around z-49">
            <div className="flex gap-2">
              {!isMobile && (
                <NavLink
                  to="/"
                  className="flex justify-around flex-col select-all text-status-special"
                  // Leaving the setup from here skips it
                  onClick={() => {
                    if (config && !config.doneOnboarding)
                      setConfig({ doneOnboarding: true });
                  }}
                >
                  <SlimeVRIcon />
                </NavLink>
              )}
              {!isMobile && (
                <div
                  className={classNames('flex justify-around flex-col')}
                  data-electron-drag-region
                >
                  <Typography>SlimeVR</Typography>
                </div>
              )}
              {(!doesMatchSettings || !isMobile) && <VersionTag />}
              {doesMatchSettings && (
                <>
                  <div
                    className={classNames(
                      'flex justify-around flex-col text-standard-bold text-status-special',
                      'bg-status-special bg-opacity-20 rounded-lg px-3 select-text'
                    )}
                  >
                    {localIp || 'unknown local ip'}
                  </div>
                  <Clickable
                    className={classNames(
                      'flex justify-around flex-col text-standard-bold text-status-special',
                      'bg-status-special bg-opacity-20 rounded-lg px-3 select-text'
                    )}
                    onClick={copyInfo}
                  >
                    Copy Support Info
                  </Clickable>
                </>
              )}

              {version && electron.isElectron && (
                <TitleBarButton
                  labelId="titlebar-update"
                  onClick={() => {
                    const url =
                      electron.data().os.type === 'windows'
                        ? 'https://slimevr.dev/download'
                        : `https://github.com/${GH_REPO}/releases/latest`;
                    openUrl(url);
                  }}
                >
                  <DownloadIcon />
                </TitleBarButton>
              )}
            </div>
          </div>
          <div
            className="flex flex-grow items-center h-full justify-center z-50"
            data-electron-drag-region
          >
            {!isMobile && (
              <>
                <div
                  className="flex max-w-xl h-full items-center w-full"
                  data-electron-drag-region
                >
                  {progress !== undefined && (
                    <ProgressBar progress={progress} height={3} parts={3} />
                  )}
                </div>
              </>
            )}
          </div>
          <div className="flex justify-end items-center px-2 gap-2 z-50">
            {actions}
            {profiles && <ProfileQuickSwitch />}
            {quickSearch && (
              <TitleBarButton
                labelId="titlebar-search"
                onClick={quickSearch.open}
                className="fill-window-icon hover:fill-background-10"
              >
                <SearchIcon />
              </TitleBarButton>
            )}
            <TitleBarButton
              labelId="titlebar-settings"
              to="/settings"
              className="fill-window-icon hover:fill-background-10"
            >
              <GearIcon />
            </TitleBarButton>

            {!isMobile && (
              <TitleBarButton
                labelId="titlebar-docs"
                className="stroke-window-icon"
                onClick={() => openUrl(DOCS_SITE)}
              >
                <QuestionIcon />
              </TitleBarButton>
            )}
            {electron.isElectron && (
              <>
                <TitleBarButton
                  labelId="titlebar-minimize"
                  onClick={() => electron.api.minimize()}
                >
                  <MinimiseIcon />
                </TitleBarButton>
                <TitleBarButton
                  labelId="titlebar-maximize"
                  onClick={() => electron.api.toggleMaximize()}
                >
                  <MaximiseIcon />
                </TitleBarButton>
                <TitleBarButton
                  labelId="titlebar-close"
                  onClick={() => tryCloseApp()}
                >
                  <CloseIcon />
                </TitleBarButton>
              </>
            )}
          </div>
        </div>
        {isMobile && progress !== undefined && (
          <div className="flex gap-2 px-2 h-6 mb-2 justify-center flex-col border-b border-accent-background-30">
            <ProgressBar progress={progress} height={3} parts={3} />
          </div>
        )}
      </div>
      {electron.isElectron && (
        <TrayOrExitModal
          isOpen={showTrayOrExitModal}
          accept={async (useTray) => {
            await setConfig({ useTray });
            setShowTrayOrExitModal(false);

            // Doing this in here just in case config doesn't get updated in time
            if (useTray) {
              electron.api.minimize();
              // await invoke('update_tray_text');
            } else if (
              config?.connectedTrackersWarning &&
              connectedIMUTrackers.filter(
                (t) =>
                  t.tracker.status !== TrackerStatus.TIMED_OUT &&
                  t.tracker.status !== TrackerStatus.SLEEPING
              ).length > 0
            ) {
              setConnectedTrackerWarning(true);
            } else {
              await closeApp();
            }
          }}
          cancel={() => setShowTrayOrExitModal(false)}
        />
      )}
      <TrackersStillOnModal
        isOpen={showConnectedTrackersWarning}
        accept={() => closeApp()}
        cancel={() => {
          setConnectedTrackerWarning(false);
        }}
      />
    </>
  );
}
