import { useEffect, useId, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { PageLeaveDialog } from "@/components/layout/PageLeaveDialog";
import {
    Button,
    Icon,
    DiscoveryWordmark,
    type IconName,
    Modal,
    ModalCloseButton,
    Toast,
} from "@/components/ui";
import { TravelStyleMatchBadge } from "./TravelStyleMatchBadge";
import { CompanionFilters } from "./CompanionFilters";
import { useHiddenSentRequests } from "@/hooks/useHiddenSentRequests";
import {
    defaultFilters,
    resultGroup,
    resultGroups,
    matchesFilters,
    type ResultGroup,
} from "@/hooks/recruitmentResults";
import { DetailsSidebar } from "@/components/layout/DetailsSidebar";
import { CompanionResponseDialog } from "./CompanionResponseDialog";
import { CandidateRequestAction } from "./CandidateRequestAction";
import { RecruitmentActionDialog } from "@/components/features/matching/RecruitmentActionDialog";
import { RecruitmentDetailsPanel } from "@/components/features/matching/RecruitmentDetailsPanel";
import { RoamMatchCard } from "@/components/features/matching/RoamMatchCard";
import type {
    Candidate,
    CandidateResult,
    CompanionRequest,
    RequestDecision,
} from "@/hooks/matching.types";

type ExpirationReason = NonNullable<CompanionRequest["expirationReason"]>;
type RequestOutcome = boolean | { expired: ExpirationReason };

type DiscoveryProps = {
    requestScope: string;
    confirmed?: boolean;
    historyOnly?: boolean;
    onOpenChat?: (request: CompanionRequest) => void;
    phase: "searching" | "found" | "empty";
    candidates: CandidateResult["candidates"];
    archived?: CompanionRequest[];
    destination: string;
    requestActions?:
        | {
              send: (candidateId: number) => RequestOutcome | Promise<RequestOutcome>;
              respond: (
                  requestId: number,
                  status: RequestDecision,
              ) => RequestOutcome | Promise<RequestOutcome>;
              responseBusyId?: number | undefined;
              responseUncertain?: ReadonlySet<number>;
              busyId?: number | undefined;
              uncertain?: ReadonlySet<number>;
              recheck?: () => void;
          }
        | undefined;
    initialRequestId?: number | undefined;
    historyUnavailable?: boolean;
    onRecheckHistory?: () => void;
    onBack: () => void;
    onEdit?: (() => void) | undefined;
    onKeepRecruiting?: (() => void) | undefined;
    onCloseRecruitment?: (() => void) | undefined;
    recruitmentTitle?: string | null | undefined;
    showFindingIntro?: boolean;
    delayed?: boolean;
    busy?: boolean;
    failed?: boolean;
};

const groupIcons = {
    UNSENT: "matching",
    RECEIVED: "mail",
    SENT: "arrow",
} as const satisfies Record<ResultGroup, IconName>;

const MIN_FINDING_DURATION_MS = 4000;

export function RecruitmentDiscovery({
    requestScope,
    phase: resultPhase,
    candidates,
    archived = [],
    confirmed = false,
    historyOnly = false,
    onOpenChat,
    destination,
    onBack,
    initialRequestId,
    historyUnavailable = false,
    onRecheckHistory,
    requestActions,
    onEdit,
    onKeepRecruiting,
    onCloseRecruitment,
    recruitmentTitle,
    showFindingIntro = false,
    delayed = false,
    busy = false,
    failed = false,
}: DiscoveryProps) {
    const { t } = useTranslation();
    const [introElapsed, setIntroElapsed] = useState(false);
    useEffect(() => {
        if (!showFindingIntro) return;
        const timer = window.setTimeout(() => setIntroElapsed(true), MIN_FINDING_DURATION_MS);
        return () => window.clearTimeout(timer);
    }, [showFindingIntro]);
    const phase =
        showFindingIntro && !introElapsed
            ? "searching"
            : delayed && resultPhase === "searching"
              ? "delayed"
              : resultPhase;
    useEffect(() => {
        document.title = `${t(`roamMatePreview.${phase}.title`)} · ${t("app.name")}`;
    }, [phase, t]);
    const initialCandidate = candidates.find(
        (candidate) => initialRequestId !== undefined && candidate.requestId === initialRequestId,
    );
    const initialArchived = archived.find(
        (request) => initialRequestId !== undefined && request.requestId === initialRequestId,
    );
    const [statusFilter, setStatusFilter] = useState<ResultGroup>(() => {
        const initialGroup = initialCandidate
            ? resultGroup(initialCandidate.requestStatus, initialCandidate.direction)
            : initialArchived && resultGroup(initialArchived.status, initialArchived.direction);
        return initialGroup ?? "UNSENT";
    });
    const [filters, setFilters] = useState(defaultFilters);
    const { hidden, hide } = useHiddenSentRequests(requestScope);
    const [filtersChanged, setFiltersChanged] = useState(false);
    const [resultsReady, setResultsReady] = useState(
        () =>
            initialRequestId !== undefined ||
            window.matchMedia("(prefers-reduced-motion: reduce)").matches,
    );
    const entries = [
        ...candidates.map((candidate) => ({
            group: resultGroup(candidate.requestStatus, candidate.direction),
            rejectedKey:
                candidate.requestStatus === "REJECTED" && candidate.direction === "SENT"
                    ? String(candidate.requestId ?? `candidate-${candidate.searchId}`)
                    : undefined,
            profile: candidate,
            candidate,
            archivedRequest: null,
        })),
        ...archived.map((request) => ({
            group: resultGroup(request.status, request.direction),
            rejectedKey:
                request.status === "REJECTED" && request.direction === "SENT"
                    ? String(request.requestId)
                    : undefined,
            profile: request.candidate,
            candidate: null,
            archivedRequest: request,
        })),
    ];
    const filtered = entries.filter(
        ({ profile, rejectedKey }) =>
            (!rejectedKey || !hidden.has(rejectedKey)) && matchesFilters(profile, filters),
    );
    const statusButtons = resultGroups.map((value) => ({
        value,
        count: filtered.filter((entry) => entry.group === value).length,
    }));
    const visible = historyOnly
        ? entries
        : filtered
              .filter((entry) => entry.group === statusFilter)
              .sort((a, b) => Number(!!a.rejectedKey) - Number(!!b.rejectedKey));

    const dialogTitleId = useId();
    const [recipientId, setRecipientId] = useState<number>();
    const [expirationNotice, setExpirationNotice] = useState<ExpirationReason>();
    const [sentNotice, setSentNotice] = useState<number>();
    const recipient = candidates.find(
        (candidate) =>
            candidate.searchId === recipientId && candidate.canRequest && !candidate.requestStatus,
    );
    async function confirmRequest() {
        if (!recipient || !requestActions || historyUnavailable) return;
        setRecipientId(undefined);
        const outcome = await requestActions.send(recipient.searchId);
        if (typeof outcome === "object") setExpirationNotice(outcome.expired);
        else if (outcome) setSentNotice(recipient.searchId);
    }
    const [response, setResponse] = useState<{ requestId: number; status: RequestDecision }>();
    const [responseNotice, setResponseNotice] = useState<RequestDecision>();
    const missingTitleId = useId();
    function prepareResponse(requestId: number, status: RequestDecision) {
        const entry = entries.find(
            (item) => (item.candidate?.requestId ?? item.archivedRequest?.requestId) === requestId,
        );
        if (confirmed || !entry || historyUnavailable) return;
        setResponse({ requestId, status });
    }
    async function confirmResponse() {
        if (
            !response ||
            !requestActions ||
            historyUnavailable ||
            requestActions.responseBusyId !== undefined
        )
            return;
        const { requestId, status } = response;
        const outcome = await requestActions.respond(requestId, status);
        if (typeof outcome === "object") {
            setExpirationNotice(outcome.expired);
        } else if (outcome) setResponseNotice(status);
        setResponse(undefined);
    }
    function requestAction(
        candidate: Pick<
            Candidate,
            | "searchId"
            | "requestId"
            | "requestStatus"
            | "expirationReason"
            | "direction"
            | "canRequest"
        >,
    ) {
        const request = archived.find((item) => item.requestId === candidate.requestId);
        if (request?.status === "CANCELLED" && request.roomId && onOpenChat) {
            return (
                <div className="companion-request-actions">
                    <span>{t("mockup.cancelledMatch")}</span>
                    <Button
                        variant="soft"
                        className="matching-card-action"
                        onClick={() => onOpenChat(request)}
                    >
                        {t("mockup.viewHistory")}
                    </Button>
                </div>
            );
        }
        if (request?.status === "ACCEPTED" && onOpenChat) {
            return request.roomId ? (
                <Button
                    variant="brand"
                    className="matching-card-action"
                    onClick={() => onOpenChat(request)}
                >
                    {t("mockup.openChat")}
                </Button>
            ) : (
                <div className="companion-request-actions">
                    <span>{t("rooms.unlinked")}</span>
                    <Button variant="soft" onClick={onRecheckHistory}>
                        {t("companionRequests.recheck")}
                    </Button>
                </div>
            );
        }
        return (
            requestActions && (
                <CandidateRequestAction
                    onRespond={(id) => prepareResponse(id, "ACCEPTED")}
                    onReject={(id) => prepareResponse(id, "REJECTED")}
                    candidate={candidate}
                    busyId={requestActions.busyId}
                    actionsDisabled={
                        confirmed ||
                        historyUnavailable ||
                        requestActions.responseBusyId !== undefined
                    }
                    onApply={setRecipientId}
                    recheck={
                        requestActions.uncertain?.has(candidate.searchId) ||
                        (candidate.requestId !== null &&
                            candidate.requestId !== undefined &&
                            requestActions.responseUncertain?.has(candidate.requestId))
                            ? requestActions.recheck
                            : undefined
                    }
                />
            )
        );
    }
    const [confirmingClose, setConfirmingClose] = useState(false);
    const list = useRef<HTMLDivElement>(null);
    const [selectedId, setSelectedId] = useState<number | undefined>(
        () => initialCandidate?.searchId ?? initialArchived?.candidateSearchId,
    );
    useEffect(() => {
        if (initialRequestId === undefined || phase !== "found") return;
        list.current
            ?.querySelector(".roam-match-card.is-selected")
            ?.scrollIntoView({ block: "nearest" });
    }, [initialRequestId, phase]);
    const selectedEntry = entries.find(
        (item) =>
            (item.candidate?.searchId ?? item.archivedRequest?.candidateSearchId) === selectedId,
    );
    const selectedArchived = selectedEntry?.archivedRequest;
    const selected =
        selectedEntry?.candidate ??
        (selectedArchived?.candidate
            ? { ...selectedArchived.candidate, searchId: selectedArchived.candidateSearchId }
            : undefined);
    const resultHeader = (
        <div className="roam-result-header">
            {selected && <TravelStyleMatchBadge match={selected.travelStyleMatch} />}
            <ModalCloseButton inline onClose={() => setSelectedId(undefined)} />
        </div>
    );
    const responseEntry = entries.find(
        (item) =>
            (item.candidate?.requestId ?? item.archivedRequest?.requestId) === response?.requestId,
    );
    function resetList() {
        setFiltersChanged(true);
        setResultsReady(true);
        setSelectedId(undefined);
        list.current?.scrollTo({ top: 0 });
    }
    return (
        <main
            id="main-content"
            tabIndex={-1}
            className={`roam-preview roam-preview--discovery roam-preview--${phase}${selectedEntry && resultsReady ? " roam-preview--with-panel" : ""}`}
        >
            <div key={phase} className="roam-discovery-stage">
                {(phase === "found" || phase === "empty") && (
                    <Button
                        variant="plain"
                        className="settings-back roam-discovery-back"
                        onClick={onBack}
                    >
                        <Icon name="arrow" variant="outline" />
                        {t("matchingEntry.back")}
                    </Button>
                )}
                <div className="roam-discovery-header">
                    <div
                        className="roam-discovery-message"
                        role="status"
                        aria-live="polite"
                        aria-atomic="true"
                    >
                        <h1 className="roam-discovery-heading">
                            <span className="visually-hidden">
                                {t(`roamMatePreview.${phase}.title`)}
                            </span>
                            <DiscoveryWordmark state={phase} />
                        </h1>
                        <p className="roam-discovery-description">
                            {confirmed
                                ? t("rooms.confirmedHint")
                                : t(`roamMatePreview.${phase}.description`)}
                        </p>
                    </div>
                    {phase === "found" && !historyOnly && (
                        <div className="roam-match-filters">
                            <div
                                className="ui-filter-chips roam-status-filters"
                                role="group"
                                aria-label={t("companionRequests.statusLabel")}
                            >
                                {statusButtons.map(({ value, count }) => (
                                    <Button
                                        key={value}
                                        variant="plain"
                                        className="ui-filter-chip roam-status-chip"
                                        data-request-status={value === "SENT" ? "PENDING" : value}
                                        data-request-action={
                                            value === "RECEIVED" ? "respond" : undefined
                                        }
                                        aria-pressed={statusFilter === value}
                                        onClick={() => {
                                            if (value !== statusFilter) {
                                                setStatusFilter(value);
                                                resetList();
                                            }
                                        }}
                                    >
                                        <Icon name={groupIcons[value]} />
                                        {t("roamMatePreview.found.filterCount", {
                                            label: t(`companionRequests.resultFilters.${value}`),
                                            count,
                                        })}
                                    </Button>
                                ))}
                            </div>
                            <div className="matching-recruitments__filters roam-candidate-filters">
                                <CompanionFilters
                                    showStyle
                                    value={filters}
                                    onChange={(patch) => {
                                        setFilters({ ...filters, ...patch });
                                        resetList();
                                    }}
                                />
                                <Button
                                    variant="plain"
                                    className="matching-text-action"
                                    onClick={() => {
                                        setFilters(defaultFilters);
                                        resetList();
                                    }}
                                >
                                    {t("matchingFlow.resetFilters")}
                                </Button>
                            </div>
                        </div>
                    )}
                </div>
                {(phase === "empty" || phase === "delayed") && (
                    <div className="roam-discovery-actions">
                        {phase === "empty" && onEdit && (
                            <Button
                                variant="plain"
                                className="matching-text-action"
                                onClick={onEdit}
                            >
                                {t("roamMatePreview.empty.edit")}
                            </Button>
                        )}
                        <Button
                            variant="plain"
                            className="matching-text-action matching-text-action--accent"
                            onClick={onKeepRecruiting}
                        >
                            {t(
                                confirmed
                                    ? "matchingEntry.mineTitle"
                                    : "roamMatePreview.empty.keep",
                            )}
                        </Button>
                        {onCloseRecruitment && (
                            <Button
                                variant="plain"
                                className="matching-text-action matching-text-action--danger"
                                onClick={() => setConfirmingClose(true)}
                            >
                                {t("roamMatePreview.empty.close")}
                            </Button>
                        )}
                    </div>
                )}
                {phase === "found" && historyUnavailable && (
                    <div className="roam-request-history-notice" role="alert">
                        <p>{t("companionRequests.historyUnavailable")}</p>
                        <Button variant="soft" onClick={onRecheckHistory}>
                            {t("companionRequests.recheck")}
                        </Button>
                    </div>
                )}
                {phase === "found" && visible.length === 0 && (
                    <div className="matching-filter-empty roam-filter-empty" role="status">
                        <div className="matching-filter-empty__illustration" aria-hidden="true">
                            <Icon name="search" />
                        </div>
                        <h3>{t("companionRequests.noFilterResults")}</h3>
                        <p>{t("companionRequests.adjustFilters")}</p>
                    </div>
                )}
                {phase === "found" && visible.length > 0 && (
                    <div
                        className="roam-match-scroll"
                        ref={list}
                        data-filtered={filtersChanged || undefined}
                        onAnimationEnd={(event) => {
                            if (
                                event.target === event.currentTarget &&
                                event.animationName === "roam-scroll-ready"
                            )
                                setResultsReady(true);
                        }}
                    >
                        <ul
                            className="roam-match-list"
                            aria-label={t("roamMatePreview.found.title")}
                        >
                            {visible.map(
                                ({ profile, candidate, archivedRequest: request, rejectedKey }) => {
                                    const action = candidate ?? {
                                        searchId: request.candidateSearchId,
                                        requestId: request.requestId,
                                        requestStatus: request.status,
                                        expirationReason: request.expirationReason,
                                        direction: request.direction,
                                    };
                                    const id = action.searchId;
                                    const dismiss =
                                        !historyOnly && rejectedKey
                                            ? () => {
                                                  if (selectedId === id) setSelectedId(undefined);
                                                  hide(rejectedKey);
                                              }
                                            : undefined;
                                    return (
                                        <li key={request ? `request-${request.requestId}` : id}>
                                            <RoamMatchCard
                                                candidate={profile}
                                                selected={selectedId === id}
                                                onSelect={() =>
                                                    setSelectedId(
                                                        selectedId === id ? undefined : id,
                                                    )
                                                }
                                                onDismiss={dismiss}
                                                requestAction={requestAction(action)}
                                            />
                                        </li>
                                    );
                                },
                            )}
                        </ul>
                    </div>
                )}
            </div>
            {recipient && (
                <Modal
                    open
                    labelledBy={dialogTitleId}
                    onClose={() => setRecipientId(undefined)}
                    className="matching-end-dialog"
                >
                    <h2 id={dialogTitleId}>
                        {t("companionRequests.confirmSend", { nickname: recipient.nickname })}
                    </h2>
                    <p className="matching-end-dialog__title">
                        {recipient.title || t("matchingFlow.untitled")}
                    </p>
                    <div className="matching-end-dialog__actions">
                        <Button variant="cancel" onClick={() => setRecipientId(undefined)}>
                            {t("common.cancel")}
                        </Button>
                        <Button variant="confirm" onClick={() => void confirmRequest()}>
                            {t("companionRequests.send")}
                        </Button>
                    </div>
                </Modal>
            )}
            {sentNotice !== undefined && (
                <Toast
                    key={sentNotice}
                    message={t("companionRequests.sentNotice")}
                    onDismiss={() => setSentNotice(undefined)}
                />
            )}
            {confirmingClose && onCloseRecruitment && (
                <RecruitmentActionDialog
                    action="close"
                    title={recruitmentTitle || t("matchingFlow.untitled")}
                    hasMatches={phase === "found"}
                    busy={busy}
                    failed={failed}
                    onCancel={() => setConfirmingClose(false)}
                    onConfirm={onCloseRecruitment}
                />
            )}
            {phase === "searching" && (
                <PageLeaveDialog
                    shouldBlock={({ currentLocation, nextLocation }) =>
                        currentLocation.pathname !== nextLocation.pathname ||
                        currentLocation.search !== nextLocation.search
                    }
                    title={t("roamMatePreview.searching.leaveTitle")}
                    description={t("roamMatePreview.searching.leaveHint")}
                    stayLabel={t("roamMatePreview.searching.stay")}
                    leaveLabel={t("profileSetup.leave")}
                />
            )}
            {response && responseEntry?.group === "RECEIVED" && !confirmed && (
                <CompanionResponseDialog
                    status={response.status}
                    candidate={responseEntry?.profile ?? null}
                    busy={requestActions?.responseBusyId !== undefined}
                    onCancel={() => setResponse(undefined)}
                    onConfirm={() => void confirmResponse()}
                />
            )}
            {expirationNotice && (
                <Toast
                    message={t(`companionRequests.expirationReasons.${expirationNotice}`)}
                    onDismiss={() => setExpirationNotice(undefined)}
                />
            )}
            {responseNotice && (
                <Toast
                    message={t(
                        responseNotice === "ACCEPTED"
                            ? "companionRequests.acceptedNotice"
                            : "companionRequests.rejectedNotice",
                    )}
                    onDismiss={() => setResponseNotice(undefined)}
                />
            )}
            {resultsReady && selectedArchived && !selected && (
                <DetailsSidebar
                    id="recruitment-details-panel"
                    titleId={missingTitleId}
                    closing={false}
                    onClose={() => setSelectedId(undefined)}
                    onExited={() => {}}
                >
                    <div className="matching-details-panel__body">
                        {resultHeader}
                        <h2 id={missingTitleId}>{t("companionRequests.missingProfile")}</h2>
                    </div>
                </DetailsSidebar>
            )}
            <RecruitmentDetailsPanel
                details={
                    selected && resultsReady
                        ? {
                              candidate: selected,
                              resultHeader,
                              destination: destination,
                              onClose: () => setSelectedId(undefined),
                              busy: false,
                              failed: false,
                          }
                        : undefined
                }
            />
        </main>
    );
}
