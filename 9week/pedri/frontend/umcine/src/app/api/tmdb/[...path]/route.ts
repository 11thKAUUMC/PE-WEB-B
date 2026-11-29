import type { NextRequest } from "next/server";

export async function GET(request: NextRequest, { params }: RouteContext<"/api/tmdb/[...path]">) {
  const path = (await params).path.join("/");
  const query = request.nextUrl.searchParams;
  const upstreamQuery = new URLSearchParams({ language: "ko-KR" });

  if (path === "search/movie") {
    const search = query.get("query")?.trim();
    if (!search) {
      return Response.json({ message: "검색어를 입력해 주세요." }, { status: 400 });
    }
    upstreamQuery.set("query", search);
    upstreamQuery.set("include_adult", "false");
  } else if (path !== "movie/popular" && !/^movie\/[1-9]\d*$/.test(path)) {
    return Response.json({ message: "지원하지 않는 영화 경로예요." }, { status: 404 });
  }

  if (path === "movie/popular" || path === "search/movie") {
    const page = query.get("page") ?? "1";
    if (!/^[1-9]\d{0,2}$/.test(page) || Number(page) > 500) {
      return Response.json({ message: "페이지 번호가 올바르지 않아요." }, { status: 400 });
    }
    upstreamQuery.set("page", page);
  }

  const token = process.env.TMDB_ACCESS_TOKEN;
  if (!token) {
    return Response.json({ message: "TMDB 환경 변수가 필요해요." }, { status: 503 });
  }

  const baseUrl = (process.env.TMDB_API_BASE_URL || "https://api.themoviedb.org/3").replace(/\/+$/, "");
  try {
    const upstream = await fetch(`${baseUrl}/${path}?${upstreamQuery}`, {
      headers: { Authorization: `Bearer ${token}`, Accept: "application/json" },
      signal: request.signal,
    });

    if (!upstream.ok) {
      return Response.json({ message: "TMDB 요청에 실패했어요." }, { status: upstream.status });
    }
    return Response.json(await upstream.json());
  } catch {
    return Response.json({ message: "TMDB에 연결하지 못했어요." }, { status: 502 });
  }
}
