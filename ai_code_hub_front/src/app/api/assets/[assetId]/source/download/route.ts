import { cookies } from "next/headers";
import { NextRequest } from "next/server";
import { AUTH_COOKIE_NAME } from "@/lib/auth";
import { appConfig } from "@/lib/config";

type RouteContext = {
  params: Promise<{ assetId: string }>;
};

export async function GET(_request: NextRequest, context: RouteContext) {
  const cookieStore = await cookies();
  const token = cookieStore.get(AUTH_COOKIE_NAME)?.value;

  if (!token) {
    return Response.json({ message: "unauthorized" }, { status: 401 });
  }

  const { assetId } = await context.params;
  const response = await fetch(`${appConfig.apiBaseUrl}/assets/${assetId}/source/download`, {
    method: "GET",
    headers: {
      Authorization: `Bearer ${token}`,
    },
    cache: "no-store",
  });

  if (!response.body) {
    return Response.json({ message: `download request failed: ${response.status}` }, { status: response.status });
  }

  return new Response(response.body, {
    status: response.status,
    headers: {
      "Content-Type": response.headers.get("Content-Type") ?? "text/plain; charset=utf-8",
      "Content-Disposition": response.headers.get("Content-Disposition") ?? `attachment; filename="asset-${assetId}.txt"`,
      "Cache-Control": "no-store",
    },
  });
}
