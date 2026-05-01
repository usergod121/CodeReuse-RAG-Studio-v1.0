"use server";

import type { SearchHistoryItem, SearchResult, AssetFeedbackSummary } from "@/types";
import { proxyApiFetch } from "@/lib/api/server-client";

type SearchHybridRequest = {
  query: string;
  language?: string;
  department?: string;
  tags?: string[];
  pageNum?: number;
  pageSize?: number;
};

type SearchHybridResponse = {
  searchId: string;
  list: SearchResult[];
  total: number;
  pageNum: number;
  pageSize: number;
};

type SearchActionResult = {
  payload: SearchHybridResponse | null;
  error?: string;
};

export async function searchHybridAction(request: SearchHybridRequest): Promise<SearchActionResult> {
  const query = request.query.trim();
  if (!query) {
    return { payload: null, error: "请输入搜索需求。" };
  }

  try {
    const payload = await proxyApiFetch<SearchHybridResponse>("/search/hybrid", {
      method: "POST",
      body: JSON.stringify({
        ...request,
        query,
        pageNum: request.pageNum ?? 1,
        pageSize: request.pageSize ?? 10,
      }),
    });
    return { payload };
  } catch (error) {
    return { payload: null, error: error instanceof Error ? error.message : "检索失败。" };
  }
}

export async function recordSearchClickAction(searchId: string, query: string, assetId: number, rankNo: number) {
  try {
    await proxyApiFetch<void>("/search/click", {
      method: "POST",
      body: JSON.stringify({ searchId, query, assetId, rankNo }),
    });
  } catch {
  }
}

export async function getSearchHistoryAction(limit = 8): Promise<SearchHistoryItem[]> {
  try {
    return await proxyApiFetch<SearchHistoryItem[]>(`/search/history?limit=${limit}`);
  } catch {
    return [];
  }
}

export async function voteAssetAction(assetId: number): Promise<AssetFeedbackSummary> {
  return proxyApiFetch<AssetFeedbackSummary>(`/assets/${assetId}/vote`, {
    method: "POST",
    body: JSON.stringify({ feedbackType: "LIKE" }),
  });
}

export async function reuseAssetAction(assetId: number): Promise<AssetFeedbackSummary> {
  return proxyApiFetch<AssetFeedbackSummary>(`/assets/${assetId}/reuse`, {
    method: "POST",
    body: JSON.stringify({ reuseSource: "SEARCH" }),
  });
}
