import { RecruitmentPage } from "@/pages/recruitment/RecruitmentPage";
import { useContext } from "react";
import { useNavigate, useSearchParams } from "react-router";
import { useTranslation } from "react-i18next";
import { StatusPage } from "@/pages/status/StatusPage";
import { DropdownMenu, httpStates } from "@/components/ui";
import { ProfileSetupPage } from "@/pages/onboarding/ProfileSetupPage";
import { HomePage } from "@/pages/home/HomePage";
import { TripsPage } from "@/pages/trips/TripsPage";
import { PreviewChatContext } from "@/hooks/usePreviewChat";
import { mockupScreens, mockupUrl, type MockupScreen } from "@/routing/mockups";

const recruitmentExamples = ["normal", "api-error", "posts-error", "catalog-error"] as const;

export function MockupPage({ screen }: { screen: MockupScreen }) {
    const { t } = useTranslation();
    const navigate = useNavigate();
    const chat = useContext(PreviewChatContext);
    const [params, setParams] = useSearchParams();
    const board =
        screen === "recruitments" &&
        !["post", "create", "chat", "application"].some((key) => params.has(key));
    const example =
        recruitmentExamples.find((item) => board && item === params.get("example")) ??
        recruitmentExamples[0];
    const httpState =
        httpStates.find(({ code }) => code === params.get("example")) ?? httpStates[0];
    function selectExample(value: string) {
        const next = new URLSearchParams(params);
        if (value === "normal") next.delete("example");
        else next.set("example", value);
        setParams(next, { replace: true });
    }
    const retry = () => selectExample("normal");
    const post = params.get("returnPost");
    const setup =
        screen === "profile-setup" && post && /^[1-9]\d*$/.test(post)
            ? chat?.recruitment
            : undefined;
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
                {board && (
                    <DropdownMenu
                        label={t("mockup.recruitmentState")}
                        value={example}
                        options={recruitmentExamples.map((value) => ({
                            value,
                            label: t(`mockup.recruitmentExamples.${value}`),
                        }))}
                        onChange={selectExample}
                    />
                )}
                {screen === "errors" && (
                    <DropdownMenu
                        label={t("brand.pageStates")}
                        value={httpState.code}
                        options={httpStates.map(({ code, kind }) => ({
                            value: code,
                            label: t(`pageState.${kind}.label`),
                        }))}
                        onChange={selectExample}
                    />
                )}
            </aside>
            {screen === "profile-setup" ? (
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
            ) : screen === "errors" ? (
                <StatusPage
                    kind={httpState.kind}
                    homePath={mockupUrl("home")}
                    onRetry={() => void navigate(mockupUrl("home"), { replace: true })}
                />
            ) : screen === "home" ? (
                <HomePage />
            ) : screen === "trips" ? (
                <TripsPage />
            ) : (
                <RecruitmentPage
                    previewFailure={
                        example === "normal"
                            ? undefined
                            : {
                                  posts: example !== "catalog-error",
                                  catalog: example !== "posts-error",
                                  retry,
                              }
                    }
                />
            )}
        </>
    );
}
