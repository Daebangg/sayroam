export const pagePaths = {
    plaza: "/",
    trips: "/trips",
    recruitments: "/recruitments",
    rooms: "/rooms",
    join: "/join",
    brand: "/brand",
    settings: "/settings",
    keyboard: "/settings/keyboard",
    appearance: "/settings/appearance",
    account: "/settings/account",
    profile: "/settings/profile",
} as const;

export function tripDetailPath(tripId: number): string {
    return `${pagePaths.trips}/${tripId}`;
}

// 초대 코드는 서버 로그·Referer에 남지 않도록 경로나 쿼리 대신 해시에 둔다.
export function invitationUrl(origin: string, code: string): string {
    return `${origin}${pagePaths.join}#code=${encodeURIComponent(code)}`;
}

export function invitationCode(hash: string): string | null {
    const code = new URLSearchParams(hash.replace(/^#/, "")).get("code")?.trim();
    return code ? code : null;
}

// 같은 출처의 현재 주소를 유지하므로 로그인 복귀용 외부 URL을 받지 않는다.
export function isMemberPath(pathname: string): boolean {
    const path = pathname.replace(/\/+$/, "").toLowerCase();
    if (/^\/trips\/[1-9]\d{0,15}$/.test(path)) return true;
    return [
        pagePaths.trips,
        pagePaths.rooms,
        pagePaths.join,
        pagePaths.account,
        pagePaths.profile,
        pagePaths.keyboard,
    ].some((memberPath) => path === memberPath);
}

export function legacyPageUrl(url: URL): string | null {
    if (url.pathname !== "/") return null;
    const view = url.searchParams.get("view");
    if (view === "matching") return pagePaths.recruitments;
    if (!view || !Object.hasOwn(pagePaths, view)) return null;
    const result = new URL(url);
    result.pathname = pagePaths[view as keyof typeof pagePaths];
    result.searchParams.delete("view");
    return result.pathname + result.search + result.hash;
}

export function recruitmentUrl(target: "post" | "application" | "chat", id: number): string {
    if (target === "post") return `${pagePaths.recruitments}/${id}`;
    return `${pagePaths.recruitments}?${target}=${id}`;
}

// 목록 필터는 그대로 두고 실제 경로와 목업의 상세 화면을 같은 기준으로 비교한다.
export function isRecruitmentDetail(
    location: Pick<URL, "pathname" | "search">,
    id: number,
): boolean {
    const path = location.pathname.replace(/\/+$/, "").toLowerCase();
    const params = new URLSearchParams(location.search);
    if (["edit", "create", "chat", "application"].some((key) => params.has(key))) return false;
    if (path === recruitmentUrl("post", id)) return true;
    const preview = path === pagePaths.brand && params.get("preview") === "recruitments";
    return (preview || path === pagePaths.recruitments) && params.get("post") === String(id);
}
