import React, { useMemo, useState } from 'react';
import { FileCode, Search, Copy, Check, Download } from 'lucide-react';
import { MOD_FILES, ModFileEntry } from '../data/modFiles';

interface SourceExplorerProps {
  onDownloadZip: () => void;
}

export function SourceExplorer({ onDownloadZip }: SourceExplorerProps) {
  const [query, setQuery] = useState('');
  const [selectedPath, setSelectedPath] = useState<string>(
    MOD_FILES.find((f) => f.name === 'FarRecordingScreen.java')?.path ||
      MOD_FILES[0].path
  );
  const [copied, setCopied] = useState(false);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) return MOD_FILES;
    return MOD_FILES.filter(
      (f) => f.path.toLowerCase().includes(q) || f.name.toLowerCase().includes(q)
    );
  }, [query]);

  const activeFile: ModFileEntry =
    MOD_FILES.find((f) => f.path === selectedPath) || MOD_FILES[0];

  const handleCopy = async () => {
    try {
      await navigator.clipboard.writeText(activeFile.content);
      setCopied(true);
      window.setTimeout(() => setCopied(false), 1800);
    } catch {
      // ignore clipboard errors
    }
  };

  return (
    <div className="grid grid-cols-1 lg:grid-cols-12 gap-4 items-stretch min-h-[600px]">
      {/* File Tree Sidebar */}
      <aside className="lg:col-span-4 xl:col-span-3 rounded-xl bg-[#10091b] border border-[#2d1a47] flex flex-col overflow-hidden">
        <div className="p-3 border-b border-[#26153d]">
          <div className="relative">
            <Search className="w-3.5 h-3.5 text-[#9882ba] absolute left-2.5 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Filter mod files..."
              className="w-full pl-8 pr-3 py-1.5 rounded-md bg-[#0a0512] border border-[#321e4f] text-xs text-white placeholder-[#7d689e] focus:outline-none focus:border-[#a855f7]"
            />
          </div>
          <div className="mt-2 flex items-center justify-between text-[11px] text-[#9b86bc] tabular-nums">
            <span>{filtered.length} files</span>
            <span>Minecraft 26.2 · Java 25</span>
          </div>
        </div>
        <div className="flex-1 overflow-y-auto p-1.5 max-h-[560px] space-y-0.5">
          {filtered.map((file) => {
            const active = file.path === activeFile.path;
            return (
              <button
                key={file.path}
                type="button"
                onClick={() => setSelectedPath(file.path)}
                className={`w-full text-left px-2.5 py-2 rounded-md transition-colors cursor-pointer flex items-start gap-2 ${
                  active
                    ? 'bg-[#281544] text-white'
                    : 'text-[#bfb0d6] hover:bg-[#190e2b] hover:text-white'
                }`}
              >
                <FileCode
                  className={`w-3.5 h-3.5 mt-0.5 shrink-0 ${
                    active ? 'text-[#c993ff]' : 'text-[#876fae]'
                  }`}
                />
                <div className="min-w-0 flex-1">
                  <div className="text-xs font-medium truncate">{file.name}</div>
                  <div className="text-[10px] text-[#8d78b0] truncate font-mono">
                    {file.path}
                  </div>
                </div>
              </button>
            );
          })}
        </div>
      </aside>

      {/* Code Viewer */}
      <section className="lg:col-span-8 xl:col-span-9 rounded-xl bg-[#0c0615] border border-[#2d1a47] flex flex-col overflow-hidden">
        <div className="flex flex-wrap items-center justify-between gap-3 px-4 py-2.5 border-b border-[#26153d] bg-[#120920]">
          <div className="min-w-0">
            <div className="text-xs font-semibold text-white font-mono truncate">
              {activeFile.path}
            </div>
            <div className="text-[11px] text-[#9b86bc] tabular-nums">
              {activeFile.lines} lines · {(activeFile.size / 1024).toFixed(1)} KB · {activeFile.language.toUpperCase()}
            </div>
          </div>
          <div className="flex items-center gap-2 shrink-0">
            <button
              type="button"
              onClick={handleCopy}
              className="px-3 py-1.5 rounded-md bg-[#1d1130] border border-[#3d2561] hover:bg-[#2a1945] text-xs font-medium text-white flex items-center gap-1.5 cursor-pointer whitespace-nowrap"
            >
              {copied ? (
                <>
                  <Check className="w-3.5 h-3.5 text-[#c993ff]" />
                  Copied
                </>
              ) : (
                <>
                  <Copy className="w-3.5 h-3.5" />
                  Copy File
                </>
              )}
            </button>
            <button
              type="button"
              onClick={onDownloadZip}
              className="px-3 py-1.5 rounded-md bg-[#6d28d9] hover:bg-[#7c3aed] text-xs font-medium text-white flex items-center gap-1.5 cursor-pointer whitespace-nowrap"
            >
              <Download className="w-3.5 h-3.5" />
              Download ZIP
            </button>
          </div>
        </div>

        <div className="flex-1 overflow-auto p-4 max-h-[600px]">
          <pre className="font-mono text-[12px] leading-[1.6] text-[#ebe4f7] whitespace-pre">
            {activeFile.content.split('\n').map((line, i) => (
              <div key={i} className="flex hover:bg-[#190e2b]/60 px-1 rounded">
                <span className="select-none w-10 pr-3 text-right text-[#67528a] tabular-nums shrink-0">
                  {i + 1}
                </span>
                <span>{line || ' '}</span>
              </div>
            ))}
          </pre>
        </div>
      </section>
    </div>
  );
}
