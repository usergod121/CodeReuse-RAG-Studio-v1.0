"use server";

import { cookies } from "next/headers";
import { AUTH_COOKIE_NAME } from "@/lib/auth";
import { appConfig } from "@/lib/config";
import type { AssetTask } from "@/types";

type ApiResult<T> = {
  code: number;
  message: string;
  data: T;
};

type UploadAssetResponse = {
  taskId: string;
};

type UploadAssetResult = {
  task: AssetTask | null;
  error?: string;
};

type BackendTaskStatus = "PENDING" | "PROCESSING" | "SUCCESS" | "FAILED" | "CANCELLED";

type BackendTask = {
  id?: string;
  taskId?: string;
  name?: string;
  assetName?: string;
  language?: string;
  owner?: string;
  ownerName?: string;
  progress?: number;
  status?: BackendTaskStatus | string;
  eta?: string;
  summary?: string;
  tags?: string[];
  currentStage?: string;
  currentStageDesc?: string;
  errorMessage?: string | null;
};

async function backendFetch<T>(path: string, init?: RequestInit): Promise<T> {
  const cookieStore = await cookies();
  const token = cookieStore.get(AUTH_COOKIE_NAME)?.value;

  if (!token) {
    throw new Error("请先登录后再提交资产。");
  }

  const response = await fetch(`${appConfig.apiBaseUrl}${path}`, {
    ...init,
    headers: {
      "Content-Type": "application/json",
      Authorization: `Bearer ${token}`,
      ...(init?.headers ?? {}),
    },
    cache: "no-store",
  });

  if (!response.ok) {
    throw new Error(`接口请求失败：${response.status}`);
  }

  const result = (await response.json()) as ApiResult<T>;
  if (result.code !== 0) {
    throw new Error(result.message || `接口返回失败：${result.code}`);
  }

  return result.data;
}

function toAssetTask(task: BackendTask): AssetTask {
  const status = task.status ?? "PROCESSING";
  const stageDesc = task.errorMessage || task.currentStageDesc || status;
  return {
    id: task.taskId ?? task.id ?? "TASK-UNKNOWN",
    name: task.assetName ?? task.name ?? "未命名代码资产",
    language: task.language ?? "Unknown",
    owner: task.ownerName ?? task.owner ?? "当前用户",
    progress: task.progress ?? 0,
    status: stageDesc,
    eta: status === "SUCCESS" ? "完成" : status === "FAILED" ? "失败" : "处理中",
    summary: task.summary ?? "暂无后端摘要。",
    tags: task.tags ?? [],
  };
}

function isTerminalStatus(task: BackendTask): boolean {
  return task.status === "SUCCESS" || task.status === "FAILED" || task.status === "CANCELLED";
}

function inferLanguage(assetName: string): string {
  const extension = assetName.split(".").pop()?.toLowerCase();
  if (extension === "ts" || extension === "tsx") return "TypeScript";
  if (extension === "js" || extension === "jsx") return "JavaScript";
  if (extension === "go") return "Go";
  if (extension === "py") return "Python";
  if (extension === "kt") return "Kotlin";
  return "Java";
}

export async function uploadAssetAction(code: string, fileName?: string): Promise<UploadAssetResult> {
  const normalizedCode = code.trim();

  if (!normalizedCode) {
    return { task: null, error: "请先粘贴代码内容。" };
  }

  try {
    const uploaded = await backendFetch<UploadAssetResponse>("/assets/upload", {
      method: "POST",
      body: JSON.stringify({
        assetName: fileName?.trim() || "PastedCode.java",
        language: inferLanguage(fileName?.trim() || "PastedCode.java"),
        codeContent: normalizedCode,
      }),
    });

    if (!uploaded.taskId) {
      return { task: null, error: "上传接口没有返回 taskId。" };
    }

    const task = await backendFetch<BackendTask>(`/assets/tasks/${uploaded.taskId}`);
    return { task: toAssetTask(task) };
  } catch (error) {
    return { task: null, error: error instanceof Error ? error.message : "资产上传失败。" };
  }
}

export async function getAssetTaskAction(taskId: string): Promise<UploadAssetResult & { done?: boolean }> {
  if (!taskId.trim()) {
    return { task: null, error: "缺少任务 ID。", done: true };
  }

  try {
    const task = await backendFetch<BackendTask>(`/assets/tasks/${taskId}`);
    return { task: toAssetTask(task), done: isTerminalStatus(task) };
  } catch (error) {
    return { task: null, error: error instanceof Error ? error.message : "任务查询失败。", done: true };
  }
}

export async function getLatestAssetTaskAction(): Promise<UploadAssetResult> {
  try {
    const payload = await backendFetch<BackendTask[] | { list?: BackendTask[] }>("/assets/tasks?pageNum=1&pageSize=1");
    const tasks = Array.isArray(payload) ? payload : payload.list ?? [];
    return { task: tasks[0] ? toAssetTask(tasks[0]) : null };
  } catch (error) {
    return { task: null, error: error instanceof Error ? error.message : "任务查询失败。" };
  }
}
