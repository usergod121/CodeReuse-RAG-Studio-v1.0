"use server";

import { cookies } from "next/headers";
import { redirect } from "next/navigation";
import { AUTH_COOKIE_NAME } from "@/lib/auth";

type CurrentUserResponse = {
  id: number;
  username: string;
  email: string;
  nickname: string;
};

type LoginResponse = {
  token: string;
  user: CurrentUserResponse;
};

type Result<T> = {
  code: number;
  message: string;
  data: T;
};

const API_BASE_URL = process.env.NEXT_PUBLIC_API_BASE_URL?.replace(/\/$/, "") || "http://127.0.0.1:8123";

export async function loginAction(formData: FormData) {
  const account = String(formData.get("account") ?? "").trim();
  const password = String(formData.get("password") ?? "").trim();

  if (!account || !password) {
    redirect("/login?error=missing");
  }

  let result: Result<LoginResponse>;

  try {
    const response = await fetch(`${API_BASE_URL}/api/v1/auth/login`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
      },
      body: JSON.stringify({ account, password }),
      cache: "no-store",
    });

    result = (await response.json()) as Result<LoginResponse>;
  } catch {
    redirect("/login?error=network");
  }

  if (result.code !== 0 || !result.data?.token) {
    const nextError = result.code === 40100 || result.code === 41004 || result.code === 41003 ? "invalid" : "network";
    redirect(`/login?error=${nextError}`);
  }

  const cookieStore = await cookies();
  cookieStore.set(AUTH_COOKIE_NAME, result.data.token, {
    httpOnly: true,
    sameSite: "lax",
    secure: false,
    path: "/",
    maxAge: 60 * 60 * 8,
  });

  redirect("/");
}

export async function logoutAction() {
  const cookieStore = await cookies();
  const token = cookieStore.get(AUTH_COOKIE_NAME)?.value;

  if (token) {
    try {
      await fetch(`${API_BASE_URL}/api/v1/auth/logout`, {
        method: "POST",
        headers: {
          Authorization: `Bearer ${token}`,
        },
        cache: "no-store",
      });
    } catch {
    }
  }

  cookieStore.delete(AUTH_COOKIE_NAME);
  redirect("/login");
}
