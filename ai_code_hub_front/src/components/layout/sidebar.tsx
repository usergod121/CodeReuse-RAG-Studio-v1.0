"use client";

import Link from "next/link";
import { memo } from "react";
import { usePathname } from "next/navigation";
import { Code2, DatabaseZap, LayoutDashboard, Search, Sparkles, UploadCloud } from "lucide-react";
import { navItems } from "@/lib/mock-data";
import { cn } from "@/lib/utils";

const iconMap = {
  "/": Sparkles,
  "/assets/upload": UploadCloud,
  "/search": Search,
  "/adapt": Code2,
  "/dashboard": LayoutDashboard,
} as const;

function SidebarComponent() {
  const pathname = usePathname();

  return (
    <aside className="sticky top-0 hidden h-screen w-72 shrink-0 border-r border-white/8 bg-[#0d1117]/86 px-5 py-6 lg:block">
      <div className="flex items-center gap-3 rounded-2xl border border-white/8 bg-white/[0.035] px-4 py-4 shadow-[0_8px_30px_rgba(0,0,0,0.28)]">
        <div className="flex size-11 items-center justify-center rounded-xl border border-white/10 bg-linear-to-br from-slate-100 to-slate-300 text-slate-950 shadow-sm">
          <DatabaseZap className="size-5" />
        </div>
        <div>
          <p className="text-sm text-slate-400">AI Code Hub</p>
          <h1 className="text-base font-semibold text-white">智能代码资产复用中枢</h1>
        </div>
      </div>

      <nav className="mt-8 space-y-1.5">
        {navItems.map((item) => {
          const Icon = iconMap[item.href as keyof typeof iconMap] ?? Sparkles;
          const active = pathname === item.href;

          return (
            <Link
              key={item.href}
              href={item.href}
              prefetch
              className={cn(
                "group flex items-start gap-3 rounded-xl border px-4 py-3 transition-colors duration-150",
                active
                  ? "border-white/12 bg-white/[0.06] text-white"
                  : "border-transparent bg-transparent text-slate-300 hover:border-white/8 hover:bg-white/[0.035] hover:text-white"
              )}
            >
              <div className={cn(
                "flex size-9 shrink-0 items-center justify-center rounded-lg border transition-colors",
                active ? "border-white/12 bg-white/[0.07] text-slate-100" : "border-white/8 bg-white/[0.03] text-slate-400 group-hover:text-slate-100"
              )}>
                <Icon className="size-4" />
              </div>
              <div className="min-w-0">
                <div className="font-medium">{item.title}</div>
                <div className="mt-1 text-xs leading-5 text-slate-500 group-hover:text-slate-400">
                  {item.description}
                </div>
              </div>
            </Link>
          );
        })}
      </nav>
    </aside>
  );
}

export const Sidebar = memo(SidebarComponent);
