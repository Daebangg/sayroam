import { DelayedLoading } from "@/components/layout/DelayedLoading";
import { useTheme } from "@/hooks/useTheme";
import { useEffect } from "react";
import { isRouteErrorResponse, useRouteError } from "react-router";
import { useTranslation } from "react-i18next";
import { Brand, Button, ButtonLink, PageState, Spinner, type PageStateKind } from "@/components/ui";

type StatusPageProps = {
    kind: Exclude<PageStateKind, "loading">;
    homePath?: string;
    reloadHome?: boolean;
    onRetry?: () => void;
};

export function StatusContent({
    kind,
    homePath = "/",
    reloadHome = false,
    onRetry,
    headingAs,
}: Omit<StatusPageProps, "kind"> & { kind: PageStateKind; headingAs: "h1" | "h3" }) {
    const { t } = useTranslation();
    return (
        <PageState
            kind={kind}
            headingAs={headingAs}
            title={t(`pageState.${kind}.title`)}
            description={
                kind === "badRequest" || kind === "forbidden"
                    ? null
                    : t(`pageState.${kind}.description`)
            }
            actions={
                kind !== "loading" && (
                    <>
                        <ButtonLink
                            to={homePath}
                            reloadDocument={reloadHome}
                            variant={kind === "error" ? "cancel" : "plain"}
                        >
                            {t("pageState.home")}
                        </ButtonLink>
                        {(kind === "error" || kind === "serverError") && (
                            <Button
                                variant={kind === "error" ? "brand" : "plain"}
                                onClick={onRetry ?? (() => window.location.reload())}
                            >
                                {t("pageState.retry")}
                            </Button>
                        )}
                    </>
                )
            }
        />
    );
}

export function StatusPage({ kind, ...actions }: StatusPageProps) {
    const { t } = useTranslation();
    useEffect(() => {
        const heading = document.querySelector<HTMLElement>("main h1");
        heading?.setAttribute("tabindex", "-1");
        heading?.focus({ preventScroll: true });
    }, [kind]);
    useEffect(() => {
        document.title = `${t(`pageState.${kind}.title`)} · ${t("app.name")}`;
    }, [kind, t]);
    return (
        <main
            id="main-content"
            tabIndex={-1}
            className={
                kind === "error"
                    ? "status-page status-page--illustrated"
                    : "status-page status-page--coast"
            }
        >
            <StatusContent kind={kind} headingAs="h1" {...actions} />
        </main>
    );
}

export function NotFoundPage() {
    return <StatusPage kind="notFound" />;
}
export function RouteErrorPage() {
    const error: unknown = useRouteError();
    if (!isRouteErrorResponse(error)) return <StatusPage kind="error" />;
    if (error.status === 400) return <StatusPage kind="badRequest" />;
    if (error.status === 403) return <StatusPage kind="forbidden" />;
    if (error.status === 404) return <NotFoundPage />;
    return <StatusPage kind={error.status >= 500 ? "serverError" : "error"} />;
}
export function RootErrorPage() {
    return (
        <div className="app-theme">
            <StatusPage kind="error" reloadHome />
        </div>
    );
}

export function RootLoadingPage() {
    const { t } = useTranslation();
    const { resolved } = useTheme();
    return (
        <div className={`app-theme app-theme--${resolved} root-loading`}>
            <DelayedLoading>
                <Brand />
                <Spinner label={t("pageState.loading.label")} labelHidden />
            </DelayedLoading>
        </div>
    );
}
