import { useContext, useEffect, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { RecruitmentDetailsPanel } from "@/components/features/matching/RecruitmentDetailsPanel";
import { RoamMatchCard } from "@/components/features/matching/RoamMatchCard";
import { TravelStyleMatchBadge } from "@/components/features/matching/TravelStyleMatchBadge";
import type {
    CompanionRequest,
    MatchingDestination,
    MatchingRegistration,
} from "@/hooks/matching.types";
import { MatchingFilterPopover } from "@/components/features/matching/MatchingFilterPopover";
import {
    Avatar,
    Button,
    Card,
    ModalCloseButton,
    DropdownMenu,
    Icon,
    MenuItem,
    Spinner,
    TextField,
    Tooltip,
} from "@/components/ui";
import { PreviewChatContext } from "@/hooks/usePreviewChat";
import { ACTIVE_RECRUITMENT_LIMIT } from "@/hooks/api/matching/useCompanionMatching";
import type { MatchCounts } from "@/hooks/recruitmentResults";
import { useChatRoomList } from "@/hooks/useChatRoomList";

type MatchingEntryProps = {
    canManage: boolean;
    tripsLoading: boolean;
    accepted: ReadonlyMap<number, CompanionRequest>;
    posts: MatchingRegistration[];
    destinations: MatchingDestination[];
    activeCount: number | undefined;
    counts: ReadonlyMap<number, MatchCounts> | undefined;
    onLogin: () => void;
    onMine: () => void;
    registerDisabled: boolean;
    registerLimitHint: string | undefined;
    onRegister: () => void;
};

function sharedDates(
    post: MatchingRegistration,
    profile: NonNullable<CompanionRequest["candidate"]>,
) {
    const start = post.startDate > profile.startDate ? post.startDate : profile.startDate;
    const end = post.endDate < profile.endDate ? post.endDate : profile.endDate;
    if (start > end) return {};
    return {
        overlapStartDate: start,
        overlapEndDate: end,
        overlapDays: (Date.parse(end) - Date.parse(start)) / 86400000 + 1,
    };
}

export function MatchingEntry({
    canManage,
    accepted,
    tripsLoading,
    posts,
    destinations,
    activeCount,
    counts,
    onLogin,
    onMine,
    registerDisabled,
    registerLimitHint,
    onRegister,
}: MatchingEntryProps) {
    const { t, i18n } = useTranslation();
    const { items, failed, retry, open } = useChatRoomList(canManage);
    const preview = useContext(PreviewChatContext);
    const [query, setQuery] = useState("");
    const [sort, setSort] = useState("name");
    const [selectedId, setSelectedId] = useState<number>();
    const selectedCard = useRef<HTMLLIElement>(null);
    useEffect(() => {
        const card = selectedCard.current;
        if (!card) return;
        // 사이드바가 열리며 열 수가 바뀌어도 선택한 카드가 목록 안에 보이도록 한다.
        const observer = new ResizeObserver(() => card.scrollIntoView({ block: "nearest" }));
        observer.observe(card);
        return () => observer.disconnect();
    }, [selectedId]);
    const closeDetails = () => setSelectedId(undefined);
    const byPost = new Map(posts.map((post) => [post.id, post]));
    const destinationFor = (post?: MatchingRegistration) =>
        destinations.find((d) => d.id === post?.destinationId)?.name ?? post?.legacyRegion ?? "";
    const trips = new Map<
        number,
        {
            candidate: NonNullable<CompanionRequest["candidate"]> & { searchId: number };
            destination: string;
        }
    >();
    for (const [id, request] of accepted) {
        const post = byPost.get(id);
        if (!post || !request.roomId || !request.candidate) continue;
        trips.set(request.roomId, {
            candidate: {
                ...request.candidate,
                searchId: request.candidateSearchId,
                ...sharedDates(post, request.candidate),
            },
            destination: destinationFor(post),
        });
    }
    for (const room of preview?.rooms ?? []) {
        if (!room.mate || room.closed) continue;
        trips.set(room.roomId, {
            candidate: room.mate,
            destination: room.destination ?? destinationFor(byPost.get(room.searchId)),
        });
    }
    const mates = items?.filter(
        (room) => room.roomType === "COMPANION" && room.roomStatus === "ACTIVE",
    );
    const keyword = mates?.length ? query.trim().toLocaleLowerCase() : "";
    const visible = mates
        ?.filter((room) => (room.companionNickname ?? "").toLocaleLowerCase().includes(keyword))
        .sort((a, b) => {
            if (sort === "recent") {
                const recent =
                    (b.lastMessageAt ? Date.parse(b.lastMessageAt) : 0) -
                    (a.lastMessageAt ? Date.parse(a.lastMessageAt) : 0);
                if (recent) return recent;
            }
            return (a.companionNickname ?? "").localeCompare(
                b.companionNickname ?? "",
                i18n.language,
            );
        });

    const selected =
        selectedId !== undefined && visible?.some((room) => room.roomId === selectedId)
            ? trips.get(selectedId)
            : undefined;
    const totals =
        counts &&
        [...counts.values()].reduce(
            (sum, item) => ({
                count: sum.count + item.count,
                received: sum.received + item.received,
            }),
            { count: 0, received: 0 },
        );
    const capacity = activeCount === undefined ? "—" : `${activeCount}/${ACTIVE_RECRUITMENT_LIMIT}`;
    const registerHint = registerLimitHint
        ? `${t("matchingEntry.full")} · ${registerLimitHint}`
        : `${t("matchingEntry.available")} · ${t("matchingFlow.resumeLimitHint", { limit: ACTIVE_RECRUITMENT_LIMIT })}`;
    const registerButton = (
        <Button
            variant="plain"
            className="matching-entry__choice matching-entry__choice--register"
            disabled={registerDisabled || !!registerLimitHint}
            aria-label={t("matchingEntry.registerTitle")}
            aria-describedby="matching-register-description"
            onClick={onRegister}
        >
            <strong>{t("matchingEntry.registerTitle")}</strong>
            <Icon name="arrow" variant="outline" className="matching-entry__arrow" />
            <span id="matching-register-description" className="matching-entry__description">
                <span>{t("matchingEntry.registerDescription")}</span>
                {activeCount !== undefined && (
                    <span className="matching-entry__body">
                        <span className="matching-entry__capacity">
                            {t("matchingFlow.active")} <b>{capacity}</b>
                        </span>
                        <span className="matching-entry__progress" aria-hidden="true">
                            {Array.from({ length: ACTIVE_RECRUITMENT_LIMIT }, (_, index) => (
                                <span key={index} data-filled={index < activeCount} />
                            ))}
                        </span>
                    </span>
                )}
            </span>
        </Button>
    );

    return (
        <section className="matching-entry">
            <h1 className="visually-hidden">{t("navigation.matching")}</h1>
            <div className="matching-entry__choices">
                <Button
                    variant="plain"
                    className="matching-entry__choice"
                    aria-label={t("matchingEntry.mineTitle")}
                    aria-describedby="matching-mine-description"
                    onClick={onMine}
                >
                    <strong>{t("matchingEntry.mineTitle")}</strong>
                    <Icon name="arrow" variant="outline" className="matching-entry__arrow" />
                    <span id="matching-mine-description" className="matching-entry__description">
                        <span>{t("matchingEntry.mineDescription")}</span>
                        {canManage && (
                            <span className="matching-entry__body">
                                <span className="matching-entry__stat">
                                    <span>
                                        <Icon name="matching" />
                                        {t("matchingEntry.newMatches")}
                                    </span>
                                    <b>
                                        {totals && activeCount !== undefined
                                            ? t("matchingEntry.people", { count: totals.count })
                                            : "—"}
                                    </b>
                                </span>
                                <span className="matching-entry__stat">
                                    <span>
                                        <Icon name="mail" />
                                        {t("companionRequests.resultFilters.RECEIVED")}
                                    </span>
                                    <b>
                                        {totals && activeCount !== undefined
                                            ? t("matchingEntry.requests", {
                                                  count: totals.received,
                                              })
                                            : "—"}
                                    </b>
                                </span>
                            </span>
                        )}
                    </span>
                </Button>
                {activeCount !== undefined ? (
                    <Tooltip
                        className="matching-entry__limit"
                        placement="above"
                        content={registerHint}
                        touchHint
                    >
                        {registerLimitHint ? (
                            <span
                                tabIndex={0}
                                aria-disabled="true"
                                aria-describedby="matching-register-description"
                                aria-label={t("matchingEntry.registerTitle")}
                            >
                                {registerButton}
                            </span>
                        ) : (
                            registerButton
                        )}
                    </Tooltip>
                ) : (
                    registerButton
                )}
            </div>

            <section className="mate-list" aria-label={t("matchingEntry.myMates")}>
                <header className="mate-list__header">
                    <h2>
                        {t("matchingEntry.myMates")}
                        {visible && <span>{visible.length}</span>}
                    </h2>
                    {!!mates?.length && (
                        <div className="mate-list__controls">
                            <div className="matching-filter-search">
                                <Icon name="search" />
                                <TextField
                                    type="search"
                                    label={t("matchingEntry.searchNickname")}
                                    placeholder={t("matchingEntry.nicknamePlaceholder")}
                                    value={query}
                                    onChange={(event) => setQuery(event.target.value)}
                                />
                            </div>
                            <DropdownMenu
                                label={t("matchingEntry.sort")}
                                value={sort}
                                onChange={setSort}
                                options={[
                                    { value: "name", label: t("matchingEntry.byName") },
                                    { value: "recent", label: t("matchingEntry.byRecent") },
                                ]}
                            />
                        </div>
                    )}
                </header>
                {!canManage ? (
                    <div className="mate-list__state">
                        <Button variant="plain" className="matching-text-action" onClick={onLogin}>
                            {t("auth.loginPrompt")}
                        </Button>
                    </div>
                ) : failed ? (
                    <div className="mate-list__state" role="alert">
                        {t("rooms.loadError")}
                        <Button variant="outline" onClick={retry}>
                            {t("tripDetail.retry")}
                        </Button>
                    </div>
                ) : !visible ? (
                    <div className="mate-list__state">
                        <Spinner label={t("rooms.loading")} />
                    </div>
                ) : !visible.length ? (
                    <div className="mate-list__state mate-list__state--empty" role="status">
                        <Icon name={keyword ? "search" : "matching"} />
                        {t(keyword ? "matchingEntry.noResults" : "matchingEntry.noMates")}
                        {keyword && (
                            <Button
                                variant="plain"
                                className="matching-text-action"
                                onClick={() => setQuery("")}
                            >
                                {t("rooms.clearSearch")}
                            </Button>
                        )}
                    </div>
                ) : (
                    <ul className="mate-list__rows" key={sort + ":" + keyword}>
                        {visible.map((room) => {
                            const name = room.companionNickname || t("navigation.matching");
                            const trip = trips.get(room.roomId);
                            const menu = (
                                <MatchingFilterPopover
                                    label={t("matchingFlow.moreActions")}
                                    triggerIcon="more"
                                    className="matching-registration__more"
                                    panelClassName="matching-registration__menu ui-menu-surface"
                                >
                                    {(close) => (
                                        <MenuItem
                                            onClick={() => {
                                                close();
                                                closeDetails();
                                                open(room);
                                            }}
                                        >
                                            <Icon name="conversation" />
                                            {t("matchingEntry.openChat")}
                                        </MenuItem>
                                    )}
                                </MatchingFilterPopover>
                            );
                            return (
                                <li
                                    key={room.roomId}
                                    ref={selectedId === room.roomId ? selectedCard : undefined}
                                >
                                    {trip ? (
                                        <RoamMatchCard
                                            candidate={trip.candidate}
                                            destination={trip.destination}
                                            menu={menu}
                                            selected={selectedId === room.roomId}
                                            onSelect={() =>
                                                setSelectedId(
                                                    selectedId === room.roomId
                                                        ? undefined
                                                        : room.roomId,
                                                )
                                            }
                                        />
                                    ) : (
                                        <Card className="mate-list__unavailable">
                                            <Avatar src={room.companionProfileImageUrl} />
                                            <strong>{name}</strong>
                                            {menu}
                                            <p>
                                                {t(
                                                    tripsLoading
                                                        ? "matchingFlow.loading"
                                                        : "matchingEntry.missingTrip",
                                                )}
                                            </p>
                                        </Card>
                                    )}
                                </li>
                            );
                        })}
                    </ul>
                )}
            </section>
            <RecruitmentDetailsPanel
                details={
                    selected
                        ? {
                              ...selected,
                              resultHeader: (
                                  <div className="roam-result-header">
                                      <TravelStyleMatchBadge
                                          match={selected.candidate.travelStyleMatch}
                                      />
                                      <ModalCloseButton inline onClose={closeDetails} />
                                  </div>
                              ),
                              onClose: closeDetails,
                              busy: false,
                              failed: false,
                          }
                        : undefined
                }
            />
        </section>
    );
}
