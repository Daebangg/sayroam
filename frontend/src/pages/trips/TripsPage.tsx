import { DelayedLoading } from "@/components/layout/DelayedLoading";
import { useState } from "react";
import { useOutletContext, useSearchParams } from "react-router";
import { useTranslation } from "react-i18next";
import {
    Button,
    ButtonLink,
    DiscoveryWordmark,
    Icon,
    PageState,
    TravelArtwork,
} from "@/components/ui";
import { MyTripList, type TripCardData } from "@/components/features/travel/MyTripList";
import { DiscoveryFilterFields } from "@/components/features/matching/DiscoveryFilterFields";
import { destinationPicture } from "@/components/features/travel/destinationPicture";
import { pagePaths, tripDetailPath } from "@/routing/paths";
import { PreviewDialog } from "@/components/features/travel/PreviewDialog";
import { tripPreviews } from "@/data/preview";
import { useMyTrips, type MyTripsStatus } from "@/hooks/api/trips/useMyTrips";
import { usePreviewNavigation } from "@/hooks/usePreviewNavigation";
import type { PageContext } from "@/routing/context";

export function TripsPage() {
    const { isPreview } = usePreviewNavigation();
    const { member } = useOutletContext<PageContext>();
    const { t } = useTranslation();
    if (!isPreview) return member && <MemberTrips key={member.userId} userId={member.userId} />;
    const items = tripPreviews.map((trip) => ({
        ...trip,
        title: t(trip.title),
        destinationId: trip.id,
        destinationName: t(`mockup.tripPlaces.${trip.id}`),
        people: { current: trip.participants, total: trip.capacity },
    }));
    return <TripBoard items={items} status="ready" isPreview />;
}

function MemberTrips({ userId }: { userId: number }) {
    const { t } = useTranslation();
    const { trips, status, reload } = useMyTrips(userId);
    const items = trips.map((trip) => ({
        id: String(trip.tripId),
        title: trip.title ?? t("trips.untitled"),
        destinationId: String(trip.destinationId),
        destinationName: trip.destinationName,
        startDate: trip.startDate,
        endDate: trip.endDate,
        cover: destinationPicture(trip.destinationName),
        to: tripDetailPath(trip.tripId),
    }));
    return <TripBoard items={items} status={status} reload={reload} />;
}

type TripBoardProps = {
    items: TripCardData[];
    status: MyTripsStatus;
    reload?: () => void;
    isPreview?: boolean;
};

function TripBoard({ items, status, reload, isPreview }: TripBoardProps) {
    const { t } = useTranslation();
    const [params, setParams] = useSearchParams();
    const [creating, setCreating] = useState(false);
    const query = params.get("q")?.trim() ?? "";
    const destination = params.get("destination");
    const start = params.get("start");
    const end = params.get("end");
    const places = new Map(items.map((trip) => [trip.destinationId, trip.destinationName]));
    const keyword = query.toLowerCase();
    const trips = items.filter(
        (trip) =>
            (!destination || trip.destinationId === destination) &&
            (!start || trip.endDate >= start) &&
            (!end || trip.startDate <= end) &&
            (!keyword ||
                [trip.title, trip.destinationName].some((text) =>
                    text.toLowerCase().includes(keyword),
                )),
    );
    function change(updates: Record<string, string>) {
        const next = new URLSearchParams(params);
        for (const [key, value] of Object.entries(updates)) {
            if (value) next.set(key, value);
            else next.delete(key);
        }
        setParams(next, { replace: true });
    }
    return (
        <main
            id="main-content"
            tabIndex={-1}
            className="matching-workspace recruitment recruit-board panel-list-layout trips-board"
        >
            <header className="recruit-heading">
                <div className="roam-discovery-message">
                    <h1 className="roam-discovery-heading">
                        <span className="visually-hidden">{t("trips.heading")}</span>
                        <DiscoveryWordmark state="trips" />
                    </h1>
                    <p className="roam-discovery-description">{t("trips.explore")}</p>
                </div>
                <div className="roam-match-filters">
                    <div className="matching-recruitments__filters roam-candidate-filters">
                        <DiscoveryFilterFields
                            key={params.toString()}
                            queryKey="q"
                            placeholder={t("trips.tripSearch")}
                            places={places}
                            change={change}
                        />
                    </div>
                </div>
                {isPreview ? (
                    <Button
                        variant="brand"
                        className="recruit-write"
                        onClick={() => setCreating(true)}
                    >
                        <Icon name="plus" variant="outline" />
                        {t("trips.create")}
                    </Button>
                ) : (
                    <ButtonLink variant="brand" className="recruit-write" to={pagePaths.plaza}>
                        <Icon name="plus" variant="outline" />
                        {t("trips.create")}
                    </ButtonLink>
                )}
            </header>
            <div
                key={params.toString()}
                className="roam-match-scroll"
                role="region"
                aria-label={t("trips.heading")}
                tabIndex={0}
            >
                {status === "ready" && query && (
                    <p className="visually-hidden" role="status">
                        {t("trips.searchResults", { query, count: trips.length })}
                    </p>
                )}
                {status === "loading" ? (
                    <DelayedLoading>
                        <PageState
                            kind="loading"
                            headingAs="h3"
                            title={t("trips.loading")}
                            description={t("trips.loading")}
                        />
                    </DelayedLoading>
                ) : status === "failed" ? (
                    <PageState
                        kind="error"
                        headingAs="h3"
                        title={t("trips.loadErrorTitle")}
                        description={t("trips.loadErrorDescription")}
                        actions={
                            <Button variant="brand" onClick={reload}>
                                {t("trips.retry")}
                            </Button>
                        }
                    />
                ) : !items.length ? (
                    <div className="travel-empty">
                        <TravelArtwork />
                        <h2>{t("trips.emptyTitle")}</h2>
                        <p>{t("trips.emptyDescription")}</p>
                    </div>
                ) : trips.length ? (
                    <MyTripList trips={trips} />
                ) : (
                    <div className="matching-filter-empty roam-filter-empty" role="status">
                        <div className="matching-filter-empty__illustration" aria-hidden="true">
                            <Icon name="search" />
                        </div>
                        <h3>{t("trips.noResults")}</h3>
                        <p>{t("recruit.adjustFilters")}</p>
                    </div>
                )}
            </div>
            {isPreview && (
                <PreviewDialog
                    open={creating}
                    title={t("trips.create")}
                    description={t("mockup.createTripDescription")}
                    scene="coast"
                    onClose={() => setCreating(false)}
                />
            )}
        </main>
    );
}
