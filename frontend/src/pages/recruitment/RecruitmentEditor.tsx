import { useState } from "react";
import { useTranslation } from "react-i18next";
import { useLocation, useNavigate, useOutletContext } from "react-router";
import type { PageContext } from "@/routing/context";
import {
    Autocomplete,
    Button,
    Card,
    Checkbox,
    FilePicker,
    RangeSelector,
    Icon,
    NumberStepper,
    TextArea,
    TextField,
    Tooltip,
} from "@/components/ui";
import { ConfirmAction } from "@/components/features/recruitment/ConfirmAction";
import {
    MatchingCalendar,
    MatchingGender,
    MatchingProgress,
    MatchingStepNav,
} from "@/components/features/matching/MatchingFormSteps";
import { formatDateRange } from "@/i18n/locale";
import { TravelStyleChoices } from "@/components/features/matching/TravelStyleChoices";
import { profileStyleCodes, profileStyleQuestions } from "@/data/profileStyle";
import type { Destination, Detail, Draft } from "@/hooks/recruitment.types";
import {
    useCatalog,
    useRecruitmentActions,
    useStyle,
} from "@/hooks/api/recruitment/useRecruitment";
import { useKoreanDate } from "@/hooks/api/matching/useKoreanDate";
import { useRecruitmentLinks } from "./useRecruitmentLinks";
import { QueryState } from "./shared";
import { recruitmentPicture } from "./recruitmentPicture";
import { useAgeCondition } from "./useAgeCondition";

const questions = [
    "destination",
    "dates",
    "capacity",
    "gender",
    "age",
    ...profileStyleQuestions,
    "title",
    "review",
] as const;
const questionIcons = {
    destination: "journey-place",
    dates: "journey-dates",
    capacity: "journey-people",
    gender: "journey-people",
    age: "journey-age",
    planning: "journey-plan",
    pace: "journey-pace",
    together: "journey-together",
    spending: "journey-budget",
    title: "journey-register",
    review: "journey-list",
} as const;
const lastStep = questions.length - 1;

type EditorProps = { detail?: Detail; back: string };
export function RecruitmentEditor(props: EditorProps) {
    const catalog = useCatalog();
    const style = useStyle();
    if (!catalog.data) return <QueryState {...catalog} />;
    if (!props.detail && !style.data && !style.error) return <QueryState {...style} />;
    return <DraftForm {...props} places={catalog.data} profile={style.data ?? {}} />;
}
function DraftForm({
    detail,
    back,
    places,
    profile,
}: EditorProps & { places: Destination[]; profile: Record<string, number> }) {
    const { t, i18n } = useTranslation();
    const { onSuccess } = useOutletContext<PageContext>();
    const [step, setStep] = useState(detail ? lastStep : 0);
    const [furthestStep, setFurthestStep] = useState(step);
    const question = questions[step]!;
    const styleQuestion = profileStyleQuestions.find((key) => key === question);
    const links = useRecruitmentLinks();
    const navigate = useNavigate();
    const location = useLocation();
    function returnToParent() {
        if (location.state?.openedRecruitmentEditor) void navigate(-1);
        else void navigate(back, { replace: true });
    }
    const today = useKoreanDate();
    const post = detail?.recruitment;
    const [thumbnail, setThumbnail] = useState(() =>
        post ? (links.preview?.recruitment.thumbnail(post.recruitmentId) ?? null) : null,
    );
    const [reading, setReading] = useState(false);
    const [fileError, setFileError] = useState<"fileInvalid" | "fileTooLarge" | null>(null);
    function choosePhoto(file: File) {
        setFileError(null);
        if (!["image/jpeg", "image/png"].includes(file.type)) return setFileError("fileInvalid");
        if (file.size > 5 * 1024 * 1024) return setFileError("fileTooLarge");
        setReading(true);
        const reader = new FileReader();
        reader.onerror = () => {
            setFileError("fileInvalid");
            setReading(false);
        };
        reader.onload = async () => {
            try {
                const image = new Image();
                image.src = String(reader.result);
                await image.decode();
                setThumbnail(image.src);
            } catch {
                setFileError("fileInvalid");
            } finally {
                setReading(false);
            }
        };
        reader.readAsDataURL(file);
    }
    const locked = (post?.memberCount ?? 1) > 1;
    const [query, setQuery] = useState(post?.destinationName ?? "");
    const [draft, setDraft] = useState<Required<Draft>>(() => ({
        destinationId: post?.destinationId ?? 0,
        startDate: post?.startDate ?? "",
        endDate: post?.endDate ?? "",
        capacity: post?.capacity ?? 4,
        preferredGender: post?.preferredGender ?? null,
        preferredMinAge: post?.preferredMinAge ?? null,
        preferredMaxAge: post?.preferredMaxAge ?? null,
        title: post?.title ?? "",
        description: detail?.description ?? "",
        travelStyle: post?.travelStyle ?? profile,
    }));
    const update = (patch: Partial<Required<Draft>>) =>
        setDraft((current) => ({ ...current, ...patch }));
    const actions = useRecruitmentActions();
    const planChanged =
        post &&
        (post.destinationId !== draft.destinationId ||
            post.startDate !== draft.startDate ||
            post.endDate !== draft.endDate);
    const [anyAge, setAnyAge] = useState(
        post?.preferredMinAge == null && post?.preferredMaxAge == null,
    );
    const badAge =
        !anyAge &&
        draft.preferredMinAge != null &&
        draft.preferredMaxAge != null &&
        draft.preferredMinAge > draft.preferredMaxAge;
    function isAnswered(key: (typeof questions)[number]) {
        switch (key) {
            case "destination":
                return !!draft.destinationId;
            case "dates":
                return (
                    !!draft.startDate && draft.startDate <= draft.endDate && draft.endDate >= today
                );
            case "age":
                return !badAge;
            case "title":
                return !reading && !!draft.title.trim() && !!draft.description.trim();
            case "review":
            case "gender":
            case "capacity":
                return true;
            default:
                return !!draft.travelStyle?.[profileStyleCodes[key]];
        }
    }
    const firstMissing = questions.findIndex((key) => !isAnswered(key));
    const invalid = firstMissing !== -1;
    const canContinue = isAnswered(question);
    const ageCondition = useAgeCondition(
        anyAge ? null : (draft.preferredMinAge ?? null),
        anyAge ? null : (draft.preferredMaxAge ?? null),
    );
    const minAge = draft.preferredMinAge ?? 0;
    const maxAge = draft.preferredMaxAge ?? Math.max(100, minAge);
    const title =
        question === "review"
            ? t("recruit.askReview")
            : question === "capacity"
              ? t("recruit.askCapacity")
              : question === "gender"
                ? t("recruit.askGender")
                : question === "together"
                  ? t("recruit.askTogether")
                  : t(`matchingFlow.questions.${question}`);
    const stages = [
        { start: "destination", label: t("recruit.destination"), icon: "journey-place" },
        { start: "dates", label: t("recruit.period"), icon: "journey-dates" },
        { start: "capacity", label: t("recruit.participants"), icon: "journey-people" },
        { start: "gender", label: t("recruit.conditions"), icon: "journey-age" },
        { start: "planning", label: t("recruit.style"), icon: "journey-plan" },
        {
            start: "title",
            label: t(post ? "recruit.edit" : "recruit.create"),
            icon: "journey-register",
        },
        { start: "review", label: t("recruit.review"), icon: "journey-list" },
    ] as const;
    const progress = stages.map((stage, index) => {
        const start = questions.indexOf(stage.start);
        const next = stages[index + 1];
        const end = next ? questions.indexOf(next.start) : lastStep;
        return {
            ...stage,
            start,
            completed: next
                ? furthestStep >= end && questions.slice(start, end).every(isAnswered)
                : furthestStep === lastStep && step !== lastStep && !invalid,
        };
    });
    const group = progress.findLastIndex(({ start }) => start <= step);
    function advance() {
        if (step === lastStep) {
            if (!planChanged) save();
            return;
        }
        if (step + 1 === lastStep && invalid) {
            setStep(firstMissing);
            return;
        }
        setFurthestStep((previous) => Math.max(previous, step + 1));
        setStep(step + 1);
    }
    function reviewEdit(target: (typeof questions)[number], label: string) {
        if (actions.busy) return null;
        const readOnly = locked && (target === "destination" || target === "dates");
        return (
            <Tooltip
                className="recruit-review__edit"
                content={t(readOnly ? "recruit.viewOnly" : "recruit.editAction")}
            >
                <Button
                    variant="plain"
                    aria-label={label}
                    onClick={() => setStep(questions.indexOf(target))}
                />
            </Tooltip>
        );
    }
    function save() {
        if (invalid || actions.busy) return;
        void actions.save(
            post?.recruitmentId,
            {
                ...draft,
                title: draft.title.trim(),
                description: draft.description.trim(),
                preferredMinAge: anyAge ? null : draft.preferredMinAge,
                preferredMaxAge: anyAge ? null : draft.preferredMaxAge,
            },
            (result) => {
                const id = result.recruitment.recruitmentId;
                links.preview?.recruitment.setThumbnail(id, thumbnail);
                onSuccess(t(post ? "recruit.postUpdated" : "recruit.postCreated"));
                if (post) returnToParent();
                else void navigate(links.link("post", id), { replace: true });
            },
        );
    }
    return (
        <div className="matching-view page-enter">
            <div className="matching-section-nav">
                <Button
                    variant="plain"
                    className="settings-back matching-back"
                    onClick={returnToParent}
                >
                    <Icon name="arrow" className="matching-back-arrow" variant="outline" />
                    {t("matchingEntry.back")}
                </Button>
            </div>
            <section
                className="matching-content"
                aria-label={t(post ? "recruit.edit" : "recruit.create")}
            >
                {post && (
                    <div className="matching-edit-context">
                        <span>
                            <Icon name="edit" />
                            {t("recruit.edit")}
                        </span>
                        <p>{post.title}</p>
                    </div>
                )}
                <MatchingProgress
                    label={t("recruit.progress")}
                    stages={progress}
                    group={group}
                    onSelectCompleted={
                        actions.busy ? undefined : (index) => setStep(progress[index]!.start)
                    }
                />
                <form
                    className={`matching-question${question === "dates" ? " matching-question--dates" : question === "title" || question === "review" ? " matching-question--confirm" : ""}`}
                    onSubmit={(e) => {
                        e.preventDefault();
                        if (!canContinue || actions.busy) return;
                        advance();
                    }}
                >
                    <div className="matching-question__body" key={question}>
                        <header className="matching-heading">
                            <h2 aria-live="polite">
                                <Icon name={questionIcons[question]} />
                                {title}
                            </h2>
                            {locked && step < 2 && <p>{t("recruit.locked")}</p>}
                            {styleQuestion && (
                                <p>
                                    {t(
                                        post
                                            ? "matchingFlow.styleEditHint"
                                            : "matchingFlow.styleSelectionHint",
                                    )}
                                </p>
                            )}
                        </header>
                        <div className="matching-question__content">
                            {question === "destination" && (
                                <div className="matching-input-group matching-destination-input">
                                    <Autocomplete
                                        value={
                                            draft.destinationId ? String(draft.destinationId) : ""
                                        }
                                        label={t("matchingFlow.destinationSearch")}
                                        query={query}
                                        disabled={locked}
                                        placeholder={t("matchingFlow.destinationPlaceholder")}
                                        options={places.map((place) => ({
                                            value: String(place.id),
                                            label: place.name,
                                        }))}
                                        emptyLabel={t("recruit.noPlace")}
                                        onQueryChange={(value) => {
                                            setQuery(value);
                                            update({ destinationId: 0 });
                                        }}
                                        onSelect={(option) => {
                                            setQuery(option.label);
                                            update({ destinationId: Number(option.value) });
                                        }}
                                    />
                                </div>
                            )}
                            {question === "dates" && (
                                <MatchingCalendar
                                    label={t("recruit.period")}
                                    disabled={locked}
                                    startDate={draft.startDate}
                                    endDate={draft.endDate}
                                    onChange={(startDate, endDate) =>
                                        update({ startDate, endDate })
                                    }
                                />
                            )}
                            {question === "capacity" && (
                                <NumberStepper
                                    className="recruit-capacity"
                                    label={t("recruit.capacity")}
                                    min={Math.max(2, post?.memberCount ?? 1)}
                                    max={2147483647}
                                    value={draft.capacity}
                                    onChange={(capacity) => update({ capacity })}
                                />
                            )}
                            {question === "gender" && (
                                <MatchingGender
                                    value={draft.preferredGender ?? ""}
                                    onChange={(value) => update({ preferredGender: value || null })}
                                />
                            )}
                            {question === "age" && (
                                <div className="matching-age-range">
                                    <Checkbox
                                        label={t("matchingFlow.anyAge")}
                                        checked={anyAge}
                                        onChange={(event) => {
                                            setAnyAge(event.target.checked);
                                            if (
                                                !event.target.checked &&
                                                draft.preferredMinAge == null &&
                                                draft.preferredMaxAge == null
                                            )
                                                update({
                                                    preferredMinAge: 20,
                                                    preferredMaxAge: 40,
                                                });
                                        }}
                                    />
                                    <RangeSelector
                                        label={t("matchingFlow.age")}
                                        lowerLabel={t("matchingFlow.minAge")}
                                        upperLabel={t("matchingFlow.maxAge")}
                                        lowerValueLabel={t("matchingFlow.ageValue", {
                                            count: minAge,
                                        })}
                                        upperValueLabel={t("matchingFlow.ageValue", {
                                            count: maxAge,
                                        })}
                                        min={0}
                                        max={Math.max(100, maxAge)}
                                        ticks={[0, 20, 30, 40, 50, 60, 70, 80, 90, 100]}
                                        value={anyAge ? [20, 40] : [minAge, maxAge]}
                                        disabled={anyAge}
                                        onChange={([lower, upper]) =>
                                            update({
                                                preferredMinAge:
                                                    lower === minAge
                                                        ? draft.preferredMinAge
                                                        : lower,
                                                preferredMaxAge:
                                                    upper === maxAge
                                                        ? draft.preferredMaxAge
                                                        : upper,
                                            })
                                        }
                                    />
                                    {!anyAge && (
                                        <div className="matching-date-pair">
                                            <Checkbox
                                                label={t("matchingFlow.noMinAge")}
                                                checked={draft.preferredMinAge == null}
                                                onChange={(event) =>
                                                    update({
                                                        preferredMinAge: event.target.checked
                                                            ? null
                                                            : Math.min(20, maxAge),
                                                    })
                                                }
                                            />
                                            <Checkbox
                                                label={t("matchingFlow.noMaxAge")}
                                                checked={draft.preferredMaxAge == null}
                                                onChange={(event) =>
                                                    update({
                                                        preferredMaxAge: event.target.checked
                                                            ? null
                                                            : Math.max(40, minAge),
                                                    })
                                                }
                                            />
                                        </div>
                                    )}
                                </div>
                            )}
                            {styleQuestion && (
                                <TravelStyleChoices
                                    question={styleQuestion}
                                    value={
                                        draft.travelStyle?.[profileStyleCodes[styleQuestion]] ?? 0
                                    }
                                    onChange={(value) =>
                                        update({
                                            travelStyle: {
                                                ...draft.travelStyle,
                                                [profileStyleCodes[styleQuestion]]: value,
                                            },
                                        })
                                    }
                                />
                            )}
                            {question === "title" && (
                                <div className="matching-confirm">
                                    <Card className="matching-confirm__card">
                                        <TextField
                                            required
                                            label={t("recruit.subject")}
                                            value={draft.title}
                                            placeholder={t("matchingFlow.titlePlaceholder")}
                                            onChange={(event) =>
                                                update({ title: event.target.value })
                                            }
                                        />
                                        <TextArea
                                            required
                                            label={t("recruit.description")}
                                            rows={5}
                                            value={draft.description}
                                            placeholder={t("recruit.descriptionHint")}
                                            onChange={(event) =>
                                                update({ description: event.target.value })
                                            }
                                        />
                                        {links.preview && (
                                            <div className="recruit-thumbnail">
                                                <div className="recruit-thumbnail-heading">
                                                    <span>{t("recruit.thumbnail")}</span>
                                                    <small>{t("settings.photoFileHint")}</small>
                                                </div>
                                                <div className="recruit-thumbnail-row">
                                                    <img
                                                        src={thumbnail ?? recruitmentPicture(query)}
                                                        alt={t("recruit.thumbnail")}
                                                    />
                                                    <div>
                                                        <div className="recruit-row">
                                                            <FilePicker
                                                                className="recruit-photo-picker"
                                                                label={t(
                                                                    thumbnail
                                                                        ? "recruit.replacePhoto"
                                                                        : "recruit.selectPhoto",
                                                                )}
                                                                accept="image/jpeg,image/png"
                                                                disabled={reading || actions.busy}
                                                                onSelect={choosePhoto}
                                                            >
                                                                <Icon name="edit" />
                                                                {t(
                                                                    thumbnail
                                                                        ? "recruit.replacePhoto"
                                                                        : "recruit.selectPhoto",
                                                                )}
                                                            </FilePicker>
                                                            {thumbnail && (
                                                                <Button
                                                                    variant="plain"
                                                                    className="recruit-photo-remove"
                                                                    disabled={
                                                                        reading || actions.busy
                                                                    }
                                                                    onClick={() => {
                                                                        setThumbnail(null);
                                                                        setFileError(null);
                                                                    }}
                                                                >
                                                                    {t("recruit.removePhoto")}
                                                                </Button>
                                                            )}
                                                        </div>
                                                        <small>
                                                            {t("recruit.defaultPhotoHint")}
                                                        </small>
                                                    </div>
                                                </div>
                                                {fileError && (
                                                    <p role="alert" className="matching-error">
                                                        {t(`settings.imageMessages.${fileError}`)}
                                                    </p>
                                                )}
                                            </div>
                                        )}
                                    </Card>
                                </div>
                            )}
                            {question === "review" && (
                                <div className="matching-confirm">
                                    <Card className="matching-confirm__card recruit-review">
                                        <div className="recruit-review__post">
                                            {reviewEdit("title", t("recruit.edit"))}
                                            <img
                                                src={thumbnail ?? recruitmentPicture(query)}
                                                alt=""
                                            />
                                            <div>
                                                <h3>{draft.title.trim()}</h3>
                                                <p>{draft.description.trim()}</p>
                                            </div>
                                        </div>
                                        <dl className="matching-conditions-summary">
                                            <div>
                                                <dt>
                                                    <Icon name="journey-place" />
                                                    {t("recruit.destination")}
                                                    {reviewEdit(
                                                        "destination",
                                                        t("recruit.destination"),
                                                    )}
                                                </dt>
                                                <dd>{query}</dd>
                                            </div>
                                            <div>
                                                <dt>
                                                    <Icon name="journey-dates" />
                                                    {t("recruit.period")}
                                                    {reviewEdit("dates", t("recruit.period"))}
                                                </dt>
                                                <dd>
                                                    {formatDateRange(
                                                        i18n.resolvedLanguage ?? "ko",
                                                        draft.startDate,
                                                        draft.endDate,
                                                    )}
                                                </dd>
                                            </div>
                                            <div>
                                                <dt>
                                                    <Icon name="journey-people" />
                                                    {t("recruit.capacity")}
                                                    {reviewEdit("capacity", t("recruit.capacity"))}
                                                </dt>
                                                <dd>
                                                    {t("matchingEntry.people", {
                                                        count: draft.capacity,
                                                    })}
                                                </dd>
                                            </div>
                                            <div>
                                                <dt>
                                                    <Icon name="journey-age" />
                                                    {t("recruit.conditions")}
                                                    {reviewEdit("gender", t("recruit.conditions"))}
                                                </dt>
                                                <dd>
                                                    {t("recruit.audienceSummary", {
                                                        gender: t(
                                                            `recruit.gender.${draft.preferredGender ?? "all"}`,
                                                        ),
                                                        age: ageCondition,
                                                    })}
                                                </dd>
                                            </div>
                                            {profileStyleQuestions.map((key) => {
                                                const level = ([1, 2, 3, 4, 5] as const).find(
                                                    (value) =>
                                                        value ===
                                                        draft.travelStyle?.[profileStyleCodes[key]],
                                                );
                                                return (
                                                    <div key={key}>
                                                        <dt>
                                                            <Icon name={questionIcons[key]} />
                                                            {t(`matchingFlow.styleLabels.${key}`)}
                                                            {reviewEdit(
                                                                key,
                                                                t(
                                                                    `matchingFlow.styleLabels.${key}`,
                                                                ),
                                                            )}
                                                        </dt>
                                                        <dd>
                                                            {level &&
                                                                t(
                                                                    `matchingFlow.styleDegrees.${key}.${level}`,
                                                                )}
                                                        </dd>
                                                    </div>
                                                );
                                            })}
                                        </dl>
                                    </Card>
                                    {actions.error && (
                                        <p className="matching-error" role="alert">
                                            {t(`recruit.${actions.error}`)}
                                        </p>
                                    )}
                                    {planChanged ? (
                                        <ConfirmAction
                                            action="changePlan"
                                            subject={draft.title}
                                            disabled={invalid || actions.busy}
                                            onConfirm={save}
                                        />
                                    ) : (
                                        <Button
                                            type="submit"
                                            variant="brand"
                                            className="step-action-button"
                                            disabled={invalid}
                                            loading={actions.busy}
                                        >
                                            <Icon name="check" variant="outline" />
                                            {t(post ? "recruit.save" : "recruit.publish")}
                                        </Button>
                                    )}
                                </div>
                            )}
                        </div>
                    </div>
                    <MatchingStepNav
                        first={step === 0}
                        last={step === lastStep}
                        busy={actions.busy}
                        canContinue={canContinue}
                        onPrevious={() => setStep(step - 1)}
                    />
                </form>
            </section>
        </div>
    );
}
