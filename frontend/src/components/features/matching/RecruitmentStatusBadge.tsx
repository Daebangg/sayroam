import { useTranslation } from "react-i18next";
import { Badge } from "@/components/ui";
import type { MatchingRegistration } from "@/hooks/matching.types";

type RecruitmentStatus = MatchingRegistration["status"] | "MATCHED";

const badges = {
    ACTIVE: { label: "matchingFlow.active", tone: "brand" },
    MATCHED: { label: "roamMatePreview.matched", tone: "success" },
    EXPIRED: { label: "matchingFlow.expired", tone: "neutral" },
    CLOSED: { label: "matchingFlow.closed", tone: "danger" },
    CONFIRMED: { label: "companionRequests.ACCEPTED", tone: "warm" },
} as const;

export function RecruitmentStatusBadge({
    status,
    completed,
}: {
    status: RecruitmentStatus;
    completed?: boolean;
}) {
    const { t } = useTranslation();
    if (completed)
        return (
            <Badge
                className="recruitment-status-badge"
                tone="neutral"
                label={t("matchingFlow.completed")}
            />
        );
    const { label, tone } = badges[status];
    return <Badge className="recruitment-status-badge" tone={tone} label={t(label)} />;
}
