import { useEffect, useId, useRef, useState, type ComponentType, type ReactNode } from "react";
import { RoamDiscoveryLandscape } from "@/components/features/matching/RoamDiscoveryLandscape";
import { LiveChatContext, type ChatTarget } from "@/hooks/chatContext";
import { PreviewChatContext, usePreviewChat } from "@/hooks/usePreviewChat";
import { type ChatSidebarProps, ChatSidebarButton } from "@/components/features/chat/ChatSidebar";
import { ProfileMenu } from "@/components/features/profile/ProfileMenu";
import { useTranslation } from "react-i18next";
import { Brand, Icon, Tooltip } from "@/components/ui";
import { NotificationInboxPreview } from "@/components/features/notifications/NotificationInboxPreview";
import { mockupUrl, type MockupScreen } from "@/routing/mockups";
import { primaryNavigation } from "@/data/preview";
import { pagePaths } from "@/routing/paths";
import { Link, NavLink, useNavigate, useLocation, useMatch, useNavigation } from "react-router";
import type { ResolvedTheme } from "@/hooks/useTheme";

type AppShellProps = {
    ChatSidebar: ComponentType<ChatSidebarProps>;
    notificationInbox: ReactNode;
    setupActive?: boolean;
    mockupScreen: MockupScreen | null;
    isHome: boolean;
    theme: ResolvedTheme;
    onOpenAuth: () => void;
    onRequireLogin: (path: string, openChat?: boolean) => void;
    resumeChat: boolean;
    member: {
        userId: number;
        nickname: string;
        email: string | null;
        profileImageUrl?: string | null;
    } | null;
    authBusy: boolean;
    loading: boolean;
    onLogout: () => void;
    children: ReactNode;
};

function RouteProgress() {
    const { t } = useTranslation();
    return (
        <div className="route-progress" role="status">
            <span className="visually-hidden">{t("pageState.loading.label")}</span>
        </div>
    );
}

export function AppShell({
    ChatSidebar,
    notificationInbox,
    setupActive = false,
    mockupScreen,
    isHome,
    theme,
    onOpenAuth,
    onRequireLogin,
    resumeChat,
    member,
    authBusy,
    loading,
    onLogout,
    children,
}: AppShellProps) {
    const [chatOpen, setChatOpen] = useState(false);
    const previewChat = usePreviewChat(setChatOpen);
    const userId = mockupScreen ? undefined : member?.userId;
    const [owner, setOwner] = useState(userId);
    const [current, select] = useState<ChatTarget>();
    if (owner !== userId) {
        setOwner(userId);
        select(undefined);
        setChatOpen(userId !== undefined && resumeChat);
    }
    const liveChat =
        userId === undefined
            ? null
            : {
                  userId,
                  current,
                  open(room: ChatTarget) {
                      select(room);
                      setChatOpen(true);
                  },
                  showList: () => select(undefined),
              };
    const pageContent = useRef<HTMLDivElement>(null);
    const chatId = useId();
    const chatTrigger = useRef<HTMLButtonElement>(null);
    const chat = {
        id: chatId,
        open: chatOpen,
        setOpen: setChatOpen,
        trigger: chatTrigger,
        toggle() {
            if (!member && !mockupScreen) {
                onRequireLogin(pagePaths.rooms, true);
                return;
            }
            setChatOpen((value) => !value);
        },
    };
    const navigate = useNavigate();
    const navigation = useNavigation();
    const { t, i18n } = useTranslation();
    const { pathname, search } = useLocation();
    const matchingRoute = useMatch(pagePaths.matching);
    const discoveryActive =
        matchingRoute &&
        (member || authBusy) &&
        !setupActive &&
        new URLSearchParams(search).has("searchId");
    const inSettings = /^\/settings(?:\/|$)/i.test(pathname);
    const activeMockupScreen =
        mockupScreen === "recruitments"
            ? "matching"
            : mockupScreen === "notifications"
              ? "home"
              : mockupScreen;

    useEffect(() => {
        const content = pageContent.current;
        if (!chatOpen || !content) return;
        const mobile = window.matchMedia("(max-width: 700px)");
        const sync = () => {
            content.inert = mobile.matches;
        };
        sync();
        mobile.addEventListener("change", sync);
        return () => {
            mobile.removeEventListener("change", sync);
            content.inert = false;
        };
    }, [chatOpen]);

    useEffect(() => {
        const shortcut = (event: KeyboardEvent) => {
            if (
                event.target instanceof HTMLElement &&
                (event.target.isContentEditable ||
                    event.target.closest("input, textarea, select, dialog"))
            )
                return;
            if ((event.metaKey || event.ctrlKey) && event.key === "," && !event.isComposing) {
                event.preventDefault();
                void navigate(pagePaths.settings);
            }
            if (
                (event.metaKey || event.ctrlKey) &&
                event.shiftKey &&
                event.key.toLowerCase() === "p" &&
                !event.isComposing
            ) {
                event.preventDefault();
                void navigate(pagePaths.profile);
            }
        };
        window.addEventListener("keydown", shortcut);
        return () => window.removeEventListener("keydown", shortcut);
    }, [navigate]);

    return (
        <div
            className={`app-theme app-theme--${theme} ${i18n.resolvedLanguage === "en" ? "is-english" : ""}`}
        >
            <a className="skip-link" href="#main-content">
                {t("navigation.skip")}
            </a>
            <div
                className={`app-shell ${discoveryActive ? "app-shell--discovery" : ""} ${isHome ? "app-shell--home" : ""} ${mockupScreen === "welcome" || mockupScreen === "onboarding" ? "app-shell--intro" : ""}`}
            >
                {(setupActive || (!isHome && mockupScreen !== "home")) && (
                    <RoamDiscoveryLandscape subtle={!discoveryActive} />
                )}
                {(loading || navigation.state !== "idle") && <RouteProgress />}
                <header
                    className={`site-header ${inSettings || setupActive ? "site-header--settings" : ""}`}
                >
                    <Tooltip content={t("navigation.goHome")} className="brand-home-link">
                        <Link
                            className="brand-button"
                            to={mockupScreen ? mockupUrl("home") : "/"}
                            aria-label={t("navigation.goHome")}
                        >
                            <Brand />
                        </Link>
                    </Tooltip>
                    <nav className="primary-nav" aria-label={t("navigation.main")}>
                        {primaryNavigation.map((item) =>
                            item.icon === "conversation" ? (
                                <ChatSidebarButton key={item.icon} {...chat} />
                            ) : setupActive ? null : (
                                <Tooltip key={item.to} content={t(item.label)} touchHint>
                                    <NavLink
                                        aria-label={t(item.label)}
                                        onClick={(event) => {
                                            if (
                                                item.to === pagePaths.recruitments ||
                                                member ||
                                                mockupScreen ||
                                                event.button !== 0 ||
                                                event.metaKey ||
                                                event.ctrlKey ||
                                                event.altKey ||
                                                event.shiftKey
                                            )
                                                return;
                                            event.preventDefault();
                                            onRequireLogin(item.to);
                                        }}
                                        to={
                                            mockupScreen
                                                ? mockupUrl(
                                                      item.icon === "matching"
                                                          ? "recruitments"
                                                          : item.icon,
                                                  )
                                                : item.to
                                        }
                                        aria-current={
                                            mockupScreen
                                                ? activeMockupScreen === item.icon
                                                    ? "page"
                                                    : false
                                                : undefined
                                        }
                                        className={({ isActive }) =>
                                            `nav-item ${(mockupScreen ? activeMockupScreen === item.icon : isActive) ? "is-active" : ""}`
                                        }
                                    >
                                        <Icon name={item.icon} />
                                        <span>{t(item.label)}</span>
                                    </NavLink>
                                </Tooltip>
                            ),
                        )}
                    </nav>
                    <div className="header-actions">
                        {mockupScreen ? (
                            <NotificationInboxPreview
                                key={mockupScreen}
                                source={previewChat.recruitment.inbox}
                            />
                        ) : (
                            notificationInbox
                        )}
                        <ProfileMenu
                            member={member}
                            profileImageUrl={member?.profileImageUrl ?? null}
                            busy={authBusy}
                            onLogout={onLogout}
                            onLogin={onOpenAuth}
                            onBrand={() => void navigate("/brand")}
                            onSettings={() => void navigate(pagePaths.settings)}
                            onProfile={() => void navigate(pagePaths.profile)}
                        />
                    </div>
                </header>
                <PreviewChatContext.Provider value={mockupScreen ? previewChat : null}>
                    <LiveChatContext.Provider value={liveChat}>
                        <ChatSidebar
                            key={userId ?? (mockupScreen ? "preview" : "guest")}
                            {...chat}
                        />
                        <div ref={pageContent} className="app-shell__content">
                            {children}
                        </div>
                    </LiveChatContext.Provider>
                </PreviewChatContext.Provider>
            </div>
        </div>
    );
}
