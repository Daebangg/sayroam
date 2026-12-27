import { RecruitmentDetails, type RecruitmentDetailsProps } from "./RecruitmentDetails";
import { RecruitmentUpdatedDate } from "./RecruitmentUpdatedDate";
import { type ReactNode, useEffect, useId, useRef, useState } from "react";
import { DetailsSidebar } from "@/components/layout/DetailsSidebar";
import { useTranslation } from "react-i18next";
import { Avatar, Button, Icon, ModalCloseButton, Tag } from "@/components/ui";
import { RecruitmentStatusBadge } from "./RecruitmentStatusBadge";
import type { CompanionRequest } from "@/hooks/matching.types";

type RecruitmentDetailsPanelProps = {
    onClose: () => void;
    resultHeader?: ReactNode;
    completed?: boolean;
    hasCandidateMatches?: boolean;
    confirmedMate?: NonNullable<CompanionRequest["candidate"]>;
    onCancelMatch?: () => void;
    onOpenChat?: () => void;
    onViewResults?: () => void;
    errorMessage?: string;
    busy: boolean;
    failed: boolean;
} & RecruitmentDetailsProps;

export function RecruitmentDetailsPanel({
    details,
}: {
    details: RecruitmentDetailsPanelProps | undefined;
}) {
    // 선택이 해제돼도 닫힘 모션이 끝날 때까지 마지막 모집을 표시한다.
    const [lastDetails, setLastDetails] = useState(details);
    if (details && details !== lastDetails) setLastDetails(details);
    const visible = details ?? lastDetails;
    if (!visible) return null;
    return (
        <PanelContent {...visible} closing={!details} onExited={() => setLastDetails(undefined)} />
    );
}

function PanelContent({
    closing,
    onExited,
    onClose,
    completed = false,
    confirmedMate,
    onOpenChat,
    onCancelMatch,
    onViewResults,
    hasCandidateMatches = false,
    resultHeader,
    errorMessage,
    busy,
    failed,
    ...details
}: RecruitmentDetailsPanelProps & { closing: boolean; onExited: () => void }) {
    const { t, i18n } = useTranslation();
    const { registration, candidate } = details;
    const post = registration ?? candidate;
    const postId = registration?.id ?? candidate?.searchId;
    const status = registration?.status;
    const titleId = useId();
    const start =
        registration && confirmedMate
            ? [registration.startDate, confirmedMate.startDate].sort()[1]
            : undefined;
    const end =
        registration && confirmedMate
            ? [registration.endDate, confirmedMate.endDate].sort()[0]
            : undefined;
    const content = useRef<HTMLDivElement>(null);
    useEffect(() => {
        content.current?.scrollTo({ top: 0 });
    }, [postId]);
    const date = (value: string) =>
        new Intl.DateTimeFormat(i18n.resolvedLanguage === "en" ? "en-US" : "ko-KR", {
            year: "numeric",
            month: "short",
            day: "numeric",
            timeZone: "UTC",
        }).format(new Date(`${value}T00:00:00Z`));
    return (
        <DetailsSidebar
            id="recruitment-details-panel"
            titleId={titleId}
            closing={closing}
            onClose={onClose}
            onExited={onExited}
        >
            <div ref={content} className="matching-details-panel__body">
                <header className="matching-details-panel__header">
                    {resultHeader}
                    <div className="recruitment-heading-row">
                        {registration && (
                            <RecruitmentStatusBadge
                                completed={completed}
                                status={hasCandidateMatches ? "MATCHED" : registration.status}
                            />
                        )}
                        {candidate && (
                            <div className="matching-details-author">
                                <Avatar src={candidate.profileImageUrl} />
                                <strong>{candidate.nickname}</strong>
                            </div>
                        )}
                        <RecruitmentUpdatedDate updatedAt={post.updatedAt ?? ""} />
                        {registration && <ModalCloseButton inline onClose={onClose} />}
                    </div>
                    <h2 id={titleId} aria-live="polite">
                        {post.title || t("matchingFlow.untitled")}
                    </h2>
                    {post.introduction && (
                        <div className="matching-details-introduction">
                            <p>{post.introduction}</p>
                        </div>
                    )}
                </header>
                {confirmedMate && registration && (
                    <section className="matching-confirmed-mate">
                        <h3>{t("matchingFlow.confirmedMate")}</h3>
                        <div className="matching-details-author">
                            <Avatar src={confirmedMate.profileImageUrl} />
                            <strong>{confirmedMate.nickname}</strong>
                            {confirmedMate.age !== null && (
                                <Tag
                                    label={t("matchingFlow.ageValue", { count: confirmedMate.age })}
                                />
                            )}
                            {confirmedMate.gender && (
                                <Tag label={t(`settings.genderValues.${confirmedMate.gender}`)} />
                            )}
                        </div>
                        {confirmedMate.title && <strong>{confirmedMate.title}</strong>}
                        {confirmedMate.introduction && <p>{confirmedMate.introduction}</p>}
                        {start && end && start <= end && (
                            <div className="matching-confirmed-mate__dates">
                                <Icon name="calendar" />
                                {t("matchingFlow.sharedDates")}
                                <strong>
                                    {start === end
                                        ? date(start)
                                        : t("matchingFlow.dateRange", {
                                              start: date(start),
                                              end: date(end),
                                          })}
                                </strong>
                            </div>
                        )}
                    </section>
                )}
                <RecruitmentDetails {...details} date={date} />
            </div>
            {!resultHeader && (!registration || status === "CONFIRMED") && (
                <footer className="matching-details-panel__footer">
                    {onViewResults && (
                        <Button key={postId} variant="highlight" onClick={onViewResults}>
                            {t("rooms.history")}
                        </Button>
                    )}
                    {onCancelMatch && onOpenChat && (
                        <Button variant="highlight" onClick={onOpenChat}>
                            {t("mockup.openChat")}
                        </Button>
                    )}
                    <div className="matching-details-panel__actions">
                        {onCancelMatch ? (
                            <Button variant="delete" disabled={busy} onClick={onCancelMatch}>
                                {t("matchingFlow.cancelMatch")}
                            </Button>
                        ) : (
                            onOpenChat && (
                                <Button variant="highlight" onClick={onOpenChat}>
                                    {t("mockup.openChat")}
                                </Button>
                            )
                        )}
                        {!registration && (
                            <Button variant="close" onClick={onClose}>
                                {t("common.close")}
                            </Button>
                        )}
                    </div>
                    {failed && (
                        <p className="matching-error" role="alert">
                            {errorMessage ?? t("matchingFlow.saveError")}
                        </p>
                    )}
                </footer>
            )}
        </DetailsSidebar>
    );
}
