import { useId } from "react";
import { Trans, useTranslation } from "react-i18next";
import { Button, Modal } from "@/components/ui";

export type RecruitmentAction = "edit" | "close" | "resume" | "cancelMatch" | "delete";

type RecruitmentActionDialogProps = {
    title: string;
    mateName?: string | undefined;
    action: RecruitmentAction;
    hasMatches: boolean;
    errorMessage?: string;
    busy: boolean;
    failed: boolean;
    onCancel: () => void;
    onConfirm: () => void;
};

export function RecruitmentActionDialog({
    title,
    mateName,
    action,
    hasMatches,
    errorMessage,
    busy,
    failed,
    onCancel,
    onConfirm,
}: RecruitmentActionDialogProps) {
    const { t } = useTranslation();
    const id = useId();
    const heading = {
        delete: "matchingFlow.deleteConfirmation",
        cancelMatch: "matchingFlow.cancelMatchTitle",
        edit: "matchingFlow.editMatchedConfirmation",
        close: "matchingFlow.endConfirmation",
        resume: "matchingFlow.resumeConfirmation",
    } as const;
    const buttons = {
        delete: "matchingFlow.deletePost",
        cancelMatch: "matchingFlow.cancelMatch",
        edit: "matchingFlow.edit",
        close: "matchingFlow.close",
        resume: "matchingFlow.resume",
    } as const;
    const warning =
        action === "delete"
            ? "matchingFlow.deleteHint"
            : action === "edit" && hasMatches
              ? "matchingFlow.editMatchedWarning"
              : action === "close" && hasMatches
                ? "matchingFlow.endMatchedWarning"
                : null;
    const description = warning ? (
        <Trans i18nKey={warning} components={{ postTitle: <strong>{title}</strong> }} />
    ) : action === "cancelMatch" ? (
        t("matchingFlow.cancelMatchHint", { name: mateName })
    ) : (
        title
    );
    return (
        <Modal
            open
            labelledBy={id}
            onClose={onCancel}
            dismissible={!busy}
            className="matching-end-dialog"
        >
            <h2 id={id}>{t(heading[action])}</h2>
            <p className="matching-end-dialog__title" data-action={action}>
                {description}
            </p>
            {failed && (
                <p role="alert" className="matching-error">
                    {errorMessage ?? t("matchingFlow.endFailed")}
                </p>
            )}
            <div className="matching-end-dialog__actions">
                <Button variant="cancel" disabled={busy} onClick={onCancel}>
                    {t(action === "cancelMatch" ? "matchingFlow.keepMatch" : "common.cancel")}
                </Button>
                <Button
                    variant={
                        action === "close" || action === "cancelMatch" || action === "delete"
                            ? "delete"
                            : action === "edit"
                              ? "edit"
                              : "confirm"
                    }
                    loading={busy}
                    onClick={onConfirm}
                >
                    {t(buttons[action])}
                </Button>
            </div>
        </Modal>
    );
}
