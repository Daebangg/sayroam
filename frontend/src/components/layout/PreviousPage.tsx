import { useTranslation } from "react-i18next";
import { useNavigate } from "react-router";
import { Button, Icon } from "@/components/ui";

export function PreviousPage({
    fallback,
    className = "",
}: {
    fallback: string;
    className?: string;
}) {
    const { t } = useTranslation();
    const navigate = useNavigate();
    function goBack() {
        if (window.history.state?.idx > 0) void navigate(-1);
        else void navigate(fallback, { replace: true });
    }
    return (
        <Button variant="plain" className={`settings-back ${className}`} onClick={goBack}>
            <Icon name="arrow" variant="outline" />
            {t("navigation.previousPage")}
        </Button>
    );
}
