import { useTranslation } from "react-i18next";
import { Button, Icon, Tooltip, type IconName } from "@/components/ui";
import type { Candidate } from "@/hooks/matching.types";

type CandidateRequestActionProps = {
    candidate: Pick<
        Candidate,
        "searchId" | "canRequest" | "requestId" | "requestStatus" | "expirationReason" | "direction"
    >;
    busyId?: number | undefined;
    actionsDisabled?: boolean;
    onRespond?: (requestId: number) => void;
    onReject?: (requestId: number) => void;
    onApply?: (id: number) => void;
    recheck?: (() => void) | undefined;
};

const statusIcons = {
    PENDING: "journey-pace",
    ACCEPTED: "check",
    REJECTED: "request-declined",
    CANCELLED: "close",
    EXPIRED: "calendar",
} as const satisfies Record<NonNullable<Candidate["requestStatus"]>, IconName>;

export function CandidateRequestAction({
    candidate,
    busyId,
    actionsDisabled = false,
    onApply,
    onRespond,
    onReject,
    recheck,
}: CandidateRequestActionProps) {
    const { t } = useTranslation();
    if (recheck)
        return (
            <div className="companion-request-actions">
                <span role="alert">{t("companionRequests.uncertain")}</span>
                <Button variant="soft" onClick={recheck}>
                    {t("companionRequests.recheck")}
                </Button>
            </div>
        );
    const { requestStatus, direction, requestId } = candidate;
    if (requestStatus === "PENDING" && direction === "RECEIVED" && requestId)
        return (
            <div className="companion-request-actions companion-request-actions--split">
                <Button
                    variant="brand"
                    data-request-action="accept"
                    onClick={() => onRespond?.(requestId)}
                    disabled={!onRespond || busyId !== undefined || actionsDisabled}
                >
                    {t("companionRequests.respond")}
                </Button>
                {onReject && (
                    <Button
                        variant="cancel"
                        onClick={() => onReject(requestId)}
                        disabled={busyId !== undefined || actionsDisabled}
                    >
                        {t("companionRequests.decline")}
                    </Button>
                )}
            </div>
        );
    if (!requestStatus) {
        if (!candidate.canRequest || !onApply) return null;
        return (
            <div className="companion-request-actions companion-request-actions--split">
                <Button
                    variant="brand"
                    onClick={() => onApply(candidate.searchId)}
                    disabled={busyId !== undefined || actionsDisabled}
                    loading={busyId === candidate.searchId}
                    aria-live="polite"
                >
                    {t("companionRequests.send")}
                </Button>
            </div>
        );
    }
    if (direction === "SENT" && (requestStatus === "PENDING" || requestStatus === "REJECTED")) {
        const waiting = requestStatus === "PENDING";
        return (
            <Tooltip
                touchHint
                content={t(
                    waiting
                        ? "companionRequests.hints.sent"
                        : "companionRequests.hints.REJECTED_SENT",
                )}
            >
                <span className="companion-request-status-text" tabIndex={0} role="status">
                    <Icon name={statusIcons[requestStatus]} />
                    {t(waiting ? "companionRequests.waiting" : "companionRequests.sentRejected")}
                </span>
            </Tooltip>
        );
    }
    const expirationMessage =
        requestStatus === "EXPIRED"
            ? t(`companionRequests.expirationReasons.${candidate.expirationReason ?? "UNKNOWN"}`)
            : undefined;
    const label = requestStatus === "PENDING" ? "incoming" : requestStatus;
    const hint =
        requestStatus === "PENDING"
            ? "incoming"
            : requestStatus === "REJECTED"
              ? direction === "RECEIVED"
                  ? "REJECTED_RECEIVED"
                  : "REJECTED_SENT"
              : requestStatus;
    return (
        <Tooltip
            touchHint
            className="candidate-request-status"
            content={expirationMessage ?? t(`companionRequests.hints.${hint}`)}
        >
            <span tabIndex={0} role="group" aria-label={t(`companionRequests.${label}`)}>
                <Button
                    variant="brand"
                    className="matching-card-action"
                    data-request-status={requestStatus}
                    disabled
                    aria-live="polite"
                >
                    <Icon name={statusIcons[requestStatus]} />
                    {t(`companionRequests.${label}`)}
                </Button>
            </span>
        </Tooltip>
    );
}
