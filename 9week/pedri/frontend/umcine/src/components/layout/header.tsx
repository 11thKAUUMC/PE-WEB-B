"use client";

import { usePathname } from "next/navigation";
import Link from "next/link";
import { useMeQuery } from '../../hooks/use-me-query';
import { useAuthStore } from '../../stores/auth-store';

const accountLinkClassName = "inline-flex h-10 items-center rounded-[6px] bg-[#2563eb] px-[18px] text-[13px] font-bold text-white";

export default function Header() {
  const pathname = usePathname();
  const accessToken = useAuthStore((state) => state.accessToken);
  const meQuery = useMeQuery();

  return (
    <header className="border-b border-[#eef0f3] bg-white">
      <div className="mx-auto flex min-h-[88px] w-[calc(100%-32px)] max-w-[1280px] flex-wrap items-center gap-4 py-4 md:h-[88px] md:w-[calc(100%-64px)] md:flex-nowrap md:gap-11 md:py-0">
        <Link className="flex items-center gap-2.5 text-xl font-extrabold" href="/" aria-label="UMCine 영화 목록">
          <span className="grid size-8 place-items-center rounded-lg border-2 border-[#191b20]"><img className="size-6" src="/icons/movie.svg" alt="" /></span>
          <span>UMCine</span>
        </Link>
        <nav className="order-1 flex basis-full items-center flex-wrap gap-x-8 gap-y-3 text-sm md:order-none md:basis-auto" aria-label="주 메뉴">
          {[
            { href: "/", label: "영화" },
            { href: "/search", label: "검색" },
            { href: "/members", label: "회원 정보 확인" },
          ].map(({ href, label }) => (
            <Link
              key={href}
              href={href}
              aria-current={pathname === href ? "page" : undefined}
              className={pathname === href ? "font-bold underline underline-offset-4" : undefined}
            >
              {label}
            </Link>
          ))}
        </nav>
        <div className="ml-auto flex items-center gap-3">
          <Link className="grid size-10 place-items-center rounded-[6px] border border-[#e1e4e9] bg-white" href="/search" aria-label="영화 검색">
            <img className="size-5 opacity-65" src="/icons/search.svg" alt="" />
          </Link>
          {!accessToken ? (
            <Link className={accountLinkClassName} href="/login">로그인</Link>
          ) : meQuery.isLoading ? (
            <span role="status" className="h-10 w-24 animate-pulse rounded-lg bg-gray-200">
              <span className="sr-only">내 정보 불러오는 중</span>
            </span>
          ) : (
            <Link className={accountLinkClassName} href="/mypage">마이페이지</Link>
          )}
        </div>
      </div>
    </header>
  );
}
