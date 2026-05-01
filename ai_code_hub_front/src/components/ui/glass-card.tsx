import Link from "next/link";
import { ArrowUpRight } from "lucide-react";
import { cn } from "@/lib/utils";

export function GlassCard({
  className,
  title,
  eyebrow,
  children,
  href,
}: {
  className?: string;
  title?: string;
  eyebrow?: string;
  children: React.ReactNode;
  href?: string;
}) {
  const content = (
    <div
      className={cn(
        "group relative overflow-hidden rounded-2xl border border-white/8 bg-[#161b22]/72 p-5 shadow-[0_10px_34px_rgba(0,0,0,0.24)] ring-1 ring-white/[0.025]",
        className
      )}
    >
      <div className="absolute inset-x-0 top-0 h-px bg-linear-to-r from-transparent via-white/18 to-transparent" />
      {(eyebrow || title) && (
        <div className="mb-5 flex items-start justify-between gap-4">
          <div>
            {eyebrow ? <p className="text-xs uppercase tracking-[0.24em] text-slate-500">{eyebrow}</p> : null}
            {title ? <h3 className="mt-2 text-lg font-semibold text-slate-100">{title}</h3> : null}
          </div>
          {href ? (
            <div className="rounded-lg border border-white/8 bg-white/[0.035] p-2 text-slate-400 transition-colors group-hover:text-slate-100">
              <ArrowUpRight className="size-4" />
            </div>
          ) : null}
        </div>
      )}
      {children}
    </div>
  );

  return href ? <Link href={href} prefetch>{content}</Link> : content;
}
