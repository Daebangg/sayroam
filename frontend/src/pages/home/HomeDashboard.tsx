import { useEffect, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { useOutletContext } from "react-router";
import { Button, ButtonLink, Icon } from "@/components/ui";
import { usePosts } from "@/hooks/api/recruitment/useRecruitment";
import { RecruitmentList } from "@/pages/recruitment/RecruitmentList";
import { useRecruitmentLinks } from "@/pages/recruitment/useRecruitmentLinks";
import type { PageContext } from "@/routing/context";

const limit = 4;

export function HomeDashboard() {
    const { t } = useTranslation();
    const { member, authBusy } = useOutletContext<PageContext>();
    const { root, preview } = useRecruitmentLinks();
    // 세션 복원 중 인증 버전이 바뀌면 진행 중인 공개 조회도 취소된다.
    const { posts, loading, error, retry } = usePosts(
        "all",
        { size: 12 },
        !!preview || !authBusy,
        member?.userId,
    );
    const suggestions = posts.filter((post) => post.status === "OPEN").slice(0, limit);
    const dashboard = useRef<HTMLDivElement>(null);
    const [scrollable, setScrollable] = useState(false);
    useEffect(() => {
        const node = dashboard.current;
        if (!node) return;
        // 패널이 화면에 모두 들어온 뒤 카드 목록이 네이티브 스크롤을 이어받는다.
        const observer = new IntersectionObserver(
            ([entry]) => setScrollable(Boolean(entry && entry.intersectionRatio >= 0.99)),
            { threshold: 0.99 },
        );
        observer.observe(node);
        return () => observer.disconnect();
    }, []);

    return (
        <div
            ref={dashboard}
            className="home-dashboard"
            id="home-dashboard"
            role="region"
            aria-labelledby="home-suggestions"
            tabIndex={0}
            data-scrollable={scrollable || undefined}
        >
            <div className="panel-list-layout">
                <header className="home-dashboard__header">
                    <h2 id="home-suggestions" className="home-dashboard__heading">
                        <Icon name="matching" />
                        <span className="home-dashboard__wordmark">
                            {t("home.dashboard.suggestions")}
                        </span>
                    </h2>
                    <ButtonLink variant="plain" className="home-dashboard__more" to={root}>
                        {t("home.dashboard.all")}
                        <Icon name="chevron" variant="outline" />
                    </ButtonLink>
                </header>
                {error ? (
                    <div className="recruit-state">
                        <p role="alert">{t("recruit.postsFailed")}</p>
                        <Button variant="brand" onClick={retry}>
                            {t("recruit.retry")}
                        </Button>
                    </div>
                ) : !loading && !suggestions.length ? (
                    <div className="matching-filter-empty home-dashboard__empty" role="status">
                        <Icon name="compass" />
                        <h3>{t("home.dashboard.empty")}</h3>
                        <p>{t("home.dashboard.emptyHint")}</p>
                    </div>
                ) : (
                    <RecruitmentList
                        posts={suggestions}
                        loading={loading}
                        placeholderCount={limit}
                    />
                )}
            </div>
        </div>
    );
}
