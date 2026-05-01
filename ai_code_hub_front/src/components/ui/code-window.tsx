export function CodeWindow({ code, className, wrap = false }: { code: string; className?: string; wrap?: boolean }) {
  return (
    <div className={className}>
      <div className="min-w-0 overflow-hidden rounded-2xl border border-white/8 bg-[#0d1117] shadow-[0_12px_34px_rgba(0,0,0,0.25)]">
        <div className="flex items-center gap-2 border-b border-white/8 px-4 py-3">
          <span className="size-2.5 rounded-full bg-[#ff7b72]" />
          <span className="size-2.5 rounded-full bg-[#d29922]" />
          <span className="size-2.5 rounded-full bg-[#3fb950]" />
          <span className="ml-3 text-xs text-slate-500">asset.java</span>
        </div>
        <pre className={`max-h-[420px] max-w-full overflow-auto p-5 font-mono text-sm leading-7 text-slate-300 ${wrap ? "whitespace-pre-wrap break-words" : ""}`}><code>{code}</code></pre>
      </div>
    </div>
  );
}
