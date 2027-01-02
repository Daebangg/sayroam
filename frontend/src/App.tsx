import { ChatSidebarPanel } from "@/pages/rooms/ChatSidebarPanel";
import { AccountActionFlow } from "@/pages/auth/AccountActionFlow";
import { NotificationCenter } from "@/pages/notifications/NotificationCenter";
import { ProfileSetupGate } from "@/pages/onboarding/ProfileSetupGate";
import { useInputValidation } from "@/hooks/useInputValidation";
import { useServerErrors } from "@/hooks/useServerErrors";
import { StatusPage } from "@/pages/status/StatusPage";
import { socialReturn, type LoginDestination } from "@/routing/socialReturn";
import {
    useEffect,
    useEffectEvent,
    useLayoutEffect,
    useRef,
    useState,
    type ReactNode,
} from "react";
import { useTranslation } from "react-i18next";
import { Outlet, ScrollRestoration, useLocation, useNavigate } from "react-router";
import { AppShell } from "@/components/layout/AppShell";
import { AuthDialog } from "@/pages/auth/AuthDialog";
import { AuthNotice } from "@/components/features/auth/AuthNotice";
import { useAuthSession } from "@/hooks/api/auth/useAuthSession";
import { useRealtimeConnection } from "@/hooks/api/realtime/useRealtimeConnection";
import type { LoginInput } from "@/hooks/auth.types";
import { isMemberPath, pagePaths } from "@/routing/paths";
import { getMockupScreen } from "@/routing/mockups";
import { setLanguage } from "@/i18n";
import type { Language } from "@/i18n/locale";
import { useTheme, type ThemePreference } from "@/hooks/useTheme";
import { RouteAccessibility } from "@/routing/RouteAccessibility";
import { Toast } from "@/components/ui";
import { AccountResultDialog } from "@/components/features/settings/AccountDialogs";
import type { PageContext, TripPlanDraft } from "@/routing/context";
import type { AccountPurpose, AccountResult, ProfileDetailsUpdate } from "@/hooks/account.types";

type AuthToast =
    | "emailSent"
    | "signupComplete"
    | "socialSignupComplete"
    | "resetComplete"
    | "loginComplete"
    | "logoutComplete"
    | "nicknameSaved"
    | "profileImageSaved"
    | "profileDetailsSaved"
    | "badGateway"
    | "passwordChanged"
    | "accountDeleted";

export default function App() {
    const { i18n, t } = useTranslation();
    const [toast, setToast] = useState<
        | ({ id: number; error?: boolean; info?: boolean } & (
              { message: AuthToast; text?: never } | { text: string; message?: never }
          ))
        | null
    >(null);
    const [recovering, setRecovering] = useState(false);
    const [accountAction, setAccountAction] = useState<{
        purpose: AccountPurpose;
        email: string | null;
    } | null>(null);
    const [accountLeavingKey, setAccountLeavingKey] = useState<string | null>(null);
    const [accountResult, setAccountResult] = useState<AccountResult | null>(null);
    const toastSequence = useRef(0);
    useServerErrors((path) => {
        if (path?.startsWith("/api/notifications")) return;
        if (
            [
                "/api/auth/email-verifications",
                "/api/auth/password-reset-verifications",
                "/api/auth/account-verifications",
            ].includes(path ?? "")
        )
            return;
        setToast({ id: ++toastSequence.current, message: "badGateway", error: true });
    });

    useInputValidation((message, field) => {
        const last = field.charCodeAt(field.length - 1);
        const particle =
            last >= 0xac00 && last <= 0xd7a3 && (last - 0xac00) % 28 !== 0 ? "을" : "를";
        const text =
            message === "required" && field
                ? t("validation.requiredField", {
                      field: i18n.resolvedLanguage === "ko" ? field + particle : field,
                  })
                : t(`validation.${message}`);
        setToast({ id: ++toastSequence.current, text, error: true });
    });

    function showToast(message: AuthToast): void {
        setToast({ id: ++toastSequence.current, message });
    }
    function showEmailRequest(): () => void {
        const id = ++toastSequence.current;
        setToast({ id, message: "emailSent" });
        return () => setToast((current) => (current?.id === id ? null : current));
    }
    const [profileSetupActive, setProfileSetupActive] = useState(false);
    const location = useLocation();
    const mockupScreen = getMockupScreen(location.pathname, location.search);
    const navigate = useNavigate();
    const theme = useTheme();
    const auth = useAuthSession(socialReturn !== null);
    const checkSession = auth.check;
    const authBusy = ["checking", "signingIn", "signingOut"].includes(auth.status);
    useRealtimeConnection(
        auth.user && auth.status !== "signingOut" && !mockupScreen ? auth.user.userId : null,
    );
    const modalOnlyAuthMessage =
        auth.message?.startsWith("social") ||
        auth.message === "credentials" ||
        auth.message === "limited" ||
        auth.message === "invalidInput" ||
        auth.message === "loginUncertain";
    useEffect(() => {
        if (isMemberPath(location.pathname)) void checkSession();
    }, [location.pathname, checkSession]);
    const [authOpen, setAuthOpen] = useState(
        () =>
            socialReturn === null &&
            new URLSearchParams(window.location.search).get("modal") === "auth",
    );
    const [destination, setDestination] = useState<LoginDestination | undefined>(
        socialReturn ?? undefined,
    );
    const [tripPlanDraft, setTripPlanDraft] = useState<TripPlanDraft>();
    if (tripPlanDraft && location.pathname !== pagePaths.plaza) setTripPlanDraft(undefined);
    const socialReturnHandled = useRef(false);
    const exchangeSocial = auth.exchangeSocial;
    useEffect(() => {
        const returned = socialReturn;
        if (!returned || socialReturnHandled.current) return;
        let current = true;
        void exchangeSocial(returned.code).then((success) => {
            if (!current) return;
            socialReturnHandled.current = true;
            setAuthOpen(!success);
            if (!success) return;
            setToast({
                id: ++toastSequence.current,
                message: success === "signup" ? "socialSignupComplete" : "loginComplete",
            });
        });
        return () => {
            current = false;
        };
    }, [exchangeSocial]);
    const authTrigger = useRef<HTMLElement | null>(null);
    useLayoutEffect(() => {
        if (authOpen || !authTrigger.current) return;
        const target = authTrigger.current.isConnected
            ? authTrigger.current
            : document.querySelector<HTMLElement>("main h1");
        target?.focus({ preventScroll: true });
        authTrigger.current = null;
    }, [authOpen]);

    function openAuth(): void {
        if (socialReturn && !socialReturnHandled.current) return;
        if (auth.user) {
            void navigate(pagePaths.trips);
            return;
        }
        authTrigger.current =
            document.activeElement instanceof HTMLElement ? document.activeElement : null;
        setAuthOpen(true);
    }

    function requireLogin(
        path = location.pathname + location.search + location.hash,
        openChat = false,
    ): void {
        if (auth.status !== "anonymous" && auth.status !== "checking") return;
        const current = location.pathname + location.search + location.hash;
        setDestination(openChat ? { returnPath: current, openChat } : { returnPath: path });
        setToast({ id: ++toastSequence.current, text: t("auth.loginPrompt"), info: true });
        openAuth();
    }

    const requestAfterRedirect = useEffectEvent((path: string) => requireLogin(path));
    const protectedGuest = isMemberPath(location.pathname) && !auth.user;
    useEffect(() => {
        if (
            !protectedGuest ||
            auth.status !== "anonymous" ||
            accountAction ||
            accountLeavingKey === location.key
        )
            return;
        // 초대 코드와 알림 쿼리는 로그인 후에만 원래 화면에 전달한다.
        const path = location.pathname + location.search + location.hash;
        void Promise.resolve(navigate(pagePaths.plaza, { replace: true })).then(() => {
            if (window.location.pathname === pagePaths.plaza) requestAfterRedirect(path);
        });
    }, [protectedGuest, auth.status, location, accountAction, accountLeavingKey, navigate]);

    useEffect(() => {
        if (!auth.user || !destination) return;
        const current = location.pathname + location.search + location.hash;
        const navigation =
            destination.returnPath === current
                ? undefined
                : navigate(destination.returnPath, { replace: destination === socialReturn });
        void Promise.resolve(navigation).then(() => {
            setDestination(undefined);
            setAuthOpen(false);
            setToast((current) => (current?.info ? null : current));
        });
    }, [auth.user, destination, location, navigate]);

    function closeAuth(): void {
        setTripPlanDraft(undefined);
        setDestination(undefined);
        setToast((current) => (current?.info ? null : current));
        auth.resetDialog();
        setAuthOpen(false);
        const current = new URL(window.location.href);
        const params = current.searchParams;
        if (params.get("modal") === "auth") {
            params.delete("modal");
            const search = params.toString();
            void navigate(current.pathname + (search ? `?${search}` : "") + current.hash, {
                replace: true,
                preventScrollReset: true,
            });
        }
    }

    async function login(input: LoginInput): Promise<boolean> {
        setToast(null);
        const success = await auth.login(input);
        if (success) {
            if (destination) setAuthOpen(false);
            else closeAuth();
            showToast("loginComplete");
        }
        return success;
    }

    function logout(): void {
        setToast(null);
        closeAuth();
        void auth.logout().then((success) => {
            if (success) showToast("logoutComplete");
        });
        if (isMemberPath(location.pathname)) void navigate(pagePaths.plaza, { replace: true });
    }

    function retryProfile(): void {
        setAuthOpen(!!destination);
        setRecovering(true);
        void auth
            .restore()
            .then((success) => {
                if (success) {
                    if (!destination) closeAuth();
                    showToast("loginComplete");
                }
            })
            .finally(() => setRecovering(false));
    }

    function syncPreviewUrl(): void {
        const url = window.location;
        if (location.search !== url.search) {
            void navigate(url.pathname + url.search + url.hash, {
                replace: true,
                preventScrollReset: true,
            });
        }
    }
    function changeLanguage(language: Language): void {
        setLanguage(language);
        syncPreviewUrl();
    }
    function changeTheme(preference: ThemePreference): void {
        theme.setPreference(preference);
        syncPreviewUrl();
    }

    const normalizedPath = location.pathname.replace(/\/+$/, "").toLowerCase() || "/";
    const recruitmentPage =
        normalizedPath === pagePaths.recruitments ||
        /^\/recruitments\/[1-9]\d{0,15}$/.test(normalizedPath);
    const knownPage =
        recruitmentPage || Object.values(pagePaths).some((path) => path === normalizedPath);
    const showAuthFailure =
        !mockupScreen &&
        (knownPage || isMemberPath(location.pathname)) &&
        auth.status === "unavailable" &&
        auth.message !== "logoutUncertain";
    return (
        <AppShell
            ChatSidebar={ChatSidebarPanel}
            notificationInbox={
                auth.user && !mockupScreen ? (
                    <NotificationCenter
                        key={auth.user.userId}
                        enabled={auth.status !== "signingOut"}
                    />
                ) : null
            }
            setupActive={profileSetupActive || mockupScreen === "profile-setup"}
            mockupScreen={mockupScreen}
            isHome={location.pathname === "/"}
            theme={theme.resolved}
            onOpenAuth={openAuth}
            onRequireLogin={requireLogin}
            resumeChat={destination?.openChat === true}
            member={auth.user}
            authBusy={authBusy}
            loading={
                (recovering && authBusy) ||
                (protectedGuest && !showAuthFailure && auth.status !== "unavailable")
            }
            onLogout={logout}
        >
            {auth.message &&
                !mockupScreen &&
                !authOpen &&
                !modalOnlyAuthMessage &&
                !showAuthFailure &&
                !accountAction &&
                accountLeavingKey !== location.key && (
                    <AuthNotice
                        message={auth.message}
                        busy={authBusy}
                        onLogin={openAuth}
                        onRetryLogout={logout}
                        onRetryProfile={retryProfile}
                    />
                )}
            {!auth.user && (accountAction || accountLeavingKey === location.key) ? (
                <main id="main-content" tabIndex={-1} className="status-page" aria-busy="true" />
            ) : showAuthFailure ? (
                <StatusPage
                    kind={(auth.failureStatus ?? 0) >= 500 ? "serverError" : "error"}
                    onRetry={retryProfile}
                    reloadHome
                />
            ) : (recovering && authBusy) ||
              protectedGuest ||
              (recruitmentPage && auth.status === "checking") ? (
                <main id="main-content" tabIndex={-1} aria-busy="true" />
            ) : (
                <ProfileSetupBoundary
                    member={mockupScreen ? null : auth.user}
                    onUpdate={auth.updateProfileDetails}
                    onActivity={setProfileSetupActive}
                >
                    <Outlet
                        context={{
                            onOpenAuth: openAuth,
                            onRequireLogin: requireLogin,
                            onSuccess: (text: string) =>
                                setToast({ id: ++toastSequence.current, text }),
                            tripPlanDraft: auth.user ? tripPlanDraft : undefined,
                            onPlanLogin: (draft: TripPlanDraft) => {
                                setTripPlanDraft(draft);
                                requireLogin();
                            },
                            onLanguageChange: () =>
                                changeLanguage(i18n.resolvedLanguage === "ko" ? "en" : "ko"),
                            member: auth.user,
                            authBusy,
                            themePreference: theme.preference,
                            onThemeChange: changeTheme,
                            onSelectLanguage: changeLanguage,
                            onUpdateProfileDetails: async (
                                input: ProfileDetailsUpdate,
                                signal: AbortSignal,
                            ) => {
                                await auth.updateProfileDetails(input, signal);
                                showToast("profileDetailsSaved");
                            },
                            onUploadProfileImage: async (dataUrl: string, signal: AbortSignal) => {
                                await auth.uploadProfileImage(dataUrl, signal);
                                showToast("profileImageSaved");
                            },
                            onUpdateProfileImage: async (
                                profileImageUrl: string,
                                signal: AbortSignal,
                            ) => {
                                await auth.updateProfileImage(profileImageUrl, signal);
                                showToast("profileImageSaved");
                            },
                            onUpdateNickname: async (nickname: string, signal: AbortSignal) => {
                                await auth.updateNickname(nickname, signal);
                                showToast("nicknameSaved");
                            },
                            onAccountAction: (purpose: AccountPurpose) => {
                                if (auth.user)
                                    setAccountAction({ purpose, email: auth.user.email });
                            },
                        }}
                    />
                </ProfileSetupBoundary>
            )}
            <RouteAccessibility
                contentKey={
                    mockupScreen ??
                    (isMemberPath(location.pathname) || showAuthFailure || recovering
                        ? auth.status
                        : undefined)
                }
            />
            <ScrollRestoration />
            {authOpen && !auth.user && auth.status !== "checking" && !showAuthFailure && (
                <AuthDialog
                    destination={destination}
                    onEmailSent={showEmailRequest}
                    onCancelSocial={auth.cancelSocial}
                    onClose={closeAuth}
                    onSubmit={login}
                    busy={authBusy}
                    message={auth.message}
                    {...(auth.retryAt === undefined ? {} : { retryAt: auth.retryAt })}
                    {...(auth.remainingAttempts === undefined
                        ? {}
                        : { remainingAttempts: auth.remainingAttempts })}
                    onRetryProfile={retryProfile}
                    onComplete={(mode) =>
                        showToast(mode === "signup" ? "signupComplete" : "resetComplete")
                    }
                />
            )}
            {toast && (!toast.info || auth.status === "anonymous") && (
                <Toast
                    key={toast.id}
                    message={toast.text ?? t(`auth.${toast.message}`)}
                    tone={toast.error ? "error" : toast.info ? "info" : "success"}
                    durationMs={toast.error ? 6000 : 3000}
                    onDismiss={() => setToast(null)}
                />
            )}
            {accountAction && (
                <AccountActionFlow
                    key={accountAction.purpose}
                    purpose={accountAction.purpose}
                    email={accountAction.email}
                    onEmailSent={showEmailRequest}
                    onClose={() => {
                        if (auth.user) setAccountAction(null);
                        else {
                            setAccountLeavingKey(location.key);
                            void Promise.resolve(navigate(pagePaths.plaza, { replace: true })).then(
                                () => setAccountAction(null),
                            );
                        }
                    }}
                    onResult={async (result) => {
                        setAccountLeavingKey(location.key);
                        await navigate(pagePaths.plaza, { replace: true });
                        auth.endSession();
                        setAccountAction(null);
                        setAccountResult(result.outcome === "complete" ? null : result);
                        if (result.outcome === "complete")
                            showToast(
                                result.purpose === "ACCOUNT_DELETION"
                                    ? "accountDeleted"
                                    : "passwordChanged",
                            );
                    }}
                />
            )}
            {accountResult && (
                <AccountResultDialog
                    result={accountResult}
                    onClose={() => setAccountResult(null)}
                    onLogin={() => {
                        setAccountResult(null);
                        openAuth();
                    }}
                />
            )}
        </AppShell>
    );
}

function ProfileSetupBoundary({
    member,
    onUpdate,
    children,
    onActivity,
}: {
    onActivity: (active: boolean) => void;
    member: PageContext["member"];
    onUpdate: PageContext["onUpdateProfileDetails"];
    children: ReactNode;
}) {
    return member ? (
        <ProfileSetupGate
            key={member.userId}
            member={member}
            onUpdate={onUpdate}
            onActivity={onActivity}
        >
            {children}
        </ProfileSetupGate>
    ) : (
        children
    );
}
