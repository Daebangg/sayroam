import { DelayedLoading } from "@/components/layout/DelayedLoading";
import { useTranslation } from "react-i18next";
import type { ReactNode } from "react";
import { Button, Spinner, Tooltip } from "@/components/ui";
import type { usePost } from "@/hooks/api/recruitment/useRecruitment";
import type { Profile } from "@/hooks/recruitment.types";

export function ProfileDetails({ profile }: { profile: Profile }) {
    const { t } = useTranslation();
    const { gender, ageDecade } = profile;
    if (gender === null && ageDecade === null) return null;
    const ageGroup =
        ageDecade === null
            ? null
            : ageDecade === 0
              ? t("recruit.underTen")
              : t("recruit.ageDecade", { decade: ageDecade });
    return (
        <small className="recruit-profile-details">
            {[gender && t(`recruit.gender.${gender}`), ageGroup].filter(Boolean).join(" · ")}
        </small>
    );
}

export function QueryState({ error, retry }: Pick<ReturnType<typeof usePost>, "error" | "retry">) {
    const { t } = useTranslation();
    if (!error)
        return (
            <DelayedLoading>
                <div className="recruit-state">
                    <Spinner label={t("recruit.loading")} labelHidden />
                </div>
            </DelayedLoading>
        );
    return (
        <div className="recruit-state">
            <p role="alert">{t(`recruit.${error}`)}</p>
            <Button variant="brand" onClick={retry}>
                {t("recruit.retry")}
            </Button>
        </div>
    );
}

export function ActionHint({ message, children }: { message: string | null; children: ReactNode }) {
    if (!message) return children;
    return (
        <Tooltip content={message} placement="above" touchHint>
            <span tabIndex={0} aria-disabled="true" className="recruit-blocked-action">
                {children}
            </span>
        </Tooltip>
    );
}

type ApplicationButtonProps = {
    reason: string | null;
    variant: "primary" | "brand" | "delete" | "cancel";
    onClick: () => void;
    children: ReactNode;
};

export function ApplicationButton({ reason, ...props }: ApplicationButtonProps) {
    return (
        <ActionHint message={reason}>
            <Button {...props} disabled={!!reason} />
        </ActionHint>
    );
}
