/**
 * @license
 * SPDX-License-Identifier: Apache-2.0
 */

import React, { useState } from 'react';
import { Download } from 'lucide-react';
import { FarRecordingGuiReplica } from './components/FarRecordingGuiReplica';
import { SourceExplorer } from './components/SourceExplorer';
import { ArchitectureView, PojavGuideView } from './components/ArchitectureAndGuide';

type WorkspaceTab = 'gui' | 'source' | 'architecture' | 'guide';

const TABS: { id: WorkspaceTab; label: string }[] = [
  { id: 'gui', label: 'GUI Preview' },
  { id: 'source', label: 'Source Code' },
  { id: 'architecture', label: 'Architecture' },
  { id: 'guide', label: 'Pojav Guide' },
];

export default function App() {
  const [activeTab, setActiveTab] = useState<WorkspaceTab>('gui');

  const handleDownloadJar = () => {
    const link = document.createElement('a');
    link.href = '/assets/farrecording/far-recording-26.2-1.0.0.jar';
    link.download = 'far-recording-26.2-1.0.0.jar';
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
  };

  const handleDownloadZip = () => {
    const link = document.createElement('a');
    link.href = '/assets/farrecording/far-recording-26.2-project.zip';
    link.download = 'far-recording-26.2-project.zip';
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
  };

  return (
    <div className="min-h-screen bg-[#08050d] text-[#f3effa] flex flex-col">
      {/* Clean 3-Zone Top Bar */}
      <header className="sticky top-0 z-30 bg-[#08050d]/92 backdrop-blur-md border-b border-[#221436]">
        <div className="max-w-[1280px] mx-auto px-4 sm:px-6 h-16 flex items-center justify-between gap-8">
          <a
            href="#top"
            onClick={(e) => {
              e.preventDefault();
              setActiveTab('gui');
            }}
            className="mc-pixel text-base sm:text-lg text-[#d09eff] whitespace-nowrap shrink-0"
          >
            Far Recording
          </a>

          <nav className="flex items-center gap-5 sm:gap-7 overflow-x-auto">
            {TABS.map((tab) => {
              const isActive = activeTab === tab.id;
              return (
                <button
                  key={tab.id}
                  type="button"
                  onClick={() => setActiveTab(tab.id)}
                  className={`relative py-2 text-sm font-medium whitespace-nowrap shrink-0 transition-colors cursor-pointer ${
                    isActive
                      ? 'text-white'
                      : 'text-[#9e89bf] hover:text-[#e9dff7]'
                  }`}
                >
                  {tab.label}
                  {isActive && (
                    <span className="absolute inset-x-0 bottom-0 h-[2px] bg-[#a855f7] rounded-full" />
                  )}
                </button>
              );
            })}
          </nav>

          <button
            type="button"
            onClick={handleDownloadJar}
            className="hidden sm:flex items-center gap-2 px-4 py-2 rounded-lg bg-[#6d28d9] hover:bg-[#7c3aed] text-xs font-semibold text-white whitespace-nowrap shrink-0 cursor-pointer transition-colors"
          >
            <Download className="w-3.5 h-3.5" />
            Download Mod JAR
          </button>
        </div>
      </header>

      {/* Main Content */}
      <main id="top" className="flex-1 max-w-[1280px] w-full mx-auto px-4 sm:px-6 py-6 sm:py-8">
        <div className="mb-6 flex flex-wrap items-end justify-between gap-4">
          <div className="space-y-1">
            <h1 className="text-xl sm:text-2xl font-semibold text-white tracking-tight">
              {activeTab === 'gui' && 'Far Recording — Interactive GUI Replica'}
              {activeTab === 'source' && 'Minecraft 26.2 Fabric Mod Source Code'}
              {activeTab === 'architecture' && 'Recording Engine & Compatibility'}
              {activeTab === 'guide' && 'Build & PojavLauncher Installation'}
            </h1>
            <p className="text-sm text-[#a893c7]">
              Minecraft Java 26.2 · Fabric Loader 0.20.1 · Fabric API 0.161.2+26.2 · Java 25 · PojavLauncher Android
            </p>
          </div>
          <button
            type="button"
            onClick={handleDownloadJar}
            className="sm:hidden flex items-center gap-2 px-4 py-2 rounded-lg bg-[#6d28d9] text-xs font-semibold text-white whitespace-nowrap cursor-pointer"
          >
            <Download className="w-3.5 h-3.5" />
            Download Mod JAR
          </button>
        </div>

        {activeTab === 'gui' && <FarRecordingGuiReplica />}
        {activeTab === 'source' && <SourceExplorer onDownloadZip={handleDownloadZip} />}
        {activeTab === 'architecture' && <ArchitectureView />}
        {activeTab === 'guide' && <PojavGuideView onDownloadJar={handleDownloadJar} onDownloadZip={handleDownloadZip} />}
      </main>

      <footer className="border-t border-[#1d1130] py-5">
        <div className="max-w-[1280px] mx-auto px-4 sm:px-6 flex flex-wrap items-center justify-between gap-3 text-xs text-[#8f7ab0]">
          <span>Far Recording for Minecraft Java 26.2 (Fabric)</span>
          <span>Press F to toggle menu · ESC to close</span>
        </div>
      </footer>
    </div>
  );
}
