export const mockupScreens = [
    "welcome",
    "onboarding",
    "profile-setup",
    "home",
    "trips",
    "matching",
    "matching-searching",
    "matching-found",
    "matching-empty",
    "matching-delayed",
    "chat-list",
    "companion-chat",
    "cancelled-chat",
    "rooms",
    "notifications",
] as const;
export type MockupScreen = (typeof mockupScreens)[number];

export function getMockupScreen(pathname: string, search: string): MockupScreen | null {
    if (pathname.replace(/\/+$/, "").toLowerCase() !== "/brand") return null;
    const value = new URLSearchParams(search).get("preview");
    return mockupScreens.find((screen) => screen === value) ?? null;
}

export function mockupUrl(screen: MockupScreen): string {
    return `/brand?preview=${screen}`;
}

export function mockupRequestUrl(requestId: number, searchId: number) {
    return `${mockupUrl("matching-found")}&requestId=${requestId}&searchId=${searchId}`;
}
