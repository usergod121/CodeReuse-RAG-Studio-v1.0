import { AlertCircle, ArrowRight, FileCode2, LoaderCircle, Search, WandSparkles } from "lucide-react";
import type { WorkbenchOverview } from "@/types";
import { CodeWindow } from "@/components/ui/code-window";
import { GlassCard } from "@/components/ui/glass-card";
import { GravityButton } from "@/components/ui/gravity-button";
import { getWorkbenchOverview } from "@/lib/api/modules/workbench";

const steps = [
  { key: "upload", title: "上传资产", label: "沉淀可复用代码", icon: FileCode2 },
  { key: "search", title: "查找代码", label: "按需求找到资产", icon: Search },
  { key: "adapt", title: "改写适配", label: "适配当前项目", icon: WandSparkles },
] as const;

export default async function WorkbenchHome() {
  const overview = await getWorkbenchOverview().catch(() => null);

  if (!overview) {
    return <WorkbenchError />;
  }

  return <WorkbenchContent overview={overview} />;
}

function WorkbenchContent({ overview }: { overview: WorkbenchOverview }) {
  const primaryAction = overview.quickActions.find((item) => item.key === "search") ?? overview.quickActions[0];
  const secondaryAction = overview.quickActions.find((item) => item.key === "adapt") ?? overview.quickActions[1];
  const latestAsset = overview.recentAssets[0];
  const runningTask = overview.recentTasks.find((task) => task.status === "PROCESSING") ?? overview.recentTasks[0];

  return (
    <div className="mx-auto max-w-6xl space-y-6">
      <section className="grid min-h-[640px] items-center gap-8 lg:grid-cols-[0.92fr_1.08fr]">
        <div className="space-y-8">
          <div className="inline-flex rounded-full border border-white/8 bg-white/[0.035] px-3 py-1 text-xs text-slate-400">
            {overview.user.department}
          </div>

          <div className="space-y-2 rounded-2xl border border-white/8 bg-white/[0.035] p-4">
            <p className="text-xs text-slate-500">当前账号</p>
            <div className="flex flex-wrap items-end justify-between gap-3">
              <div>
                <div className="text-xl font-semibold text-slate-100">你好，{overview.user.name}</div>
                <div className="mt-1 text-sm text-slate-500">继续沉淀和复用团队代码资产。</div>
              </div>
              <div className="rounded-full border border-white/8 px-3 py-1 text-xs text-slate-400">{overview.user.department}</div>
            </div>
          </div>

          <div className="space-y-5">
            <h1 className="max-w-3xl text-5xl font-semibold tracking-[-0.055em] text-slate-100 sm:text-6xl lg:text-7xl">
              Find reusable code. Adapt it. Ship faster.
            </h1>
            <p className="max-w-xl text-base leading-7 text-slate-400">
              最近运行中任务 {overview.metrics.runningTaskCount} 个，累计沉淀 {overview.metrics.assetCount} 个代码资产。
            </p>
          </div>

          <div className="flex flex-wrap gap-3">
            <GravityButton href={primaryAction?.path} disabled={!primaryAction}>
              {primaryAction?.title ?? "开始使用"} <ArrowRight className="size-4" />
            </GravityButton>
            <GravityButton href={secondaryAction?.path} variant="ghost" disabled={!secondaryAction}>
              {secondaryAction?.title ?? "查看更多"}
            </GravityButton>
          </div>
        </div>

        <div className="relative">
          <div className="absolute -inset-6 rounded-[32px] bg-blue-500/6 blur-3xl" />
          <CodeWindow code={latestAsset?.summary ?? "暂无最近资产摘要"} className="relative" wrap />
        </div>
      </section>

      <section className="grid gap-4 md:grid-cols-3">
        {steps.map((step, index) => {
          const Icon = step.icon;
          const action = overview.quickActions.find((item) => item.key === step.key);
          return (
            <GlassCard key={step.title} className="p-4">
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-3">
                  <div className="flex size-9 items-center justify-center rounded-lg border border-white/8 bg-[#0d1117] text-slate-300">
                    <Icon className="size-4" />
                  </div>
                  <div>
                    <div className="text-sm font-medium text-slate-100">{step.title}</div>
                    <div className="text-xs text-slate-500">{action?.title ?? step.label}</div>
                  </div>
                </div>
                <span className="text-xs text-slate-600">0{index + 1}</span>
              </div>
            </GlassCard>
          );
        })}
      </section>

      <section className="grid gap-4 md:grid-cols-4">
        <MetricCard title="沉淀资产" value={overview.metrics.assetCount} />
        <MetricCard title="我的上传" value={overview.metrics.myUploadCount} />
        <MetricCard title="团队复用" value={overview.metrics.teamReuseCount} />
        <MetricCard title="运行任务" value={overview.metrics.runningTaskCount} />
      </section>

      <section className="grid gap-4 lg:grid-cols-[1.1fr_0.9fr]">
        <GlassCard title="最近任务" eyebrow={runningTask ? "处理中" : "暂无任务"}>
          {runningTask ? (
            <div className="space-y-4">
              <div>
                <div className="text-base font-medium text-slate-100">{runningTask.assetName}</div>
                <div className="mt-1 text-sm text-slate-500">{runningTask.currentStageDesc}</div>
              </div>
              <div className="h-1.5 overflow-hidden rounded-full bg-white/8">
                <div className="h-full rounded-full bg-linear-to-r from-[#58a6ff] to-[#7d8590]" style={{ width: `${runningTask.progress}%` }} />
              </div>
            </div>
          ) : (
            <div className="text-sm text-slate-500">暂无任务</div>
          )}
        </GlassCard>

        <GlassCard title="热门搜索" eyebrow="大家正在找">
          <div className="flex flex-wrap gap-2">
            {overview.recommendations.hotQueries.length > 0 ? (
              overview.recommendations.hotQueries.map((item) => (
                <span key={item} className="rounded-full border border-white/8 bg-[#0d1117]/72 px-3 py-1 text-xs text-slate-400">
                  {item}
                </span>
              ))
            ) : (
              <div className="text-sm text-slate-500">暂无推荐数据</div>
            )}
          </div>
        </GlassCard>
      </section>
    </div>
  );
}

function MetricCard({ title, value }: { title: string; value: number }) {
  return (
    <GlassCard className="p-4">
      <p className="text-xs text-slate-500">{title}</p>
      <div className="mt-3 text-2xl font-semibold text-slate-100">{value}</div>
    </GlassCard>
  );
}

function WorkbenchError() {
  return (
    <div className="mx-auto flex min-h-[70vh] max-w-3xl items-center justify-center px-6">
      <GlassCard className="w-full p-8">
        <div className="flex items-start gap-4">
          <div className="rounded-xl border border-red-400/15 bg-red-400/8 p-3 text-red-300">
            <AlertCircle className="size-5" />
          </div>
          <div className="space-y-3">
            <h1 className="text-2xl font-semibold text-slate-100">工作台暂时无法打开</h1>
            <p className="text-sm leading-7 text-slate-400">
              数据加载失败，请稍后刷新页面或联系管理员处理。
            </p>
            <div className="inline-flex items-center gap-2 text-sm text-slate-500">
              <LoaderCircle className="size-4" />正在等待服务恢复
            </div>
          </div>
        </div>
      </GlassCard>
    </div>
  );
}
