import { RecruitmentList } from "./RecruitmentList";
import { DiscoveryFilters } from "@/components/features/matching/DiscoveryFilters";
import { DiscoveryFilterFields } from "@/components/features/matching/DiscoveryFilterFields";
import { NotFoundPage } from "@/pages/status/StatusPage";
import { isRecruitmentDetail, pagePaths } from "@/routing/paths";
import { useEffect, useLayoutEffect, useRef, type RefObject } from "react";
import {
    useLocation,
    useNavigationType,
    useParams,
    useNavigate,
    useOutletContext,
    useSearchParams,
} from "react-router";
import { useTranslation } from "react-i18next";
import { Button, ButtonLink, Card, DiscoveryWordmark, Icon } from "@/components/ui";

import type { Tab } from "@/hooks/recruitment.types";
import {
    chatTarget,
    useApplication,
    useCatalog,
    useConversation,
    usePosts,
} from "@/hooks/api/recruitment/useRecruitment";
import type { PageContext } from "@/routing/context";
import { useRecruitmentLinks } from "./useRecruitmentLinks";
import { RecruitmentDetail } from "./RecruitmentDetail";
import { RecruitmentEditor } from "./RecruitmentEditor";
import { QueryState } from "./shared";

const tabs = ["all", "mine", "joined"] as const;
function numberParam(value: string | null) {
    const id = Number(value);
    return Number.isSafeInteger(id) && id > 0 ? id : 0;
}

type RecruitmentPageProps = {
    previewFailure?: { posts: boolean; catalog: boolean; retry: () => void } | undefined;
};

export function RecruitmentPage({ previewFailure }: RecruitmentPageProps) {
    const links = useRecruitmentLinks();
    const { member, onOpenAuth } = useOutletContext<PageContext>();
    const [params] = useSearchParams();
    const { t } = useTranslation();
    const { recruitmentId } = useParams();
    const post = numberParam(recruitmentId ?? params.get("post"));
    const chat = numberParam(params.get("chat"));
    const application = numberParam(params.get("application"));
    const create = params.has("create");
    const signed = !!links.preview || !!member;
    const tab = tabs.find((key) => key === params.get("tab")) ?? "all";
    const privatePage = !!(create || chat || application || (!post && tab !== "all"));
    const back = new URLSearchParams(params);
    for (const key of ["post", "edit", "chat", "application", "create"]) back.delete(key);
    const navigate = useNavigate();
    const createParams = new URLSearchParams(back);
    createParams.set("create", "1");
    const edit = params.has("edit") && !!post;
    const writing = signed && (create || edit);
    const board = !(post || create || chat || application || (!signed && privatePage));
    const list = back.size
        ? (links.preview ? "/brand" : pagePaths.recruitments) + "?" + back.toString()
        : links.root;
    const positionRef = useRef({ list, top: 0 });
    const result = usePosts(
        tab,
        {
            size: 12,
            keyword: params.get("keyword") || null,
            startDate: params.get("start") || null,
            endDate: params.get("end") || null,
            destinationId: numberParam(params.get("destination")) || null,
        },
        board,
        member?.userId,
    );
    useLayoutEffect(() => {
        window.scrollTo(0, 0);
    }, [post, application, create, edit]);
    if (recruitmentId !== undefined && (!post || String(post) !== recruitmentId))
        return <NotFoundPage />;
    return (
        <main
            id="main-content"
            tabIndex={-1}
            className={
                writing
                    ? "matching-workspace recruit-editor"
                    : `matching-workspace recruitment${board ? " recruit-board panel-list-layout" : post && !edit ? " recruit-post-page" : ""}`
            }
            key={member?.userId ?? "guest"}
        >
            {!signed && privatePage && (
                <ButtonLink variant="plain" className="recruit-back" to={links.root}>
                    {t("recruit.back")}
                </ButtonLink>
            )}
            {!signed && privatePage ? (
                <Card className="recruit-state">
                    <p>{t("recruit.loginHint")}</p>
                    <Button onClick={onOpenAuth}>{t("recruit.login")}</Button>
                </Card>
            ) : chat ? (
                <ChatLink key={chat} id={chat} />
            ) : create ? (
                <RecruitmentEditor back={list} />
            ) : application ? (
                <ApplicationLink key={application} id={application} />
            ) : post ? (
                <RecruitmentDetail key={post} id={post} list={list} edit={edit} />
            ) : (
                <>
                    <header className="recruit-heading">
                        <div className="roam-discovery-message">
                            <h1 className="roam-discovery-heading">
                                <span className="visually-hidden">{t("recruit.title")}</span>
                                <DiscoveryWordmark state="together" />
                            </h1>
                            <p className="roam-discovery-description">{t("recruit.subtitle")}</p>
                        </div>
                        <Button
                            variant="brand"
                            className="recruit-write"
                            onClick={() =>
                                signed
                                    ? void navigate("?" + createParams.toString(), {
                                          state: { openedRecruitmentEditor: true },
                                      })
                                    : onOpenAuth()
                            }
                        >
                            <Icon name="edit" />
                            {t("recruit.write")}
                        </Button>
                    </header>
                    <Board
                        list={list}
                        signed={signed}
                        tab={tab}
                        result={result}
                        previewFailure={previewFailure}
                        positionRef={positionRef}
                    />
                </>
            )}
        </main>
    );
}

function ChatLink({ id }: { id: number }) {
    const chat = useConversation(id, true);
    if (!chat.data)
        return (
            <QueryState error={chat.data === null ? "missing" : chat.error} retry={chat.retry} />
        );
    return (
        <PostRedirect postId={chat.data.recruitment.recruitmentId} room={chatTarget(chat.data)} />
    );
}

function PostRedirect({ postId, room }: { postId: number; room?: ReturnType<typeof chatTarget> }) {
    const links = useRecruitmentLinks();
    const navigate = useNavigate();
    const { state } = useLocation();
    const navigationType = useNavigationType();
    const opened = useRef(false);
    useEffect(() => {
        if (opened.current) return;
        opened.current = true;
        if (room) links.open(room);
        // 같은 글에서 알림을 눌렀다면 필터와 목록 복귀 기록이 있는 기존 상세로 돌아간다.
        if (
            navigationType === "PUSH" &&
            state?.inboxFrom &&
            isRecruitmentDetail(state.inboxFrom, postId)
        )
            void navigate(-1);
        else void navigate(links.link("post", postId), { replace: true });
    }, [links, navigate, navigationType, postId, room, state]);
    return null;
}

function ApplicationLink({ id }: { id: number }) {
    const query = useApplication(id);
    const item = query.data;
    if (!item) return <QueryState {...query} />;
    if (item.status === "PENDING") return <ChatLink id={item.roomId} />;
    return <PostRedirect postId={item.recruitmentId} />;
}

type BoardProps = RecruitmentPageProps & {
    tab: Tab;
    signed: boolean;
    list: string;
    result: ReturnType<typeof usePosts>;
    positionRef: RefObject<{ list: string; top: number }>;
};

function Board({ tab, signed, list, result, positionRef, previewFailure }: BoardProps) {
    const { t } = useTranslation();
    const [params, setParams] = useSearchParams();
    const { onRequireLogin } = useOutletContext<PageContext>();
    const destinations = useCatalog();
    const catalog = previewFailure?.catalog
        ? { data: undefined, error: "failed", retry: previewFailure.retry }
        : destinations;
    const posts = previewFailure?.posts ? [] : result.posts;
    const scroll = useRef<HTMLDivElement>(null);
    const more = useRef<HTMLDivElement>(null);
    useLayoutEffect(() => {
        if (positionRef.current.list !== list) positionRef.current = { list, top: 0 };
        if (scroll.current) scroll.current.scrollTop = positionRef.current.top;
    }, [list, positionRef]);
    const { loadMore, hasNext, loading } = result;
    const error = previewFailure?.posts ? "failed" : result.error;
    function retryBoard() {
        if (previewFailure) return previewFailure.retry();
        if (error) result.retry();
        if (catalog.error) catalog.retry();
    }
    useEffect(() => {
        const node = more.current;
        if (!node || !hasNext || loading || error) return;
        const observer = new IntersectionObserver(
            ([entry]) => {
                if (entry?.isIntersecting) {
                    observer.disconnect();
                    loadMore();
                }
            },
            { root: scroll.current },
        );
        observer.observe(node);
        return () => observer.disconnect();
    }, [loadMore, hasNext, loading, error]);
    const places = new Map(catalog.data?.map((place) => [String(place.id), place.name]));
    const change = (updates: Record<string, string>) => {
        const copy = new URLSearchParams(params);
        copy.delete("page");
        copy.delete("post");
        copy.delete("application");
        for (const [key, value] of Object.entries(updates)) {
            if (value) copy.set(key, value);
            else copy.delete(key);
        }
        if (!signed && updates.tab && updates.tab !== "all") {
            onRequireLogin(`${pagePaths.recruitments}?${copy}`);
            return;
        }
        setParams(copy);
    };
    const icons = {
        all: "journey-list",
        mine: "mail",
        joined: "journey-together",
    } as const;
    return (
        <>
            <DiscoveryFilters
                label={t("recruit.title")}
                value={tab}
                options={tabs.map((value) => ({
                    value,
                    icon: icons[value],
                    label: t(`recruit.tabs.${value}`),
                }))}
                onChange={(value) => change({ tab: value })}
            >
                <DiscoveryFilterFields
                    placeholder={t("recruit.placeholder")}
                    key={list}
                    places={places}
                    change={change}
                    retryCatalog={catalog.error ? catalog.retry : undefined}
                />
            </DiscoveryFilters>
            <div
                key={list}
                ref={scroll}
                onScroll={(e) => {
                    positionRef.current = { list, top: e.currentTarget.scrollTop };
                }}
                className="roam-match-scroll"
                role="region"
                aria-label={t("recruit.title")}
                tabIndex={0}
            >
                {!loading && posts.length === 0 ? (
                    <div className="matching-filter-empty roam-filter-empty" role="status">
                        <div className="matching-filter-empty__illustration" aria-hidden="true">
                            <Icon name={error ? "cloud-off" : "search"} />
                        </div>
                        {error ? (
                            <>
                                <h3>
                                    {error === "failed"
                                        ? t(
                                              catalog.error
                                                  ? "recruit.boardFailed"
                                                  : "recruit.postsFailed",
                                          )
                                        : t(`recruit.${error}`)}
                                </h3>
                                <p>{t("recruit.retryLater")}</p>
                            </>
                        ) : (
                            <>
                                <h3>{t("recruit.empty")}</h3>
                                <p>{t("recruit.adjustFilters")}</p>
                            </>
                        )}
                        {error && (
                            <Button variant="brand" onClick={retryBoard}>
                                {t("recruit.retry")}
                            </Button>
                        )}
                    </div>
                ) : (
                    <RecruitmentList
                        posts={posts}
                        loading={loading}
                        showCover={params.get("view") !== "list"}
                        listParams={params}
                    />
                )}
                {posts.length > 0 && error && <QueryState {...result} />}
                {hasNext && !loading && !error && (
                    <div ref={more} className="recruit-more" aria-hidden="true" />
                )}
            </div>
        </>
    );
}
