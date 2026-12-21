import assert from "node:assert/strict";
import { test } from "node:test";
import {
    isMemberPath,
    legacyPageUrl,
    matchingNotificationNavigation,
} from "../src/routing/paths.ts";

test("여행·여행 상세·여행 메이트·내 방·계정·프로필은 보호하고 대소문자·끝 슬래시를 처리", () => {
    for (const path of [
        "/trips",
        "/matching",
        "/MATCHING/",
        "/rooms",
        "/TRIPS/",
        "/Rooms///",
        "/settings/account",
        "/settings/keyboard",
        "/Settings/Profile/",
        "/trips/12",
        "/TRIPS/12/",
        "/join",
    ])
        assert.equal(isMemberPath(path), true);
    for (const path of [
        "/",
        "/brand",
        "/rooms/unknown",
        "/trips/0",
        "/trips/abc",
        "/trips/12/places",
        "//external.test/trips",
        "/settings",
        "/settings/appearance",
        "/settings/account/unknown",
    ])
        assert.equal(isMemberPath(path), false);
});

test("초대 링크는 코드를 해시에 담고 해시에서 다시 읽음", async () => {
    const { invitationCode, invitationUrl } = await import("../src/routing/paths.ts");
    const url = invitationUrl("https://sayroam.test", "k3Xv9qLm2Tz8RwYb7NfA");
    assert.equal(url, "https://sayroam.test/join#code=k3Xv9qLm2Tz8RwYb7NfA");
    assert.equal(invitationCode(new URL(url).hash), "k3Xv9qLm2Tz8RwYb7NfA");
    for (const hash of ["", "#", "#code=", "#code=%20", "#other=1"])
        assert.equal(invitationCode(hash), null);
});

test("기존 화면 미리보기 URL을 동일한 화면 경로로 바꾸고 설정·해시 유지", () => {
    for (const page of ["trips", "matching", "rooms", "brand"]) {
        const url = new URL(`https://sayroam.test/?view=${page}&lang=en&theme=dark#section`);
        assert.equal(legacyPageUrl(url), `/${page}?lang=en&theme=dark#section`);
        assert.equal(url.pathname, "/");
    }
});

test("실제 경로를 우선하고 지원하지 않는 미리보기 값은 주소로 사용하지 않음", () => {
    for (const path of [
        "/trips?view=brand",
        "/?view=https://example.com",
        "/?view=__proto__",
        "/",
    ]) {
        assert.equal(legacyPageUrl(new URL(path, "https://sayroam.test")), null);
    }
});

test("목업 화면은 /brand의 지정된 preview 값에서만 열림", async () => {
    const { getMockupScreen, mockupScreens, mockupUrl } = await import("../src/routing/mockups.ts");
    for (const screen of mockupScreens) {
        const url = new URL(mockupUrl(screen), "https://sayroam.test");
        assert.equal(getMockupScreen(url.pathname, url.search), screen);
        assert.equal(getMockupScreen("/BRAND///", url.search), screen);
    }
    for (const search of [
        "",
        "?preview=unknown",
        "?preview=https://example.com",
        "?preview=__proto__",
    ])
        assert.equal(getMockupScreen("/brand", search), null);
    for (const path of ["/", "/trips", "/rooms", "/brand/unknown", "//brand"])
        assert.equal(getMockupScreen(path, "?preview=home"), null);
});

test("목업 쿼리로 실제 회원 전용 경로를 공개 화면으로 바꾸지 않음", async () => {
    const { getMockupScreen } = await import("../src/routing/mockups.ts");
    for (const path of [
        "/trips",
        "/matching",
        "/MATCHING/",
        "/rooms",
        "/TRIPS/",
        "/Rooms///",
        "/settings/account",
        "/settings/profile",
    ]) {
        assert.equal(isMemberPath(path), true);
        assert.equal(getMockupScreen(path, "?preview=home"), null);
    }
});

test("매칭 알림 이동은 모집 목록과 결과만 교체하고 진입 화면과 작성 화면은 유지한다", () => {
    for (const [pathname, search, results] of [
        ["/matching", "", "?searchId=3"],
        ["/brand", "?preview=matching", "?preview=matching-found"],
    ] as const) {
        const move = (matchingView?: string) =>
            matchingNotificationNavigation({ pathname, search, state: { matchingView } });
        assert.equal(move("mine").replace, true);
        assert.equal(move("find").replace, false);
        assert.equal(move().replace, false);
        assert.equal(
            matchingNotificationNavigation({ pathname, search: results, state: null }).replace,
            true,
        );
    }
    assert.equal(
        matchingNotificationNavigation({
            pathname: "/matching",
            search: "?view=requests&searchId=3",
            state: null,
        }).replace,
        false,
    );
});

test("취소 알림은 목록에서 연 결과만 복원하고 반복 이동해도 이전 결과를 중첩하지 않는다", () => {
    for (const [pathname, search] of [
        ["/matching", "?searchId=7"],
        ["/brand", "?preview=matching-found"],
    ] as const) {
        const results = { pathname, search };
        const first = matchingNotificationNavigation({
            ...results,
            state: { hasMineParent: true, searchId: 7 },
        });
        assert.equal(first.state.previousResult?.to, pathname + search);
        assert.equal(first.state.previousResult?.state.searchId, 7);
        const repeat = matchingNotificationNavigation({ ...results, state: first.state });
        assert.equal(repeat.state.previousResult?.to, pathname + search);
        assert.ok(!("previousResult" in (repeat.state.previousResult?.state ?? {})));
        assert.equal(
            matchingNotificationNavigation({ ...results, state: null }).state.previousResult,
            undefined,
        );
    }
});
