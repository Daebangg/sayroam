export const profileStyleQuestions = ["planning", "pace", "together", "spending"] as const;
export const profileStyleCodes = {
    planning: "planning",
    pace: "daily-pace",
    together: "time-together",
    spending: "spending",
} as const;
export type StyleComparison = {
    score: number;
    items: {
        code: (typeof profileStyleCodes)[ProfileStyleQuestion];
        myScore: number;
        similarity: "SAME" | "SIMILAR" | "SOMEWHAT_DIFFERENT" | "DIFFERENT";
    }[];
};
export type ProfileStyleQuestion = (typeof profileStyleQuestions)[number];
export type ProfileStyleValues = Partial<Record<ProfileStyleQuestion, number>>;
export function hasCompleteStyle(values: ProfileStyleValues): boolean {
    return profileStyleQuestions.every((key) => validScore(values[key]));
}

function validScore(value: number | undefined): value is number {
    return value !== undefined && Number.isInteger(value) && value >= 1 && value <= 5;
}

// 네 문항의 최대 점수 차이(16점)를 기준으로 일치율을 계산한다.
export function compareTravelStyles(
    mine: Record<string, number> | undefined,
    post: Record<string, number>,
): StyleComparison | undefined {
    if (!mine) return;
    const items: StyleComparison["items"] = [];
    let total = 0;
    for (const code of Object.values(profileStyleCodes)) {
        const myScore = mine[code];
        const postScore = post[code];
        if (!validScore(myScore) || !validScore(postScore)) return;
        const difference = Math.abs(myScore - postScore);
        const similarity =
            (["SAME", "SIMILAR", "SOMEWHAT_DIFFERENT"] as const)[difference] ?? "DIFFERENT";
        items.push({ code, myScore, similarity });
        total += difference;
    }
    return { score: 100 * (1 - total / (items.length * 4)), items };
}
