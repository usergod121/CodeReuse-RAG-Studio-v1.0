import type { SearchResult } from "@/types";
import { apiFetch } from "@/lib/api/client";

export type SearchHybridRequest = {
  query: string;
  language?: string;
  department?: string;
  tags?: string[];
  pageNum?: number;
  pageSize?: number;
};

export type SearchHybridPayload = {
  searchId: string;
  list: SearchResult[];
  total: number;
  pageNum: number;
  pageSize: number;
};

export async function getSearchResults(request: SearchHybridRequest): Promise<SearchHybridPayload> {
  return apiFetch<SearchHybridPayload>("/search/hybrid", {
    method: "POST",
    body: JSON.stringify({
      ...request,
      query: request.query.trim(),
      pageNum: request.pageNum ?? 1,
      pageSize: request.pageSize ?? 10,
    }),
  });
}
