import { useId, useState, type ReactNode } from "react";
import { useTranslation } from "react-i18next";
import { Avatar, Modal, ModalCloseButton } from "@/components/ui";
import { RecruitmentMenu } from "./RecruitmentMenu";
import type { Profile } from "@/hooks/recruitment.types";
import { ConfirmActionDialog } from "./ConfirmAction";

type RecruitmentMemberMenuProps = {
    person: Profile;
    profileDetails: ReactNode;
    busy: boolean;
    onChat: (() => void) | null;
    onRemove: (() => void) | null;
};

export function RecruitmentMemberMenu({
    person,
    profileDetails,
    busy,
    onChat,
    onRemove,
}: RecruitmentMemberMenuProps) {
    const { t } = useTranslation();
    const profileId = useId();
    const [dialog, setDialog] = useState<"profile" | "remove" | null>(null);
    const dismiss = () => setDialog(null);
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
                    {
                        icon: "profile",
                        label: t("settings.viewProfile"),
                        onSelect: () => setDialog("profile"),
                    },
                    ...(onRemove
                        ? [
                              {
                                  icon: "close" as const,
                                  label: t("recruit.remove"),
                                  danger: true,
                                  disabled: busy,
                                  onSelect: () => setDialog("remove"),
                              },
                          ]
                        : []),
                ]}
            />
            {dialog === "profile" && (
                <Modal
                    open
                    labelledBy={profileId}
                    className="recruit-member-profile"
                    onClose={dismiss}
                >
                    <ModalCloseButton onClose={dismiss} />
                    <Avatar src={person.profileImageUrl} size="large" />
                    <h2 id={profileId}>{person.nickname}</h2>
                    {profileDetails}
                </Modal>
            )}
            {dialog === "remove" && onRemove && (
                <ConfirmActionDialog
                    action="remove"
                    subject={person.nickname}
                    disabled={busy}
                    onConfirm={onRemove}
                    onClose={dismiss}
                />
            )}
        </>
    );
}
