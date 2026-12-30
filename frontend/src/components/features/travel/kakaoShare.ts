type KakaoSdk = {
    init: (key: string) => void;
    isInitialized: () => boolean;
    Share: {
        sendDefault: (message: {
            objectType: "text";
            text: string;
            link: { mobileWebUrl: string; webUrl: string };
            buttonTitle: string;
        }) => void;
    };
};

declare global {
    interface Window {
        Kakao?: KakaoSdk;
    }
}

// 버전을 올릴 때는 카카오 다운로드 페이지의 같은 버전 integrity 값으로 함께 바꾼다.
const SDK_URL = "https://t1.kakaocdn.net/kakao_js_sdk/2.8.5/kakao.min.js";
const SDK_INTEGRITY = "sha384-v6JKY3z4FUkWq21oZDHZe74YvuPk/WUrVLrDHTBojHXClOSa3iXy7sCXPY1jkFbj";
const LOAD_TIMEOUT_MS = 10_000;
const apiKey = import.meta.env.VITE_KAKAO_JS_KEY;

let loading: Promise<KakaoSdk> | null = null;

function loadScript(): Promise<void> {
    return new Promise((resolve, reject) => {
        const script = document.createElement("script");
        script.src = SDK_URL;
        script.integrity = SDK_INTEGRITY;
        script.crossOrigin = "anonymous";
        const fail = () => {
            window.clearTimeout(timer);
            script.remove();
            reject(new Error("Kakao SDK failed to load"));
        };
        // 응답이 오지 않는 요청을 계속 기다리면 공유 버튼이 안내 없이 멈춘다.
        const timer = window.setTimeout(fail, LOAD_TIMEOUT_MS);
        script.onload = () => {
            window.clearTimeout(timer);
            resolve();
        };
        script.onerror = fail;
        document.head.append(script);
    });
}

async function loadKakao(key: string): Promise<KakaoSdk> {
    await loadScript();
    const kakao = window.Kakao;
    if (!kakao) throw new Error("Kakao SDK is not available");
    if (!kakao.isInitialized()) kakao.init(key);
    return kakao;
}

/** 카카오 SDK를 한 번만 불러온다. 실패하면 다음 호출에서 다시 시도한다. */
export function loadKakaoShare(): Promise<KakaoSdk> {
    if (!apiKey) return Promise.reject(new Error("Kakao share is not configured"));
    loading ??= loadKakao(apiKey).catch((error: unknown) => {
        loading = null;
        throw error;
    });
    return loading;
}

type KakaoInvitation = { text: string; link: string; buttonTitle: string };

/** 카카오톡 공유 창을 연다. 팝업이 막히지 않도록 SDK는 버튼을 보여 줄 때 미리 불러 둔다. */
export async function shareInvitation({ text, link, buttonTitle }: KakaoInvitation): Promise<void> {
    const kakao = await loadKakaoShare();
    kakao.Share.sendDefault({
        objectType: "text",
        text,
        link: { mobileWebUrl: link, webUrl: link },
        buttonTitle,
    });
}
