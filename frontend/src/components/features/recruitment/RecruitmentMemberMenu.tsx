import { useState } from "react";
import { useTranslation } from "react-i18next";
import { RecruitmentMenu } from "./RecruitmentMenu";
import { ConfirmActionDialog } from "./ConfirmAction";

type RecruitmentMemberMenuProps = {
    nickname: string;
    busy: boolean;
    onChat: (() => void) | null;
    onRemove: (() => void) | null;
};

export function RecruitmentMemberMenu({
    nickname,
    busy,
    onChat,
    onRemove,
}: RecruitmentMemberMenuProps) {
    const { t } = useTranslation();
    const [removing, setRemoving] = useState(false);
    return (
        <>
            <RecruitmentMenu
                items={[
                    {
                        icon: "conversation",
                        label: t("recruit.chat"),
                        hint: onChat ? "" : t("recruit.noMemberChat"),
                        onSelect: () => onChat?.(),
                    },
                    ...(onRemove
                        ? [
                              {
                                  icon: "close" as const,
                                  label: t("recruit.remove"),
                                  danger: true,
                                  disabled: busy,
                                  onSelect: () => setRemoving(true),
                              },
                          ]
                        : []),
                ]}
            />
            {removing && onRemove && (
                <ConfirmActionDialog
                    action="remove"
                    subject={nickname}
                    disabled={busy}
                    onConfirm={onRemove}
                    onClose={() => setRemoving(false)}
                />
            )}
        </>
    );
}
