import { useEffect, useState } from 'react';
import { FieldPath, useForm } from 'react-hook-form';
import { Button } from '@/components/commons/Button';
import {
  ChangeDriverSettingsRequestT,
  DriverConnectionState,
  DriverSettingsRequestT,
  DriverSettingsResponseT,
  DriverStatusChangeResponseT,
  DriverStatusRequestT,
  RpcMessage,
} from 'solarxr-protocol';
import { useWebsocketAPI } from '@/hooks/websocket-api';
import { useSettingsDefaults } from '@/hooks/settings-defaults';
import { settingReset } from '@/components/settings/SettingReset';
import { CheckBox } from '@/components/commons/Checkbox';
import {
  StatusBadge,
  StatusRow,
  type StatusVariant,
} from '@/components/commons/StatusBadge';
import { Typography } from '@/components/commons/Typography';
import { SettingsPagePaneLayout } from '@/components/settings/SettingsPagePaneLayout';
import {
  SettingRow,
  SettingsAdvanced,
  SettingsGroup,
  SettingsGroupLabel,
} from '@/components/settings/SettingRow';
import { SteamIcon } from '@/components/commons/icon/SteamIcon';
import { defineSettingsPage } from '@/components/settings/settings-definitions';
import { useLocaleConfig } from '@/i18n/config';
import { NumberSelector } from '@/components/commons/NumberSelector';

type DriverForm = {
  enabled: boolean;
  sendVelocity: boolean;
  controllerTrackingFallback: {
    enabled: boolean;
    poseDeadzone: number;
    interpolation: boolean;
    interpolationDuration: number;
  };
};

function toForm(settings: DriverSettingsResponseT): DriverForm {
  return {
    enabled: settings.enabled,
    sendVelocity: settings.sendVelocity,
    controllerTrackingFallback: {
      enabled: settings.controllerTrackingFallback,
      poseDeadzone: settings.controllerTrackingFallbackPoseDeadzone,
      interpolation: settings.controllerTrackingFallbackInterpolation,
      interpolationDuration:
        settings.controllerTrackingFallbackInterpolationDuration,
    },
  };
}

type Badge = 'connected' | 'waiting' | 'disabled' | 'unavailable';

const BADGE_VARIANTS: Record<Badge, StatusVariant> = {
  connected: 'success',
  waiting: 'special',
  disabled: 'neutral',
  unavailable: 'neutral',
};

const CONNECTION_BADGES: Record<DriverConnectionState, Badge> = {
  [DriverConnectionState.UNSUPPORTED]: 'unavailable',
  [DriverConnectionState.DISABLED]: 'disabled',
  [DriverConnectionState.WAITING]: 'waiting',
  [DriverConnectionState.CONNECTED]: 'connected',
};

function StatusCard({ status }: { status: DriverStatusChangeResponseT }) {
  const state = status.state ?? DriverConnectionState.UNSUPPORTED;
  const badge = CONNECTION_BADGES[state];

  return (
    <div className="flex flex-col bg-background-80 px-4 py-2 rounded-lg divide-y divide-background-60">
      <StatusRow
        label={
          <Typography
            variant="section-title"
            id="settings-driver-status-connection"
          />
        }
        badge={
          <StatusBadge
            variant={BADGE_VARIANTS[badge]}
            id={`settings-driver-status-badge-${badge}`}
          />
        }
      >
        <Typography id={`settings-driver-status-connection-${badge}`} />
      </StatusRow>
    </div>
  );
}

export const driverSettingsPage = defineSettingsPage({
  path: 'driver',
  title: 'settings-sidebar-driver',
  groups: {
    output: {
      title: 'settings-driver-output_group',
      rows: {
        enable: {
          title: 'settings-driver-enable',
          description: 'settings-driver-enable-description',
        },
        bones: {
          title: 'settings-driver-bones',
          description: 'settings-driver-bones-description',
        },
      },
    },
    data: {
      title: 'settings-driver-data_group',
      rows: {
        velocity: {
          title: 'settings-driver-velocity',
          description: 'settings-driver-velocity-description',
        },
      },
    },
    features: {
      title: 'settings-driver-features_group',
      rows: {
        controllerTrackingFallback: {
          title: 'settings-driver-controller_tracking_fallback',
          description:
            'settings-driver-controller_tracking_fallback-description',
        },
        controllerTrackingFallbackPoseDeadzone: {
          title: 'settings-driver-controller_tracking_fallback-pose_deadzone',
          description:
            'settings-driver-controller_tracking_fallback-pose_deadzone-description',
        },
        controllerTrackingFallbackInterpolation: {
          title: 'settings-driver-controller_tracking_fallback-interpolation',
          description:
            'settings-driver-controller_tracking_fallback-interpolation-description',
        },
        controllerTrackingFallbackInterpolationDuration: {
          title:
            'settings-driver-controller_tracking_fallback-interpolation_duration',
          description:
            'settings-driver-controller_tracking_fallback-interpolation_duration-description',
        },
      },
    },
  },
});

const { groups } = driverSettingsPage;

export function DriverSettings() {
  const [settings, setSettings] = useState<DriverSettingsResponseT | null>(
    null
  );
  const [status, setStatus] = useState<DriverStatusChangeResponseT | null>(
    null
  );
  const { currentLocales } = useLocaleConfig();
  const { sendRPCPacket, useRPCPacket, useConnectedEffect } = useWebsocketAPI();
  const defaults = useSettingsDefaults().driver;

  const { control, watch, handleSubmit, reset, setValue } = useForm<DriverForm>(
    {
      defaultValues: toForm(defaults),
      mode: 'onChange',
      reValidateMode: 'onChange',
    }
  );

  const onSubmit = (values: DriverForm) => {
    const settingsReq = new ChangeDriverSettingsRequestT();
    settingsReq.enabled = values.enabled;
    settingsReq.sendVelocity = values.sendVelocity;
    settingsReq.controllerTrackingFallback =
      values.controllerTrackingFallback.enabled;
    settingsReq.controllerTrackingFallbackPoseDeadzone =
      values.controllerTrackingFallback.poseDeadzone;
    settingsReq.controllerTrackingFallbackInterpolation =
      values.controllerTrackingFallback.interpolation;
    settingsReq.controllerTrackingFallbackInterpolationDuration =
      values.controllerTrackingFallback.interpolationDuration;
    sendRPCPacket(RpcMessage.ChangeDriverSettingsRequest, settingsReq);
  };

  const enabled = watch('enabled');

  const resetTo = (name: FieldPath<DriverForm>) =>
    settingReset<DriverForm, FieldPath<DriverForm>>(
      name.split('.').reduce<any>((value, key) => value?.[key], defaults) ??
        undefined,
      watch(name),
      (next) => {
        setValue(name, next);
        handleSubmit(onSubmit)();
      }
    );

  useEffect(() => {
    const subscription = watch((_, { type }) => {
      if (type === 'change') handleSubmit(onSubmit)();
    });
    return () => subscription.unsubscribe();
  }, []);

  useConnectedEffect(() => {
    sendRPCPacket(
      RpcMessage.DriverSettingsRequest,
      new DriverSettingsRequestT()
    );
    sendRPCPacket(RpcMessage.DriverStatusRequest, new DriverStatusRequestT());
  }, []);

  useEffect(() => {
    if (!settings) return;
    reset(toForm(settings));
  }, [settings]);

  useRPCPacket(
    RpcMessage.DriverSettingsResponse,
    (res: DriverSettingsResponseT) => setSettings(res)
  );

  useRPCPacket(
    RpcMessage.DriverStatusChangeResponse,
    (res: DriverStatusChangeResponseT) => setStatus(res)
  );

  const metresFormat = new Intl.NumberFormat(currentLocales, {
    style: 'unit',
    unit: 'meter',
    unitDisplay: 'narrow',
    maximumFractionDigits: 2,
  });
  const secondsFormat = new Intl.NumberFormat(currentLocales, {
    style: 'unit',
    unit: 'second',
    unitDisplay: 'narrow',
    maximumFractionDigits: 2,
  });

  const toggle = (name: FieldPath<DriverForm>) => ({
    ...resetTo(name),
    controlId: `driver-${name}`,
    control: (
      <CheckBox
        variant="toggle"
        control={control}
        name={name}
        id={`tracking-${name}`}
      />
    ),
  });
  const timeSelector = (
    name: FieldPath<DriverForm>,
    numberFormat: Intl.NumberFormat,
    min: number,
    max: number,
    step: number
  ) => ({
    ...resetTo(name),
    controlWidth: 'wide' as const,
    control: (
      <NumberSelector
        control={control}
        name={name}
        valueLabelFormat={(value) => numberFormat.format(value)}
        min={min}
        max={max}
        step={step}
      />
    ),
  });

  const controllerTrackingFallback = watch(
    'controllerTrackingFallback.enabled'
  );
  const controllerTrackingFallbackInterpolation = watch(
    'controllerTrackingFallback.interpolation'
  );
  return (
    <SettingsPagePaneLayout
      icon={<SteamIcon size={24} />}
      title={driverSettingsPage.title}
    >
      <div className="flex flex-col pb-4 max-w-[75ch]">
        <Typography id="settings-driver-description" />
      </div>

      <div className="flex flex-col">
        <SettingsGroup group={groups.output}>
          <SettingRow
            setting={groups.output.rows.enable}
            {...toggle('enabled')}
          />
          <SettingRow
            setting={groups.output.rows.bones}
            control={
              <Button
                variant="secondary"
                className="whitespace-nowrap"
                to="/settings/routing"
                id="settings-driver-bones-link"
              />
            }
          />
        </SettingsGroup>

        {enabled && status && (
          <div className="flex flex-col gap-2 mt-8 min-w-0">
            <div className="px-3 xs:px-4">
              <SettingsGroupLabel id="settings-driver-status-title" />
            </div>
            <StatusCard status={status} />
          </div>
        )}

        <SettingsAdvanced>
          <SettingsGroup group={groups.data}>
            <SettingRow
              setting={groups.data.rows.velocity}
              {...toggle('sendVelocity')}
            />
          </SettingsGroup>

          <SettingsGroup group={groups.features}>
            <SettingRow
              setting={groups.features.rows.controllerTrackingFallback}
              {...toggle('controllerTrackingFallback.enabled')}
              childrenDisabled={!controllerTrackingFallback}
            >
              <SettingRow
                setting={
                  groups.features.rows.controllerTrackingFallbackPoseDeadzone
                }
                {...timeSelector(
                  'controllerTrackingFallback.poseDeadzone',
                  metresFormat,
                  0.1,
                  5.0,
                  0.1
                )}
              />
              <SettingRow
                setting={
                  groups.features.rows.controllerTrackingFallbackInterpolation
                }
                {...toggle('controllerTrackingFallback.interpolation')}
                childrenDisabled={!controllerTrackingFallbackInterpolation}
              >
                <SettingRow
                  setting={
                    groups.features.rows
                      .controllerTrackingFallbackInterpolationDuration
                  }
                  {...timeSelector(
                    'controllerTrackingFallback.interpolationDuration',
                    secondsFormat,
                    0.1,
                    2.0,
                    0.1
                  )}
                />
              </SettingRow>
            </SettingRow>
          </SettingsGroup>
        </SettingsAdvanced>
      </div>
    </SettingsPagePaneLayout>
  );
}
