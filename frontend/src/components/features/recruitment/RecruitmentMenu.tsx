import { useTranslation } from "react-i18next";
import { Icon, MenuItem, Tooltip, type IconName } from "@/components/ui";
import { MatchingFilterPopover } from "@/components/features/matching/MatchingFilterPopover";

export type RecruitmentMenuItem = {
    icon: IconName;
    label: string;
    danger?: boolean;
    disabled?: boolean;
    hint?: string;
    onSelect: () => void;
};

export function RecruitmentMenu({ items }: { items: RecruitmentMenuItem[] }) {
    const { t } = useTranslation();
    return (
        <MatchingFilterPopover
            label={t("matchingFlow.moreActions")}
            triggerIcon="more"
            placement="auto"
            className="matching-registration__more recruit-menu-trigger"
            panelClassName="matching-registration__menu ui-menu-surface"
        >
            {(close) =>
                items.map(({ icon, label, danger, disabled, hint, onSelect }) => {
                    const button = (
                        <MenuItem
                            key={icon}
                            className={danger ? "matching-registration__finish" : ""}
                            disabled={!!hint || !!disabled}
                            onClick={() => {
                                close();
                                onSelect();
                            }}
                        >
                            <Icon name={icon} variant={danger ? "outline" : "brand"} />
                            {label}
                        </MenuItem>
                    );
                    return hint ? (
                        <Tooltip key={icon} content={hint} touchHint>
                            <span tabIndex={0} aria-disabled="true">
                                {button}
                            </span>
                        </Tooltip>
                    ) : (
                        button
                    );
                })
            }
        </MatchingFilterPopover>
    );
}
