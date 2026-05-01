import type { WorkbenchOverview, WorkbenchTask } from "@/types";
import { apiFetch } from "@/lib/api/client";

export async function getWorkbenchOverview(): Promise<WorkbenchOverview> {
  return apiFetch<WorkbenchOverview>("/workbench/overview");
}

export async function getProcessingWorkbenchTasks(): Promise<WorkbenchTask[]> {
  const payload = await apiFetch<{ list: WorkbenchTask[] }>("/workbench/tasks?status=PROCESSING&pageNum=1&pageSize=20");
  return payload.list;
}
