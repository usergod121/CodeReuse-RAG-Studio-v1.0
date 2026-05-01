import { cookies } from "next/headers";
import { AUTH_COOKIE_NAME } from "@/lib/auth";
import { appConfig } from "@/lib/config";

type ApiResult<T> = {
  code: number;
  message: string;
  data: T;
};

export async function proxyApiFetch<T>(path: string, init?: RequestInit): Promise<T> {
  const url = `${appConfig.apiBaseUrl}${path}`;
  const cookieStore = await cookies();
  const token = cookieStore.get(AUTH_COOKIE_NAME)?.value;
  const response = await fetch(url, {
    ...init,
    headers: {
      "Content-Type": "application/json",
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...(init?.headers ?? {}),
    },
    cache: "no-store",
  });

  if (!response.ok) {
    throw new Error(`Request failed: ${response.status}`);
  }

  const result = (await response.json()) as ApiResult<T>;
  if (result.code !== 0) {
    throw new Error(result.message || `Request failed: ${result.code}`);
  }

  return result.data;
}
