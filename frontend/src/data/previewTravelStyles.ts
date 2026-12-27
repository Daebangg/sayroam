import type { Candidate } from "@/hooks/matching.types";

export const similarStyle: NonNullable<Candidate["travelStyleMatch"]> = {
    score: 93.75,
    category: "SIMILAR",
    items: [
        {
            code: "planning",
            myScore: 2,
            candidateScore: 2,
            difference: 0,
            similarity: "SAME",
        },
        {
            code: "daily-pace",
            myScore: 2,
            candidateScore: 2,
            difference: 0,
            similarity: "SAME",
        },
        {
            code: "time-together",
            myScore: 4,
            candidateScore: 3,
            difference: 1,
            similarity: "SIMILAR",
        },
        {
            code: "spending",
            myScore: 3,
            candidateScore: 3,
            difference: 0,
            similarity: "SAME",
        },
    ],
};

export const styleToDiscuss: NonNullable<Candidate["travelStyleMatch"]> = {
    score: 87.5,
    category: "NEEDS_DISCUSSION",
    items: [
        {
            code: "planning",
            myScore: 2,
            candidateScore: 2,
            difference: 0,
            similarity: "SAME",
        },
        {
            code: "daily-pace",
            myScore: 2,
            candidateScore: 4,
            difference: 2,
            similarity: "SOMEWHAT_DIFFERENT",
        },
        {
            code: "time-together",
            myScore: 4,
            candidateScore: 4,
            difference: 0,
            similarity: "SAME",
        },
        {
            code: "spending",
            myScore: 3,
            candidateScore: 3,
            difference: 0,
            similarity: "SAME",
        },
    ],
};

export const multipleDifferences: NonNullable<Candidate["travelStyleMatch"]> = {
    category: "NEEDS_DISCUSSION",
    score: 68.75,
    items: styleToDiscuss.items.map((item) =>
        item.code === "planning"
            ? { ...item, candidateScore: 5, difference: 3, similarity: "DIFFERENT" }
            : item,
    ),
};
