"use client";

import { useSearchParams } from "next/navigation";
import { useState } from "react";
import { Copy, WandSparkles } from "lucide-react";
import { CodeWindow } from "@/components/ui/code-window";
import { GlassCard } from "@/components/ui/glass-card";

const defaultContext = "目标项目使用 Spring Boot 2.6 + Java 11，请保留现有 Result 返回结构，补充清晰的分层职责和必要的异常处理。";

type AdaptMeta = {
  taskId?: string;
  assetId?: number;
  assetName?: string;
};

export default function AdaptPage() {
  const searchParams = useSearchParams();
  const [assetId, setAssetId] = useState(searchParams.get("assetId") ?? "");
  const [projectContext, setProjectContext] = useState(defaultContext);
  const [output, setOutput] = useState("");
  const [message, setMessage] = useState("输入资产 ID 和目标项目上下文后，调用真实模块四 SSE 接口生成适配代码。");
  const [meta, setMeta] = useState<AdaptMeta | null>(null);
  const [isStreaming, setIsStreaming] = useState(false);

  async function handleAdapt() {
    const numericAssetId = Number(assetId);
    if (!Number.isInteger(numericAssetId) || numericAssetId <= 0) {
      setMessage("请输入有效的资产 ID。");
      return;
    }
    const context = projectContext.trim();
    if (!context) {
      setMessage("请输入目标项目上下文。");
      return;
    }

    setOutput("");
    setMeta(null);
    setIsStreaming(true);
    setMessage("正在连接智能适配接口...");

    try {
      const response = await fetch("/api/adapt/stream", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ assetId: numericAssetId, projectContext: context, preferFullCode: true }),
      });

      if (!response.ok || !response.body) {
        setMessage(`适配请求失败：${response.status}`);
        return;
      }

      setMessage("正在生成适配结果...");
      await readSse(response.body);
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "适配失败。");
    } finally {
      setIsStreaming(false);
    }
  }

  async function readSse(body: ReadableStream<Uint8Array>) {
    const reader = body.getReader();
    const decoder = new TextDecoder();
    let buffer = "";

    while (true) {
      const { value, done } = await reader.read();
      if (done) {
        break;
      }
      buffer += decoder.decode(value, { stream: true });
      const events = buffer.split("\n\n");
      buffer = events.pop() ?? "";
      events.forEach(handleSseEvent);
    }

    if (buffer.trim()) {
      handleSseEvent(buffer);
    }
  }

  function handleSseEvent(raw: string) {
    const lines = raw.split("\n");
    const event = lines.find((line) => line.startsWith("event:"))?.slice("event:".length).trim();
    const data = lines.filter((line) => line.startsWith("data:")).map((line) => line.slice("data:".length).trim()).join("\n");
    if (!event || !data) {
      return;
    }

    const payload = JSON.parse(data) as Record<string, unknown>;
    if (event === "meta") {
      setMeta(payload as AdaptMeta);
      setMessage(`已创建适配任务 ${(payload.taskId as string) ?? ""}`);
    } else if (event === "delta") {
      setOutput((current) => current + String(payload.text ?? ""));
    } else if (event === "done") {
      setMessage(`适配完成，任务 ${(payload.taskId as string) ?? ""}`);
    } else if (event === "error") {
      setMessage(String(payload.message ?? "适配失败。"));
    }
  }

  async function handleCopy() {
    if (output) {
      await navigator.clipboard.writeText(output);
      setMessage("已复制适配结果。");
    }
  }

  return (
    <div className="mx-auto grid max-w-6xl gap-6 xl:grid-cols-[0.88fr_1.12fr]">
      <div className="space-y-6">
        <GlassCard title="参考资产" eyebrow="完整源码适配">
          <div className="space-y-4">
            <label className="block text-sm text-slate-400">
              资产 ID
              <input
                value={assetId}
                onChange={(event) => setAssetId(event.target.value)}
                className="mt-2 w-full rounded-xl border border-white/8 bg-[#0d1117]/72 px-4 py-3 text-slate-100 outline-none placeholder:text-slate-600"
                placeholder="例如：1"
              />
            </label>
            <p className="text-sm leading-7 text-slate-500">
              模块四会通过资产 ID 读取后端保存的完整源码，不使用搜索页命中的单个片段作为改写输入。
            </p>
            {meta?.assetName ? (
              <div className="rounded-xl border border-white/8 bg-[#0d1117]/72 px-4 py-3 text-sm text-slate-300">
                当前任务资产：{meta.assetName}
              </div>
            ) : null}
          </div>
        </GlassCard>

        <GlassCard title="适配要求" eyebrow="目标项目">
          <textarea
            value={projectContext}
            onChange={(event) => setProjectContext(event.target.value)}
            className="min-h-44 w-full resize-none rounded-xl border border-white/8 bg-[#0d1117]/72 px-4 py-3 text-sm leading-7 text-slate-100 outline-none placeholder:text-slate-600"
            placeholder="描述目标项目技术栈、分层规范、异常处理、日志、命名风格等要求"
          />
          <button
            type="button"
            onClick={handleAdapt}
            disabled={isStreaming}
            className="mt-4 inline-flex h-11 w-full items-center justify-center gap-2 rounded-xl border border-white/12 bg-slate-100 px-4 text-sm font-medium text-slate-950 transition-colors hover:bg-white disabled:pointer-events-none disabled:opacity-50"
          >
            <WandSparkles className="size-4" />{isStreaming ? "适配中" : "开始智能适配"}
          </button>
          <div className="mt-4 rounded-xl border border-white/8 bg-[#0d1117]/58 px-4 py-3 text-sm text-slate-400">
            {message}
          </div>
        </GlassCard>
      </div>

      <GlassCard title="改写结果" eyebrow={meta?.taskId ? `Task ${meta.taskId}` : "SSE adaptation"}>
        <div className="flex items-center justify-between">
          <div className="text-sm text-slate-500">{output ? "已接收真实适配输出" : "等待生成适配后的代码"}</div>
          <button
            type="button"
            onClick={handleCopy}
            disabled={!output}
            className="inline-flex h-10 items-center justify-center gap-2 rounded-xl border border-white/8 bg-white/[0.035] px-3 text-sm text-slate-200 transition-colors hover:border-white/12 hover:bg-white/[0.06] disabled:pointer-events-none disabled:opacity-50"
          >
            <Copy className="size-4" />复制
          </button>
        </div>
        <div className="mt-5">
          <CodeWindow code={output || "// 适配结果会在这里实时显示"} />
        </div>
      </GlassCard>
    </div>
  );
}
