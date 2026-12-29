import { useTranslation } from "react-i18next";
import { Button, Icon, TextField } from "@/components/ui";

type TripInvitePanelProps = {
    link: string | null;
    loading: boolean;
    failed: boolean;
    /** 브라우저가 복사를 막으면 직접 복사할 수 있도록 주소를 보여 준다. */
    copyFailed: boolean;
    onRetry: () => void;
    onCopy: () => void;
    onShareKakao: () => void;
    onClose: () => void;
};

// 패널을 열면 페이지가 지금 쓸 수 있는 링크를 받아 온다. 링크를 따로 만드는 단계는 없다.
export function TripInvitePanel({
    link,
    loading,
    failed,
    copyFailed,
    onRetry,
    onCopy,
    onShareKakao,
    onClose,
}: TripInvitePanelProps) {
    const { t } = useTranslation();
    return (
        <section
            className="trip-side-panel trip-invite"
            aria-labelledby="trip-invite-title"
            onKeyDown={(event) => {
                if (event.key === "Escape") onClose();
            }}
        >
            <header className="trip-side-panel__header">
                <h2 id="trip-invite-title">{t("tripDetail.invite")}</h2>
                <Button
                    variant="plain"
                    className="trip-side-panel__close"
                    aria-label={t("tripDetail.inviteClose")}
                    onClick={onClose}
                >
                    <Icon name="close" variant="outline" />
                </Button>
            </header>
            {loading && (
                <p className="trip-invite__text" role="status">
                    {t("tripDetail.inviteLoading")}
                </p>
            )}
            {!loading && link && (
                <div className="trip-invite__link">
                    <span className="trip-invite__text">{t("tripDetail.inviteExpires")}</span>
                    <Button className="trip-invite__kakao" onClick={onShareKakao}>
                        <img src="/brand/providers/kakao.svg" alt="" />
                        {t("tripDetail.inviteKakao")}
                    </Button>
                    <Button variant="outline" className="trip-invite__copy" onClick={onCopy}>
                        <Icon name="link" variant="outline" />
                        {t("tripDetail.inviteCopy")}
                    </Button>
                    {copyFailed && (
                        <TextField
                            label={t("tripDetail.inviteLink")}
                            value={link}
                            readOnly
                            onFocus={(event) => event.currentTarget.select()}
                        />
                    )}
                </div>
            )}
            {!loading && failed && (
                <>
                    <p className="trip-invite__error" role="alert">
                        {t("tripDetail.inviteFailed")}
                    </p>
                    <Button variant="outline" onClick={onRetry}>
                        {t("tripDetail.retry")}
                    </Button>
                </>
            )}
        </section>
    );
}
