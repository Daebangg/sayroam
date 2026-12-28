import { useId } from "react";
import { useTranslation } from "react-i18next";
import { Button, Modal } from "@/components/ui";

type TripPlaceDeleteDialogProps = {
    open: boolean;
    placeName: string;
    busy: boolean;
    failed: boolean;
    onCancel: () => void;
    onConfirm: () => void;
};

export function TripPlaceDeleteDialog({
    open,
    placeName,
    busy,
    failed,
    onCancel,
    onConfirm,
}: TripPlaceDeleteDialogProps) {
    const { t } = useTranslation();
    const id = useId();
    return (
        <Modal
            open={open}
            labelledBy={id}
            onClose={onCancel}
            dismissible={!busy}
            className="trip-delete-dialog"
        >
            <h2 id={id}>{t("tripDetail.deleteConfirmation")}</h2>
            <p className="trip-delete-dialog__description">
                {t("tripDetail.deleteHint", { name: placeName })}
            </p>
            {failed && (
                <p role="alert" className="trip-delete-dialog__error">
                    {t("tripDetail.deleteFailed")}
                </p>
            )}
            <div className="trip-delete-dialog__actions">
                <Button variant="cancel" disabled={busy} onClick={onCancel}>
                    {t("common.cancel")}
                </Button>
                <Button variant="delete" loading={busy} onClick={onConfirm}>
                    {t("tripDetail.delete")}
                </Button>
            </div>
        </Modal>
    );
}
