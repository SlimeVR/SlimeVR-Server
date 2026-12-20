import { Typography } from './commons/Typography';
import classNames from 'classnames';
import {
  ClearMountingResetRequestT,
  MountingMethod,
  ResetType,
  RpcMessage,
} from 'solarxr-protocol';
import {
  BODY_PARTS_GROUPS,
  MountingResetGroup,
  ResetBtnStatus,
  useReset,
  UseResetOptions,
} from '@/hooks/reset';
import { Tooltip } from './commons/Tooltip';
import { useAtomValue } from 'jotai';
import { assignedTrackersAtom } from '@/store/app-store';
import { useBreakpoint } from '@/hooks/breakpoint';
import { useEffect, useMemo, useState } from 'react';
import { ResetButtonIcon } from './home/ResetButton';
import { MountingMethodModal } from './mounting/MountingMethodModal';
import { useResetsSettings } from '@/hooks/resets-settings';
import { IconButton } from './commons/IconButton';
import { GearIcon } from './commons/icon/GearIcon';
import { ResetIcon } from './commons/icon/ResetIcon';
import { useWebsocketAPI } from '@/hooks/websocket-api';

const MAINBUTTON_CLASSES = ({ disabled }: { disabled: boolean }) =>
  classNames(
    'relative overflow-clip',
    'flex h-full items-center justify-center gap-2 px-4 bg-background-60 rounded-lg fill-background-10 aspect-square md:aspect-auto',
    {
      'cursor-pointer hover:bg-background-50 bg-background-60': !disabled,
      'cursor-not-allowed bg-background-70 brightness-75': disabled,
    }
  );

function ButtonProgress({
  progress,
  status,
}: {
  progress: number;
  status: ResetBtnStatus;
}) {
  return (
    <div
      className={classNames(
        'absolute top-0 left-0 w-0 h-full bg-accent-background-20 opacity-50'
      )}
      style={{
        width: `${progress * 100}%`,
        transition:
          status === 'counting'
            ? 'width 0.3s cubic-bezier(0.68, -0.8, 0.32, 1.8)'
            : 'width 1s linear',
      }}
    />
  );
}

function BasicResetButton({
  customName,
  ...options
}: UseResetOptions & { customName?: string }) {
  const { isMd } = useBreakpoint('md');
  const {
    triggerReset,
    status,
    name: resetName,
    timer,
    progress: resetProress,
    disabled,
    duration,
    error,
  } = useReset(options);
  const { resetsSettings } = useResetsSettings();
  const [pickerOpen, setPickerOpen] = useState(false);

  const progress = status === 'counting' ? resetProress / duration : 0;

  const needsMethod =
    options.type === ResetType.MOUNTING &&
    options.group === 'default' &&
    resetsSettings?.mountingMethod === MountingMethod.UNKNOWN;

  const name = needsMethod
    ? 'toolbar-mounting_calibration-pick_method'
    : customName || resetName;

  const skiReset =
    options.type === ResetType.MOUNTING &&
    options.group === 'default' &&
    resetsSettings?.mountingMethod === MountingMethod.POSE;

  const onClick = () => {
    if (disabled) return;
    if (needsMethod) {
      setPickerOpen(true);
      return;
    }
    triggerReset(resetsSettings?.mountingMethod);
  };

  return (
    <>
      <Tooltip
        disabled={!error && isMd}
        content={
          error ? (
            <Typography
              id={error}
              textAlign="text-center"
              color="text-status-critical"
            />
          ) : (
            <Typography textAlign="text-center" id={name} />
          )
        }
        spacing={5}
        preferedDirection={error ? 'bottom' : 'top'}
      >
        <button
          type="button"
          disabled={disabled}
          className={classNames(
            MAINBUTTON_CLASSES({ disabled }),
            'rounded-lg',
            'absolute'
          )}
          style={{
            animationIterationCount: 1,
          }}
          onClick={onClick}
        >
          <div
            className={classNames({
              'animate-spin-ccw': !skiReset && status === 'finished',
              'animate-skiing': skiReset && status === 'finished',
              'opacity-0': status === 'counting',
            })}
            style={{
              animationIterationCount: 1,
            }}
          >
            <ResetButtonIcon {...options} />
          </div>

          <div
            className={classNames('hidden md:block relative', {
              'opacity-0': status === 'counting',
            })}
          >
            <Typography
              variant="section-title"
              textAlign="text-center"
              id={name}
            />
          </div>

          <ButtonProgress progress={progress} status={status} />
          <div
            className={classNames(
              {
                'opacity-0': status !== 'counting',
                'animate-timer-tick': status === 'counting',
              },
              'absolute top-0 h-full flex items-center justify-center'
            )}
          >
            <Typography variant="main-title" textAlign="text-center">
              {timer}
            </Typography>
          </div>
        </button>
      </Tooltip>
      {needsMethod && (
        <MountingMethodModal
          isOpen={pickerOpen}
          onClose={() => setPickerOpen(false)}
          triggerReset={triggerReset}
        />
      )}
    </>
  );
}

export function Toolbar() {
  const { sendRPCPacket } = useWebsocketAPI();
  const assignedTrackers = useAtomValue(assignedTrackersAtom);
  const { resetsSettings } = useResetsSettings();
  const [pickerOpen, setPickerOpen] = useState(false);
  const [clearMountingConfirmation, setClearMountingConfirmation] =
    useState(false);

  const splitMounting = resetsSettings?.mountingMethod === MountingMethod.POSE;

  const { visibleGroups, groupVisibility } = useMemo(() => {
    const groupVisibility = Object.keys(BODY_PARTS_GROUPS)
      .filter((k) => ['fingers', 'toes'].includes(k))
      .reduce(
        (curr, key) => {
          const group = key as MountingResetGroup;
          curr[group] = assignedTrackers.some(
            ({ tracker }) =>
              tracker.info?.bodyPart &&
              BODY_PARTS_GROUPS[group].includes(tracker.info?.bodyPart)
          );

          return curr;
        },
        {} as Record<MountingResetGroup, boolean>
      );

    return {
      groupVisibility,
      visibleGroups: Object.values(groupVisibility).filter((v) => v).length,
    };
  }, [assignedTrackers]);

  useEffect(() => {
    if (clearMountingConfirmation) {
      const timeout = setTimeout(
        () => setClearMountingConfirmation(false),
        2000
      );
      return () => clearTimeout(timeout);
    }
  }, [clearMountingConfirmation]);

  const clearMountingConfirmationAllowed = useMemo(() => {
    return assignedTrackers.some(
      ({ tracker }) =>
        tracker.info &&
        tracker.info.lastMountingMethod !== MountingMethod.UNKNOWN &&
        tracker.info.lastMountingMethod !== MountingMethod.MANUAL
    );
  }, [assignedTrackers]);

  return (
    <>
      <div className="flex mobile:py-2 flex-col items-center bg-background-70 rounded-t-lg h-[var(--toolbar-h)] mr-2 xs:mt-2 mobile:mr-0">
        <div className="px-3 py-3 w-full flex gap-4 justify-center md:justify-start">
          <div className="flex-col flex gap-1 md:w-[60%]">
            <Typography variant="section-title" id="toolbar-drift_reset" />
            <div className="gap-2 md:h-[72px] h-[62px] w-full grid-cols-2 grid">
              <BasicResetButton type={ResetType.FULL} />
              <BasicResetButton type={ResetType.YAW} />
            </div>
          </div>
          <div className="flex-col flex gap-1 md:flex-grow">
            <div className="flex justify-between gap-2">
              <Typography
                variant="section-title"
                id="toolbar-mounting_calibration"
              />
              <div className="flex gap-1">
                <IconButton
                  labelId={
                    clearMountingConfirmation
                      ? 'toolbar-mounting_calibration-clear-confirm'
                      : 'toolbar-mounting_calibration-clear'
                  }
                  disabled={!clearMountingConfirmationAllowed}
                  className={classNames(
                    'text-accent',
                    clearMountingConfirmationAllowed
                      ? 'cursor-pointer'
                      : 'cursor-not-allowed',
                    clearMountingConfirmationAllowed
                      ? clearMountingConfirmation
                        ? 'text-rose-500 hover:text-rose-300'
                        : 'text-background-30 hover:text-background-20'
                      : 'text-background-50'
                  )}
                  onClick={() => {
                    if (clearMountingConfirmation) {
                      sendRPCPacket(
                        RpcMessage.ClearMountingResetRequest,
                        new ClearMountingResetRequestT()
                      );
                      setClearMountingConfirmation(false);
                    } else {
                      setClearMountingConfirmation(true);
                    }
                  }}
                >
                  <ResetIcon size={18} />
                </IconButton>
                <IconButton
                  labelId="toolbar-mounting_calibration-pick_method"
                  className="fill-background-30 hover:fill-background-20 cursor-pointer"
                  onClick={() => setPickerOpen(true)}
                >
                  <GearIcon size={18}></GearIcon>
                </IconButton>
              </div>
            </div>

            <div
              className="gap-2 md:h-[72px] h-[62px] w-full md:grid flex"
              style={{
                gridTemplateColumns: `repeat(${splitMounting ? 2 + visibleGroups : 1}, 1fr)`,
              }}
            >
              <BasicResetButton
                type={ResetType.MOUNTING}
                group={'default'}
                customName="toolbar-mounting_calibration-default"
              />
              {splitMounting && (
                <>
                  <BasicResetButton
                    type={ResetType.MOUNTING}
                    group={'feet'}
                    customName="toolbar-mounting_calibration-feet"
                  />
                  {groupVisibility['toes'] && (
                    <BasicResetButton
                      type={ResetType.MOUNTING}
                      group={'toes'}
                      customName="toolbar-mounting_calibration-toes"
                    />
                  )}
                  {groupVisibility['fingers'] && (
                    <BasicResetButton
                      type={ResetType.MOUNTING}
                      group={'fingers'}
                      customName="toolbar-mounting_calibration-fingers"
                    />
                  )}
                </>
              )}
            </div>
          </div>
        </div>
      </div>
      <MountingMethodModal
        isOpen={pickerOpen}
        onClose={() => setPickerOpen(false)}
      />
    </>
  );
}
