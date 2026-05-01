"use server";

import { redirect } from "next/navigation";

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

function toRegisterError(code: number) {
  if (code === 400 || code === 40001) {
    return "missing";
  }
  if (code === 41001) {
    return "username";
  }
  if (code === 41002) {
    return "email";
  }
  return "invalid";
}

export async function registerAction(formData: FormData) {
  const username = String(formData.get("username") ?? "").trim();
  const email = String(formData.get("email") ?? "").trim();
  const password = String(formData.get("password") ?? "").trim();
  const nickname = String(formData.get("nickname") ?? "").trim();

  if (!username || !email || !password) {
    redirect("/register?error=missing");
  }

  let result: Result<CurrentUserResponse>;

  try {
    const response = await fetch(`${API_BASE_URL}/api/v1/auth/register`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        username,
        email,
        password,
        nickname,
      }),
      cache: "no-store",
    });

    result = (await response.json()) as Result<CurrentUserResponse>;
  } catch {
    redirect("/register?error=network");
  }

  if (result.code !== 0 || !result.data) {
    redirect(`/register?error=${toRegisterError(result.code)}`);
  }

  redirect("/login?registered=1");
}
