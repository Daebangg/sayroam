import { useTranslation } from "react-i18next";
import { Button, Card, Icon, MenuItem, NotificationBadge, Tooltip } from "@/components/ui";
import type { MatchingRegistration } from "@/hooks/matching.types";
import type { RecruitmentAction } from "./RecruitmentActionDialog";
import { MatchingFilterPopover } from "./MatchingFilterPopover";
import { RecruitmentDetails } from "./RecruitmentDetails";
import { RecruitmentStatusBadge } from "./RecruitmentStatusBadge";
import { RecruitmentUpdatedDate } from "./RecruitmentUpdatedDate";

type RecruitmentCardProps = {
    registration: MatchingRegistration;
    destination: string;
    date: (value: string) => string;
    matchCount: number;
    busy: boolean;
    resumeLimitHint: string | undefined;
    selected: boolean;
    onSelect: () => void;
    onAction: (action: RecruitmentAction) => void;
    onViewResults: () => void;
};

export function RecruitmentCard({
    registration,
    destination,
    date,
    matchCount,
    busy,
    resumeLimitHint,
    selected,
    onSelect,
    onAction,
    onViewResults,
}: RecruitmentCardProps) {
    const { t } = useTranslation();
    const ended = registration.status === "CLOSED" || registration.status === "EXPIRED";
    const matched = !ended && matchCount > 0;
    const title = registration.title || t("matchingFlow.untitled");
    const resumeLabel = (
        <>
            <Icon name="arrow" />
            {t("matchingFlow.resume")}
        </>
    );
    return (
        <Card
            className={`matching-registration${matched ? " matching-registration--has-results" : ""}${ended ? " matching-registration--ended" : ""}${selected ? " is-selected" : ""}`}
        >
            {matched && (
                <Button
                    variant="plain"
                    className="matching-registration__results"
                    aria-label={t("roamMatePreview.openMatches", {
                        title,
                        count: matchCount,
                    })}
                    onClick={onViewResults}
                >
                    <NotificationBadge
                        count={matchCount}
                        label={t("roamMatePreview.matchCount", { count: matchCount })}
                    />
                </Button>
            )}
            <div>
                <div className="recruitment-heading-row">
                    <RecruitmentStatusBadge status={matched ? "MATCHED" : registration.status} />
                    <RecruitmentUpdatedDate updatedAt={registration.updatedAt} />
                    <MatchingFilterPopover
                        label={t("matchingFlow.moreActions")}
                        triggerIcon="more"
                        className="matching-registration__more"
                        panelClassName="matching-registration__menu ui-menu-surface"
                    >
                        {(close) => (
                            <>
                                {matched && (
                                    <MenuItem
                                        onClick={() => {
                                            close();
                                            onViewResults();
                                        }}
                                    >
                                        <Icon name="matching" />
                                        {t("roamMatePreview.viewResults")}
                                    </MenuItem>
                                )}
                                {ended && resumeLimitHint && (
                                    <Tooltip content={resumeLimitHint} touchHint>
                                        <span tabIndex={0} aria-disabled="true">
                                            <MenuItem disabled>{resumeLabel}</MenuItem>
                                        </span>
                                    </Tooltip>
                                )}
                                {ended && !resumeLimitHint && (
                                    <MenuItem
                                        disabled={busy}
                                        onClick={() => {
                                            close();
                                            onAction("resume");
                                        }}
                                    >
                                        {resumeLabel}
                                    </MenuItem>
                                )}
                                <MenuItem
                                    disabled={busy || (!ended && !registration.destinationId)}
                                    onClick={() => {
                                        close();
                                        onAction("edit");
                                    }}
                                >
                                    <Icon name="edit" />
                                    {t("matchingFlow.edit")}
                                </MenuItem>
                                <MenuItem
                                    className="matching-registration__finish"
                                    disabled={busy}
                                    onClick={() => {
                                        close();
                                        onAction(ended ? "delete" : "close");
                                    }}
                                >
                                    <Icon name="close" />
                                    {t(ended ? "matchingFlow.deletePost" : "matchingFlow.close")}
                                </MenuItem>
                            </>
                        )}
                    </MatchingFilterPopover>
                </div>
                <h3>
                    {ended ? (
                        <Button
                            variant="plain"
                            className="matching-registration__open"
                            aria-expanded={selected}
                            aria-controls={selected ? "recruitment-details-panel" : undefined}
                            onClick={onSelect}
                        >
                            {title}
                        </Button>
                    ) : (
                        title
                    )}
                </h3>
                {registration.introduction && (
                    <p className="matching-registration__intro">{registration.introduction}</p>
                )}
            </div>
            {ended ? (
                <div className="matching-registration__summary">
                    <p>
                        <Icon name="journey-place" />
                        {destination}
                    </p>
                    <p>
                        <Icon name="journey-dates" />
                        {t("matchingFlow.dateRange", {
                            start: date(registration.startDate),
                            end: date(registration.endDate),
                        })}
                    </p>
                </div>
            ) : (
                <RecruitmentDetails
                    registration={registration}
                    destination={destination}
                    date={date}
                />
            )}
        </Card>
    );
}
