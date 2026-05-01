"use client";

import { Bell, Command, LogOut, Search } from "lucide-react";
import { useRouter } from "next/navigation";
import { useState, useTransition } from "react";
import { logoutAction } from "@/app/login/actions";

export function Topbar() {
  const router = useRouter();
  const [query, setQuery] = useState("");
  const [isPending, startTransition] = useTransition();

  function submitSearch() {
    const trimmed = query.trim();
    if (!trimmed) {
      return;
    }
    router.push(`/search?query=${encodeURIComponent(trimmed)}`);
  }

  return (
    <header className="sticky top-0 z-30 border-b border-white/8 bg-[#0d1117]/88 px-4 py-4 backdrop-blur-sm sm:px-6 lg:px-8">
      <div className="flex items-center justify-between gap-4">
        <div>
          <p className="text-xs uppercase tracking-[0.28em] text-slate-500">AI Code Hub</p>
          <h2 className="mt-2 text-xl font-semibold text-slate-100 sm:text-2xl">让团队代码资产可搜、可懂、可改、可复用</h2>
        </div>

        <div className="hidden items-center gap-3 lg:flex">
          <form
            action={(formData) => {
              const nextQuery = String(formData.get("query") ?? "").trim();
              if (!nextQuery) {
                return;
              }
              router.push(`/search?query=${encodeURIComponent(nextQuery)}`);
            }}
            className="flex min-w-[360px] items-center gap-3 rounded-2xl border border-white/10 bg-[#11161d] px-4 py-3 text-sm text-slate-400 transition-colors focus-within:border-slate-500/60"
          >
            <Search className="size-4 shrink-0" />
            <input
              name="query"
              value={query}
              onChange={(event) => setQuery(event.target.value)}
              placeholder="搜索资产与能力"
              className="min-w-0 flex-1 bg-transparent text-sm text-slate-100 outline-none placeholder:text-slate-500"
            />
            <button
              type="submit"
              onClick={submitSearch}
              className="rounded-lg border border-white/10 bg-[#0d1117] px-2 py-1 text-xs text-slate-400 transition-colors hover:bg-white/[0.05]"
            >
              <Command className="mr-1 inline size-3" />K
            </button>
          </form>
          <button className="rounded-xl border border-white/8 bg-[#161b22]/78 p-3 text-slate-400 transition-colors hover:bg-white/[0.05] hover:text-slate-100">
            <Bell className="size-4" />
          </button>
          <button
            type="button"
            onClick={() => startTransition(() => logoutAction())}
            disabled={isPending}
            className="inline-flex items-center gap-2 rounded-xl border border-white/8 bg-[#161b22]/78 px-4 py-3 text-sm text-slate-300 transition-colors hover:bg-white/[0.05] hover:text-slate-100 disabled:cursor-not-allowed disabled:opacity-60"
          >
            <LogOut className="size-4" />
            {isPending ? "退出中..." : "退出登录"}
          </button>
        </div>
      </div>
    </header>
  );
}
