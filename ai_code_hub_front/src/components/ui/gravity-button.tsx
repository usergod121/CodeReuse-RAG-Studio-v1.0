"use client";

import { motion, useMotionValue, useSpring, useTransform } from "framer-motion";
import Link from "next/link";
import type { MouseEvent, ReactNode } from "react";
import { cn } from "@/lib/utils";

export function GravityButton({
  children,
  href,
  variant = "primary",
  className,
  disabled = false,
}: {
  children: ReactNode;
  href?: string;
  variant?: "primary" | "ghost";
  className?: string;
  disabled?: boolean;
}) {
  const x = useMotionValue(0);
  const y = useMotionValue(0);
  const springX = useSpring(x, { stiffness: 180, damping: 18, mass: 0.35 });
  const springY = useSpring(y, { stiffness: 180, damping: 18, mass: 0.35 });
  const glowX = useTransform(springX, (value) => `${50 + value * 1.4}%`);
  const glowY = useTransform(springY, (value) => `${50 + value * 1.4}%`);

  function handleMove(event: MouseEvent<HTMLElement>) {
    if (disabled) {
      return;
    }
    const rect = event.currentTarget.getBoundingClientRect();
    x.set((event.clientX - rect.left - rect.width / 2) / 8);
    y.set((event.clientY - rect.top - rect.height / 2) / 8);
  }

  function reset() {
    x.set(0);
    y.set(0);
  }

  const content = (
    <motion.span
      onMouseMove={handleMove}
      onMouseLeave={reset}
      onMouseDown={() => !disabled && y.set(3)}
      onMouseUp={reset}
      style={{ x: springX, y: springY }}
      className={cn(
        "relative inline-flex h-11 items-center justify-center overflow-hidden rounded-xl border px-4 text-sm font-medium transition-colors duration-200",
        variant === "primary"
          ? "border-white/12 bg-slate-100 text-slate-950 shadow-[0_8px_26px_rgba(255,255,255,0.08)] hover:bg-white"
          : "border-white/8 bg-white/[0.035] text-slate-200 hover:border-white/12 hover:bg-white/[0.06]",
        disabled && "pointer-events-none opacity-50",
        className
      )}
    >
      <motion.span
        className="pointer-events-none absolute size-24 rounded-full bg-white/18 blur-2xl"
        style={{ left: glowX, top: glowY, translateX: "-50%", translateY: "-50%" }}
      />
      <span className="relative inline-flex items-center gap-2">{children}</span>
    </motion.span>
  );

  return href && !disabled ? <Link href={href} prefetch>{content}</Link> : content;
}
