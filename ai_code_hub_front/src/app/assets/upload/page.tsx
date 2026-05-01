"use client";

import { DragEvent, useEffect, useState } from "react";
import { motion } from "framer-motion";
import { FileUp } from "lucide-react";
import { CodeWindow } from "@/components/ui/code-window";
import { GlassCard } from "@/components/ui/glass-card";
import { GravityButton } from "@/components/ui/gravity-button";
import type { AssetTask } from "@/types";
import { getAssetTaskAction, uploadAssetAction } from "./actions";

export default function UploadPage() {
  const [code, setCode] = useState("public class DemoService {\n  public String hello() {\n    return \"hello ai code hub\";\n  }\n}");
  const [activeTask, setActiveTask] = useState<AssetTask | null>(null);
  const [message, setMessage] = useState("提交后可以查看资产处理状态。");
  const [fileName, setFileName] = useState<string | null>(null);
  const [isDragging, setIsDragging] = useState(false);
  const [pollingTaskId, setPollingTaskId] = useState<string | null>(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  useEffect(() => {
    if (!pollingTaskId) {
      return;
    }

    let cancelled = false;
    const timer = window.setInterval(async () => {
      const result = await getAssetTaskAction(pollingTaskId);
      if (cancelled) {
        return;
      }
      if (result.task) {
        setActiveTask(result.task);
        setMessage(result.done ? "资产处理完成。" : "资产正在后台处理中。");
      }
      if (result.error) {
        setMessage(result.error);
      }
      if (result.done || result.error) {
        setPollingTaskId(null);
      }
    }, 3000);

    return () => {
      cancelled = true;
      window.clearInterval(timer);
    };
  }, [pollingTaskId]);

  function readFile(file: File) {
    const reader = new FileReader();
    reader.onload = () => {
      const content = typeof reader.result === "string" ? reader.result : "";
      setCode(content);
      setFileName(file.name);
      setMessage("文件已读取，确认内容后即可提交。");
      setPollingTaskId(null);
      setActiveTask(null);
    };
    reader.onerror = () => {
      setMessage("文件读取失败，请重新选择文件。");
    };
    reader.readAsText(file);
  }

  function handleDrop(event: DragEvent<HTMLDivElement>) {
    event.preventDefault();
    setIsDragging(false);
    const file = event.dataTransfer.files[0];
    if (file) {
      readFile(file);
    }
  }

  function handleDragOver(event: DragEvent<HTMLDivElement>) {
    event.preventDefault();
    setIsDragging(true);
  }

  function handleDragLeave() {
    setIsDragging(false);
  }

  async function handleSubmit() {
    if (isSubmitting) {
      return;
    }

    setIsSubmitting(true);
    const result = await uploadAssetAction(code, fileName ?? undefined);
    setActiveTask(result.task);
    setPollingTaskId(result.task?.id ?? null);
    setMessage(result.error ?? "资产已提交，正在后台异步处理。");
    setIsSubmitting(false);
  }

  return (
    <div className="mx-auto grid max-w-6xl gap-6 xl:grid-cols-[minmax(0,0.94fr)_minmax(0,1.06fr)]">
      <GlassCard title="上传资产" eyebrow="代码入库">
        <div className="space-y-5">
          <div
            onDrop={handleDrop}
            onDragOver={handleDragOver}
            onDragLeave={handleDragLeave}
            className={`rounded-2xl border border-dashed p-6 transition-colors ${isDragging ? "border-blue-300/40 bg-blue-400/8" : "border-white/10 bg-[#0d1117]/72"}`}
          >
            <div className="flex items-center gap-4">
              <div className="rounded-xl border border-white/8 bg-white/[0.04] p-3 text-slate-300">
                <FileUp className="size-5" />
              </div>
              <div>
                <h2 className="text-lg font-semibold text-slate-100">拖拽或粘贴代码</h2>
                <p className="mt-1 text-sm text-slate-500">拖入代码文件，或直接在下方粘贴内容。</p>
                {fileName ? <p className="mt-2 max-w-full truncate text-xs text-slate-400">已读取：{fileName}</p> : null}
              </div>
            </div>
          </div>

          <textarea
            value={code}
            onChange={(event) => setCode(event.target.value)}
            className="max-h-[360px] min-h-[260px] w-full resize-y overflow-auto rounded-2xl border border-white/8 bg-[#0d1117]/82 p-5 font-mono text-sm leading-6 text-slate-200 outline-none placeholder:text-slate-600 focus:border-white/12"
          />

          <div className="sticky bottom-4 z-10 rounded-2xl border border-white/8 bg-[#161b22]/90 p-2 backdrop-blur">
            <button type="button" onClick={handleSubmit} disabled={isSubmitting} className="w-full">
              <GravityButton disabled={isSubmitting} className="w-full">{isSubmitting ? "提交中..." : "提交资产"}</GravityButton>
            </button>
          </div>
        </div>
      </GlassCard>

      <div className="space-y-6">
        <GlassCard title="处理状态" eyebrow={activeTask ? activeTask.eta : "Ready"}>
          {activeTask ? (
            <div className="rounded-2xl border border-white/8 bg-[#0d1117]/72 p-5">
              <div className="flex items-center justify-between gap-4">
                <div>
                  <div className="text-lg font-semibold text-slate-100">{activeTask.name}</div>
                  <div className="mt-1 text-sm text-slate-500">{activeTask.progress}%</div>
                </div>
                <div className="text-sm text-slate-500">{activeTask.status}</div>
              </div>
              {pollingTaskId ? <div className="mt-4 text-xs text-slate-500">正在每 3 秒轮询任务状态：{pollingTaskId}</div> : null}
              <div className="mt-5 h-1.5 overflow-hidden rounded-full bg-white/8">
                <motion.div
                  className="h-full rounded-full bg-linear-to-r from-[#58a6ff] to-[#7d8590]"
                  initial={{ width: 0 }}
                  animate={{ width: `${activeTask.progress}%` }}
                />
              </div>
            </div>
          ) : (
            <div className="rounded-2xl border border-white/8 bg-[#0d1117]/72 p-5 text-sm leading-7 text-slate-500">
              {message}
            </div>
          )}
        </GlassCard>

        <GlassCard title="资产说明" eyebrow="Summary">
          <div className="space-y-4">
            <p className="text-sm leading-7 text-slate-300">{activeTask?.summary ?? "暂无资产说明。"}</p>
            {activeTask ? (
              <div className="flex flex-wrap gap-2">
                {activeTask.tags.map((tag) => (
                  <span key={tag} className="rounded-full border border-white/8 bg-[#0d1117]/72 px-3 py-1 text-xs text-slate-400">
                    {tag}
                  </span>
                ))}
              </div>
            ) : null}
            <CodeWindow code={code} />
          </div>
        </GlassCard>
      </div>
    </div>
  );
}
