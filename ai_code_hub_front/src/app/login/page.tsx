import Link from "next/link";
import { redirect } from "next/navigation";
import { GlassCard } from "@/components/ui/glass-card";
import { GravityButton } from "@/components/ui/gravity-button";
import { getSessionUser } from "@/lib/auth";
import { loginAction } from "./actions";

const errorMessageMap: Record<string, string> = {
  missing: "请输入账号和密码。",
  invalid: "账号或密码错误，或账号已被禁用。",
  network: "服务暂时不可用，请稍后再试。",
};

export default async function LoginPage({
  searchParams,
}: {
  searchParams: Promise<{ error?: string; registered?: string }>;
}) {
  const [user, params] = await Promise.all([getSessionUser(), searchParams]);

  if (user) {
    redirect("/");
  }

  const errorMessage = params.error ? errorMessageMap[params.error] ?? "登录失败，请重试。" : null;
  const successMessage = params.registered === "1" ? "注册成功，请使用新账号登录。" : null;

  return (
    <div className="flex min-h-screen items-center justify-center px-6 py-12">
      <GlassCard className="w-full max-w-md p-8">
        <div className="space-y-3">
          <div className="inline-flex rounded-full border border-white/8 bg-white/[0.035] px-3 py-1 text-xs text-slate-400">
            AI Code Hub
          </div>
          <h1 className="text-3xl font-semibold text-slate-100">登录</h1>
          <p className="text-sm leading-7 text-slate-400">使用用户名或邮箱登录，进入工作台与代码资产能力模块。</p>
        </div>

        <form action={loginAction} className="mt-8 space-y-4">
          <div className="space-y-2">
            <label className="text-sm text-slate-400">账号</label>
            <input
              name="account"
              type="text"
              placeholder="用户名或邮箱"
              className="w-full rounded-xl border border-white/8 bg-[#0d1117]/82 px-4 py-3 text-sm text-slate-100 outline-none placeholder:text-slate-600 focus:border-white/12"
            />
          </div>

          <div className="space-y-2">
            <label className="text-sm text-slate-400">密码</label>
            <input
              name="password"
              type="password"
              placeholder="请输入密码"
              className="w-full rounded-xl border border-white/8 bg-[#0d1117]/82 px-4 py-3 text-sm text-slate-100 outline-none placeholder:text-slate-600 focus:border-white/12"
            />
          </div>

          {successMessage ? <div className="text-sm text-emerald-300">{successMessage}</div> : null}
          {errorMessage ? <div className="text-sm text-red-300">{errorMessage}</div> : null}

          <div className="pt-2">
            <button type="submit" className="w-full">
              <GravityButton className="w-full">进入工作台</GravityButton>
            </button>
          </div>
        </form>

        <div className="mt-6 text-sm text-slate-400">
          还没有账号？
          <Link href="/register" className="ml-2 text-slate-200 transition-colors hover:text-white">
            去注册
          </Link>
        </div>
      </GlassCard>
    </div>
  );
}
