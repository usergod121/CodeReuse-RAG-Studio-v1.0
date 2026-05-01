import type { DashboardOverview } from "@/types";
import { apiFetch } from "@/lib/api/client";

export async function getDashboardOverview(): Promise<DashboardOverview> {
  return apiFetch<DashboardOverview>("/dashboard/overview");
}
