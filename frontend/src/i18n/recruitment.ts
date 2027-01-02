import type { TFunction } from "i18next";
import type { Application } from "@/hooks/recruitment.types";
import { nicknameEnding } from "./locale";

export function applicationOutcome(request: Application, host: boolean, t: TFunction) {
    const name = request.applicant.nickname;
    switch (request.status) {
        case "ACCEPTED":
            return {
                status: request.status,
                title: t("recruit.acceptedMessage"),
                notice: t(`recruit.requestAccepted.${nicknameEnding(name)}`, { name }),
            } as const;
        case "REJECTED":
            return {
                status: request.status,
                title: t("recruit.rejectedMessage"),
                notice: host ? t("recruit.declinedRequest") : t("recruit.requestRejected"),
            } as const;
        case "WITHDRAWN":
            return {
                status: request.status,
                title: t("recruit.withdrawalMessage"),
                notice: host
                    ? t(`recruit.withdrawalReceived.${nicknameEnding(name)}`, { name })
                    : t("recruit.requestWithdrawn"),
            } as const;
        default:
            return null;
    }
}
