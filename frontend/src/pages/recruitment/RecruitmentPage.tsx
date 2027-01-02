import { DelayedLoading } from "@/components/layout/DelayedLoading";
import { DiscoveryFilters } from "@/components/features/matching/DiscoveryFilters";
import { MatchingFilterPopover } from "@/components/features/matching/MatchingFilterPopover";
import { NotFoundPage } from "@/pages/status/StatusPage";
import { recruitmentPicture } from "./recruitmentPicture";
import { isRecruitmentDetail, pagePaths } from "@/routing/paths";
import { useEffect, useLayoutEffect, useRef, useState, type RefObject } from "react";
import {
    useLocation,
    useNavigationType,
    useParams,
    useNavigate,
    useOutletContext,
    useSearchParams,
} from "react-router";
import { useTranslation } from "react-i18next";
import {
    Avatar,
    Badge,
    Button,
    ButtonLink,
    Card,
    DateRangeCalendar,
    DiscoveryWordmark,
    DropdownMenu,
    Icon,
    TextField,
} from "@/components/ui";

import type { Post, Tab } from "@/hooks/recruitment.types";
import {
    chatTarget,
    useApplication,
    useCatalog,
    useConversation,
    usePosts,
} from "@/hooks/api/recruitment/useRecruitment";
import { formatDateRange, formatMonthDay } from "@/i18n/locale";
import type { PageContext } from "@/routing/context";
import { useRecruitmentLinks } from "./useRecruitmentLinks";
import { RecruitmentDetail } from "./RecruitmentDetail";
import { RecruitmentEditor } from "./RecruitmentEditor";
import { ProfileDetails, QueryState } from "./shared";

const tabs = ["all", "mine", "joined"] as const;
function numberParam(value: string | null) {
    const id = Number(value);
    return Number.isSafeInteger(id) && id > 0 ? id : 0;
}

export function RecruitmentPage() {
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

type BoardProps = {
    tab: Tab;
    signed: boolean;
    list: string;
    result: ReturnType<typeof usePosts>;
    positionRef: RefObject<{ list: string; top: number }>;
};

function Board({ tab, signed, list, result, positionRef }: BoardProps) {
    const { t } = useTranslation();
    const [params, setParams] = useSearchParams();
    const { onRequireLogin } = useOutletContext<PageContext>();
    const destination = params.get("destination") ?? "";
    const catalog = useCatalog();
    const posts = result.posts;
    const scroll = useRef<HTMLDivElement>(null);
    const more = useRef<HTMLDivElement>(null);
    useLayoutEffect(() => {
        if (positionRef.current.list !== list) positionRef.current = { list, top: 0 };
        if (scroll.current) scroll.current.scrollTop = positionRef.current.top;
    }, [list, positionRef]);
    const { loadMore, hasNext, loading, error } = result;
    function retryBoard() {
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
    const showCovers = params.get("view") !== "list";
    const places = new Map(posts.map((post) => [post.destinationId, post.destinationName]));
    for (const place of catalog.data ?? []) places.set(place.id, place.name);
    if (destination && params.get("name"))
        places.set(Number(destination), params.get("name") ?? "");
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
                <FilterFields key={list} places={places} change={change} />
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
                {posts.length > 0 && catalog.error && (
                    <Button
                        variant="ghost"
                        className="recruit-catalog-retry"
                        onClick={catalog.retry}
                    >
                        <Icon name="pin" />
                        {t("recruit.retryCatalog")}
                    </Button>
                )}
                {!loading && posts.length === 0 ? (
                    <div className="matching-filter-empty roam-filter-empty" role="status">
                        <div className="matching-filter-empty__illustration" aria-hidden="true">
                            <Icon name="search" />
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
                        {(error || catalog.error) && (
                            <Button variant="outline" onClick={retryBoard}>
                                {t(error ? "recruit.retry" : "recruit.retryCatalog")}
                            </Button>
                        )}
                    </div>
                ) : (
                    <ul
                        aria-busy={loading}
                        className={showCovers ? "recruit-list recruit-covers" : "recruit-list"}
                    >
                        {posts.map((post) => (
                            <PostRow post={post} key={post.recruitmentId} showCover={showCovers} />
                        ))}
                        {loading && (
                            <DelayedLoading immediate={posts.length > 0}>
                                {Array.from({ length: posts.length ? 4 : 12 }, (_, index) => (
                                    <li
                                        key={"loading-" + index}
                                        aria-hidden="true"
                                        className="recruit-placeholder"
                                    >
                                        <Card className="recruit-list-card">
                                            <div className="recruit-image" />
                                            <div className="recruit-blank">
                                                <span />
                                                <span />
                                                <span />
                                            </div>
                                        </Card>
                                    </li>
                                ))}
                            </DelayedLoading>
                        )}
                    </ul>
                )}
                {posts.length > 0 && error && <QueryState {...result} />}
                {hasNext && !loading && !error && (
                    <div ref={more} className="recruit-more" aria-hidden="true" />
                )}
            </div>
        </>
    );
}

type FilterFieldsProps = {
    places: ReadonlyMap<number, string>;
    change: (updates: Record<string, string>) => void;
};

function FilterFields({ places, change }: FilterFieldsProps) {
    const { t, i18n } = useTranslation();
    const [params] = useSearchParams();
    const [keyword, setKeyword] = useState(params.get("keyword") ?? "");
    const [start, setStart] = useState(params.get("start") ?? "");
    const [end, setEnd] = useState(params.get("end") ?? "");
    const destination = params.get("destination") ?? "";
    const date = (day: string) => formatMonthDay(i18n.resolvedLanguage ?? "ko", day);
    const options = Array.from(places, ([id, label]) => ({ value: String(id), label }));
    return (
        <>
            <form
                className="matching-filter-search"
                role="search"
                onSubmit={(e) => {
                    e.preventDefault();
                    change({ keyword: keyword.trim() });
                }}
            >
                <Icon name="search" />
                <TextField
                    type="search"
                    label={t("recruit.keyword")}
                    placeholder={t("recruit.placeholder")}
                    value={keyword}
                    onChange={(e) => {
                        setKeyword(e.target.value);
                        if (!e.target.value && params.has("keyword")) change({ keyword: "" });
                    }}
                />
            </form>
            <DropdownMenu
                icon="pin"
                label={t("recruit.destination")}
                value={destination}
                options={[{ value: "", label: t("recruit.destination") }, ...options]}
                onChange={(id) => change({ destination: id, name: places.get(Number(id)) ?? "" })}
            />
            <MatchingFilterPopover
                className="matching-filter-date-trigger"
                icon="calendar"
                label={
                    start ? date(start) + " ~ " + (end ? date(end) : "…") : t("matchingFlow.period")
                }
            >
                {(close) => (
                    <DateRangeCalendar
                        label={t("matchingFlow.period")}
                        startDate={start}
                        endDate={end}
                        onChange={(a, b) => {
                            setStart(a);
                            setEnd(b);
                            if (a && b) {
                                close();
                                change({ start: a, end: b });
                            }
                        }}
                    />
                )}
            </MatchingFilterPopover>
            <Button
                variant="plain"
                className="matching-text-action"
                onClick={() => {
                    setKeyword("");
                    setStart("");
                    setEnd("");
                    change({ keyword: "", start: "", end: "", destination: "", name: "" });
                }}
            >
                {t("matchingFlow.resetFilters")}
            </Button>
        </>
    );
}

function PostRow({ post, showCover }: { post: Post; showCover: boolean }) {
    const { t, i18n } = useTranslation();
    const [params] = useSearchParams();
    const links = useRecruitmentLinks();
    const target = new URL(links.link("post", post.recruitmentId), window.location.origin);
    params.forEach((value, key) => target.searchParams.set(key, value));
    return (
        <li>
            <Card className="recruit-list-card">
                <ButtonLink
                    className="matching-registration__open recruit-item"
                    variant="plain"
                    state={{ fromRecruitmentList: true }}
                    to={target.pathname + target.search}
                >
                    <img
                        className="recruit-image"
                        loading="lazy"
                        src={
                            links.preview?.recruitment.thumbnail(post.recruitmentId) ??
                            recruitmentPicture(post.destinationName, showCover)
                        }
                        alt=""
                    />
                    <span className="recruit-item-body">
                        <span className="recruit-row">
                            <strong title={post.title}>{post.title}</strong>
                            {(!showCover || post.status !== "OPEN") && (
                                <Badge
                                    tone={
                                        post.status === "OPEN"
                                            ? "success"
                                            : post.status === "CONFIRMED"
                                              ? "brand"
                                              : "neutral"
                                    }
                                    label={t(`recruit.status.${post.status}`)}
                                />
                            )}
                        </span>
                        <span className="recruit-excerpt">{post.descriptionPreview}</span>
                        <span className="recruit-facts">
                            <span className="recruit-author">
                                <Avatar size="small" src={post.host.profileImageUrl} />
                                <span>{post.host.nickname}</span>
                                <ProfileDetails profile={post.host} />
                            </span>
                            <span className="recruit-location">
                                <Icon name="pin" />
                                {post.destinationName}
                            </span>
                            <span className="recruit-dates">
                                <Icon name="calendar" />
                                {formatDateRange(
                                    i18n.resolvedLanguage ?? "ko",
                                    post.startDate,
                                    post.endDate,
                                )}
                            </span>
                            <span className="recruit-count">
                                <Icon name="journey-together" />
                                {t("recruit.count", {
                                    count: post.memberCount,
                                    total: post.capacity,
                                })}
                            </span>
                        </span>
                    </span>
                </ButtonLink>
            </Card>
        </li>
    );
}
