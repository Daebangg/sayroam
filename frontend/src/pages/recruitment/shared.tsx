import { DelayedLoading } from "@/components/layout/DelayedLoading";
import { useTranslation } from "react-i18next";
import { useNavigate } from "react-router";
import type { ReactNode } from "react";
import { Button, Icon, Spinner, Tooltip } from "@/components/ui";
import type { usePost } from "@/hooks/api/recruitment/useRecruitment";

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
            <Button variant="outline" onClick={retry}>
                {t("recruit.retry")}
            </Button>
        </div>
    );
}

export function PreviousPage({ fallback, className }: { fallback: string; className: string }) {
    const { t } = useTranslation();
    const navigate = useNavigate();
    function goBack() {
        if (window.history.state?.idx > 0) void navigate(-1);
        else void navigate(fallback, { replace: true });
    }
    return (
        <Button variant="plain" className={`settings-back ${className}`} onClick={goBack}>
            <Icon name="arrow" variant="outline" />
            {t("matchingEntry.back")}
        </Button>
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
