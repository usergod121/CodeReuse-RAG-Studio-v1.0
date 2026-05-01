"use client";

import { useEffect, useState } from "react";
import { Area, AreaChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import { Crown } from "lucide-react";
import { GlassCard } from "@/components/ui/glass-card";
import type { DashboardOverview } from "@/types";

const ranges = [
  { label: "7D", value: "7d" },
  { label: "30D", value: "30d" },
  { label: "90D", value: "90d" },
] as const;

export default function DashboardPage() {
  const [overview, setOverview] = useState<DashboardOverview | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [range, setRange] = useState<(typeof ranges)[number]["value"]>("7d");

  useEffect(() => {
    let cancelled = false;
    fetch(`/api/dashboard/overview?range=${range}`, { cache: "no-store" })
      .then(async (response) => {
        const result = await response.json();
        if (!response.ok || result.code !== 0) {
          throw new Error(result.message || `加载失败：${response.status}`);
        }
        if (!cancelled) {
          setOverview(result.data as DashboardOverview);
        }
      })
      .catch((reason) => {
        if (!cancelled) {
          setError(reason instanceof Error ? reason.message : "加载看板失败。");
        }
      });
    return () => {
      cancelled = true;
    };
  }, [range]);

  if (error) {
    return <div className="rounded-[28px] border border-rose-400/20 bg-rose-400/10 px-6 py-5 text-sm text-rose-100">{error}</div>;
  }

  if (!overview) {
    return <div className="rounded-[28px] border border-white/6 bg-[#11161d] px-6 py-5 text-sm text-slate-500">加载中</div>;
  }

  return (
    <div className="space-y-6">
      <section className="grid gap-4 md:grid-cols-2 xl:grid-cols-4">
        {overview.metrics.map((metric) => (
          <GlassCard key={metric.title}>
            <p className="text-sm text-slate-500">{metric.title}</p>
            <div className="mt-3 text-3xl font-semibold text-slate-100">{metric.value}</div>
            <p className="mt-3 text-sm text-slate-400">{metric.detail}</p>
          </GlassCard>
        ))}
      </section>

      <section className="grid gap-6 xl:grid-cols-[1.15fr_0.85fr]">
        <GlassCard title="趋势" eyebrow={range.toUpperCase()}>
          <div className="mb-4 flex flex-wrap gap-2">
            {ranges.map((item) => {
              const active = item.value === range;
              return (
                <button
                  key={item.value}
                  type="button"
                  onClick={() => setRange(item.value)}
                  className={`rounded-full border px-3 py-1.5 text-xs transition-colors ${active ? "border-sky-400/30 bg-sky-400/10 text-sky-100" : "border-white/8 bg-[#0d1117]/72 text-slate-400 hover:bg-white/[0.05]"}`}
                >
                  {item.label}
                </button>
              );
            })}
          </div>
          <div className="h-[360px] min-w-0 rounded-xl border border-white/8 bg-[#0d1117]/78 p-4">
            <ResponsiveContainer width="100%" height="100%">
              <AreaChart data={overview.trendData} margin={{ top: 10, right: 10, left: -20, bottom: 0 }}>
                <defs>
                  <linearGradient id="reuse" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="5%" stopColor="#58a6ff" stopOpacity={0.28} />
                    <stop offset="95%" stopColor="#58a6ff" stopOpacity={0} />
                  </linearGradient>
                  <linearGradient id="upload" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="5%" stopColor="#8b949e" stopOpacity={0.24} />
                    <stop offset="95%" stopColor="#8b949e" stopOpacity={0} />
                  </linearGradient>
                </defs>
                <CartesianGrid stroke="rgba(255,255,255,0.06)" vertical={false} />
                <XAxis dataKey="name" stroke="rgba(230,237,243,0.4)" tickLine={false} axisLine={false} />
                <YAxis stroke="rgba(230,237,243,0.4)" tickLine={false} axisLine={false} />
                <Tooltip contentStyle={{ background: "rgba(13,17,23,0.96)", border: "1px solid rgba(255,255,255,0.08)", borderRadius: 14, color: "#fff" }} />
                <Area type="monotone" dataKey="reuse" stroke="#58a6ff" fill="url(#reuse)" strokeWidth={2.5} />
                <Area type="monotone" dataKey="upload" stroke="#8b949e" fill="url(#upload)" strokeWidth={2.5} />
              </AreaChart>
            </ResponsiveContainer>
          </div>
        </GlassCard>

        <GlassCard title="热门资产" eyebrow="Top">
          <div className="space-y-3">
            {overview.hotAssets.length > 0 ? overview.hotAssets.map((asset) => (
              <div key={asset.assetId} className="flex items-center gap-4 rounded-xl border border-white/8 bg-[#0d1117]/72 p-4">
                <div className="flex size-10 items-center justify-center rounded-xl bg-amber-400/8 text-amber-200">
                  <Crown className="size-4" />
                </div>
                <div className="min-w-0 flex-1">
                  <div className="truncate font-semibold text-slate-100">{asset.assetName}</div>
                  <div className="mt-1 text-sm text-slate-500">{asset.department}</div>
                </div>
                <div className="text-right">
                  <div className="font-semibold text-slate-100">{asset.reuseCount}</div>
                  <div className="text-xs text-slate-500">复用</div>
                </div>
              </div>
            )) : <div className="text-sm text-slate-500">暂无热门资产</div>}
          </div>
        </GlassCard>
      </section>

      <section className="grid gap-6 xl:grid-cols-3">
        <GlassCard title="热搜" eyebrow="Queries">
          <div className="flex flex-wrap gap-3">
            {overview.hotQueries.length > 0 ? overview.hotQueries.map((word) => (
              <span key={word} className="rounded-full border border-white/8 bg-[#0d1117]/72 px-4 py-2 text-sm text-slate-300">{word}</span>
            )) : <div className="text-sm text-slate-500">暂无搜索统计</div>}
          </div>
        </GlassCard>

        <GlassCard title="洞察" eyebrow="Signals">
          <div className="space-y-4 text-sm leading-7 text-slate-300">
            <p>当前平台已沉淀 {overview.metrics[0]?.value ?? "0"} 个在线资产，累计复用 {overview.metrics[1]?.value ?? "0"} 次。</p>
            <p>热门搜索集中在 {overview.hotQueries.slice(0, 3).join("、") || "暂无高频主题"}，说明团队更关注这些能力沉淀。</p>
            <p>点赞与复用已进入 Redis 实时行为层，榜单与看板切换会更快响应。</p>
          </div>
        </GlassCard>
      </section>
    </div>
  );
}
