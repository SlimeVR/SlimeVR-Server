import { useLocalization } from '@fluent/react';
import classNames from 'classnames';
import { IPv4 } from 'ip-num';
import { useEffect, useMemo, useState } from 'react';
import { useForm } from 'react-hook-form';
import { useNavigate, useParams } from 'react-router-dom';
import {
  UpdateTrackerRequestT,
  BoardType,
  BodyPart,
  DeviceOrigin,
  ForgetDeviceRequestT,
  ImuType,
  MagnetometerStatus,
  MountingMethod,
  RpcMessage,
} from 'solarxr-protocol';
import { useDebouncedEffect } from '@/hooks/timeout';
import { useTrackerFromId } from '@/hooks/tracker';
import { useWebsocketAPI } from '@/hooks/websocket-api';
import { useAssignTracker } from '@/hooks/tracker-assignment';
import { useMountingOrientation } from '@/hooks/tracker-mounting';
import { rotationToQuatMap, similarQuaternions } from '@/maths/quaternion';
import { ArrowLink } from '@/components/commons/ArrowLink';
import { BodyPartIcon } from '@/components/commons/BodyPartIcon';
import { Button } from '@/components/commons/Button';
import { ButtonConfirmModal } from '@/components/commons/ButtonConfirmModal';
import { WarningIcon } from '@/components/commons/icon/WarningIcon';
import { Input } from '@/components/commons/Input';
import { Typography } from '@/components/commons/Typography';
import { MountingSelectionMenu } from '@/components/onboarding/pages/mounting/MountingSelectionMenu';
import { IMUVisualizerWidget } from '@/components/widgets/IMUVisualizerWidget';
import { SingleTrackerBodyAssignmentMenu } from './SingleTrackerBodyAssignmentMenu';
import { TrackerCard } from './TrackerCard';
import { TrackerImuGraphs } from './TrackerImuGraphs';
import { Quaternion } from 'three';
import { useAppContext } from '@/hooks/app';
import { MagnetometerToggleSetting } from '@/components/settings/pages/components/MagnetometerToggleSetting';
import { checkForUpdate } from '@/hooks/firmware-update';
import { Tooltip } from '@/components/commons/Tooltip';
import { roundVector3, Vector3Object, Vector3ToVec3fT } from '@/maths/vector3';
import { CheckBox } from '@/components/commons/Checkbox';

type FormOffset = { x: number | null; y: number | null; z: number | null };

const ZERO_OFFSET: Vector3Object = { x: 0, y: 0, z: 0 };

const readFormOffset = ({ x, y, z }: FormOffset): Vector3Object | null => {
  if (x == null || y == null || z == null) return null;
  if (!Number.isFinite(x) || !Number.isFinite(y) || !Number.isFinite(z))
    return null;
  return roundVector3({ x, y, z });
};

const rotationsLabels: [Quaternion, string][] = [
  [rotationToQuatMap.BACK, 'tracker-rotation-back'],
  [rotationToQuatMap.FRONT, 'tracker-rotation-front'],
  [rotationToQuatMap.LEFT, 'tracker-rotation-left'],
  [rotationToQuatMap.RIGHT, 'tracker-rotation-right'],
  [rotationToQuatMap.BACK_LEFT, 'tracker-rotation-back_left'],
  [rotationToQuatMap.BACK_RIGHT, 'tracker-rotation-back_right'],
  [rotationToQuatMap.FRONT_LEFT, 'tracker-rotation-front_left'],
  [rotationToQuatMap.FRONT_RIGHT, 'tracker-rotation-front_right'],
];

export function TrackerSettingsPage() {
  const { l10n } = useLocalization();

  const { sendRPCPacket } = useWebsocketAPI();
  const [selectRotation, setSelectRotation] = useState<boolean>(false);
  const [selectBodyPart, setSelectBodyPart] = useState<boolean>(false);
  const { trackernum, deviceid } = useParams<{
    trackernum: string;
    deviceid: string;
  }>();
  const navigate = useNavigate();

  const tracker = useTrackerFromId(trackernum, deviceid);
  const bodyPart = tracker?.tracker.info?.bodyPart ?? BodyPart.NONE;
  const trackerOffsetVec = tracker?.tracker.info?.boneOffset;
  const trackerOffset = trackerOffsetVec
    ? roundVector3(trackerOffsetVec)
    : null;

  const { control, watch, handleSubmit } = useForm<{
    forceManualMounting: boolean;
    trackerName: string | null;
    boneOffset: { x: number | null; y: number | null; z: number | null };
  }>({
    defaultValues: tracker && {
      forceManualMounting: tracker.tracker.info?.forceManualMounting ?? false,
      trackerName: (tracker.tracker.info?.customName as string | null) ?? null,
      boneOffset: trackerOffset ?? ZERO_OFFSET,
    },
    reValidateMode: 'onSubmit',
  });
  const { forceManualMounting, trackerName, boneOffset } = watch();

  const assignTracker = useAssignTracker();

  const { currRotation, setDirection } = useMountingOrientation(tracker);

  const onDirectionSelected = (mountingOrientationDegrees: Quaternion) => {
    setDirection(mountingOrientationDegrees);
    setSelectRotation(false);
  };

  const onRoleSelected = (role: BodyPart) => {
    if (!tracker) return;

    assignTracker(
      tracker.tracker.trackerId,
      role,
      tracker.tracker.info?.forceManualMounting ?? false
    );
    setSelectBodyPart(false);
  };

  const updateTrackerSettings = () => {
    if (!tracker) return;
    if (
      trackerName == tracker.tracker.info?.customName &&
      forceManualMounting ===
        (tracker.tracker.info?.forceManualMounting ?? false)
    )
      return;

    const assignReq = new UpdateTrackerRequestT();
    assignReq.trackerId = tracker.tracker.trackerId;
    assignReq.bodyPosition = tracker.tracker.info?.bodyPart || BodyPart.NONE;
    assignReq.forceManualMounting = forceManualMounting;
    assignReq.displayName = trackerName ?? null;
    sendRPCPacket(RpcMessage.UpdateTrackerRequest, assignReq);
  };

  const onSettingsSubmit = () => {
    updateTrackerSettings();
  };

  const updateBoneOffset = () => {
    if (!tracker || bodyPart === BodyPart.NONE || !trackerOffset) return;

    const offset = readFormOffset(boneOffset);
    if (!offset) return;
    if (
      offset.x === trackerOffset.x &&
      offset.y === trackerOffset.y &&
      offset.z === trackerOffset.z
    )
      return;

    const req = new UpdateTrackerRequestT();
    req.trackerId = tracker.tracker.trackerId;
    req.bodyPosition = tracker?.tracker.info?.bodyPart || BodyPart.NONE;
    req.forceManualMounting =
      tracker?.tracker.info?.forceManualMounting ?? false;
    req.boneOffset = Vector3ToVec3fT(offset);
    sendRPCPacket(RpcMessage.UpdateTrackerRequest, req);
  };

  useEffect(() => updateTrackerSettings(), [forceManualMounting]);
  useDebouncedEffect(() => updateTrackerSettings(), [trackerName], 800);
  useDebouncedEffect(
    () => updateBoneOffset(),
    [boneOffset.x, boneOffset.y, boneOffset.z],
    250
  );

  const boardType = useMemo(() => {
    if (tracker?.device?.hardwareInfo?.officialBoardType) {
      return BoardType[
        tracker?.device?.hardwareInfo?.officialBoardType ?? BoardType.UNKNOWN
      ];
    } else if (tracker?.device?.hardwareInfo?.boardType) {
      return tracker?.device?.hardwareInfo?.boardType;
    } else {
      return '--';
    }
  }, [
    tracker?.device?.hardwareInfo?.officialBoardType,
    tracker?.device?.hardwareInfo?.boardType,
    l10n,
  ]);

  // MAC address, or IP for firmware that sends no MAC
  const hardwareId =
    (tracker?.device?.hardwareInfo?.hardwareIdentifier as string | null) ??
    null;
  const macAddressNumber = tracker?.device?.hardwareInfo?.hardwareAddress?.addr;
  const macAddress =
    macAddressNumber != null
      ? macAddressNumber
          .toString(16)
          .padStart(12, '0')
          .toUpperCase()
          .match(/.{2}/g)
          ?.join(':')
      : null;

  const { currentFirmwareRelease } = useAppContext();

  const needUpdate =
    currentFirmwareRelease &&
    tracker?.device?.hardwareInfo &&
    checkForUpdate(currentFirmwareRelease, tracker?.device);
  const updateUnavailable = needUpdate === null;

  return (
    <form
      className="h-full overflow-y-auto"
      onSubmit={handleSubmit(onSettingsSubmit)}
    >
      <SingleTrackerBodyAssignmentMenu
        isOpen={selectBodyPart}
        onClose={() => setSelectBodyPart(false)}
        onRoleSelected={onRoleSelected}
        bodyPart={tracker?.tracker.info?.bodyPart}
      />
      <MountingSelectionMenu
        bodyPart={tracker?.tracker.info?.bodyPart}
        currRotation={currRotation}
        isOpen={selectRotation}
        onClose={() => setSelectRotation(false)}
        onDirectionSelected={onDirectionSelected}
      />
      <div className="flex gap-2 max-md:flex-wrap md:flex-row xs:flex-col mobile:flex-col">
        <div className="flex flex-col w-full md:max-w-xs gap-2">
          {tracker && (
            <TrackerCard
              bg="bg-background-70"
              device={tracker?.device}
              tracker={tracker?.tracker}
              shakeHighlight={false}
            />
          )}
          {tracker?.device?.hardwareInfo?.hardwareIdentifier != 'Unknown' && (
            <div className="flex flex-col bg-background-70 p-3 rounded-lg gap-2">
              <Typography
                variant="section-title"
                id="tracker-settings-update-title"
              >
                Firmware version
              </Typography>
              <div className="flex gap-2 flex-col">
                <div className="flex justify-between gap-2">
                  <Typography id="tracker-settings-build-date" />
                  <Typography
                    whitespace="whitespace-pre-wrap"
                    textAlign="text-end"
                  >
                    {tracker?.device?.hardwareInfo?.firmwareDate || '--'}
                  </Typography>
                </div>
                <div className="flex justify-between gap-2">
                  <Typography id="tracker-settings-current-version" />
                  <Typography
                    whitespace="whitespace-pre-wrap"
                    textAlign="text-end"
                  >
                    {tracker?.device?.hardwareInfo?.firmwareVersion
                      ? `v${tracker?.device?.hardwareInfo?.firmwareVersion}`
                      : '--'}
                  </Typography>
                </div>
                {!!tracker?.device?.hardwareInfo?.officialBoardType && (
                  <div className="flex justify-between gap-2">
                    <Typography id="tracker-settings-latest-version" />
                    {!updateUnavailable && (
                      <>
                        {currentFirmwareRelease && (
                          <Typography
                            color={
                              needUpdate === 'updated'
                                ? undefined
                                : 'text-accent-background-10'
                            }
                            textAlign="text-end"
                            whitespace="whitespace-pre-wrap"
                          >
                            {currentFirmwareRelease.name}
                          </Typography>
                        )}
                      </>
                    )}
                    {updateUnavailable && (
                      <Typography id="tracker-settings-update-unavailable-v2">
                        No releases found
                      </Typography>
                    )}
                  </div>
                )}
              </div>
              {!updateUnavailable && (
                <Tooltip
                  preferedDirection="top"
                  disabled={
                    needUpdate === 'can-update' || needUpdate === 'updated'
                  }
                  content={
                    <>
                      {needUpdate === 'unavailable' && (
                        <Typography id="tracker-settings-update-incompatible" />
                      )}
                      {needUpdate === 'blocked' && (
                        // This happens only if no update is available and or the user is not in the current stagged
                        <Typography id="tracker-settings-update-blocked" />
                      )}
                      {needUpdate === 'low-battery' &&
                        currentFirmwareRelease && (
                          <Typography id="tracker-settings-update-low-battery" />
                        )}
                    </>
                  }
                >
                  <Button
                    variant={
                      needUpdate === 'can-update' ? 'primary' : 'secondary'
                    }
                    disabled={needUpdate !== 'can-update'}
                    to="/firmware-update"
                    id={
                      needUpdate === 'updated'
                        ? 'tracker-settings-update-up_to_date'
                        : 'tracker-settings-update'
                    }
                  />
                </Tooltip>
              )}
            </div>
          )}

          <div className="flex flex-col bg-background-70 p-3 rounded-lg gap-2 overflow-x-auto">
            <div className="flex justify-between">
              <Typography>
                {l10n.getString('tracker-infos-manufacturer')}
              </Typography>
              <Typography>
                {tracker?.device?.hardwareInfo?.manufacturer}
              </Typography>
            </div>
            <div className="flex justify-between">
              <Typography>
                {l10n.getString('tracker-infos-display_name')}
              </Typography>
              <Typography>{tracker?.tracker.info?.displayName}</Typography>
            </div>
            <div className="flex justify-between">
              <Typography>
                {l10n.getString('tracker-infos-custom_name')}
              </Typography>
              <Typography sentryMask>
                {tracker?.tracker.info?.customName || '--'}
              </Typography>
            </div>
            <div className="flex justify-between">
              <Typography>{l10n.getString('tracker-infos-url')}</Typography>
              <Typography>
                {tracker?.device?.hardwareInfo?.ipAddress
                  ? `udp://${IPv4.fromNumber(
                      tracker?.device?.hardwareInfo?.ipAddress || 0
                    ).toString()}`
                  : '--'}
              </Typography>
            </div>
            <div className="flex justify-between">
              <Typography id="tracker-infos-mac_address" />
              <Typography>{macAddress || '--'}</Typography>
            </div>
            <div className="flex justify-between">
              <Typography>{l10n.getString('tracker-infos-imu')}</Typography>
              <Typography>
                {tracker?.tracker.info?.imuType
                  ? ImuType[tracker?.tracker.info?.imuType]
                  : '--'}
              </Typography>
            </div>
            <div className="flex justify-between">
              <Typography>
                {l10n.getString('tracker-infos-board_type')}
              </Typography>
              <Typography>{boardType}</Typography>
            </div>
            <div className="flex justify-between">
              <Typography>
                {l10n.getString('tracker-infos-magnetometer')}
              </Typography>
              <Typography>
                {tracker?.tracker.info?.magnetometer === undefined
                  ? '--'
                  : l10n.getString('tracker-infos-magnetometer-status-v1', {
                      status:
                        MagnetometerStatus[tracker.tracker.info.magnetometer],
                    })}
              </Typography>
            </div>
            <div className="flex justify-between">
              <Typography>
                {l10n.getString('tracker-infos-network_version')}
              </Typography>
              <Typography>
                {tracker?.device?.hardwareInfo?.networkProtocolVersion || '--'}
              </Typography>
            </div>
            <div className="flex justify-between">
              <Typography>
                {l10n.getString('tracker-infos-packet_loss')}
              </Typography>
              <Typography>
                {tracker?.device?.hardwareStatus?.packetLoss != null
                  ? `${(tracker.device.hardwareStatus.packetLoss * 100).toFixed(
                      0
                    )}%`
                  : '--'}
              </Typography>
            </div>
            <div className="flex justify-between">
              <Typography>
                {l10n.getString('tracker-infos-packets_lost')}
              </Typography>
              <Typography>
                {tracker?.device?.hardwareStatus?.packetsLost ?? '--'}
              </Typography>
            </div>
            <div className="flex justify-between">
              <Typography>
                {l10n.getString('tracker-infos-packets_received')}
              </Typography>
              <Typography>
                {tracker?.device?.hardwareStatus?.packetsReceived ?? '--'}
              </Typography>
            </div>
          </div>
          {tracker && <IMUVisualizerWidget td={tracker} />}
        </div>
        <div className="flex flex-col flex-grow gap-2 min-w-0">
          <div className="flex flex-col bg-background-70 rounded-lg p-5 gap-3">
            <ArrowLink to="/">
              {l10n.getString('tracker-settings-back')}
            </ArrowLink>
            <Typography variant="main-title">
              {l10n.getString('tracker-settings-title')}
            </Typography>
            <div className="flex flex-col gap-2 w-full mt-3">
              <Typography variant="section-title">
                {l10n.getString('tracker-settings-assignment_section')}
              </Typography>
              <Typography>
                {l10n.getString(
                  'tracker-settings-assignment_section-description'
                )}
              </Typography>
              <div className="flex justify-between bg-background-80 w-full p-3 rounded-lg">
                <div className="flex gap-3 items-center fill-background-10">
                  {tracker?.tracker.info?.bodyPart !== BodyPart.NONE && (
                    <BodyPartIcon bodyPart={tracker?.tracker.info?.bodyPart} />
                  )}
                  {tracker?.tracker.info?.bodyPart === BodyPart.NONE && (
                    <WarningIcon className="fill-status-warning" />
                  )}
                  <Typography
                    color={classNames({
                      'text-status-warning':
                        tracker?.tracker.info?.bodyPart === BodyPart.NONE,
                    })}
                  >
                    {l10n.getString(
                      'body_part-' +
                        BodyPart[
                          tracker?.tracker.info?.bodyPart || BodyPart.NONE
                        ]
                    )}
                  </Typography>
                </div>
                <div className="flex">
                  <Button
                    variant="secondary"
                    onClick={() => setSelectBodyPart(true)}
                  >
                    {l10n.getString('tracker-settings-assignment_section-edit')}
                  </Button>
                </div>
              </div>
            </div>
            {(tracker?.tracker.info?.isImu ||
              (tracker?.tracker.origin == DeviceOrigin.DRIVER &&
                tracker?.tracker.info?.intendedBodyPart !=
                  tracker?.tracker.info?.bodyPart)) && (
              <div>
                <div className="flex flex-col gap-2 w-full mt-3">
                  <Typography variant="section-title">
                    {l10n.getString('tracker-settings-mounting_section')}
                  </Typography>
                  <Typography>
                    {l10n.getString(
                      'tracker-settings-mounting_section-description'
                    )}
                  </Typography>
                  <div className="flex justify-between bg-background-80 w-full p-3 rounded-lg">
                    <div className="flex gap-3 items-center">
                      <BodyPartIcon bodyPart={BodyPart.NONE} />
                      <Typography>
                        {l10n.getString(
                          tracker.tracker.info?.lastMountingMethod !=
                            MountingMethod.MANUAL
                            ? `${l10n.getString('tracker-rotation-custom')} ${l10n.getString('tracker-rotation-mounting_reset')}`
                            : (rotationsLabels.find(
                                (q) =>
                                  currRotation &&
                                  similarQuaternions(q[0], currRotation)
                              ) || [])[1] || 'tracker-rotation-custom'
                        )}
                      </Typography>
                    </div>
                    <div className="flex">
                      <Button
                        variant="secondary"
                        onClick={() => setSelectRotation(true)}
                      >
                        {l10n.getString(
                          'tracker-settings-mounting_section-edit'
                        )}
                      </Button>
                    </div>
                  </div>
                </div>

                <div className="flex flex-col gap-2 w-full mt-3 sentry-mask">
                  <div className="flex flex-col gap-2 w-full mt-3">
                    <Typography variant="section-title">
                      {l10n.getString(
                        'tracker-settings-force_manual_mounting_section'
                      )}
                    </Typography>

                    <Typography>
                      {l10n.getString(
                        'tracker-settings-force_manual_mounting_section-description'
                      )}
                    </Typography>

                    <CheckBox
                      variant="toggle"
                      control={control}
                      outlined
                      name="forceManualMounting"
                      id="forceManualMounting"
                      label={l10n.getString(
                        'tracker-settings-force_manual_mounting_section'
                      )}
                    />
                  </div>
                </div>
              </div>
            )}
            {tracker?.tracker.info?.isImu &&
              tracker?.tracker.info?.magnetometer !==
                MagnetometerStatus.NOT_SUPPORTED && (
                <MagnetometerToggleSetting
                  settingType="tracker"
                  trackerId={tracker.tracker.trackerId}
                />
              )}
            {!!tracker?.tracker.position && (
              <div className="flex flex-col gap-2 w-full mt-3">
                <Typography
                  variant="section-title"
                  id="tracker-settings-bone_offset_section"
                />
                <Typography id="tracker-settings-bone_offset_section-description" />
                <div className="grid grid-cols-3 gap-2">
                  {(['x', 'y', 'z'] as const).map((axis) => (
                    <Input
                      key={axis}
                      type="number"
                      step="any"
                      name={`boneOffset.${axis}`}
                      control={control}
                      autocomplete="off"
                      disabled={
                        (tracker.tracker.info?.bodyPart ?? BodyPart.NONE) ===
                        BodyPart.NONE
                      }
                      placeholder={l10n.getString(
                        `tracker-settings-bone_offset_section-${axis}`
                      )}
                    />
                  ))}
                </div>
              </div>
            )}
            <div className="flex flex-col gap-2 w-full mt-3 sentry-mask">
              <Typography variant="section-title">
                {l10n.getString('tracker-settings-name_section')}
              </Typography>
              <Typography>
                {l10n.getString('tracker-settings-name_section-description')}
              </Typography>
              <Input
                placeholder={l10n.getString(
                  'tracker-settings-name_section-placeholder'
                )}
                type="text"
                name="trackerName"
                control={control}
                autocomplete="off"
                rules={undefined}
                label={l10n.getString('tracker-settings-name_section-label')}
              />
            </div>
            {hardwareId && tracker?.device?.origin === DeviceOrigin.UDP && (
              <div className="flex flex-col gap-2 w-full mt-3">
                <Typography variant="section-title">
                  {l10n.getString('tracker-settings-forget')}
                </Typography>
                <Typography>
                  {l10n.getString('tracker-settings-forget-description')}
                </Typography>
                <ButtonConfirmModal
                  variant="danger"
                  className="self-start"
                  id="tracker-settings-forget-label"
                  cancelLabel="tracker-settings-forget-modal-cancel"
                  confirmLabel="tracker-settings-forget-modal-confirm"
                  onCancel={() => {}}
                  onConfirm={() => {
                    sendRPCPacket(
                      RpcMessage.ForgetDeviceRequest,
                      new ForgetDeviceRequestT(hardwareId)
                    );
                    navigate('/');
                  }}
                >
                  <Typography
                    variant="main-title"
                    id="tracker-settings-forget-modal-title"
                  />
                  <Typography id="tracker-settings-forget-description" />
                </ButtonConfirmModal>
              </div>
            )}
          </div>
          {tracker && (
            <TrackerImuGraphs trackerId={tracker.tracker.trackerId} />
          )}
        </div>
      </div>
    </form>
  );
}
