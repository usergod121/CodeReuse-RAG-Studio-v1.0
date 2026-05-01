import type { AssetTask } from "@/types";
import { appConfig } from "@/lib/config";
import { apiFetch } from "@/lib/api/client";
import { assetTasks } from "@/lib/mock-data";

export async function getAssetTasks(): Promise<AssetTask[]> {
  if (appConfig.useMockData) {
    return assetTasks;
  }

  return apiFetch<AssetTask[]>("/assets/tasks");
}
