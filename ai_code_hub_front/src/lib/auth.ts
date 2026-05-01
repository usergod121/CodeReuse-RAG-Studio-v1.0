import { cookies } from "next/headers";
import { redirect } from "next/navigation";

export const AUTH_COOKIE_NAME = "ai_code_hub_token";

export type SessionUser = {
  userId: string;
  name: string;
  email: string;
  username: string;
  nickname: string;
  token: string;
};

type CurrentUserResponse = {
  id: number;
  username: string;
  email: string;
  nickname: string;
};

type Result<T> = {
  code: number;
  message: string;
  data: T;
};

const API_BASE_URL = process.env.NEXT_PUBLIC_API_BASE_URL?.replace(/\/$/, "") || "http://127.0.0.1:8123";

export async function fetchCurrentUser(token: string): Promise<CurrentUserResponse | null> {
  const response = await fetch(`${API_BASE_URL}/api/v1/auth/me`, {
    method: "GET",
    headers: {
      Authorization: `Bearer ${token}`,
    },
    cache: "no-store",
  });

  if (!response.ok) {
    return null;
  }

  const result = (await response.json()) as Result<CurrentUserResponse>;
  if (result.code !== 0 || !result.data) {
    return null;
  }

  return result.data;
}

export async function getSessionUser(): Promise<SessionUser | null> {
  const cookieStore = await cookies();
  const token = cookieStore.get(AUTH_COOKIE_NAME)?.value;

  if (!token) {
    return null;
  }

  const user = await fetchCurrentUser(token);
  if (!user) {
    return null;
  }

  return {
    userId: String(user.id),
    name: user.nickname || user.username,
    email: user.email,
    username: user.username,
    nickname: user.nickname,
    token,
  };
}

export async function requireSessionUser(): Promise<SessionUser> {
  const user = await getSessionUser();

  if (!user) {
    redirect("/login");
  }

  return user;
}
