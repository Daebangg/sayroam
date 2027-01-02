import { RecruitmentPage } from "@/pages/recruitment/RecruitmentPage";
import { useContext, useEffect, useEffectEvent } from "react";
import { useNavigate, useSearchParams } from "react-router";
import { useTranslation } from "react-i18next";
import { Brand, ButtonLink, DropdownMenu, Icon } from "@/components/ui";
import { ProfileSetupPage } from "@/pages/onboarding/ProfileSetupPage";
import { HomePage } from "@/pages/home/HomePage";
import { TripsPage } from "@/pages/trips/TripsPage";
import { PreviewChatContext } from "@/hooks/usePreviewChat";
import { RoomsPage } from "@/pages/rooms/RoomsPage";
import { NotificationInboxPreview } from "@/components/features/notifications/NotificationInboxPreview";
import { mockupScreens, mockupUrl, type MockupScreen } from "@/routing/mockups";

export function MockupPage({ screen }: { screen: MockupScreen }) {
    const { t } = useTranslation();
    const navigate = useNavigate();
    const chat = useContext(PreviewChatContext);
    const [params] = useSearchParams();
    const post = params.get("returnPost");
    const setup =
        screen === "profile-setup" && post && /^[1-9]\d*$/.test(post)
            ? chat?.recruitment
            : undefined;
    const openExample = useEffectEvent(() => {
        if (screen === "chat-list") chat?.openList();
    });
    useEffect(() => {
        openExample();
    }, [screen]);

    const intro = screen === "welcome" || screen === "onboarding";
    return (
        <>
            <aside className="mockup-toolbar" aria-label={t("mockup.screen")}>
                <DropdownMenu
                    label={t("mockup.screen")}
                    value={screen}
                    options={mockupScreens.map((value) => ({
                        value,
                        label: t(`mockup.screens.${value}`),
                    }))}
                    onChange={(value) => {
                        const next = mockupScreens.find((item) => item === value);
                        if (next) void navigate(mockupUrl(next));
                    }}
                />
            </aside>
            {intro ? (
                <main
                    id="main-content"
                    tabIndex={-1}
                    className={`intro-mockup intro-mockup--${screen}`}
                >
                    <div className="intro-mockup__art" />
                    <div className="intro-mockup__content">
                        {screen === "welcome" ? (
                            <>
                                <div className="intro-mockup__brand">
                                    <Brand />
                                </div>
                                <h1 className="visually-hidden">{t("app.name")}</h1>
                            </>
                        ) : (
                            <>
                                <h1>
                                    {t("home.titleFirst")}
                                    <br />
                                    {t("home.titleSecond")}
                                </h1>
                                <p>{t("mockup.onboardingDescription")}</p>
                            </>
                        )}
                        <div className="intro-mockup__action">
                            <span className="intro-progress" aria-hidden="true">
                                <i />
                                <i />
                                <i />
                            </span>
                            <ButtonLink
                                variant="primary"
                                to={mockupUrl(screen === "welcome" ? "onboarding" : "home")}
                            >
                                {t(screen === "welcome" ? "mockup.continue" : "home.start")}
                                <Icon name="arrow" variant="outline" />
                            </ButtonLink>
                        </div>
                    </div>
                </main>
            ) : screen === "profile-setup" ? (
                <ProfileSetupPage
                    member={
                        setup
                            ? {
                                  nickname: setup.inbox.viewer.nickname,
                                  gender: setup.identity.gender,
                                  birthDate: setup.identity.birthDate || null,
                              }
                            : { nickname: "Roam", gender: null, birthDate: null }
                    }
                    savedStyle={setup?.style ?? {}}
                    homePath={
                        setup ? mockupUrl("recruitments") + "&post=" + post : mockupUrl("home")
                    }
                    onSave={async (gender, birthDate) => {
                        if (setup) setup.updateIdentity({ ...setup.identity, gender, birthDate });
                        return true;
                    }}
                />
            ) : screen === "notifications" ? (
                <main id="main-content" tabIndex={-1} className="roam-preview">
                    <header className="roam-preview__heading">
                        <h1>{t("common.notifications")}</h1>
                    </header>
                    <section className="roam-preview__inbox" aria-label={t("common.notifications")}>
                        <NotificationInboxPreview inline source={chat?.recruitment.inbox} />
                    </section>
                </main>
            ) : screen === "home" ? (
                <HomePage />
            ) : screen === "trips" ? (
                <TripsPage />
            ) : screen === "recruitments" ? (
                <RecruitmentPage />
            ) : (
                <RoomsPage />
            )}
        </>
    );
}
