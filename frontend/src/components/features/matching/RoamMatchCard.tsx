import type { ReactNode } from "react";
import { useTranslation } from "react-i18next";
import { Avatar, Button, Card, Icon, Tooltip } from "@/components/ui";
import type { Candidate, CompanionRequest } from "@/hooks/matching.types";
import { TravelStyleMatchBadge } from "./TravelStyleMatchBadge";
import { formatDateRange } from "@/i18n/locale";

type RoamMatchCardProps = {
    candidate: Candidate | CompanionRequest["candidate"];
    selected: boolean;
    menu?: ReactNode;
    destination?: string;
    requestAction?: ReactNode;
    onDismiss?: (() => void) | undefined;
    onSelect: () => void;
};

export function RoamMatchCard({
    candidate,
    selected,
    menu,
    destination,
    onSelect,
    onDismiss,
    requestAction,
}: RoamMatchCardProps) {
    const { t, i18n } = useTranslation();
    const language = i18n.resolvedLanguage ?? "ko";
    const { age = null, gender, nickname } = candidate ?? {};
    const ageLabel =
        age === null ? t("matchingFlow.private") : t("matchingFlow.ageValue", { count: age });
    const genderLabel = gender ? t(`settings.genderValues.${gender}`) : t("matchingFlow.private");

    return (
        <Card
            className={`roam-match-card${selected ? " is-selected" : ""}${onDismiss ? " roam-match-card--inactive" : ""}`}
        >
            {onDismiss && (
                <Tooltip
                    className="roam-match-card__dismiss"
                    content={t("companionRequests.deleteSent")}
                    touchHint
                >
                    <Button
                        variant="plain"
                        className="ui-notification-badge"
                        aria-label={t("companionRequests.deleteSent")}
                        onClick={onDismiss}
                    >
                        <Icon name="close" variant="outline" />
                    </Button>
                </Tooltip>
            )}
            <header className="roam-match-card__person">
                <Avatar src={candidate?.profileImageUrl ?? null} />
                <div className="roam-match-card__identity">
                    <strong>{nickname ?? t("companionRequests.missingProfile")}</strong>
                    {candidate && (
                        <small className="roam-match-card__profile">
                            <span title={t("matchingFlow.myAge")}>
                                <Icon name="journey-age" />
                                <span className="visually-hidden">{t("matchingFlow.myAge")} </span>
                                {ageLabel}
                            </span>
                            <span title={genderLabel}>
                                <Icon
                                    name={
                                        gender === "FEMALE"
                                            ? "gender-female"
                                            : gender === "MALE"
                                              ? "gender-male"
                                              : "gender-unset"
                                    }
                                />
                                <span className="visually-hidden">{t("settings.gender")} </span>
                                {genderLabel}
                            </span>
                        </small>
                    )}
                </div>
                {candidate && <TravelStyleMatchBadge match={candidate.travelStyleMatch} />}
                {menu}
            </header>
            <h3>
                <Button
                    variant="plain"
                    className="matching-registration__open"
                    aria-expanded={selected}
                    aria-controls={selected ? "recruitment-details-panel" : undefined}
                    onClick={onSelect}
                >
                    {candidate?.title || t("matchingFlow.untitled")}
                </Button>
            </h3>
            {candidate && <p className="roam-match-card__intro">{candidate.introduction}</p>}
            {candidate && (
                <dl className="roam-match-card__facts">
                    {destination && (
                        <div>
                            <dt>
                                <Icon name="pin" />
                                {t("matchingFlow.destination")}
                            </dt>
                            <dd>{destination}</dd>
                        </div>
                    )}
                    <div>
                        <dt>
                            <Icon name="calendar" />
                            {t("matchingFlow.period")}
                        </dt>
                        <dd>{formatDateRange(language, candidate.startDate, candidate.endDate)}</dd>
                    </div>
                    {"overlapDays" in candidate && (
                        <div>
                            <dt>
                                <Icon name="journey-together" />
                                {t("matchingFlow.overlap", { count: candidate.overlapDays })}
                            </dt>
                            <dd>
                                {formatDateRange(
                                    language,
                                    candidate.overlapStartDate,
                                    candidate.overlapEndDate,
                                )}
                            </dd>
                        </div>
                    )}
                </dl>
            )}
            {requestAction && <div className="roam-match-card__request">{requestAction}</div>}
        </Card>
    );
}
