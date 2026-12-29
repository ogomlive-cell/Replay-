import React, { useEffect, useState } from 'react';
import { Play, Pause, Trash2, ArrowLeft, X, Check } from 'lucide-react';

export interface SavedReplay {
  id: string;
  displayName: string;
  worldName: string;
  dimension: string;
  createdAt: string;
  durationSeconds: number;
  recordedDistance: number;
  gameplayDistance: number;
  serverViewDistance: number;
  uniqueChunks: number;
  storageMb: number;
  blockChanges: number;
  entityFrames: number;
}

interface ReplayModalOverlayProps {
  replays: SavedReplay[];
  activeReplay: SavedReplay | null;
  onClose: () => void;
  onPlay: (replay: SavedReplay) => void;
  onBackToList: () => void;
  onDelete: (id: string) => void;
}

function formatDuration(sec: number) {
  const m = Math.floor(sec / 60);
  const s = sec % 60;
  return `${m}:${String(s).padStart(2, '0')}`;
}

export function ReplayModalOverlay({
  replays,
  activeReplay,
  onClose,
  onPlay,
  onBackToList,
  onDelete,
}: ReplayModalOverlayProps) {
  const [playing, setPlaying] = useState(true);
  const [progressSec, setProgressSec] = useState(0);
  const [irisShadersOn, setIrisShadersOn] = useState(true);

  useEffect(() => {
    setProgressSec(0);
    setPlaying(true);
  }, [activeReplay?.id]);

  useEffect(() => {
    if (!activeReplay || !playing) return;
    const id = window.setInterval(() => {
      setProgressSec((prev) =>
        prev >= activeReplay.durationSeconds ? 0 : prev + 1
      );
    }, 1000);
    return () => window.clearInterval(id);
  }, [activeReplay, playing]);

  const effectiveReplayChunks = activeReplay
    ? Math.min(activeReplay.recordedDistance, activeReplay.serverViewDistance)
    : 0;

  // Player angle advances strictly along recorded player perspective
  const angleDeg = activeReplay
    ? ((progressSec / Math.max(1, activeReplay.durationSeconds)) * 360) % 360
    : 0;

  return (
    <div className="absolute inset-0 z-40 bg-[#080410]/85 backdrop-blur-sm flex items-center justify-center p-3 sm:p-6">
      <div className="w-full max-w-[820px] max-h-[92%] rounded-[12px] bg-[#130a20] mc-panel-glow border border-[#a855f7]/80 flex flex-col overflow-hidden">
        {/* Header */}
        <div className="flex items-center justify-between px-5 py-3 border-b border-[#a855f7]/50 bg-[#1a0e2e]">
          <div className="flex items-center gap-3">
            {activeReplay && (
              <button
                type="button"
                onClick={onBackToList}
                className="p-1.5 rounded bg-[#271642] hover:bg-[#371f5c] text-white cursor-pointer"
                aria-label="Back to replay list"
              >
                <ArrowLeft className="w-4 h-4" />
              </button>
            )}
            <h3 className="mc-pixel text-[#d09eff] text-sm sm:text-base">
              {activeReplay ? activeReplay.displayName : 'Saved Replays'}
            </h3>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="p-1.5 rounded bg-[#0e071a] border border-[#7c3aed]/60 hover:bg-[#23133b] text-white cursor-pointer"
            aria-label="Close replays panel"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Content: Replay List OR Playback Reconstruction View */}
        {!activeReplay ? (
          <div className="p-4 sm:p-5 overflow-y-auto space-y-2.5 flex-1">
            {replays.length === 0 ? (
              <div className="py-12 text-center text-sm text-[#cbbde0]">
                No replays saved yet. Click <span className="text-white font-semibold">Start Recording</span> in the main menu to capture one.
              </div>
            ) : (
              replays.map((item) => (
                <div
                  key={item.id}
                  className="flex flex-wrap sm:flex-nowrap items-center justify-between gap-3 px-4 py-3 rounded-[9px] bg-[#1a0f2c] mc-inner-card"
                >
                  <div className="min-w-0">
                    <div className="text-sm font-semibold text-white truncate">
                      {item.displayName}
                    </div>
                    <div className="text-xs text-[#c2b2db] mt-0.5 tabular-nums flex flex-wrap items-center gap-1.5">
                      <span>{item.worldName}</span>
                      <span aria-hidden="true">·</span>
                      <span>{Math.min(item.recordedDistance, item.serverViewDistance)} chunks</span>
                      <span aria-hidden="true">·</span>
                      <span>{formatDuration(item.durationSeconds)}</span>
                      <span aria-hidden="true">·</span>
                      <span>{item.storageMb.toFixed(1)} MB</span>
                    </div>
                  </div>
                  <div className="flex items-center gap-2 shrink-0">
                    <button
                      type="button"
                      onClick={() => onPlay(item)}
                      className="mc-start-btn px-3.5 py-1.5 rounded-md text-xs font-semibold text-white flex items-center gap-1.5 cursor-pointer"
                    >
                      <Play className="w-3.5 h-3.5 fill-white" />
                      Play
                    </button>
                    <button
                      type="button"
                      onClick={() => onDelete(item.id)}
                      className="px-2.5 py-1.5 rounded-md bg-[#261233] border border-[#7c3aed]/60 hover:bg-[#3d1747] text-xs text-white cursor-pointer"
                      aria-label={`Delete ${item.displayName}`}
                    >
                      <Trash2 className="w-3.5 h-3.5" />
                    </button>
                  </div>
                </div>
              ))
            )}
          </div>
        ) : (
          <div className="p-4 sm:p-5 flex-1 overflow-y-auto grid grid-cols-1 md:grid-cols-12 gap-4 items-stretch">
            {/* Player-Perspective Chunk Reconstruction Diagram */}
            <div className="md:col-span-7 rounded-[10px] bg-[#0c0616] border border-[#7c3aed]/60 p-4 flex flex-col items-center justify-center relative min-h-[220px]">
              <svg viewBox="0 0 240 240" className="w-full max-w-[230px] aspect-square">
                {/* 32-chunk max guide ring */}
                <circle
                  cx="120"
                  cy="120"
                  r="104"
                  fill={irisShadersOn ? '#2d1654' : '#1b102d'}
                  fillOpacity="0.45"
                  stroke="#7c3aed"
                  strokeDasharray="4 4"
                  strokeWidth="1"
                />
                {/* Actual captured distant chunk radius */}
                <circle
                  cx="120"
                  cy="120"
                  r={(effectiveReplayChunks / 32) * 104}
                  fill={irisShadersOn ? '#5b21b6' : '#3b1c6d'}
                  fillOpacity="0.45"
                  stroke="#c084fc"
                  strokeWidth="1.8"
                />
                {/* Recorded player perspective FOV cone (strictly locked to player) */}
                <g transform={`rotate(${angleDeg} 120 120)`}>
                  <path
                    d="M120 120 L84 26 A100 100 0 0 1 156 26 Z"
                    fill="#d8b4fe"
                    fillOpacity={irisShadersOn ? '0.26' : '0.16'}
                  />
                </g>
                {/* Live 2-chunk gameplay render ring */}
                <circle
                  cx="120"
                  cy="120"
                  r={Math.max(10, (activeReplay.gameplayDistance / 32) * 104)}
                  fill="#a855f7"
                  fillOpacity="0.35"
                  stroke="#f5f0fb"
                  strokeWidth="1.5"
                />
                {/* Player dot */}
                <circle cx="120" cy="120" r="4.5" fill="#ffffff" />
              </svg>
              <div className="mt-2 flex flex-wrap justify-center gap-3 text-[11px] text-[#cbbde0] tabular-nums">
                <span>Gameplay: {activeReplay.gameplayDistance}ch</span>
                <span aria-hidden="true">·</span>
                <span>Reconstructed: {effectiveReplayChunks}ch</span>
                <span aria-hidden="true">·</span>
                <span>Player Perspective Only</span>
              </div>
            </div>

            {/* Playback Controls & Stats */}
            <div className="md:col-span-5 flex flex-col justify-between gap-3">
              <div className="space-y-2.5 text-xs text-[#e5dbf4] tabular-nums">
                <div className="p-3 rounded-lg bg-[#1a0f2c] mc-inner-card space-y-1.5">
                  <div className="flex justify-between">
                    <span className="text-[#b8a5d4]">World</span>
                    <span className="font-medium text-white">{activeReplay.worldName}</span>
                  </div>
                  <div className="flex justify-between">
                    <span className="text-[#b8a5d4]">Unique Chunks</span>
                    <span className="font-medium text-white">{activeReplay.uniqueChunks}</span>
                  </div>
                  <div className="flex justify-between">
                    <span className="text-[#b8a5d4]">Block Changes</span>
                    <span className="font-medium text-white">{activeReplay.blockChanges}</span>
                  </div>
                  <div className="flex justify-between">
                    <span className="text-[#b8a5d4]">Entity Frames</span>
                    <span className="font-medium text-white">{activeReplay.entityFrames}</span>
                  </div>
                  <div className="flex justify-between">
                    <span className="text-[#b8a5d4]">Archive Size</span>
                    <span className="font-medium text-white">{activeReplay.storageMb.toFixed(1)} MB</span>
                  </div>
                </div>

                <button
                  type="button"
                  onClick={() => setIrisShadersOn((s) => !s)}
                  className="w-full px-3 py-2 rounded-lg bg-[#1a0f2c] border border-[#7c3aed]/60 hover:bg-[#271642] flex items-center justify-between text-xs cursor-pointer"
                >
                  <span>Iris Shaders (26.2)</span>
                  <span className="flex items-center gap-1 font-semibold text-[#d8b4fe]">
                    {irisShadersOn && <Check className="w-3.5 h-3.5" />}
                    {irisShadersOn ? 'Active' : 'Off'}
                  </span>
                </button>
              </div>

              <div className="space-y-2.5">
                <div className="flex items-center gap-2 text-[11px] font-mono tabular-nums text-[#cbbde0]">
                  <span>{formatDuration(progressSec)}</span>
                  <input
                    type="range"
                    min={0}
                    max={activeReplay.durationSeconds}
                    value={progressSec}
                    onChange={(e) => setProgressSec(Number(e.target.value))}
                    className="flex-1 accent-[#a855f7] cursor-pointer"
                    aria-label="Replay timeline"
                  />
                  <span>{formatDuration(activeReplay.durationSeconds)}</span>
                </div>
                <div className="flex items-center gap-2">
                  <button
                    type="button"
                    onClick={() => setPlaying((p) => !p)}
                    className="flex-1 mc-start-btn py-2 rounded-md text-xs font-semibold text-white flex items-center justify-center gap-1.5 cursor-pointer"
                  >
                    {playing ? (
                      <>
                        <Pause className="w-3.5 h-3.5" />
                        Pause
                      </>
                    ) : (
                      <>
                        <Play className="w-3.5 h-3.5 fill-white" />
                        Resume
                      </>
                    )}
                  </button>
                  <button
                    type="button"
                    onClick={onBackToList}
                    className="px-4 py-2 rounded-md bg-[#0d0618] border border-[#7c3aed]/60 text-xs text-[#cbbde0] hover:text-white cursor-pointer"
                  >
                    Done
                  </button>
                </div>
              </div>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
