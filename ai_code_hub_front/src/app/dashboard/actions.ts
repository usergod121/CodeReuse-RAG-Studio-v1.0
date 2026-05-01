import type { DashboardOverview } from "@/types";
import { proxyApiFetch } from "@/lib/api/server-client";

export async function getDashboardOverviewAction(): Promise<DashboardOverview> {
  return proxyApiFetch<DashboardOverview>("/dashboard/overview");
}
