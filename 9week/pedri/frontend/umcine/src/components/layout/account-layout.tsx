"use client";

import { useRouter } from "next/navigation";
import { useEffect, type ReactNode } from "react";
import { useAuthReady } from "@/app/providers";
import { useAuthStore } from "../../stores/auth-store";

export function AccountLayout({ children, guestOnly = false }: { children: ReactNode; guestOnly?: boolean }) {
  const router = useRouter();
  const hasHydrated = useAuthReady();
  const accessToken = useAuthStore((state) => state.accessToken);
  const redirectTo = guestOnly ? (accessToken ? "/" : null) : (accessToken ? null : "/login");

  useEffect(() => {
    if (hasHydrated && redirectTo) {
      router.replace(redirectTo);
    }
  }, [hasHydrated, redirectTo, router]);

  if (!hasHydrated || redirectTo) {
    return <main className="flex-1 p-6" role="status">로그인 상태를 확인하는 중이에요.</main>;
  }
  return children;
}
