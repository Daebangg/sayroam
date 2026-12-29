interface ImportMetaEnv {
    /** 브라우저용 Google Maps API 키. 사용처 웹사이트를 제한한 키를 쓴다. */
    readonly VITE_GOOGLE_MAPS_API_KEY?: string;
    /** 번호 핀(고급 마커)에 필요한 Google Maps 지도 ID */
    readonly VITE_GOOGLE_MAPS_MAP_ID?: string;
    /** 카카오톡 공유용 JavaScript 키. 카카오 콘솔에서 사용할 도메인을 등록한다. */
    readonly VITE_KAKAO_JS_KEY?: string;
}
