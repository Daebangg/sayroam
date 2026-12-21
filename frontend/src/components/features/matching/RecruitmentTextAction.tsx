import { useTranslation } from "react-i18next";
import { Button, Icon } from "@/components/ui";

type RecruitmentTextActionProps = {
    disabled?: boolean;
    onClick: () => void;
};

export function RecruitmentTextAction({ disabled, onClick }: RecruitmentTextActionProps) {
    const { t } = useTranslation();
    return (
        <Button
            variant="plain"
            className="matching-text-action recruitment-text-action"
            disabled={disabled}
            onClick={onClick}
        >
            <Icon name="edit" />
            {t("matchingFlow.edit")}
        </Button>
    );
}
