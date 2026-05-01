import Link from "next/link";
import { redirect } from "next/navigation";
import { GlassCard } from "@/components/ui/glass-card";
import { GravityButton } from "@/components/ui/gravity-button";
import { getSessionUser } from "@/lib/auth";
import { registerAction } from "./actions";

const errorMessageMap: Record<string, string> = {
  missing: "请填写用户名、邮箱和密码。",
  username: "用户名已存在，请更换一个。",
  email: "邮箱已存在，请更换一个。",
  invalid: "注册失败，请检查输入后重试。",
  network: "服务暂时不可用，请稍后再试。",
};

export default async function RegisterPage({
  searchParams,
}: {
  searchParams: Promise<{ error?: string }>;
}) {
  const [user, params] = await Promise.all([getSessionUser(), searchParams]);

  if (user) {
    redirect("/");
  }

  const errorMessage = params.error ? errorMessageMap[params.error] ?? "注册失败，请重试。" : null;

  return (
    <div className="flex min-h-screen items-center justify-center px-6 py-12">
      <GlassCard className="w-full max-w-md p-8">
        <div className="space-y-3">
          <div className="inline-flex rounded-full border border-white/8 bg-white/[0.035] px-3 py-1 text-xs text-slate-400">
            AI Code Hub
          </div>
          <h1 className="text-3xl font-semibold text-slate-100">注册</h1>
          <p className="text-sm leading-7 text-slate-400">创建新账号后即可登录进入工作台。</p>
        </div>

        <form action={registerAction} className="mt-8 space-y-4">
          <div className="space-y-2">
            <label className="text-sm text-slate-400">用户名</label>
            <input
              name="username"
              type="text"
              placeholder="请输入用户名"
              className="w-full rounded-xl border border-white/8 bg-[#0d1117]/82 px-4 py-3 text-sm text-slate-100 outline-none placeholder:text-slate-600 focus:border-white/12"
            />
          </div>

          <div className="space-y-2">
            <label className="text-sm text-slate-400">邮箱</label>
            <input
              name="email"
              type="email"
              placeholder="you@company.com"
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

          <div className="space-y-2">
            <label className="text-sm text-slate-400">昵称</label>
            <input
              name="nickname"
              type="text"
              placeholder="可选，不填则默认用用户名"
              className="w-full rounded-xl border border-white/8 bg-[#0d1117]/82 px-4 py-3 text-sm text-slate-100 outline-none placeholder:text-slate-600 focus:border-white/12"
            />
          </div>

          {errorMessage ? <div className="text-sm text-red-300">{errorMessage}</div> : null}

          <div className="pt-2">
            <button type="submit" className="w-full">
              <GravityButton className="w-full">创建账号</GravityButton>
            </button>
          </div>
        </form>

        <div className="mt-6 text-sm text-slate-400">
          已有账号？
          <Link href="/login" className="ml-2 text-slate-200 transition-colors hover:text-white">
            去登录
          </Link>
        </div>
      </GlassCard>
    </div>
  );
}
