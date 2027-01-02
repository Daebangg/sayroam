import type { AuthState } from "@/hooks/auth.types";
import type { ThemePreference } from "@/hooks/useTheme";
import type { Language } from "@/i18n/locale";
import type { AccountPurpose, ProfileDetailsUpdate } from "@/hooks/account.types";

export type TripPlanDraft = {
    destinationQuery: string;
    schedule: { start: string; end: string };
};

export type PageContext = {
    onOpenAuth: () => void;
    onRequireLogin: (path: string) => void;
    onSuccess: (text: string) => void;
    tripPlanDraft: TripPlanDraft | undefined;
    onPlanLogin: (draft: TripPlanDraft) => void;
    onLanguageChange: () => void;
    member: AuthState["user"];
    authBusy: boolean;
    themePreference: ThemePreference;
    onThemeChange: (preference: ThemePreference) => void;
    onSelectLanguage: (language: Language) => void;
    onUpdateProfileDetails: (input: ProfileDetailsUpdate, signal: AbortSignal) => Promise<void>;
    onUploadProfileImage: (dataUrl: string, signal: AbortSignal) => Promise<void>;
    onUpdateProfileImage: (profileImageUrl: string, signal: AbortSignal) => Promise<void>;
    onUpdateNickname: (nickname: string, signal: AbortSignal) => Promise<void>;
    onAccountAction: (purpose: AccountPurpose) => void;
};
