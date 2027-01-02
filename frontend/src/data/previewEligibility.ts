import type { Post, Profile } from "../hooks/recruitment.types";

export type PreviewIdentity = {
    birthDate: string;
    gender: Profile["gender"];
};

export type Criteria = Pick<Post, "preferredMinAge" | "preferredMaxAge" | "preferredGender">;
type Facts = { age: number | null; gender: Profile["gender"] };

export function registeredFacts(identity: PreviewIdentity, today: string): Facts {
    const { birthDate, gender } = identity;
    const age = birthDate
        ? Number(today.slice(0, 4)) -
          Number(birthDate.slice(0, 4)) -
          Number(today.slice(5) < birthDate.slice(5))
        : null;
    return { age, gender };
}

export function profileFacts({ age, gender }: Facts) {
    return { gender, ageDecade: age === null ? null : Math.floor(age / 10) * 10 };
}

export function applicationIssue(post: Criteria, { age, gender }: Facts) {
    const { preferredMinAge: min, preferredMaxAge: max, preferredGender } = post;
    const missingAge = (min !== null || max !== null) && age === null;
    const missingGender = preferredGender !== null && gender === null;
    if (missingAge && missingGender) return "missingBoth";
    if (missingAge) return "missingAge";
    if (missingGender) return "missingGender";
    if (age !== null && ((min !== null && age < min) || (max !== null && age > max)))
        return "wrongAge";
    if (preferredGender && preferredGender !== gender) return "wrongGender";
    return null;
}
