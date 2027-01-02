import { createContext } from "react";
import type { components } from "@/api/generated/schema";

export type RoomSummary = components["schemas"]["RoomSummaryResponse"];
export type ChatTarget = Pick<
    RoomSummary,
    | "roomId"
    | "roomType"
    | "roomStatus"
    | "companionNickname"
    | "companionProfileImageUrl"
    | "tripTitle"
>;

export const LiveChatContext = createContext<{
    userId: number;
    current: ChatTarget | undefined;
    open: (room: ChatTarget) => void;
    showList: () => void;
} | null>(null);
