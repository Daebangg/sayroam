import type { Dispatch, SetStateAction, RefObject } from "react";
import { useTranslation } from "react-i18next";
import { Tooltip, Button, Icon } from "@/components/ui";
import { openChatShortcut } from "@/data/shortcuts";

export type ChatSidebarProps = {
    id: string;
    open: boolean;
    setOpen: Dispatch<SetStateAction<boolean>>;
    toggle: () => void;
    trigger: RefObject<HTMLButtonElement | null>;
};

export function ChatSidebarButton({ id, open, toggle, trigger }: ChatSidebarProps) {
    const { t } = useTranslation();
    const label = t("navigation.chat");
    return (
        <Tooltip content={label} shortcut={openChatShortcut} touchHint>
            <Button
                ref={trigger}
                variant="plain"
                className={`nav-item${open ? " is-active" : ""}`}
                aria-label={label}
                aria-controls={id}
                aria-expanded={open}
                aria-keyshortcuts="Alt+C"
                onClick={toggle}
            >
                <Icon name="conversation" />
                <span>{label}</span>
            </Button>
        </Tooltip>
    );
}
