import { createContext } from "react";
import type { CompanionRequest } from "./matching.types";
import type { components } from "@/api/generated/schema";

export type RoomSummary = components["schemas"]["RoomSummaryResponse"];
export type ChatTarget = Pick<
    RoomSummary,
    "roomId" | "roomType" | "companionNickname" | "companionProfileImageUrl" | "tripTitle"
>;

export const LiveChatContext = createContext<{
    userId: number;
    current: ChatTarget | undefined;
    open: (room: ChatTarget) => void;
    showList: () => void;
} | null>(null);

export function companionTarget(request: CompanionRequest): ChatTarget | null {
    if (
        request.status !== "ACCEPTED" ||
        !request.roomId ||
        !Number.isSafeInteger(request.roomId) ||
        request.roomId < 1
    )
        return null;
    return {
        roomType: "COMPANION",
        roomId: request.roomId,
        companionNickname: request.candidate?.nickname ?? null,
        companionProfileImageUrl: request.candidate?.profileImageUrl ?? null,
        tripTitle: null,
    };
}
