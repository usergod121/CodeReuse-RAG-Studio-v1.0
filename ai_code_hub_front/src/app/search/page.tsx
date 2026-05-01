"use client";

import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { useEffect, useMemo, useState, useTransition } from "react";
import { Copy, Download, Eye, Filter, Heart, Search, ShieldCheck, ThumbsUp, WandSparkles } from "lucide-react";
import { GlassCard } from "@/components/ui/glass-card";
import type { AssetDetail, AssetFeedbackSummary, SearchHistoryItem, SearchResult } from "@/types";
import { getSearchHistoryAction, recordSearchClickAction, reuseAssetAction, searchHybridAction, voteAssetAction } from "./actions";

const filters = [
  { label: "Java", request: { language: "Java" } },
  { label: "Spring Boot", request: { tags: ["Spring Boot"] } },
  { label: "支付平台组", request: { department: "支付平台组" } },
  { label: "高复用", request: { tags: ["高复用"] } },
  { label: "近 90 天", request: { tags: ["近 90 天"] } },
];

const PAGE_SIZE = 10;

export default function SearchPage() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const initialQuery = searchParams.get("query") || "有没有能同时支持符号检索和语义检索的代码？";
  const [query, setQuery] = useState(initialQuery);
  const [results, setResults] = useState<SearchResult[]>([]);
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [searchId, setSearchId] = useState<string | null>(null);
  const [total, setTotal] = useState(0);
  const [pageNum, setPageNum] = useState(1);
  const [activeFilters, setActiveFilters] = useState<string[]>([]);
  const [message, setMessage] = useState("");
  const [assetDetail, setAssetDetail] = useState<AssetDetail | null>(null);
  const [sourceError, setSourceError] = useState<string | null>(null);
  const [isSourceLoading, setIsSourceLoading] = useState(false);
  const [showFullSource, setShowFullSource] = useState(false);
  const [copyMessage, setCopyMessage] = useState<string | null>(null);
  const [historyItems, setHistoryItems] = useState<SearchHistoryItem[]>([]);
  const [feedbackSummary, setFeedbackSummary] = useState<AssetFeedbackSummary | null>(null);
  const [feedbackMessage, setFeedbackMessage] = useState<string | null>(null);
  const [isPending, startTransition] = useTransition();
  const selected = useMemo(() => results.find((item) => item.id === selectedId) ?? results[0] ?? null, [results, selectedId]);
  const totalPages = Math.max(1, Math.ceil(total / PAGE_SIZE));
  const selectedAssetId = selected?.assetId ?? null;
  const sourceBelongsToSelected = assetDetail?.assetId === selectedAssetId;
  const displayedCode = showFullSource && sourceBelongsToSelected ? assetDetail.codeContent : selected?.code ?? "";
  const effectiveQuery = searchParams.get("query") || query;
  const effectiveFeedbackSummary = feedbackSummary && feedbackSummary.assetId === selectedAssetId
    ? feedbackSummary
    : selectedAssetId == null
      ? null
      : {
          assetId: selectedAssetId,
          likeCount: 0,
          reportCount: 0,
          reuseCount: selected?.reuseCount ?? 0,
          liked: false,
          reported: false,
        };

  useEffect(() => {
    getSearchHistoryAction().then(setHistoryItems);
  }, []);

  useEffect(() => {
    if (searchParams.get("query")) {
      handleSearch(1, effectiveQuery);
    }
  }, []); // eslint-disable-line react-hooks/exhaustive-deps

  function buildRequest(nextPage: number, nextQuery = query) {
    const selectedFilters = filters.filter((filter) => activeFilters.includes(filter.label));
    const language = selectedFilters.find((filter) => filter.request.language)?.request.language;
    const department = selectedFilters.find((filter) => filter.request.department)?.request.department;
    const tags = selectedFilters.flatMap((filter) => filter.request.tags ?? []);
    return { query: nextQuery, language, department, tags, pageNum: nextPage, pageSize: PAGE_SIZE };
  }

  function handleSearch(nextPage = 1, nextQuery = query) {
    startTransition(async () => {
      const result = await searchHybridAction(buildRequest(nextPage, nextQuery));
      if (result.error) {
        setResults([]);
        setSelectedId(null);
        setSearchId(null);
        setTotal(0);
        setPageNum(1);
        setMessage(result.error);
        return;
      }
      const payload = result.payload;
      const nextResults = payload?.list ?? [];
      setResults(nextResults);
      setSelectedId(nextResults[0]?.id ?? null);
      setSearchId(payload?.searchId ?? null);
      setTotal(payload?.total ?? 0);
      setPageNum(payload?.pageNum ?? nextPage);
      setFeedbackMessage(null);
      setMessage(nextResults.length > 0 ? `找到 ${payload?.total ?? nextResults.length} 条结果` : "暂无结果");
      setHistoryItems(await getSearchHistoryAction());
    });
  }

  function handleSelect(result: SearchResult, index: number) {
    setSelectedId(result.id);
    setSourceError(null);
    setShowFullSource(false);
    setCopyMessage(null);
    if (searchId) {
      recordSearchClickAction(searchId, query, result.assetId, (pageNum - 1) * PAGE_SIZE + index + 1);
    }
  }

  async function handleViewSource() {
    if (!selected) {
      return;
    }
    if (sourceBelongsToSelected) {
      setShowFullSource(true);
      return;
    }

    setIsSourceLoading(true);
    setSourceError(null);
    setCopyMessage(null);
    try {
      const response = await fetch(`/api/assets/${selected.assetId}`, { cache: "no-store" });
      const result = await response.json();
      if (!response.ok || result.code !== 0) {
        throw new Error(result.message || `获取源码失败：${response.status}`);
      }
      setAssetDetail(result.data);
      setShowFullSource(true);
    } catch (error) {
      setSourceError(error instanceof Error ? error.message : "获取源码失败。");
    } finally {
      setIsSourceLoading(false);
    }
  }

  async function handleCopySource() {
    if (!sourceBelongsToSelected || !assetDetail?.codeContent) {
      return;
    }
    await navigator.clipboard.writeText(assetDetail.codeContent);
    setCopyMessage("源码已复制");
  }

  async function handleVote() {
    if (!selected) {
      return;
    }
    try {
      const wasLiked = effectiveFeedbackSummary?.liked;
      const summary = await voteAssetAction(selected.assetId);
      setFeedbackSummary(summary);
      setFeedbackMessage(wasLiked ? "已取消点赞" : "已点赞");
    } catch (error) {
      setFeedbackMessage(error instanceof Error ? error.message : "点赞失败");
    }
  }

  async function handleReuse() {
    if (!selected) {
      return;
    }
    try {
      const wasReused = effectiveFeedbackSummary?.reused;
      const summary = await reuseAssetAction(selected.assetId);
      setFeedbackSummary(summary);
      setFeedbackMessage(wasReused ? "已撤销复用" : "已复用");
    } catch (error) {
      setFeedbackMessage(error instanceof Error ? error.message : "复用失败");
    }
  }

  function handleFilterToggle(filter: string) {
    setActiveFilters((current) => current.includes(filter) ? current.filter((item) => item !== filter) : [...current, filter]);
  }

  return (
    <div className="space-y-6">
      <GlassCard>
        <div className="flex flex-col gap-5 lg:flex-row lg:items-center">
          <div className="flex-1">
            <p className="text-sm uppercase tracking-[0.24em] text-slate-500">Smart code search</p>
            <h1 className="mt-3 text-3xl font-semibold tracking-tight text-slate-100">不用记类名，用白话也能搜到代码。</h1>
          </div>
          <form
            onSubmit={(event) => {
              event.preventDefault();
              handleSearch(1);
            }}
            className="flex min-w-0 flex-1 items-center gap-3 rounded-2xl border border-white/8 bg-[#0d1117]/88 px-5 py-4 shadow-[inset_0_1px_0_rgba(255,255,255,0.03)]"
          >
            <Search className="size-5 shrink-0 text-slate-400" />
            <input
              value={query}
              onChange={(event) => setQuery(event.target.value)}
              className="min-w-0 flex-1 bg-transparent text-base text-slate-100 outline-none placeholder:text-slate-500"
              placeholder="描述你的开发需求"
            />
            <button
              type="submit"
              disabled={isPending}
              className="rounded-xl border border-white/10 bg-white/[0.06] px-4 py-2 text-sm text-slate-200 transition-colors hover:bg-white/[0.09] disabled:cursor-not-allowed disabled:opacity-50"
            >
              {isPending ? "检索中" : "检索"}
            </button>
          </form>
        </div>
        <div className="grid gap-3 md:grid-cols-3">
          {[
            { title: "自然语言", detail: "白话描述需求" },
            { title: "混合召回", detail: "语义 + 符号" },
            { title: "可复用结果", detail: "源码与结构直达" },
          ].map((stage) => (
            <div key={stage.title} className="rounded-2xl border border-white/6 bg-[#11161d] px-4 py-4 text-sm text-slate-300">
              <div className="font-medium text-slate-100">{stage.title}</div>
              <div className="mt-1 text-xs text-slate-500">{stage.detail}</div>
            </div>
          ))}
        </div>
        {message ? (
          <div className="rounded-2xl border border-white/6 bg-[#11161d] px-4 py-3 text-sm text-slate-400">
            {message}{total > 0 ? ` · 第 ${pageNum}/${totalPages} 页 · ${results.length} 条` : ""}
          </div>
        ) : null}
        {historyItems.length > 0 ? (
          <div className="mt-4 rounded-xl border border-white/8 bg-[#0d1117]/58 px-4 py-3">
            <div className="mb-3 text-xs uppercase tracking-[0.2em] text-slate-500">最近搜索</div>
            <div className="flex flex-wrap gap-2">
              {historyItems.map((item) => (
                <button
                  key={`${item.query}-${item.lastSearchedAt}`}
                  type="button"
                  onClick={() => {
                    setQuery(item.query);
                    router.push(`/search?query=${encodeURIComponent(item.query)}`);
                    handleSearch(1, item.query);
                  }}
                  className="rounded-full border border-white/8 bg-[#161b22]/72 px-3 py-1.5 text-xs text-slate-300 transition-colors hover:bg-white/[0.05]"
                >
                  {item.query}
                </button>
              ))}
            </div>
          </div>
        ) : null}
      </GlassCard>

      <div className="grid gap-6 xl:grid-cols-[250px_1fr_420px]">
        <GlassCard title="筛选" eyebrow="Filters">
          <div className="space-y-2.5">
            {filters.map((filter) => {
              const active = activeFilters.includes(filter.label);
              return (
                <button
                  key={filter.label}
                  type="button"
                  onClick={() => handleFilterToggle(filter.label)}
                  className={`flex w-full items-center gap-3 rounded-2xl border px-4 py-3 text-left text-sm transition-colors ${active ? "border-sky-400/30 bg-sky-400/10 text-sky-100 shadow-[0_0_0_1px_rgba(56,189,248,0.08)]" : "border-white/6 bg-[#11161d] text-slate-300 hover:border-white/10 hover:bg-[#151b23] hover:text-white"}`}
                >
                  <Filter className={`size-4 ${active ? "text-sky-300" : "text-slate-500"}`} /> {filter.label}
                </button>
              );
            })}
          </div>
        </GlassCard>

        <div className="space-y-4">
          {results.length > 0 ? (
            <>
              {results.map((result, index) => (
                <button
                  key={result.id}
                  type="button"
                  onClick={() => handleSelect(result, index)}
                  className={`w-full rounded-[28px] border p-5 text-left transition-colors ${selected?.id === result.id ? "border-white/10 bg-[#151b23] shadow-[0_12px_28px_rgba(0,0,0,0.22)]" : "border-white/6 bg-[#11161d] hover:border-white/10 hover:bg-[#151b23]"}`}
                >
                  <div className="flex flex-wrap items-start justify-between gap-4">
                    <div>
                      <div className="text-xl font-semibold text-slate-100">{result.title}</div>
                      <div className="mt-1 text-sm text-slate-500">资产 ID: {result.assetId} · {result.department} · {result.language}</div>
                    </div>
                    <div className="rounded-full border border-emerald-400/15 bg-emerald-400/8 px-3 py-1 text-sm text-emerald-300">
                      {result.trust}% 可信
                    </div>
                  </div>
                  <p className="mt-4 text-sm leading-6 text-slate-300">{result.summary}</p>
                  <div className="mt-4 flex flex-wrap gap-2">
                    {result.matchReason.map((reason) => (
                      <span key={reason} className="rounded-full border border-white/8 bg-[#0d1117]/76 px-3 py-1 text-xs text-slate-400">{reason}</span>
                    ))}
                  </div>
                </button>
              ))}
              <div className="flex items-center justify-between rounded-2xl border border-white/8 bg-[#161b22]/72 px-4 py-3 text-sm text-slate-400">
                <button
                  type="button"
                  onClick={() => handleSearch(pageNum - 1)}
                  disabled={isPending || pageNum <= 1}
                  className="rounded-xl border border-white/8 px-4 py-2 text-slate-200 transition-colors hover:bg-white/[0.05] disabled:cursor-not-allowed disabled:opacity-40"
                >
                  上一页
                </button>
                <span>第 {pageNum} / {totalPages} 页，共 {total} 条</span>
                <button
                  type="button"
                  onClick={() => handleSearch(pageNum + 1)}
                  disabled={isPending || pageNum >= totalPages}
                  className="rounded-xl border border-white/8 px-4 py-2 text-slate-200 transition-colors hover:bg-white/[0.05] disabled:cursor-not-allowed disabled:opacity-40"
                >
                  下一页
                </button>
              </div>
            </>
          ) : (
            <div className="rounded-[28px] border border-white/6 bg-[#11161d] p-6 text-sm leading-7 text-slate-500">
              暂无结果
            </div>
          )}
        </div>

        <GlassCard title="详情" eyebrow="Asset">
          {selected ? (
            <div className="space-y-5">
              <div className="rounded-[28px] border border-white/6 bg-[#11161d] p-5">
                <div className="flex flex-wrap items-center justify-between gap-3 text-sm text-slate-300">
                  <span className="inline-flex items-center gap-2 text-slate-200"><ShieldCheck className="size-4 text-emerald-300" />#{selected.assetId}</span>
                  <span className="inline-flex items-center gap-2 text-slate-400"><ThumbsUp className="size-4" />{effectiveFeedbackSummary?.reuseCount ?? selected.reuseCount}</span>
                </div>
                <div className="mt-4 grid gap-2 sm:grid-cols-2">
                  <Link
                    href={`/adapt?assetId=${selected.assetId}`}
                    className="inline-flex items-center justify-center gap-2 rounded-2xl border border-sky-400/20 bg-sky-400/10 px-4 py-2 text-sm text-sky-100 transition-colors hover:bg-sky-400/15"
                  >
                    <WandSparkles className="size-4" />适配
                  </Link>
                  <button
                    type="button"
                    onClick={handleViewSource}
                    disabled={isSourceLoading}
                    className="inline-flex items-center justify-center gap-2 rounded-2xl border border-white/10 bg-white/[0.04] px-4 py-2 text-sm text-slate-100 transition-colors hover:bg-white/[0.08] disabled:cursor-not-allowed disabled:opacity-50"
                  >
                    <Eye className="size-4" />{isSourceLoading ? "读取中" : "源码"}
                  </button>
                </div>
                <div className="mt-3 flex flex-wrap gap-2">
                  <button
                    type="button"
                    onClick={handleVote}
                    className={`inline-flex items-center gap-1.5 rounded-full border px-3 py-1.5 text-xs transition-colors ${effectiveFeedbackSummary?.liked ? "border-emerald-300/30 bg-emerald-400/18 text-emerald-100" : "border-emerald-400/18 bg-emerald-400/10 text-emerald-100 hover:bg-emerald-400/15"}`}
                  >
                    <Heart className="size-3.5" />{effectiveFeedbackSummary?.likeCount ?? 0}
                  </button>
                  <button
                    type="button"
                    onClick={handleReuse}
                    className={`inline-flex items-center gap-1.5 rounded-full border px-3 py-1.5 text-xs transition-colors ${effectiveFeedbackSummary?.reused ? "border-violet-300/30 bg-violet-400/18 text-violet-100" : "border-violet-400/18 bg-violet-400/10 text-violet-100 hover:bg-violet-400/15"}`}
                  >
                    <ThumbsUp className="size-3.5" />复用
                  </button>
                </div>
                {feedbackMessage ? <div className="mt-3 text-xs text-slate-400">{feedbackMessage}</div> : null}
              </div>
              <div>
                <div className="flex flex-wrap items-center justify-between gap-3">
                  <h4 className="font-semibold text-slate-100">{showFullSource && assetDetail ? "完整源码" : "命中片段"}</h4>
                  {sourceBelongsToSelected ? (
                    <div className="flex flex-wrap gap-2">
                      <button
                        type="button"
                        onClick={() => setShowFullSource((current) => !current)}
                        className="rounded-lg border border-white/10 px-3 py-1.5 text-xs text-slate-200 transition-colors hover:bg-white/[0.06]"
                      >
                        {showFullSource ? "显示命中片段" : "显示完整源码"}
                      </button>
                      <button
                        type="button"
                        onClick={handleCopySource}
                        className="inline-flex items-center gap-1.5 rounded-lg border border-white/10 px-3 py-1.5 text-xs text-slate-200 transition-colors hover:bg-white/[0.06]"
                      >
                        <Copy className="size-3.5" />复制源码
                      </button>
                      <a
                        href={`/api/assets/${selected.assetId}/source/download`}
                        className="inline-flex items-center gap-1.5 rounded-lg border border-white/10 px-3 py-1.5 text-xs text-slate-200 transition-colors hover:bg-white/[0.06]"
                      >
                        <Download className="size-3.5" />下载源码
                      </a>
                    </div>
                  ) : null}
                </div>
                {sourceError ? <div className="mt-3 rounded-xl border border-rose-400/20 bg-rose-400/10 px-4 py-3 text-sm text-rose-100">{sourceError}</div> : null}
                {copyMessage ? <div className="mt-3 rounded-xl border border-emerald-400/20 bg-emerald-400/10 px-4 py-3 text-sm text-emerald-100">{copyMessage}</div> : null}
                <pre className="mt-3 max-h-[360px] overflow-auto rounded-xl border border-white/8 bg-[#0d1117] p-4 font-mono text-xs leading-6 text-slate-100"><code>{displayedCode}</code></pre>
              </div>
              <div>
                <h4 className="font-semibold text-slate-100">结构树</h4>
                <div className="mt-3 rounded-xl border border-white/8 bg-[#0d1117]/78 p-4 font-mono text-sm leading-7 text-slate-300">
                  {selected.tree.length > 0 ? selected.tree.map((line) => <div key={line}>{line}</div>) : <div>暂无结构树</div>}
                </div>
              </div>
              <div>
                <h4 className="font-semibold text-slate-100">注意事项</h4>
                <ul className="mt-3 space-y-2 text-sm text-slate-300">
                  {selected.cautions.length > 0 ? selected.cautions.map((item) => <li key={item}>· {item}</li>) : <li>暂无注意事项</li>}
                </ul>
              </div>
            </div>
          ) : (
            <div className="rounded-xl border border-white/8 bg-[#0d1117]/78 p-4 text-sm leading-7 text-slate-400">
              选择结果后查看详情
            </div>
          )}
        </GlassCard>
      </div>
    </div>
  );
}
