import { useTheme } from "@/hooks/useTheme";
import { useEffect, useState } from "react";
import { isRouteErrorResponse, useRouteError } from "react-router";
import { useTranslation } from "react-i18next";
import { Brand, Button, ButtonLink, PageState, Spinner, type PageStateKind } from "@/components/ui";

type StatusPageProps = {
    kind: Exclude<PageStateKind, "loading">;
    reloadHome?: boolean;
    onRetry?: () => void;
};

export function StatusPage({ kind, reloadHome = false, onRetry }: StatusPageProps) {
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
        <main id="main-content" tabIndex={-1} className="status-page status-page--illustrated">
            <PageState
                kind={kind}
                title={t(`pageState.${kind}.title`)}
                description={t(`pageState.${kind}.description`)}
                actions={
                    <>
                        <ButtonLink to="/" reloadDocument={reloadHome}>
                            {t("pageState.home")}
                        </ButtonLink>
                        {(kind === "error" || kind === "serverError") && (
                            <Button
                                variant="cancel"
                                onClick={onRetry ?? (() => window.location.reload())}
                            >
                                {t("pageState.retry")}
                            </Button>
                        )}
                    </>
                }
            />
        </main>
    );
}

export function NotFoundPage() {
    return <StatusPage kind="notFound" />;
}
export function RouteErrorPage() {
    const error: unknown = useRouteError();
    return (
        <StatusPage
            kind={
                isRouteErrorResponse(error)
                    ? error.status === 404
                        ? "notFound"
                        : error.status >= 500
                          ? "serverError"
                          : "error"
                    : "error"
            }
        />
    );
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
    const [visible, setVisible] = useState(false);
    useEffect(() => {
        const timer = window.setTimeout(() => setVisible(true), 300);
        return () => window.clearTimeout(timer);
    }, []);
    return (
        <div className={`app-theme app-theme--${resolved} root-loading`}>
            {visible && (
                <>
                    <Brand />
                    <Spinner label={t("pageState.loading.label")} labelHidden />
                </>
            )}
        </div>
    );
}
