export function GlowBackground() {
  return (
    <div className="pointer-events-none fixed inset-0 overflow-hidden">
      <div className="absolute inset-0 bg-[linear-gradient(rgba(240,246,252,0.025)_1px,transparent_1px),linear-gradient(90deg,rgba(240,246,252,0.025)_1px,transparent_1px)] bg-[size:64px_64px] opacity-60" />
      <div className="absolute left-1/2 top-[-14rem] h-[26rem] w-[34rem] -translate-x-1/2 rounded-full bg-blue-500/8 blur-[120px]" />
      <div className="absolute bottom-[-12rem] right-[-8rem] h-[22rem] w-[26rem] rounded-full bg-violet-500/7 blur-[120px]" />
    </div>
  );
}
