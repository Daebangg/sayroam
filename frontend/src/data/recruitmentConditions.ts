import type { Draft, Post } from "@/hooks/recruitment.types";

export function recruitmentConditionsChanged(post: Post, draft: Draft) {
    return (
        post.destinationId !== draft.destinationId ||
        post.startDate !== draft.startDate ||
        post.endDate !== draft.endDate ||
        post.preferredMinAge !== (draft.preferredMinAge ?? null) ||
        post.preferredMaxAge !== (draft.preferredMaxAge ?? null) ||
        post.preferredGender !== (draft.preferredGender ?? null)
    );
}
