import React from 'react';
import { Download, Terminal, Cpu, HardDrive, ShieldCheck } from 'lucide-react';

const COMPAT_MATRIX = [
  { label: 'Minecraft Java Edition', value: '26.2 (Chaos Cubed)', note: 'Unobfuscated release; no Yarn/Mojang mappings block' },
  { label: 'Java Toolchain', value: 'JDK 25', note: 'Required minimum runtime & compiler target for 26.x' },
  { label: 'Fabric Loader', value: '0.20.1+', note: 'Latest stable loader for Minecraft 26.2' },
  { label: 'Fabric API', value: '0.161.2+26.2', note: 'Added via standard Gradle implementation config' },
  { label: 'Fabric Loom', value: '1.17.21 (non-remapping)', note: 'Plugin ID: net.fabricmc.fabric-loom' },
  { label: 'Gradle', value: '9.5.1', note: 'Matches Loom 1.17 & JDK 25 requirements' },
  { label: 'GUI Render Pipeline', value: 'GuiGraphicsExtractor', note: 'Screen.extractRenderState + RenderPipelines.GUI_TEXTURED' },
  { label: 'Iris Shaders & Sodium', value: 'Iris 1.11.2 / Sodium 0.9.1', note: 'Optional compatibility during replay reconstruction' },
];

const MIXIN_HOOKS = [
  {
    name: 'ClientPacketListenerMixin',
    target: 'ClientPacketListener',
    purpose: 'Captures real incoming chunk packets, block changes, entity spawns, world time, and server view-distance limits.',
  },
  {
    name: 'ClientChunkCacheMixin',
    target: 'ClientChunkCache',
    purpose: 'Expands client chunk cache radius safely during replay reconstruction without pinning extra gameplay chunks.',
  },
  {
    name: 'OptionsMixin',
    target: 'Options',
    purpose: 'Overrides effective render distance to 2 chunks while recording and lifts it to recorded distance during replay without mutating options.txt.',
  },
  {
    name: 'MinecraftMixin',
    target: 'Minecraft',
    purpose: 'Finalizes .frr archives cleanly on close or sudden Android process exit inside PojavLauncher.',
  },
];

export function ArchitectureView() {
  return (
    <div className="space-y-8">
      <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
        <div className="p-5 rounded-xl bg-[#10091b] border border-[#2d1a47] space-y-2">
          <Cpu className="w-5 h-5 text-[#c084fc]" />
          <h3 className="text-base font-semibold text-white">Low-RAM Heap Budget</h3>
          <p className="text-sm text-[#c4b4dc] leading-relaxed">
            Keeps only a bounded LRU window (default 48 compressed chunk blobs) in Java heap. Gameplay stays at 2 chunks while recording.
          </p>
        </div>
        <div className="p-5 rounded-xl bg-[#10091b] border border-[#2d1a47] space-y-2">
          <HardDrive className="w-5 h-5 text-[#c084fc]" />
          <h3 className="text-base font-semibold text-white">Non-Blocking Disk Cache</h3>
          <p className="text-sm text-[#c4b4dc] leading-relaxed">
            Background worker thread (`frr-io-worker`) compresses chunk columns at zlib level 1 (`BEST_SPEED`) and writes sequential `.frr` frames.
          </p>
        </div>
        <div className="p-5 rounded-xl bg-[#10091b] border border-[#2d1a47] space-y-2">
          <ShieldCheck className="w-5 h-5 text-[#c084fc]" />
          <h3 className="text-base font-semibold text-white">Honest View Limits</h3>
          <p className="text-sm text-[#c4b4dc] leading-relaxed">
            Tracks `ClientboundSetChunkCacheRadiusPacket`. Never marks a chunk as recorded until real packet bytes are written to disk.
          </p>
        </div>
      </div>

      {/* Minecraft 26.2 Compatibility Table */}
      <section className="rounded-xl bg-[#10091b] border border-[#2d1a47] overflow-hidden">
        <div className="px-5 py-3.5 border-b border-[#26153d]">
          <h3 className="text-sm font-semibold text-white">Verified Minecraft 26.2 Toolchain Matrix</h3>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead>
              <tr className="border-b border-[#26153d] text-xs text-[#9e89bf]">
                <th className="px-5 py-3 font-medium">Component</th>
                <th className="px-5 py-3 font-medium">Version / API</th>
                <th className="px-5 py-3 font-medium">Notes</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#1f1233]">
              {COMPAT_MATRIX.map((row) => (
                <tr key={row.label} className="hover:bg-[#170c26]">
                  <td className="px-5 py-3 text-white font-medium whitespace-nowrap">{row.label}</td>
                  <td className="px-5 py-3 font-mono text-xs text-[#d8b4fe] whitespace-nowrap">{row.value}</td>
                  <td className="px-5 py-3 text-xs text-[#c2b2db]">{row.note}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>

      {/* Mixin Architecture + FRR Container */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-4 items-stretch">
        <section className="lg:col-span-7 rounded-xl bg-[#10091b] border border-[#2d1a47] overflow-hidden">
          <div className="px-5 py-3.5 border-b border-[#26153d]">
            <h3 className="text-sm font-semibold text-white">Client Mixin Injection Hooks</h3>
          </div>
          <div className="divide-y divide-[#1f1233]">
            {MIXIN_HOOKS.map((m) => (
              <div key={m.name} className="px-5 py-3.5">
                <div className="flex flex-wrap items-center justify-between gap-2 mb-1">
                  <span className="font-mono text-xs font-semibold text-[#d8b4fe]">{m.name}</span>
                  <span className="font-mono text-[11px] text-[#9b86bc]">{m.target}</span>
                </div>
                <p className="text-xs text-[#c4b4dc] leading-relaxed">{m.purpose}</p>
              </div>
            ))}
          </div>
        </section>

        <section className="lg:col-span-5 rounded-xl bg-[#10091b] border border-[#2d1a47] p-5 flex flex-col justify-between">
          <div>
            <h3 className="text-sm font-semibold text-white mb-3">.frr Binary Container Format</h3>
            <pre className="p-3.5 rounded-lg bg-[#090411] border border-[#26153d] font-mono text-[11px] leading-relaxed text-[#dfd6ee] overflow-x-auto">{`Header (32 bytes):
  0x00  4B  Magic "FRR1" (0x46525231)
  0x04  2B  Format Version (1)
  0x06  2B  Flags (bit 0 = zlib)
  0x08  8B  Start Epoch Millis
  0x10  2B  Recording Distance (2..32)
  0x12  2B  Gameplay Distance (2..32)
  0x14  2B  Server View Distance Limit
  0x16 10B  Reserved

Frames (repeating):
  +0    1B  Type (CHUNK / BLOCK / POSE...)
  +1    4B  Tick Offset
  +5    4B  Payload Length
  +9    NB  Payload Bytes (zlib level 1)
  +9+N  4B  CRC32 Checksum`}</pre>
          </div>
          <p className="text-xs text-[#a591c4] mt-3">
            Strictly player perspective only: no free camera, keyframing, or camera path tracks are stored.
          </p>
        </section>
      </div>
    </div>
  );
}

interface GuideViewProps {
  onDownloadJar: () => void;
  onDownloadZip: () => void;
}

export function PojavGuideView({ onDownloadJar, onDownloadZip }: GuideViewProps) {
  return (
    <div className="space-y-6">
      <div className="p-5 rounded-xl bg-[#180d29] border border-[#6d28d9]/60 flex flex-wrap items-center justify-between gap-4">
        <div className="space-y-1 max-w-2xl">
          <h3 className="text-base font-semibold text-white">Compiled JAR Ready for PojavLauncher</h3>
          <p className="text-sm text-[#cfc0e6]">
            Compiled cleanly with OpenJDK 25, Gradle 9.5.1, Fabric Loom 1.17.21, Fabric Loader 0.20.1, and Fabric API 0.161.2+26.2. Install the JAR directly or grab the complete Gradle source project ZIP.
          </p>
        </div>
        <div className="flex flex-wrap items-center gap-2.5">
          <button
            type="button"
            onClick={onDownloadJar}
            className="mc-start-btn px-5 py-2.5 rounded-lg text-sm font-semibold text-white flex items-center gap-2 cursor-pointer whitespace-nowrap"
          >
            <Download className="w-4 h-4" />
            Download JAR (179 KB)
          </button>
          <button
            type="button"
            onClick={onDownloadZip}
            className="px-4 py-2.5 rounded-lg bg-[#1d1130] border border-[#4c3078] hover:bg-[#2a1945] text-sm font-medium text-white flex items-center gap-2 cursor-pointer whitespace-nowrap"
          >
            <Download className="w-4 h-4" />
            Source ZIP (162 KB)
          </button>
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-4 items-stretch">
        <section className="p-5 rounded-xl bg-[#10091b] border border-[#2d1a47] space-y-3">
          <div className="flex items-center gap-2 text-white font-semibold text-sm">
            <Terminal className="w-4 h-4 text-[#c084fc]" />
            Build Locally (JDK 25 + Gradle 9.5.1)
          </div>
          <ol className="space-y-2.5 text-sm text-[#cbbde0] list-decimal list-inside">
            <li>Extract <span className="font-mono text-xs text-white">far-recording-26.2-project.zip</span>.</li>
            <li>Ensure JDK 25 and Gradle 9.5.1 are installed on your machine or Termux environment.</li>
            <li>Run the build command in the project root:</li>
          </ol>
          <pre className="p-3 rounded-lg bg-[#090411] border border-[#26153d] font-mono text-xs text-[#d8b4fe] overflow-x-auto">
            gradle build --no-daemon
          </pre>
          <p className="text-xs text-[#a591c4]">
            Output JAR: <span className="font-mono text-white">build/libs/far-recording-26.2-1.0.0.jar</span>
          </p>
        </section>

        <section className="p-5 rounded-xl bg-[#10091b] border border-[#2d1a47] space-y-3">
          <h4 className="text-white font-semibold text-sm">Build via GitHub Actions (No PC Required)</h4>
          <ol className="space-y-2.5 text-sm text-[#cbbde0] list-decimal list-inside">
            <li>Create a GitHub repository and upload the extracted project files (including <span className="font-mono text-xs text-white">.github/workflows/build.yml</span>).</li>
            <li>Open the <strong>Actions</strong> tab and run <strong>Build Far Recording (MC 26.2 Fabric)</strong>.</li>
            <li>GitHub provisions JDK 25 + Gradle 9.5.1 automatically and uploads <span className="font-mono text-xs text-white">far-recording-26.2-fabric-jar</span>.</li>
            <li>Download the artifact directly onto your Android phone.</li>
          </ol>
        </section>
      </div>

      <section className="p-5 rounded-xl bg-[#10091b] border border-[#2d1a47] space-y-4">
        <h4 className="text-white font-semibold text-sm">PojavLauncher (Android) Installation Steps</h4>
        <ol className="space-y-2.5 text-sm text-[#cbbde0] list-decimal list-inside">
          <li>Open PojavLauncher, install or select a <strong>Fabric Loader 0.19.3+</strong> profile for <strong>Minecraft 26.2</strong>, and choose the <strong>Java 25</strong> runtime.</li>
          <li>Place these JARs into <span className="font-mono text-xs text-white">Android/data/net.kdt.pojavlaunch/files/.minecraft/mods/</span>:
            <ul className="mt-2 ml-6 space-y-1 font-mono text-xs text-[#e5dbf4] list-disc">
              <li>far-recording-26.2-1.0.0.jar</li>
              <li>fabric-api-0.161.2+26.2.jar</li>
              <li>sodium-fabric-0.9.1+mc26.2.jar (optional, required for Iris)</li>
              <li>iris-fabric-1.11.2+mc26.2.jar (optional, shader replays)</li>
            </ul>
          </li>
          <li>Recommended JVM flags for low-end Android devices:
            <pre className="mt-2 p-3 rounded-lg bg-[#090411] border border-[#26153d] font-mono text-xs text-[#d8b4fe] overflow-x-auto">
              -XX:+UseG1GC -XX:+UnlockExperimentalVMOptions -XX:G1NewSizePercent=20 -XX:MaxGCPauseMillis=50
            </pre>
          </li>
          <li>Launch Minecraft 26.2 and press <strong>F</strong> (rebindable in <strong>Controls → Far Recording</strong>) to open the menu. Use <strong>ANGLE</strong> or <strong>Vulkan</strong> renderer with lite shaders during replay.</li>
        </ol>
      </section>
    </div>
  );
}
