import type { Metadata } from "next";
import { Geist, Geist_Mono } from "next/font/google";
import { headers } from "next/headers";
import { AppShell, PlainShell } from "@/components/layout/app-shell";
import { GlowBackground } from "@/components/ui/glow-background";
import "./globals.css";

const geistSans = Geist({
  variable: "--font-geist-sans",
  subsets: ["latin"],
});

const geistMono = Geist_Mono({
  variable: "--font-geist-mono",
  subsets: ["latin"],
});

export const metadata: Metadata = {
  title: "AI Code Hub",
  description: "智能代码资产复用平台",
};

export default async function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  const headerStore = await headers();
  const pathname = headerStore.get("x-current-path") || "";
  const isAuthPage = pathname.startsWith("/login") || pathname.startsWith("/register");

  return (
    <html lang="zh-CN" className={`${geistSans.variable} ${geistMono.variable} h-full antialiased`}>
      <body className="min-h-full overflow-x-hidden bg-[#0d1117] text-slate-100">
        <GlowBackground />
        {isAuthPage ? <PlainShell>{children}</PlainShell> : <AppShell>{children}</AppShell>}
      </body>
    </html>
  );
}
