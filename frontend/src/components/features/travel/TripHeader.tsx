import type { ReactNode } from "react";
import { useTranslation } from "react-i18next";
import { Icon, TravelArtwork } from "@/components/ui";
import type { MyTrip } from "@/hooks/trip.types";
import { formatShortDateRange } from "@/i18n/locale";
import { tripScene } from "./tripScene";

type TripHeaderProps = {
    trip: MyTrip;
    /** 채팅방 멤버 수. 혼자 가는 여행이거나 아직 받지 못했으면 0 */
    memberCount: number;
    /** 여행 이름과 이름 수정 */
    children: ReactNode;
};

export function TripHeader({ trip, memberCount, children }: TripHeaderProps) {
    const { t } = useTranslation();
    return (
        <header className="trip-header">
            <div className="trip-header__cover">
                <TravelArtwork scene={tripScene(trip.tripId)} />
            </div>
            <div className="trip-header__card">
                {children}
                <ul className="trip-header__facts">
                    <li>
                        <Icon name="calendar" />
                        {formatShortDateRange(trip.startDate, trip.endDate)}
                    </li>
                    <li>
                        <Icon name="pin" />
                        {trip.destinationName}
                    </li>
                    {memberCount > 0 && (
                        <li className="trip-header__members">
                            <Icon name="matching" />
                            {t("tripDetail.chatMembers", { count: memberCount })}
                        </li>
                    )}
                </ul>
            </div>
        </header>
    );
}
