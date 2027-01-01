import { useId, useState } from "react";
import { Trans, useTranslation } from "react-i18next";
import { Button, Modal } from "@/components/ui";

type Props = {
    action: keyof typeof triggerVariants | "remove" | "delete" | "leaveRoom";
    subject: string;
    disabled: boolean;
    onConfirm: () => void;
};
const triggerVariants = {
    confirm: "brand",
    changePlan: "primary",
    leave: "delete",
} as const;

export function ConfirmAction(props: Props & { action: keyof typeof triggerVariants }) {
    const { t } = useTranslation();
    const [open, setOpen] = useState(false);
    return (
        <>
            <Button
                variant={triggerVariants[props.action]}
                disabled={props.disabled}
                onClick={() => setOpen(true)}
            >
                {t(`recruit.${props.action}`)}
            </Button>
            {open && <ConfirmActionDialog {...props} onClose={() => setOpen(false)} />}
        </>
    );
}

export function ConfirmActionDialog({
    action,
    subject,
    disabled,
    onConfirm,
    onClose,
}: Props & { onClose: () => void }) {
    const { t } = useTranslation();
    const id = useId();
    const positive = action === "confirm" || action === "changePlan";
    const label = t(`recruit.${action}`);
    return (
        <Modal open labelledBy={id} className="matching-end-dialog" onClose={onClose}>
            <h2 id={id}>{label}</h2>
            <p className="matching-end-dialog__title">
                <Trans
                    i18nKey={`recruit.warning.${action}`}
                    components={{ subject: <strong>{subject}</strong> }}
                />
            </p>
            <div className="matching-end-dialog__actions">
                <Button variant="cancel" onClick={onClose}>
                    {t("common.cancel")}
                </Button>
                <Button
                    variant={positive ? "confirm" : "delete"}
                    disabled={disabled}
                    onClick={() => {
                        onClose();
                        onConfirm();
                    }}
                >
                    {label}
                </Button>
            </div>
        </Modal>
    );
}
