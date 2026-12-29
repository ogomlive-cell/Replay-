import React, { useEffect, useRef, useState } from 'react';
import {
  Play,
  Square,
  RotateCw,
  Folder,
  Trash2,
  ChevronLeft,
  ChevronRight,
  Check,
  Database,
  Info,
  Eye,
  SlidersHorizontal,
} from 'lucide-react';
import { ReplayModalOverlay, SavedReplay } from './ReplayModalOverlay';

const STORAGE_KEY_CONFIG = 'farrecording_cfg_v1';
const STORAGE_KEY_REPLAYS = 'farrecording_replays_v1';

export interface ModConfigState {
  enabled: boolean;
  recordingDistance: number;
  gameplayRenderDistance: number;
  autoRecord: boolean;
  serverViewDistance: number;
}

const DEFAULT_CONFIG: ModConfigState = {
  enabled: true,
  recordingDistance: 32,
  gameplayRenderDistance: 2,
  autoRecord: false,
  serverViewDistance: 32,
};

const SEEDED_REPLAYS: SavedReplay[] = [
  {
    id: 'fr_2026-12-28_19-42-10',
    displayName: 'Sunset Valley Overlook',
    worldName: 'Survival World',
    dimension: 'minecraft:overworld',
    createdAt: 'Dec 28, 2026 · 19:42',
    durationSeconds: 184,
    recordedDistance: 32,
    gameplayDistance: 2,
    serverViewDistance: 32,
    uniqueChunks: 961,
    storageMb: 14.8,
    blockChanges: 412,
    entityFrames: 2680,
  },
  {
    id: 'fr_2026-12-27_22-15-03',
    displayName: 'SMP Mountain Base',
    worldName: 'play.example-smp.net',
    dimension: 'minecraft:overworld',
    createdAt: 'Dec 27, 2026 · 22:15',
    durationSeconds: 96,
    recordedDistance: 32,
    gameplayDistance: 2,
    serverViewDistance: 16,
    uniqueChunks: 289,
    storageMb: 5.4,
    blockChanges: 128,
    entityFrames: 940,
  },
];

function GearPixelIcon({ className }: { className?: string }) {
  return (
    <svg viewBox="0 0 24 24" className={className} fill="currentColor" aria-hidden="true">
      <path d="M10.2 2h3.6l.6 2.5a7.9 7.9 0 0 1 2 .8l2.2-1.3 2.5 2.5-1.3 2.2c.3.6.6 1.3.8 2L23 11.3v3.6l-2.5.6a7.9 7.9 0 0 1-.8 2l1.3 2.2-2.5 2.5-2.2-1.3c-.6.3-1.3.6-2 .8L13.8 23h-3.6l-.6-2.5a7.9 7.9 0 0 1-2-.8l-2.2 1.3-2.5-2.5 1.3-2.2a7.9 7.9 0 0 1-.8-2L1 14.9v-3.6l2.5-.6c.2-.7.5-1.4.8-2L3 6.5 5.5 4l2.2 1.3c.6-.3 1.3-.6 2-.8L10.2 2ZM12 8.2a3.8 3.8 0 1 0 0 7.6 3.8 3.8 0 0 0 0-7.6Z" />
    </svg>
  );
}

function CubePixelIcon({ className }: { className?: string }) {
  return (
    <svg viewBox="0 0 24 24" className={className} fill="currentColor" aria-hidden="true">
      <path d="M12 2 3 7v10l9 5 9-5V7l-9-5Zm0 2.3L18.6 8 12 11.7 5.4 8 12 4.3ZM5 9.6l6 3.3v6.6l-6-3.3V9.6Zm14 0v6.6l-6 3.3v-6.6l6-3.3Z" />
    </svg>
  );
}

function ClusterCubesIcon({ className }: { className?: string }) {
  return (
    <svg viewBox="0 0 24 24" className={className} fill="currentColor" aria-hidden="true">
      <path d="M12 2 7 4.8v5.4L12 13l5-2.8V4.8L12 2Zm0 2.1L14.9 5.7 12 7.3 9.1 5.7 12 4.1ZM6.5 11.2 1.5 14v5.4l5 2.8 5-2.8V14l-5-2.8Zm0 2.1L9.4 14.9 6.5 16.5 3.6 14.9 6.5 13.3Zm11 0-5 2.8v5.4l5 2.8 5-2.8v-5.4l-5-2.8Zm0 2.1 2.9 1.6-2.9 1.6-2.9-1.6 2.9-1.6Z" />
    </svg>
  );
}

function LaptopPixelIcon({ className }: { className?: string }) {
  return (
    <svg viewBox="0 0 24 24" className={className} fill="currentColor" aria-hidden="true">
      <path d="M4 5a1 1 0 0 1 1-1h14a1 1 0 0 1 1 1v10H4V5Zm2 2v6h12V7H6Zm-4 9.5h20v1.2A1.3 1.3 0 0 1 20.7 19H3.3A1.3 1.3 0 0 1 2 17.7v-1.2Z" />
    </svg>
  );
}

export function FarRecordingGuiReplica() {
  const [config, setConfig] = useState<ModConfigState>(() => {
    try {
      const raw = localStorage.getItem(STORAGE_KEY_CONFIG);
      if (raw) return { ...DEFAULT_CONFIG, ...JSON.parse(raw) };
    } catch {
      // ignore storage errors
    }
    return DEFAULT_CONFIG;
  });

  const [replays, setReplays] = useState<SavedReplay[]>(() => {
    try {
      const raw = localStorage.getItem(STORAGE_KEY_REPLAYS);
      if (raw) return JSON.parse(raw);
    } catch {
      // ignore storage errors
    }
    return SEEDED_REPLAYS;
  });

  const [menuOpen, setMenuOpen] = useState(true);
  const [isRecording, setIsRecording] = useState(false);
  const [statusLabel, setStatusLabel] = useState('Not Recording');
  const [recordedChunks, setRecordedChunks] = useState(0);
  const [storageMb, setStorageMb] = useState(0);
  const [elapsedSec, setElapsedSec] = useState(0);
  const [replaysModalOpen, setReplaysModalOpen] = useState(false);
  const [activeReplayView, setActiveReplayView] = useState<SavedReplay | null>(null);
  const [confirmDeleteOpen, setConfirmDeleteOpen] = useState(false);
  const [toast, setToast] = useState<string | null>(null);
  const [compareOpacity, setCompareOpacity] = useState(0);
  const [showCompareBar, setShowCompareBar] = useState(false);

  const toastTimerRef = useRef<number | null>(null);

  const effectiveLimit = Math.min(config.recordingDistance, config.serverViewDistance);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEY_CONFIG, JSON.stringify(config));
    } catch {
      // ignore
    }
  }, [config]);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEY_REPLAYS, JSON.stringify(replays));
    } catch {
      // ignore
    }
  }, [replays]);

  const showToast = (msg: string) => {
    setToast(msg);
    if (toastTimerRef.current) window.clearTimeout(toastTimerRef.current);
    toastTimerRef.current = window.setTimeout(() => setToast(null), 2400);
  };

  // Keyboard binding: F toggles menu, ESC closes dialogs or menu
  useEffect(() => {
    const handleKey = (e: KeyboardEvent) => {
      const target = e.target as HTMLElement | null;
      if (target && (target.tagName === 'INPUT' || target.tagName === 'TEXTAREA')) return;

      if (e.key === 'f' || e.key === 'F') {
        e.preventDefault();
        if (replaysModalOpen || activeReplayView) return;
        setMenuOpen((prev) => !prev);
      } else if (e.key === 'Escape') {
        if (confirmDeleteOpen) {
          setConfirmDeleteOpen(false);
        } else if (activeReplayView) {
          setActiveReplayView(null);
        } else if (replaysModalOpen) {
          setReplaysModalOpen(false);
        } else if (menuOpen) {
          setMenuOpen(false);
        }
      }
    };
    window.addEventListener('keydown', handleKey);
    return () => window.removeEventListener('keydown', handleKey);
  }, [confirmDeleteOpen, replaysModalOpen, activeReplayView, menuOpen]);

  // Simulated chunk packet capture & compressed storage growth
  useEffect(() => {
    if (!isRecording) return;
    const timer = window.setInterval(() => {
      setElapsedSec((s) => s + 1);
      setRecordedChunks((prev) => {
        if (prev < effectiveLimit) {
          return Math.min(effectiveLimit, prev + (prev < 12 ? 3 : 2));
        }
        return prev;
      });
      setStorageMb((prev) => {
        const delta = recordedChunks < effectiveLimit ? 0.34 : 0.06;
        return Number((prev + delta).toFixed(2));
      });
    }, 650);
    return () => window.clearInterval(timer);
  }, [isRecording, effectiveLimit, recordedChunks]);

  const handleToggleMaster = () => {
    const next = !config.enabled;
    setConfig((c) => ({ ...c, enabled: next }));
    if (!next && isRecording) {
      stopAndSaveRecording();
      showToast('Recording stopped (Far Recording turned OFF)');
    }
  };

  const adjustRecordingDist = (delta: number) => {
    setConfig((c) => ({
      ...c,
      recordingDistance: Math.max(2, Math.min(32, c.recordingDistance + delta)),
    }));
  };

  const adjustGameplayDist = (delta: number) => {
    setConfig((c) => ({
      ...c,
      gameplayRenderDistance: Math.max(2, Math.min(32, c.gameplayRenderDistance + delta)),
    }));
  };

  const stopAndSaveRecording = () => {
    setIsRecording(false);
    setStatusLabel('Saving...');
    const finalChunks = Math.max(recordedChunks, Math.min(effectiveLimit, config.gameplayRenderDistance));
    const totalUnique = Math.pow(finalChunks * 2 + 1, 2);
    const savedMb = Math.max(0.2, Number(storageMb.toFixed(1)));
    const now = new Date();
    const label = now.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
    const newReplay: SavedReplay = {
      id: `fr_${now.getTime()}`,
      displayName: `Recording ${label}`,
      worldName: config.serverViewDistance < 32 ? 'Multiplayer Server' : 'Singleplayer World',
      dimension: 'minecraft:overworld',
      createdAt: `Today · ${label}`,
      durationSeconds: Math.max(3, elapsedSec),
      recordedDistance: config.recordingDistance,
      gameplayDistance: config.gameplayRenderDistance,
      serverViewDistance: config.serverViewDistance,
      uniqueChunks: totalUnique,
      storageMb: savedMb,
      blockChanges: Math.max(12, Math.round(elapsedSec * 2.6)),
      entityFrames: Math.max(40, elapsedSec * 18),
    };
    window.setTimeout(() => {
      setReplays((prev) => [newReplay, ...prev]);
      setStatusLabel('Not Recording');
      showToast(`Saved ${newReplay.displayName} (${savedMb.toFixed(1)} MB)`);
    }, 300);
  };

  const handleStartStop = () => {
    if (!config.enabled) {
      showToast('Turn Far Recording ON before recording');
      return;
    }
    if (isRecording) {
      stopAndSaveRecording();
    } else {
      setRecordedChunks(0);
      setStorageMb(0);
      setElapsedSec(0);
      setIsRecording(true);
      setStatusLabel(
        config.serverViewDistance < config.recordingDistance
          ? `Recording (cap ${config.serverViewDistance})`
          : 'Recording'
      );
      showToast('Capturing distant chunks at low gameplay distance');
    }
  };

  const handleConfirmDeleteLatest = () => {
    if (replays.length === 0) {
      setConfirmDeleteOpen(false);
      showToast('No replays available to delete');
      return;
    }
    const target = replays[0];
    setReplays((prev) => prev.slice(1));
    setConfirmDeleteOpen(false);
    showToast(`Deleted "${target.displayName}"`);
  };

  const handleDeleteReplayById = (id: string) => {
    setReplays((prev) => prev.filter((r) => r.id !== id));
    if (activeReplayView?.id === id) setActiveReplayView(null);
    showToast('Replay archive deleted');
  };

  return (
    <div className="w-full space-y-4">
      {/* Live 16:9 Minecraft Viewport Stage */}
      <div className="relative w-full aspect-[16/9] max-h-[760px] mx-auto rounded-xl overflow-hidden border border-[#3a2159] bg-[#0a0612] select-none shadow-[0_24px_80px_rgba(0,0,0,0.65)]">
        {/* Background Minecraft sunset forest frame */}
        <img
          src="/assets/aistudio/file_0000000075d89208a5b63ce4dc261633_9d68f364.png"
          alt="Minecraft sunset forest world backdrop"
          referrerPolicy="no-referrer"
          className="absolute inset-0 w-full h-full object-cover scale-105 filter brightness-[0.82] blur-[3px]"
        />
        <div className="absolute inset-0 bg-[#0d0717]/40" />

        {/* Closed-menu state showing press F prompt */}
        {!menuOpen && (
          <div className="relative z-10 w-full h-full flex flex-col items-center justify-center gap-4 px-4">
            <div className="px-6 py-4 rounded-xl bg-[#120a1e]/90 border border-[#9333ea]/70 mc-panel-glow text-center">
              <p className="mc-pixel text-[#c993ff] text-base sm:text-lg mb-2">
                Menu Closed
              </p>
              <p className="text-sm text-[#e9e1f5] mb-4">
                Press <kbd className="mc-pixel px-2 py-0.5 rounded bg-[#231438] border border-[#c084fc] text-white text-xs">F</kbd> or click below to reopen the Far Recording GUI.
              </p>
              <button
                type="button"
                onClick={() => setMenuOpen(true)}
                className="mc-start-btn px-5 py-2 rounded-lg text-sm font-semibold text-white cursor-pointer transition-transform active:scale-[0.98]"
              >
                Open Menu (F)
              </button>
            </div>
          </div>
        )}

        {/* EXACT 1:1 GUI REPLICA */}
        {menuOpen && (
          <div className="relative z-10 w-full h-full flex flex-col items-center justify-center p-2 sm:p-4 md:p-6">
            {/* Outer Neon Purple Panel */}
            <div className="relative w-full max-w-[960px] rounded-[12px] bg-[#130b20]/94 mc-panel-glow border border-[#a855f7]/75 flex flex-col">
              {/* Anime Girl + Glowing Purple Moon Header Artwork (breaks slightly above top edge) */}
              <div className="pointer-events-none absolute -top-[10%] right-[5.5%] w-[36%] h-[30%] overflow-visible z-0">
                <img
                  src="/assets/farrecording/header_art.png"
                  alt="Purple moonlight anime character header artwork"
                  referrerPolicy="no-referrer"
                  className="w-full h-full object-cover object-top rounded-t-lg opacity-95 drop-shadow-[0_0_24px_rgba(168,85,247,0.45)]"
                />
                <div className="absolute inset-0 bg-gradient-to-r from-[#130b20] via-transparent to-[#130b20]/80" />
                <div className="absolute inset-x-0 bottom-0 h-5 bg-gradient-to-t from-[#180d29] to-transparent" />
              </div>

              {/* HEADER ZONE */}
              <div className="relative z-10 flex items-center justify-between px-4 sm:px-6 pt-3.5 pb-3 border-b border-[#a855f7]/80 bg-gradient-to-r from-[#180c29]/95 via-[#180c29]/80 to-transparent rounded-t-[12px]">
                <div className="flex items-center gap-3 sm:gap-4 min-w-0">
                  {/* Neon Play Icon Box */}
                  <div className="shrink-0 w-10 h-10 sm:w-14 sm:h-14 rounded-[8px] bg-[#140924] border-2 border-[#b46bff] shadow-[0_0_16px_rgba(168,85,247,0.45)] flex items-center justify-center">
                    <Play className="w-5 h-5 sm:w-7 sm:h-7 text-[#c993ff] fill-[#c993ff] ml-0.5" />
                  </div>
                  <div className="min-w-0">
                    <h2 className="mc-pixel mc-title-shadow text-[#d09eff] text-lg sm:text-[32px] leading-tight tracking-wide truncate">
                      Far Recording
                    </h2>
                    <p className="mc-text-shadow text-[10px] sm:text-[13px] font-medium text-[#f5f0fb] mt-0.5 truncate">
                      Record your world with 32 chunks, even on low-end devices!
                    </p>
                  </div>
                </div>

                {/* Open with: [F] Badge */}
                <button
                  type="button"
                  onClick={() => setMenuOpen(false)}
                  title="Press F to close menu"
                  className="shrink-0 flex items-center gap-2 px-2.5 py-1.5 rounded-[7px] bg-[#0b0614]/90 border border-[#a855f7]/90 shadow-[0_0_12px_rgba(168,85,247,0.3)] hover:bg-[#190d2d] transition-colors cursor-pointer"
                >
                  <span className="text-[11px] sm:text-[13px] font-medium text-[#f5f0fb] whitespace-nowrap">
                    Open with:
                  </span>
                  <span className="mc-pixel w-6 h-6 sm:w-7 sm:h-7 rounded-[4px] bg-[#1c0f30] border border-[#d8b4fe] text-white text-xs sm:text-sm flex items-center justify-center">
                    F
                  </span>
                </button>
              </div>

              {/* MAIN 2-COLUMN BODY */}
              <div className="relative z-10 grid grid-cols-12 gap-2.5 sm:gap-3.5 p-2.5 sm:p-4">
                {/* LEFT COLUMN: 4 Settings Rows */}
                <div className="col-span-8 flex flex-col gap-2 sm:gap-2.5">
                  {/* Row 1: Far Recording ON/OFF */}
                  <div className="flex items-center justify-between px-3 sm:px-4 py-2 sm:py-3 rounded-[9px] bg-[#190e2b]/90 mc-inner-card">
                    <div className="flex items-center gap-3 sm:gap-3.5 min-w-0">
                      <GearPixelIcon className="w-6 h-6 sm:w-7 sm:h-7 text-[#c993ff] shrink-0" />
                      <span className="text-xs sm:text-[16px] font-semibold text-white truncate">
                        Far Recording
                      </span>
                    </div>
                    <button
                      type="button"
                      role="switch"
                      aria-checked={config.enabled}
                      onClick={handleToggleMaster}
                      className={`relative shrink-0 w-[68px] sm:w-[82px] h-[28px] sm:h-[32px] rounded-[6px] transition-colors cursor-pointer flex items-center ${
                        config.enabled
                          ? 'mc-toggle-on justify-start pl-2.5 sm:pl-3'
                          : 'bg-[#0b0614] border border-[#7c3aed]/70 justify-end pr-2.5 sm:pr-3'
                      }`}
                    >
                      <span className="mc-pixel text-[10px] sm:text-[12px] text-white font-bold">
                        {config.enabled ? 'ON' : 'OFF'}
                      </span>
                      <span
                        className={`absolute top-[3px] w-[22px] sm:w-[26px] h-[22px] sm:h-[26px] rounded-[4px] bg-[#f8f6fc] shadow transition-transform duration-150 ${
                          config.enabled ? 'right-[3px]' : 'left-[3px]'
                        }`}
                      />
                    </button>
                  </div>

                  {/* Row 2: Recording Distance */}
                  <div className="flex items-center justify-between px-3 sm:px-4 py-2 sm:py-2.5 rounded-[9px] bg-[#190e2b]/90 mc-inner-card">
                    <div className="flex items-center gap-3 sm:gap-3.5 min-w-0">
                      <CubePixelIcon className="w-6 h-6 sm:w-7 sm:h-7 text-[#c993ff] shrink-0" />
                      <div className="min-w-0">
                        <div className="text-xs sm:text-[15px] font-semibold text-white leading-tight truncate">
                          Recording Distance
                        </div>
                        <div className="text-[10px] sm:text-[12px] text-[#c7b9de] truncate">
                          Chunks to capture (max: 32)
                        </div>
                      </div>
                    </div>
                    <div className="flex items-center gap-1 sm:gap-1.5 shrink-0">
                      <button
                        type="button"
                        aria-label="Decrease recording distance"
                        onClick={() => adjustRecordingDist(-1)}
                        className="w-7 h-7 sm:w-8 sm:h-8 rounded-[5px] bg-[#211238] border border-[#9333ea]/70 hover:bg-[#321b54] text-white flex items-center justify-center cursor-pointer transition-colors"
                      >
                        <ChevronLeft className="w-4 h-4" />
                      </button>
                      <div className="w-11 sm:w-14 h-7 sm:h-8 rounded-[5px] bg-[#0a0513] border border-[#a855f7]/60 flex items-center justify-center tabular-nums font-bold text-xs sm:text-[15px] text-white">
                        {config.recordingDistance}
                      </div>
                      <button
                        type="button"
                        aria-label="Increase recording distance"
                        onClick={() => adjustRecordingDist(1)}
                        className="w-7 h-7 sm:w-8 sm:h-8 rounded-[5px] bg-[#211238] border border-[#9333ea]/70 hover:bg-[#321b54] text-white flex items-center justify-center cursor-pointer transition-colors"
                      >
                        <ChevronRight className="w-4 h-4" />
                      </button>
                    </div>
                  </div>

                  {/* Row 3: Gameplay Render Distance */}
                  <div className="flex items-center justify-between px-3 sm:px-4 py-2 sm:py-2.5 rounded-[9px] bg-[#190e2b]/90 mc-inner-card">
                    <div className="flex items-center gap-3 sm:gap-3.5 min-w-0">
                      <LaptopPixelIcon className="w-6 h-6 sm:w-7 sm:h-7 text-[#c993ff] shrink-0" />
                      <div className="min-w-0">
                        <div className="text-xs sm:text-[15px] font-semibold text-white leading-tight truncate">
                          Gameplay Render Distance
                        </div>
                        <div className="text-[10px] sm:text-[12px] text-[#c7b9de] truncate">
                          Chunks while recording
                        </div>
                      </div>
                    </div>
                    <div className="flex items-center gap-1 sm:gap-1.5 shrink-0">
                      <button
                        type="button"
                        aria-label="Decrease gameplay render distance"
                        onClick={() => adjustGameplayDist(-1)}
                        className="w-7 h-7 sm:w-8 sm:h-8 rounded-[5px] bg-[#211238] border border-[#9333ea]/70 hover:bg-[#321b54] text-white flex items-center justify-center cursor-pointer transition-colors"
                      >
                        <ChevronLeft className="w-4 h-4" />
                      </button>
                      <div className="w-11 sm:w-14 h-7 sm:h-8 rounded-[5px] bg-[#0a0513] border border-[#a855f7]/60 flex items-center justify-center tabular-nums font-bold text-xs sm:text-[15px] text-white">
                        {config.gameplayRenderDistance}
                      </div>
                      <button
                        type="button"
                        aria-label="Increase gameplay render distance"
                        onClick={() => adjustGameplayDist(1)}
                        className="w-7 h-7 sm:w-8 sm:h-8 rounded-[5px] bg-[#211238] border border-[#9333ea]/70 hover:bg-[#321b54] text-white flex items-center justify-center cursor-pointer transition-colors"
                      >
                        <ChevronRight className="w-4 h-4" />
                      </button>
                    </div>
                  </div>

                  {/* Row 4: Auto Record */}
                  <div className="flex items-center justify-between px-3 sm:px-4 py-2 sm:py-2.5 rounded-[9px] bg-[#190e2b]/90 mc-inner-card">
                    <div className="flex items-center gap-3 sm:gap-3.5 min-w-0">
                      <RotateCw className="w-6 h-6 sm:w-7 sm:h-7 text-[#c993ff] shrink-0" />
                      <div className="min-w-0">
                        <div className="text-xs sm:text-[15px] font-semibold text-white leading-tight truncate">
                          Auto Record
                        </div>
                        <div className="text-[10px] sm:text-[12px] text-[#c7b9de] truncate">
                          Start recording automatically
                        </div>
                      </div>
                    </div>
                    <button
                      type="button"
                      role="switch"
                      aria-checked={config.autoRecord}
                      onClick={() =>
                        setConfig((c) => ({ ...c, autoRecord: !c.autoRecord }))
                      }
                      className={`relative shrink-0 w-[68px] sm:w-[82px] h-[28px] sm:h-[32px] rounded-[6px] transition-colors cursor-pointer flex items-center ${
                        config.autoRecord
                          ? 'mc-toggle-on justify-start pl-2.5 sm:pl-3'
                          : 'bg-[#0b0614] border border-[#7c3aed]/70 justify-end pr-2.5 sm:pr-3'
                      }`}
                    >
                      <span className="mc-pixel text-[10px] sm:text-[12px] text-white font-bold">
                        {config.autoRecord ? 'ON' : 'OFF'}
                      </span>
                      <span
                        className={`absolute top-[3px] w-[22px] sm:w-[26px] h-[22px] sm:h-[26px] rounded-[4px] bg-[#f8f6fc] shadow transition-transform duration-150 ${
                          config.autoRecord ? 'right-[3px]' : 'left-[3px]'
                        }`}
                      />
                    </button>
                  </div>
                </div>

                {/* RIGHT COLUMN: About Far Recording */}
                <div className="col-span-4 rounded-[10px] bg-[#130921]/95 mc-about-card p-3 sm:p-4 flex flex-col justify-between">
                  <div>
                    <div className="flex items-center gap-2 mb-2">
                      <span className="w-5 h-5 sm:w-6 sm:h-6 rounded-full bg-[#b46bff] text-[#130921] flex items-center justify-center shrink-0">
                        <Info className="w-3.5 h-3.5 sm:w-4 sm:h-4 stroke-[2.8]" />
                      </span>
                      <h3 className="text-xs sm:text-[15px] font-bold text-[#d09eff] truncate">
                        About Far Recording
                      </h3>
                    </div>
                    <p className="text-[10px] sm:text-[12.5px] leading-snug text-[#f2edf9] mb-2.5">
                      Play with low render distance but record up to 32 chunks!
                    </p>
                    <div className="h-px bg-[#a855f7]/35 mb-2.5" />
                    <ul className="space-y-1.5 text-[10px] sm:text-[12.5px] text-[#f2edf9]">
                      <li className="flex items-center gap-2 tabular-nums">
                        <Check className="w-3.5 h-3.5 text-[#c084fc] shrink-0 stroke-[3]" />
                        <span>Gameplay: {config.gameplayRenderDistance} chunks</span>
                      </li>
                      <li className="flex items-center gap-2 tabular-nums">
                        <Check className="w-3.5 h-3.5 text-[#c084fc] shrink-0 stroke-[3]" />
                        <span>Recording: {config.recordingDistance} chunks</span>
                      </li>
                      <li className="flex items-center gap-2 tabular-nums">
                        <Check className="w-3.5 h-3.5 text-[#c084fc] shrink-0 stroke-[3]" />
                        <span>Replay: {effectiveLimit} chunks</span>
                      </li>
                      <li className="flex items-center gap-2">
                        <Check className="w-3.5 h-3.5 text-[#c084fc] shrink-0 stroke-[3]" />
                        <span>Shaders supported</span>
                      </li>
                    </ul>
                    <div className="h-px bg-[#a855f7]/35 my-2.5" />
                    <p className="text-[10px] sm:text-[12px] leading-snug text-[#e7ddf5]">
                      Only your player perspective is recorded.
                    </p>
                  </div>
                  <p className="text-[10px] sm:text-[12px] text-[#d09eff] mt-2 font-medium">
                    ♥ Made for performance ♡
                  </p>
                </div>

                {/* FULL-WIDTH RECORDING STATUS + START CTA */}
                <div className="col-span-12 flex items-stretch gap-2.5 sm:gap-3">
                  <div className="flex-1 grid grid-cols-3 rounded-[9px] bg-[#190e2b]/92 mc-inner-card px-2.5 sm:px-4 py-2 sm:py-2.5 items-center">
                    {/* Recording Status */}
                    <div className="flex items-center gap-2.5 sm:gap-3 pr-2 border-r border-[#a855f7]/30 min-w-0">
                      <span
                        className={`shrink-0 w-7 h-7 sm:w-9 sm:h-9 rounded-full flex items-center justify-center ${
                          isRecording
                            ? 'bg-[#e879f9]/25 border border-[#f0abfc]'
                            : 'bg-[#2a1547] border border-[#9333ea]/50'
                        }`}
                      >
                        <span
                          className={`w-3.5 h-3.5 sm:w-4 sm:h-4 rounded-full ${
                            isRecording ? 'bg-[#f472b6]' : 'bg-white'
                          }`}
                        />
                      </span>
                      <div className="min-w-0">
                        <div className="text-[10px] sm:text-[11px] text-[#cbbde0] truncate">
                          Recording Status
                        </div>
                        <div className="text-[11px] sm:text-[14px] font-semibold text-white truncate">
                          {statusLabel}
                        </div>
                      </div>
                    </div>

                    {/* Recorded Chunks */}
                    <div className="flex items-center gap-2 sm:gap-2.5 px-2.5 sm:px-4 border-r border-[#a855f7]/30 min-w-0">
                      <ClusterCubesIcon className="w-6 h-6 sm:w-7 sm:h-7 text-[#c993ff] shrink-0" />
                      <div className="min-w-0">
                        <div className="text-[10px] sm:text-[11px] text-[#cbbde0] truncate">
                          Recorded Chunks
                        </div>
                        <div className="text-[11px] sm:text-[15px] font-bold text-white tabular-nums truncate">
                          {recordedChunks} / {effectiveLimit}
                        </div>
                      </div>
                    </div>

                    {/* Storage Used */}
                    <div className="flex items-center gap-2 sm:gap-2.5 pl-2.5 sm:pl-4 min-w-0">
                      <Database className="w-5 h-5 sm:w-6 sm:h-6 text-[#c993ff] shrink-0" />
                      <div className="min-w-0">
                        <div className="text-[10px] sm:text-[11px] text-[#cbbde0] truncate">
                          Storage Used
                        </div>
                        <div className="text-[11px] sm:text-[15px] font-bold text-white tabular-nums truncate">
                          {storageMb.toFixed(1)} MB
                        </div>
                      </div>
                    </div>
                  </div>

                  {/* Start / Stop Recording Button */}
                  <button
                    type="button"
                    onClick={handleStartStop}
                    className={`shrink-0 w-[145px] sm:w-[210px] rounded-[9px] px-4 flex items-center justify-center gap-2 text-xs sm:text-[15px] font-bold text-white cursor-pointer transition-transform active:scale-[0.98] whitespace-nowrap ${
                      isRecording ? 'mc-recording-btn' : 'mc-start-btn'
                    }`}
                  >
                    {isRecording ? (
                      <>
                        <Square className="w-4 h-4 fill-white" />
                        Stop Recording
                      </>
                    ) : (
                      <>
                        <Play className="w-4 h-4 fill-white" />
                        Start Recording
                      </>
                    )}
                  </button>
                </div>

                {/* BOTTOM ACTION BUTTONS */}
                <div className="col-span-6">
                  <button
                    type="button"
                    onClick={() => setReplaysModalOpen(true)}
                    className="w-full py-2 sm:py-2.5 rounded-[9px] bg-[#190e2b]/92 hover:bg-[#261640] mc-inner-card flex items-center justify-center gap-2.5 text-xs sm:text-[15px] font-semibold text-white cursor-pointer transition-colors"
                  >
                    <Folder className="w-4 h-4 sm:w-5 sm:h-5 fill-white text-white" />
                    <span>Open Replays</span>
                  </button>
                </div>
                <div className="col-span-6">
                  <button
                    type="button"
                    onClick={() => setConfirmDeleteOpen(true)}
                    className="w-full py-2 sm:py-2.5 rounded-[9px] bg-[#190e2b]/92 hover:bg-[#2e1435] mc-inner-card flex items-center justify-center gap-2.5 text-xs sm:text-[15px] font-semibold text-white cursor-pointer transition-colors"
                  >
                    <Trash2 className="w-4 h-4 sm:w-5 sm:h-5 text-white" />
                    <span>Delete Replay</span>
                  </button>
                </div>
              </div>

              {/* Toast overlay */}
              {toast && (
                <div className="absolute -top-11 left-1/2 -translate-x-1/2 z-30 px-4 py-1.5 rounded-lg bg-[#1d0f36]/95 border border-[#c084fc] text-xs font-medium text-white shadow-[0_0_20px_rgba(168,85,247,0.5)] whitespace-nowrap">
                  {toast}
                </div>
              )}

              {/* Inline Delete Confirmation Dialog */}
              {confirmDeleteOpen && (
                <div className="absolute inset-0 z-30 rounded-[12px] bg-[#08040f]/80 flex items-center justify-center p-4">
                  <div className="w-full max-w-[340px] rounded-[10px] bg-[#150a26] mc-about-card p-5 text-center">
                    <h4 className="text-base font-bold text-white mb-1.5">
                      Delete latest replay?
                    </h4>
                    <p className="text-xs text-[#cbbde0] mb-4">
                      {replays.length > 0
                        ? `Removes "${replays[0].displayName}" (${replays[0].storageMb.toFixed(1)} MB) from disk.`
                        : 'There are currently no saved replays.'}
                    </p>
                    <div className="flex items-center justify-center gap-2.5">
                      <button
                        type="button"
                        onClick={handleConfirmDeleteLatest}
                        className="mc-start-btn px-4 py-2 rounded-md text-xs font-semibold text-white cursor-pointer"
                      >
                        Confirm
                      </button>
                      <button
                        type="button"
                        onClick={() => setConfirmDeleteOpen(false)}
                        className="px-4 py-2 rounded-md bg-[#0b0614] border border-[#7c3aed]/60 text-xs font-medium text-[#cbbde0] hover:text-white cursor-pointer"
                      >
                        Cancel
                      </button>
                    </div>
                  </div>
                </div>
              )}
            </div>

            {/* Bottom hint bar matching reference image */}
            <div className="relative z-10 mt-2.5 sm:mt-3 flex items-center gap-3 w-full max-w-[420px] justify-center">
              <div className="h-[2px] flex-1 bg-gradient-to-r from-transparent to-[#a855f7]" />
              <span className="mc-pixel text-[10px] sm:text-[12px] text-[#c993ff] whitespace-nowrap">
                Press F to open this menu
              </span>
              <div className="h-[2px] flex-1 bg-gradient-to-l from-transparent to-[#a855f7]" />
            </div>
          </div>
        )}

        {/* Reference Screenshot Comparison Overlay (Optional Inspector) */}
        {compareOpacity > 0 && (
          <img
            src="/assets/aistudio/file_0000000075d89208a5b63ce4dc261633_9d68f364.png"
            alt="Original reference image overlay for comparison"
            referrerPolicy="no-referrer"
            style={{ opacity: compareOpacity / 100 }}
            className="pointer-events-none absolute inset-0 z-20 w-full h-full object-cover"
          />
        )}

        {/* Replays Manager & Playback Reconstruction Modal */}
        {(replaysModalOpen || activeReplayView) && (
          <ReplayModalOverlay
            replays={replays}
            activeReplay={activeReplayView}
            onClose={() => {
              setActiveReplayView(null);
              setReplaysModalOpen(false);
            }}
            onPlay={(replay) => setActiveReplayView(replay)}
            onBackToList={() => setActiveReplayView(null)}
            onDelete={handleDeleteReplayById}
          />
        )}
      </div>

      {/* Compact Utility Bar Below Preview (keeps viewport clean & lets user test server view-distance limits!) */}
      <div className="flex flex-wrap items-center justify-between gap-4 px-4 py-3 rounded-xl bg-[#10091b] border border-[#2a1942]">
        <div className="flex flex-wrap items-center gap-4 text-xs text-[#cbbde0]">
          <div className="flex items-center gap-2">
            <SlidersHorizontal className="w-3.5 h-3.5 text-[#a855f7]" />
            <span>Server View Distance Limit</span>
          </div>
          <div className="flex items-center gap-2">
            <input
              type="range"
              min={4}
              max={32}
              step={2}
              value={config.serverViewDistance}
              onChange={(e) =>
                setConfig((c) => ({ ...c, serverViewDistance: Number(e.target.value) }))
              }
              aria-label="Simulated server view distance limit"
              className="w-28 accent-[#9333ea] cursor-pointer"
            />
            <span className="font-mono tabular-nums text-white w-14">
              {config.serverViewDistance} ch
            </span>
          </div>
          <span className="text-[#9480b3]">
            Captured counter caps at min({config.recordingDistance}, {config.serverViewDistance}) = {effectiveLimit} chunks
          </span>
        </div>

        <div className="flex items-center gap-3">
          <button
            type="button"
            onClick={() => {
              setShowCompareBar((v) => !v);
              if (showCompareBar) setCompareOpacity(0);
            }}
            className="flex items-center gap-1.5 text-xs font-medium text-[#d8b4fe] hover:text-white cursor-pointer whitespace-nowrap"
          >
            <Eye className="w-3.5 h-3.5" />
            <span>{showCompareBar ? 'Hide Reference Overlay' : 'Compare With Reference'}</span>
          </button>
          {showCompareBar && (
            <div className="flex items-center gap-2">
              <input
                type="range"
                min={0}
                max={100}
                value={compareOpacity}
                onChange={(e) => setCompareOpacity(Number(e.target.value))}
                aria-label="Reference overlay opacity"
                className="w-24 accent-[#a855f7] cursor-pointer"
              />
              <span className="font-mono tabular-nums text-xs text-white w-9">
                {compareOpacity}%
              </span>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
