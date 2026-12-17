import { createContext, useContext, useState } from 'react';
import {
  UpdateTrackerRequestT,
  BodyPart,
  QuatT,
  ResetTrackerAssignmentsT,
  RpcMessage,
  TrackerActionSetupModeRequestT,
  TrackerActionSetupNotificationT,
} from 'solarxr-protocol';
import { useChokerWarning } from './choker-warning';
import { useWebsocketAPI } from './websocket-api';
import { useConfig } from './config';
import { playTapSetupSound } from '@/sounds/sounds';
import { useAtomValue } from 'jotai';
import { donglesAtom } from '@/store/app-store';
import { hoveredBodyPartAtom } from './tracker-drag';
import { providePicker } from './tracker-picker';

export type AssignmentMode = 'drag' | 'tap';

export type Pending =
  | { kind: 'part'; part: BodyPart }
  | { kind: 'tracker'; id: number }
  | null;

export function useAssignTracker() {
  const { sendRPCPacket } = useWebsocketAPI();

  return (
    trackerId: number,
    bodyPart: BodyPart,
    forceManualMounting: boolean,
    mountingOrientation: QuatT | null = null
  ) => {
    const request = new UpdateTrackerRequestT();
    request.trackerId = trackerId;
    request.bodyPosition = bodyPart;
    request.forceManualMounting = forceManualMounting;
    request.mountingOrientation = mountingOrientation;
    sendRPCPacket(RpcMessage.UpdateTrackerRequest, request);
  };
}

export function useTrackerAssignment(mode: AssignmentMode) {
  const { config } = useConfig();
  const { sendRPCPacket, useRPCPacket, useConnectedEffect } = useWebsocketAPI();
  const sendAssign = useAssignTracker();
  const shell = providePicker();
  const { flatTrackers, trackerByPart } = shell;

  const [pending, setPending] = useState<Pending>(null);
  const [panelOpen, setPanelOpen] = useState(false);

  const dongles = useAtomValue(donglesAtom);
  const dragTarget = useAtomValue(hoveredBodyPartAtom);

  const armedPart = pending?.kind === 'part' ? pending.part : BodyPart.NONE;
  const pendingTrackerId = pending?.kind === 'tracker' ? pending.id : null;
  const activePart = mode === 'drag' ? (dragTarget ?? BodyPart.NONE) : armedPart;

  useConnectedEffect(() => {
    sendRPCPacket(
      RpcMessage.TrackerActionSetupModeRequest,
      new TrackerActionSetupModeRequestT(true)
    );

    return () => {
      sendRPCPacket(
        RpcMessage.TrackerActionSetupModeRequest,
        new TrackerActionSetupModeRequestT(false)
      );
    };
  }, []);

  const clearPending = () => {
    setPending(null);
    setPanelOpen(false);
  };

  const moveTrackerToBodyPart = (trackerId: number, bodyPart: BodyPart) => {
    const current = flatTrackers.find(({ tracker }) => tracker.trackerId === trackerId);
    const occupant = trackerByPart[bodyPart];

    if (
      bodyPart !== BodyPart.NONE &&
      occupant &&
      occupant.tracker.trackerId !== trackerId
    ) {
      sendAssign(
        occupant.tracker.trackerId,
        BodyPart.NONE,
        occupant.tracker.info?.forceManualMounting ?? false
      );
    }

    sendAssign(
      trackerId,
      bodyPart,
      current?.tracker.info?.forceManualMounting ?? false
    );
  };

  const { tryOpenChokerWarning, closeChokerWarning, shouldShowChokerWarn } =
    useChokerWarning<{ bodyPart: BodyPart; trackerId?: number }>({
      getBodyPart: (v) => v.bodyPart,
      next: ({ bodyPart, trackerId }) => {
        if (trackerId != null) {
          moveTrackerToBodyPart(trackerId, bodyPart);
          clearPending();
        } else {
          setPending({ kind: 'part', part: bodyPart });
          setPanelOpen(true);
        }
      },
    });

  const armPart = (part: BodyPart) => {
    if (armedPart === part) {
      clearPending();
      return;
    }
    tryOpenChokerWarning({ bodyPart: part });
  };

  const handleDropTracker = (trackerId: number, bodyPart: BodyPart) => {
    tryOpenChokerWarning({ bodyPart, trackerId });
  };

  const unassignPart = (part: BodyPart) => {
    const td = trackerByPart[part];
    if (td) {
      sendAssign(
        td.tracker.trackerId,
        BodyPart.NONE,
        td.tracker.info?.forceManualMounting ?? false
      );
    }
    if (armedPart === part) clearPending();
  };

  const unassignAll = () => {
    sendRPCPacket(RpcMessage.ResetTrackerAssignments, new ResetTrackerAssignmentsT());
    clearPending();
  };

  const selectPart = (role: BodyPart) => {
    if (pendingTrackerId != null) {
      handleDropTracker(pendingTrackerId, role);
      return;
    }
    armPart(role);
  };

  const selectTracker = (trackerId: number) => {
    if (armedPart !== BodyPart.NONE) {
      handleDropTracker(trackerId, armedPart);
      return;
    }
    if (pendingTrackerId === trackerId) {
      setPending(null);
      return;
    }
    setPending({ kind: 'tracker', id: trackerId });
    setPanelOpen(false);
  };

  useRPCPacket(
    RpcMessage.TrackerActionSetupNotification,
    (tapSetup: TrackerActionSetupNotificationT) => {
      if (armedPart === BodyPart.NONE || !tapSetup.trackerId) return;
      handleDropTracker(tapSetup.trackerId, armedPart);
      playTapSetupSound(config?.feedbackSoundVolume);
    }
  );

  return {
    ...shell,
    mode,
    dongles,
    pending,
    armedPart,
    pendingTrackerId,
    activePart,
    clearPending,
    panelOpen,
    togglePanel: () => setPanelOpen((open) => !open),
    selectPart,
    selectTracker,
    handleDropTracker,
    unassignPart,
    unassignAll,
    shouldShowChokerWarn,
    closeChokerWarning,
  };
}

export type TrackerAssignment = ReturnType<typeof useTrackerAssignment>;

export const AssignmentContext = createContext<TrackerAssignment>(undefined as never);

export function useAssignment() {
  const context = useContext(AssignmentContext);
  if (!context)
    throw new Error('useAssignment must be within an AssignmentContext Provider');
  return context;
}
