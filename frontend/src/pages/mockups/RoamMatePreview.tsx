import { useNavigate } from "react-router";
import { useTranslation } from "react-i18next";
import { NotificationInboxPreview } from "@/components/features/notifications/NotificationInboxPreview";
import { RecruitmentDiscovery } from "@/components/features/matching/RecruitmentDiscovery";
import type { Candidate } from "@/hooks/matching.types";
import { roamMateCandidates } from "./roamMateCandidates";

type PreviewScreen =
    | "notifications"
    | "matching-searching"
    | "matching-found"
    | "matching-empty"
    | "matching-delayed";

type PreviewProps = {
    screen: PreviewScreen;
    searchId?: number;
    requestId?: number | undefined;
    candidates?: typeof roamMateCandidates;
    onSend?: (candidateId: number) => void;
    onReject?: (requestId: number) => void;
    onAccept?: (candidate: Candidate) => boolean;
    onEdit?: () => void;
    onKeepRecruiting?: () => void;
    onCloseRecruitment?: () => void;
    recruitmentTitle?: string | null;
};

export function RoamMatePreview({
    screen,
    candidates = roamMateCandidates,
    searchId,
    requestId,
    onAccept,
    onSend,
    onReject,
    onEdit,
    onKeepRecruiting,
    onCloseRecruitment,
    recruitmentTitle,
}: PreviewProps) {
    const { t } = useTranslation();
    const navigate = useNavigate();
    if (screen === "notifications") {
        return (
            <main id="main-content" tabIndex={-1} className="roam-preview">
                <header className="roam-preview__heading">
                    <h1>{t("common.notifications")}</h1>
                </header>
                <section className="roam-preview__inbox" aria-label={t("common.notifications")}>
                    <NotificationInboxPreview inline simulateArrival />
                </section>
            </main>
        );
    }

    const rankedCandidates = candidates.toSorted(
        (a, b) => (b.travelStyleMatch?.score ?? -1) - (a.travelStyleMatch?.score ?? -1),
    );
    return (
        <RecruitmentDiscovery
            requestScope={`preview:${searchId ?? "sample"}`}
            initialRequestId={requestId}
            delayed={screen === "matching-delayed"}
            phase={
                screen === "matching-delayed"
                    ? "searching"
                    : screen === "matching-empty" || candidates.length === 0
                      ? "empty"
                      : "found"
            }
            showFindingIntro={screen === "matching-searching"}
            candidates={rankedCandidates.map((candidate) => ({
                ...candidate,
                canRequest: !candidate.requestStatus,
            }))}
            requestActions={
                searchId === undefined
                    ? undefined
                    : {
                          respond(id, status) {
                              if (status === "ACCEPTED") {
                                  const candidate = candidates.find(
                                      (item) =>
                                          item.requestId === id &&
                                          item.direction === "RECEIVED" &&
                                          item.requestStatus === "PENDING",
                                  );
                                  return candidate ? (onAccept?.(candidate) ?? false) : false;
                              }
                              if (!onReject) return false;
                              onReject(id);
                              return true;
                          },
                          send(candidateId) {
                              if (!onSend) return false;
                              onSend(candidateId);
                              return true;
                          },
                      }
            }
            destination={t("roamMatePreview.found.jeju")}
            onBack={() => void navigate(-1)}
            onEdit={onEdit}
            onKeepRecruiting={onKeepRecruiting}
            onCloseRecruitment={onCloseRecruitment}
            recruitmentTitle={recruitmentTitle}
        />
    );
}
