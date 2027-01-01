import { NotificationInbox } from "@/components/features/notifications/NotificationInbox";
import { NotificationInboxPreview } from "@/components/features/notifications/NotificationInboxPreview";
import { TravelStyleChoices } from "@/components/features/matching/TravelStyleChoices";
import { useOutletContext } from "react-router";
import type { PageContext } from "@/routing/context";
import { useEffect, useState } from "react";
import { calendarToday, formatCalendarDate } from "@/components/ui/inputs/calendar";
import { formatDateRange, formatNumber } from "@/i18n/locale";
import { useTranslation } from "react-i18next";
import {
    Avatar,
    AvatarPicker,
    IconChoiceGroup,
    ThemePicker,
    avatarPresets,
    type AvatarPreset,
    Button,
    ButtonLink,
    PageState,
    type PageStateKind,
    Card,
    Checkbox,
    DropdownMenu,
    DatePicker,
    DateRangeCalendar,
    NumberStepper,
    Icon,
    KeyboardShortcut,
    Modal,
    ModalCloseButton,
    Tag,
    TextField,
    TextArea,
    RangeField,
    RangeSelector,
    Autocomplete,
    FilePicker,
    ImageCropDialog,
    SectionWordmark,
    Divider,
    VerificationCode,
    Tooltip,
    DragPreview,
    type IconName,
    Toast,
    type ToastTone,
    Badge,
    NotificationBadge,
    FilterChips,
    TravelArtwork,
    LivingCoast,
    DiscoveryWordmark,
} from "@/components/ui";
import { BrandAssets } from "@/components/features/brand/BrandAssets";
import { mockupUrl } from "@/routing/mockups";

const colors = ["primary", "sky", "sand", "surface", "text", "muted"] as const;
const icons = [
    "journey-list",
    "journey-place",
    "journey-dates",
    "journey-people",
    "journey-age",
    "journey-plan",
    "journey-pace",
    "journey-together",
    "journey-budget",
    "journey-register",
    "style-plan-essential",
    "style-plan-usual",
    "style-plan-flexible",
    "style-plan-spontaneous",
    "style-plan-free",
    "style-pace-slow",
    "style-pace-relaxed",
    "style-pace-balanced",
    "style-pace-active",
    "style-pace-packed",
    "style-time-independent",
    "style-time-apart",
    "style-time-balanced",
    "style-time-mostly",
    "style-time-together",
    "style-budget-save",
    "style-budget-careful",
    "style-budget-moderate",
    "style-budget-worthwhile",
    "style-budget-experiences",

    "home",
    "trips",
    "matching",
    "rooms",
    "search",
    "bell",
    "conversation",
    "compass",
    "profile",
    "plan",
    "pin",
    "place-attraction",
    "place-activity",
    "place-culture",
    "place-shopping",
    "place-lodging",
    "place-restaurant",
    "guide",
    "bookmark",
    "calendar",
    "settings",
    "keyboard",
    "gender-unset",
    "gender-male",
    "gender-female",
    "edit",
    "grid",
    "plus",
    "minus",
    "request-declined",
    "trash",
    "link",
    "arrow",
    "chevron",
    "close",
    "sun",
    "moon",
    "mail",
    "filter",
    "check",
    "flame",
] as const satisfies readonly IconName[];

export function BrandPage() {
    const { onOpenAuth, onLanguageChange, themePreference, onThemeChange } =
        useOutletContext<PageContext>();
    const [dragStart, setDragStart] = useState<{ x: number; y: number } | null>(null);
    const [avatar, setAvatar] = useState<AvatarPreset>("coast");
    const [pageState, setPageState] = useState<PageStateKind>("notFound");
    const { t, i18n } = useTranslation();
    const [verificationCode, setVerificationCode] = useState("");
    const [selection, setSelection] = useState("planning");
    const [dialogOpen, setDialogOpen] = useState(false);
    const [cropOpen, setCropOpen] = useState(false);
    const [cropSource, setCropSource] = useState<string | null>(null);
    const [photoPreview, setPhotoPreview] = useState<string | null>(null);
    const [gender, setGender] = useState<"unset" | "MALE" | "FEMALE">("unset");
    useEffect(
        () => () => {
            if (cropSource) URL.revokeObjectURL(cropSource);
        },
        [cropSource],
    );
    const [pressed, setPressed] = useState(false);
    const [stylePreviews, setStylePreviews] = useState<Record<string, number>>({});
    const [tagVisible, setTagVisible] = useState(true);
    const [filter, setFilter] = useState("all");
    const [autocompleteQuery, setAutocompleteQuery] = useState("");
    const [autocompleteValue, setAutocompleteValue] = useState("");
    const [rangeSelection, setRangeSelection] = useState<[number, number]>([20, 40]);
    const [rangeExample, setRangeExample] = useState(30);
    const [birthday, setBirthday] = useState("");
    const [range, setRange] = useState({ start: "", end: "" });
    const [departure, setDeparture] = useState("");
    const [travelers, setTravelers] = useState(2);
    const [toast, setToast] = useState<{ id: number; tone: ToastTone } | null>(null);
    const options = [
        { value: "planning", label: t("brand.planning") },
        { value: "looking", label: t("brand.looking") },
        { value: "ready", label: t("brand.ready") },
        { value: "unavailable", label: t("brand.unavailable"), disabled: true },
    ];

    return (
        <main id="main-content" tabIndex={-1} className="brand-page">
            <div className="page-heading">
                <h1>{t("brand.heading")}</h1>
                <Button variant="outline" onClick={onLanguageChange}>
                    {t("common.changeLanguage")}
                </Button>
            </div>
            <div className="section-wordmark-showcase">
                <SectionWordmark variant="settings" />
                <SectionWordmark variant="profile" />
                <SectionWordmark variant="travel-style" />
                <SectionWordmark variant="matching" />
            </div>
            <section className="brand-design-intro">
                <div>
                    <h2>{t("mockup.artwork")}</h2>
                    <p>{t("mockup.designDescription")}</p>
                    <ButtonLink to={mockupUrl("home")}>
                        {t("mockup.openPreviews")}
                        <Icon name="arrow" variant="outline" />
                    </ButtonLink>
                </div>
                <TravelArtwork scene="coast" />
            </section>
            <section className="brand-section" aria-labelledby="brand-page-states-heading">
                <h2 id="brand-page-states-heading" className="section-label">
                    {t("brand.pageStates")}
                </h2>
                <div
                    className="page-state-controls"
                    role="group"
                    aria-label={t("brand.pageStates")}
                >
                    {(["notFound", "error", "serverError", "loading"] as const).map((kind) => (
                        <Button
                            key={kind}
                            variant="outline"
                            aria-pressed={pageState === kind}
                            onClick={() => setPageState(kind)}
                        >
                            {t(`pageState.${kind}.label`)}
                        </Button>
                    ))}
                    <ButtonLink to="/page-that-does-not-exist" variant="outline">
                        {t("brand.open404")}
                    </ButtonLink>
                </div>
                <Card className="page-state-preview">
                    <PageState
                        kind={pageState}
                        headingAs="h3"
                        title={t(`pageState.${pageState}.title`)}
                        description={t(`pageState.${pageState}.description`)}
                        actions={
                            pageState !== "loading" ? (
                                <>
                                    <ButtonLink to="/">{t("pageState.home")}</ButtonLink>
                                    {pageState === "error" && (
                                        <Button
                                            variant="cancel"
                                            onClick={() => setPageState("loading")}
                                        >
                                            {t("pageState.retry")}
                                        </Button>
                                    )}
                                </>
                            ) : undefined
                        }
                    />
                </Card>
            </section>
            <section
                className="brand-section"
                id="travel-style-showcase"
                aria-label={t("matchingFlow.style")}
            >
                <h2 className="section-label">{t("matchingFlow.style")}</h2>
                <div className="brand-travel-style-examples">
                    {(["planning", "pace", "together", "spending"] as const).map((question) => (
                        <Card key={question} className="component-example">
                            <h3>{t(`matchingFlow.questions.${question}`)}</h3>
                            <TravelStyleChoices
                                question={question}
                                value={stylePreviews[question] ?? 1}
                                onChange={(value) =>
                                    setStylePreviews((current) => ({
                                        ...current,
                                        [question]: value,
                                    }))
                                }
                            />
                        </Card>
                    ))}
                </div>
            </section>
            <section className="brand-section" aria-labelledby="brand-logo-heading">
                <h2 id="brand-logo-heading" className="section-label">
                    {t("brand.logo")}
                </h2>
                <BrandAssets />
                <div className="brand-downloads">
                    <a href="/brand/sayroam-app-icon.svg" download>
                        {t("brand.downloadIcon")}
                    </a>
                    <a href="/brand/sayroam-app-icon.png" download>
                        {t("brand.downloadIconPng")}
                    </a>
                    <a href="/brand/favicon.png" download>
                        {t("brand.downloadFaviconPng")}
                    </a>
                </div>
            </section>
            <section className="brand-section" aria-labelledby="brand-palette-heading">
                <h2 id="brand-palette-heading" className="section-label">
                    {t("brand.palette")}
                </h2>
                <div className="palette">
                    {colors.map((color) => (
                        <div className="palette__item" key={color}>
                            <span className={`palette__swatch palette__swatch--${color}`} />
                            <strong>{t(`brand.colors.${color}.name`)}</strong>
                            <span>{t(`brand.colors.${color}.hex`)}</span>
                        </div>
                    ))}
                </div>
            </section>
            <section className="brand-section" aria-labelledby="brand-icons-heading">
                <h2 id="brand-icons-heading" className="section-label">
                    {t("brand.icons")}
                </h2>
                <div className="icon-showcase">
                    {icons.map((icon) => (
                        <span
                            className={`icon-showcase__item ${icon === "home" ? "is-active" : ""}`}
                            key={icon}
                        >
                            <Icon name={icon} />
                            <small>{t(`mockup.iconLabels.${icon}`)}</small>
                        </span>
                    ))}
                </div>
            </section>
            <section className="brand-section" aria-labelledby="brand-avatars-heading">
                <h2 id="brand-avatars-heading" className="section-label">
                    {t("mockup.avatars.title")}
                </h2>
                <div className="avatar-showcase">
                    <div className="avatar-showcase__selected">
                        <Avatar preset={avatar} size="large" alt={t(`mockup.avatars.${avatar}`)} />
                        <span>{t("mockup.avatars.preview")}</span>
                    </div>
                    <AvatarPicker
                        label={t("mockup.avatars.title")}
                        value={avatar}
                        options={avatarPresets.map((value) => ({
                            value,
                            label: t(`mockup.avatars.${value}`),
                        }))}
                        onChange={setAvatar}
                    />
                    <h3 className="settings-section-title">{t("common.disabled")}</h3>
                    <AvatarPicker
                        label={`${t("mockup.avatars.title")} ${t("common.disabled")}`}
                        value="coast"
                        options={avatarPresets
                            .slice(0, 4)
                            .map((value) => ({ value, label: t(`mockup.avatars.${value}`) }))}
                        disabled
                        onChange={() => {}}
                    />
                </div>
            </section>
            <section className="brand-section" aria-labelledby="brand-inbox-heading">
                <h2 id="brand-inbox-heading" className="section-label">
                    {t("brand.inbox.title")}
                </h2>
                <div className="brand-inbox-examples">
                    <div>
                        <h3 className="settings-section-title">{t("brand.inbox.list")}</h3>
                        <NotificationInboxPreview inline />
                    </div>
                    <div>
                        <h3 className="settings-section-title">{t("brand.inbox.empty")}</h3>
                        <NotificationInbox items={[]} inline />
                    </div>
                </div>
            </section>
            <section className="brand-section" aria-labelledby="brand-components-heading">
                <h2 id="brand-components-heading" className="section-label">
                    {t("brand.components")}
                </h2>
                <p className="catalogue-help">{t("brand.statesHelp")}</p>
                <div className="button-showcase">
                    <Button onClick={onOpenAuth}>
                        {t("home.start")}
                        <Icon name="arrow" variant="outline" />
                    </Button>
                    <Button variant="outline" aria-label={t("common.bookmark")}>
                        <Icon name="bookmark" />
                    </Button>
                    <Button variant="soft">
                        <Icon name="matching" />
                        {t("common.join")}
                    </Button>
                    <Button variant="ghost" disabled>
                        {t("common.disabled")}
                    </Button>
                </div>

                <div className="component-catalogue">
                    <Card className="component-example">
                        <h3>{t("mockup.tabs")}</h3>
                        <FilterChips
                            label={t("mockup.tripFilters")}
                            value={filter}
                            onChange={setFilter}
                            options={[
                                { value: "all", label: t("mockup.filters.all") },
                                { value: "domestic", label: t("mockup.filters.domestic") },
                                { value: "overseas", label: t("mockup.filters.overseas") },
                                { value: "workation", label: t("mockup.filters.workation") },
                                { value: "disabled", label: t("mockup.disabled"), disabled: true },
                            ]}
                        />
                    </Card>
                    <Card className="component-example">
                        <h3>{t("mockup.badges")}</h3>
                        <div className="component-example__row">
                            <Badge tone="warm" icon="flame" label={t("mockup.popular")} />
                            <Badge label={t("brand.looking")} />
                            <Badge tone="success" icon="check" label={t("mockup.complete")} />
                            <NotificationBadge count={2} label={t("mockup.unread", { count: 2 })} />
                            <NotificationBadge
                                count={128}
                                maxCount={99}
                                label={t("mockup.unread", { count: 128 })}
                            />
                        </div>
                    </Card>
                    <Card className="component-example">
                        <h3>{t("mockup.artwork")}</h3>
                        <div className="artwork-showcase">
                            {(["coast", "city", "mountain", "island"] as const).map((scene) => (
                                <TravelArtwork key={scene} scene={scene} />
                            ))}
                        </div>
                        <div className="discovery-wordmark-showcase">
                            <DiscoveryWordmark state="searching" />
                            <DiscoveryWordmark state="found" />
                            <DiscoveryWordmark state="together" />
                        </div>
                        <h4>{t("brand.livingCoast")}</h4>
                        <div className="living-coast-showcase">
                            <LivingCoast />
                        </div>
                    </Card>
                    <Card className="component-example">
                        <h3>{t("settings.themeSettings")}</h3>
                        <ThemePicker
                            label={t("settings.themeSettings")}
                            value={themePreference}
                            onChange={onThemeChange}
                            options={(["system", "light", "dark"] as const).map((value) => ({
                                value,
                                label: t(`profile.${value}`),
                            }))}
                        />
                        <Divider />
                        <ThemePicker
                            label={`${t("settings.themeSettings")} ${t("common.disabled")}`}
                            value="light"
                            options={(["system", "light", "dark"] as const).map((value) => ({
                                value,
                                label: t(`profile.${value}`),
                            }))}
                            disabled
                            onChange={() => {}}
                        />
                    </Card>
                    <Card className="component-example">
                        <h3>{t("settings.gender")}</h3>
                        <IconChoiceGroup
                            showLabels
                            label={t("settings.gender")}
                            value={gender}
                            onChange={setGender}
                            options={[
                                {
                                    value: "unset",
                                    label: t("settings.genderUnset"),
                                    icon: "gender-unset",
                                },
                                {
                                    value: "MALE",
                                    label: t("settings.genderValues.MALE"),
                                    icon: "gender-male",
                                },
                                {
                                    value: "FEMALE",
                                    label: t("settings.genderValues.FEMALE"),
                                    icon: "gender-female",
                                },
                            ]}
                        />
                        <Divider />
                        <IconChoiceGroup
                            label={`${t("settings.gender")} ${t("common.disabled")}`}
                            value="unset"
                            options={[
                                {
                                    value: "unset",
                                    label: t("settings.genderUnset"),
                                    icon: "gender-unset",
                                },
                                {
                                    value: "MALE",
                                    label: t("settings.genderValues.MALE"),
                                    icon: "gender-male",
                                },
                                {
                                    value: "FEMALE",
                                    label: t("settings.genderValues.FEMALE"),
                                    icon: "gender-female",
                                },
                            ]}
                            disabled
                            onChange={() => {}}
                        />
                    </Card>
                    <Card className="component-example button-examples">
                        <h3>{t("brand.buttons")}</h3>
                        <div className="component-example__row">
                            <Button>{t("brand.primaryButton")}</Button>
                            <Button variant="close">{t("common.close")}</Button>
                            <Button variant="cancel">{t("common.cancel")}</Button>
                            <Button variant="edit">{t("matchingFlow.edit")}</Button>
                            <Button variant="delete">{t("brand.delete")}</Button>
                        </div>
                        <div className="component-example__row">
                            <Button variant="outline">{t("brand.secondaryButton")}</Button>
                            <Button variant="soft">{t("common.join")}</Button>
                            <Button variant="danger-soft">
                                {t("roamMatePreview.empty.close")}
                            </Button>
                            <Button disabled>{t("common.disabled")}</Button>
                            <Button
                                variant="outline"
                                aria-pressed={pressed}
                                onClick={() => setPressed(!pressed)}
                            >
                                {t("brand.selected")}
                            </Button>
                            <Button variant="outline">{t("brand.longAction")}</Button>
                            <Button variant="brand" loading>
                                {t("brand.save")}
                            </Button>
                        </div>
                        <div className="component-example__row">
                            <Button variant="highlight">{t("brand.highlightButton")}</Button>
                            <Button variant="highlight" loading>
                                {t("brand.highlightButton")}
                            </Button>
                            <Button variant="highlight" disabled>
                                {t("common.disabled")}
                            </Button>
                        </div>
                    </Card>
                    <Card className="component-example">
                        <h3>{t("brand.dropdowns")}</h3>
                        <div className="component-example__row">
                            <DropdownMenu
                                label={t("brand.tripStatus")}
                                value={selection}
                                options={options}
                                onChange={setSelection}
                            />
                            <DropdownMenu
                                label={t("brand.tripStatus")}
                                value="planning"
                                options={options}
                                onChange={() => undefined}
                                disabled
                            />
                        </div>
                    </Card>
                    <Card className="component-example">
                        <h3>{t("brand.tags")}</h3>
                        <div className="component-example__row">
                            <Tag label={t("brand.tagFree")} />
                            <Tag label={t("brand.tagWinter")} tone="primary" />
                            <Tag label={t("brand.tagTogether")} tone="success" />
                            {tagVisible ? (
                                <Tag
                                    label={t("brand.tagRemovable")}
                                    tone="primary"
                                    onRemove={() => setTagVisible(false)}
                                />
                            ) : (
                                <Button variant="ghost" onClick={() => setTagVisible(true)}>
                                    {t("brand.reset")}
                                </Button>
                            )}
                        </div>
                    </Card>
                    <Card className="component-example">
                        <h3>{t("brand.tooltips")}</h3>
                        <div className="component-example__row">
                            <Tooltip content={t("common.search")} shortcut={["mod", "K"]}>
                                <Button
                                    variant="outline"
                                    className="icon-button"
                                    aria-label={t("common.search")}
                                >
                                    <Icon name="search" />
                                </Button>
                            </Tooltip>
                            <Tooltip content={t("brand.selectTool")} shortcut={["V"]}>
                                <Button
                                    variant="soft"
                                    className="icon-button"
                                    aria-label={t("brand.selectTool")}
                                >
                                    <Icon name="home" />
                                </Button>
                            </Tooltip>
                            <Tooltip content={t("common.close")} shortcut={["Escape"]}>
                                <Button variant="outline">{t("brand.hoverFocus")}</Button>
                            </Tooltip>
                            <KeyboardShortcut keys={["mod", ","]} />
                            <KeyboardShortcut keys={["shift", "mod", "P"]} />
                        </div>
                    </Card>
                    <Card className="component-example">
                        <h3>{t("brand.dragPreview")}</h3>
                        <Button
                            variant="plain"
                            className="trip-place-row__handle"
                            aria-label={t("brand.dragPreview")}
                            onPointerDown={(event) => {
                                event.currentTarget.setPointerCapture(event.pointerId);
                                setDragStart({ x: event.clientX, y: event.clientY });
                            }}
                            onLostPointerCapture={() => setDragStart(null)}
                            onClick={(event) => {
                                // 포인터로 누른 click은 detail이 1 이상이다. 키보드로 누르면 버튼 옆에 띄운다.
                                if (event.detail !== 0) return;
                                const { right, bottom } =
                                    event.currentTarget.getBoundingClientRect();
                                setDragStart((current) =>
                                    current ? null : { x: right, y: bottom },
                                );
                            }}
                            onKeyDown={(event) => {
                                if (event.key === "Escape") setDragStart(null);
                            }}
                            onBlur={() => setDragStart(null)}
                        >
                            <Icon name="grip" />
                        </Button>
                        {dragStart && (
                            <DragPreview x={dragStart.x} y={dragStart.y}>
                                {t("brand.dragPreview")}
                            </DragPreview>
                        )}
                    </Card>
                    <Card className="component-example">
                        <h3>{t("brand.divider")}</h3>
                        <Divider />
                    </Card>
                    <Card className="component-example">
                        <h3>{t("brand.inputs")}</h3>
                        <div className="component-example__fields">
                            <TextField
                                label={t("auth.emailLabel")}
                                type="email"
                                placeholder={t("brand.emailPlaceholder")}
                                hint={t("brand.inputHint")}
                            />
                            <TextField
                                label={t("brand.errorInput")}
                                defaultValue="invalid-email"
                                error={t("brand.inputError")}
                            />
                            <TextArea
                                label={t("matchingFlow.introduction")}
                                placeholder={t("matchingFlow.introductionPlaceholder")}
                                rows={3}
                            />
                            <TextArea label={t("brand.disabledInput")} disabled rows={2} />
                            <TextField
                                label={t("brand.disabledInput")}
                                disabled
                                placeholder={t("brand.emailPlaceholder")}
                            />
                            <Autocomplete
                                label={t("matchingFlow.destinationSearch")}
                                value={autocompleteValue}
                                query={autocompleteQuery}
                                options={options.filter((option) => !option.disabled)}
                                emptyLabel={t("matchingFlow.noDestinations")}
                                onQueryChange={(query) => {
                                    setAutocompleteQuery(query);
                                    setAutocompleteValue("");
                                }}
                                onSelect={(option) => {
                                    setAutocompleteValue(option.value);
                                    setAutocompleteQuery(option.label);
                                }}
                            />
                            <Autocomplete
                                label={t("brand.disabledInput")}
                                value=""
                                query=""
                                options={[]}
                                emptyLabel={t("matchingFlow.noDestinations")}
                                disabled
                                onQueryChange={() => {}}
                                onSelect={() => {}}
                            />
                            <RangeSelector
                                label={t("matchingFlow.age")}
                                lowerLabel={t("matchingFlow.minAge")}
                                upperLabel={t("matchingFlow.maxAge")}
                                lowerValueLabel={t("matchingFlow.ageValue", {
                                    count: rangeSelection[0],
                                })}
                                upperValueLabel={t("matchingFlow.ageValue", {
                                    count: rangeSelection[1],
                                })}
                                min={1}
                                max={120}
                                value={rangeSelection}
                                onChange={setRangeSelection}
                            />
                            <RangeSelector
                                label={t("brand.disabledInput")}
                                lowerLabel={t("matchingFlow.minAge")}
                                upperLabel={t("matchingFlow.maxAge")}
                                lowerValueLabel={t("matchingFlow.any")}
                                upperValueLabel={t("matchingFlow.any")}
                                min={1}
                                max={120}
                                value={[20, 40]}
                                disabled
                                onChange={() => {}}
                            />
                            <RangeField
                                label={t("matchingFlow.minAge")}
                                value={rangeExample}
                                valueLabel={t("matchingFlow.ageValue", { count: rangeExample })}
                                min={1}
                                max={120}
                                onChange={setRangeExample}
                            />
                            <RangeField
                                label={t("brand.disabledInput")}
                                value={30}
                                valueLabel={t("matchingFlow.any")}
                                min={1}
                                max={120}
                                disabled
                                onChange={() => {}}
                            />
                            <VerificationCode
                                label={t("auth.codeLabel")}
                                value={verificationCode}
                                onChange={setVerificationCode}
                            />
                            <VerificationCode
                                label={t("brand.errorInput")}
                                value="123"
                                onChange={() => {}}
                                error={t("auth.flowMessages.codeInvalid")}
                            />
                            <VerificationCode
                                label={t("brand.disabledInput")}
                                value="123456"
                                onChange={() => {}}
                                disabled
                            />
                            <FilePicker
                                label={t("settings.uploadPhoto")}
                                accept="image/jpeg,image/png"
                                onSelect={(file) => {
                                    setCropSource(URL.createObjectURL(file));
                                    setCropOpen(true);
                                }}
                            />
                            <FilePicker
                                label={t("brand.disabledInput")}
                                accept="image/jpeg,image/png"
                                disabled
                                onSelect={() => {}}
                            />
                            <Button variant="soft" onClick={() => setCropOpen(true)}>
                                {t("settings.cropPhoto")}
                            </Button>
                            {cropOpen && (
                                <ImageCropDialog
                                    key={cropSource ?? "sample"}
                                    source={cropSource ?? "/images/travel-coast.jpg"}
                                    title={t("settings.cropPhoto")}
                                    hint={t("settings.cropPhotoHint")}
                                    applyLabel={t("settings.applyPhoto")}
                                    cancelLabel={t("common.cancel")}
                                    loadError={t("settings.imageMessages.fileInvalid")}
                                    busy={false}
                                    onClose={() => {
                                        setCropOpen(false);
                                        setCropSource(null);
                                    }}
                                    onApply={(dataUrl) => {
                                        setPhotoPreview(dataUrl);
                                        setCropOpen(false);
                                        setCropSource(null);
                                    }}
                                />
                            )}
                            {photoPreview && (
                                <Avatar
                                    src={photoPreview}
                                    size="large"
                                    alt={t("mockup.avatars.preview")}
                                />
                            )}
                            <Checkbox label={t("auth.remember")} />
                            <Checkbox label={t("brand.selected")} defaultChecked />
                            <Checkbox label={t("common.disabled")} defaultChecked disabled />
                            <Checkbox label={t("brand.longLabel")} />
                        </div>
                    </Card>
                    <Card className="component-example">
                        <h3>{t("mockup.customControls")}</h3>
                        <DatePicker
                            label={t("mockup.departure")}
                            value={departure}
                            onChange={setDeparture}
                        />
                        <DateRangeCalendar
                            label={t("matchingFlow.period")}
                            startDate={range.start}
                            endDate={range.end}
                            onChange={(start, end) => setRange({ start, end })}
                        />
                        <NumberStepper
                            label={t("mockup.travelers")}
                            value={travelers}
                            onChange={setTravelers}
                            min={1}
                            max={20}
                        />
                        <DatePicker
                            className="ui-date-picker--inline"
                            label={t("settings.birthday")}
                            value={birthday}
                            onChange={setBirthday}
                            yearNavigation
                            min={`${calendarToday().getUTCFullYear() - 100}-01-01`}
                            max={formatCalendarDate(calendarToday())}
                        />
                        <DatePicker
                            label={t("brand.disabledInput")}
                            value=""
                            onChange={setDeparture}
                            disabled
                        />
                        <NumberStepper
                            label={t("common.disabled")}
                            value={2}
                            onChange={setTravelers}
                            disabled
                        />
                    </Card>
                    <Card className="component-example">
                        <h3>{t("brand.cards")}</h3>
                        <Card className="ui-card--example">
                            <h3>{t("brand.cardTitle")}</h3>
                            <p>{t("brand.cardDescription")}</p>
                        </Card>
                    </Card>
                    <Card className="component-example ui-card--example">
                        <h3>{t("brand.localeHeading")}</h3>
                        <p>
                            {t("brand.localizedExample", {
                                date: formatDateRange(
                                    i18n.resolvedLanguage ?? "ko",
                                    "2026-02-10",
                                    "2026-02-13",
                                ),
                                number: formatNumber(i18n.resolvedLanguage ?? "ko", 1234567.89),
                            })}
                        </p>
                    </Card>
                    <Card className="component-example">
                        <h3>{t("brand.modals")}</h3>
                        <div className="component-example__row">
                            <Button variant="outline" onClick={() => setDialogOpen(true)}>
                                {t("brand.openModal")}
                            </Button>
                            <Button variant="brand" onClick={onOpenAuth}>
                                {t("brand.openAuth")}
                            </Button>
                        </div>
                    </Card>
                    <Card className="component-example">
                        <h3>{t("brand.toasts")}</h3>
                        <div className="component-example__row">
                            {(["success", "error", "info"] as const).map((tone) => (
                                <Button
                                    key={tone}
                                    variant="outline"
                                    onClick={() =>
                                        setToast((current) => ({
                                            id: (current?.id ?? 0) + 1,
                                            tone,
                                        }))
                                    }
                                >
                                    {t(`brand.toast.${tone}`)}
                                </Button>
                            ))}
                        </div>
                    </Card>
                </div>
            </section>
            <Modal
                open={dialogOpen}
                onClose={() => setDialogOpen(false)}
                labelledBy="brand-modal-heading"
                className="ui-modal--showcase"
            >
                <ModalCloseButton onClose={() => setDialogOpen(false)} />
                <h2 id="brand-modal-heading">{t("brand.modalTitle")}</h2>
                <p className="ui-modal__description">{t("brand.modalDescription")}</p>
                <div className="ui-modal__footer">
                    <Button variant="cancel" onClick={() => setDialogOpen(false)}>
                        {t("brand.cancel")}
                    </Button>
                    <Button variant="confirm" onClick={() => setDialogOpen(false)}>
                        {t("brand.continue")}
                    </Button>
                </div>
            </Modal>
            {toast && (
                <Toast
                    key={toast.id}
                    tone={toast.tone}
                    message={t(
                        toast.tone === "success"
                            ? "auth.profileDetailsSaved"
                            : toast.tone === "error"
                              ? "auth.badGateway"
                              : "brand.toastExample",
                    )}
                    durationMs={toast.tone === "error" ? 6000 : 3000}
                    onDismiss={() => setToast(null)}
                />
            )}
        </main>
    );
}
