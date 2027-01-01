# 04 — UI/UX Design Brief

## 1. Visual Direction
**Theme:** Tactical dark esports arena — obsidian backgrounds, elevated carbon/slate cards, subtle steel borders, and luxury solar-amber/gold primary accents paired with cool tactical cyan secondary accents.  
**Theme Composable:** `LigaArenaTheme` (`app/src/main/java/com/example/ui/theme/Theme.kt`).

## 2. Color Palette (`Color.kt`)
All text colors on dark surfaces meet **WCAG AA (`>= 4.5:1`)** contrast.

| Token | Hex | Role |
| :--- | :--- | :--- |
| `ObsidianBg` | `#090B10` | Primary screen background |
| `CarbonSurface` | `#10141D` | Bottom bars, sheets, `surfaceContainerLow` |
| `SlateCard` | `#161B26` | Card containers (`surfaceVariant`) |
| `ElevatedSlate` | `#1F2636` | Dialogs, modals (`surfaceContainerHigh`) |
| `BorderSteel` | `#2A3447` | Subtle dividers and card outlines |
| `SolarAmber` | `#E5A124` | Primary brand action & CTA accent |
| `SolarGold` | `#F2C14E` | Highlights, prize badges, primary container text |
| `CrimsonFire` | `#F05565` | Errors, destructive actions, live badges (AA-verified) |
| `TacticalCyan` | `#4B8EC2` | Secondary actions, Clash Squad tags, info states |
| `EmeraldWin` | `#2EA87E` | Success, approved status, verified checkmarks |
| `WarningYellow` | `#E0B341` | Pending states, warnings, timer alerts |
| `TextPrimary` | `#F1F3F6` | Main headlines & body copy |
| `TextSecondary` | `#9EA9BC` | Supporting labels & descriptions |
| `TextMuted` | `#8290A8` | Captions & metadata (bumped for AA contrast) |
| `OnAccentDark` | `#0A0D14` | Dark text/icons on bright amber/gold buttons |

**Container Tints (`Theme.kt`):**
- `AmberContainer`: `#2B1F0A`
- `CyanContainer`: `#132436`
- `CrimsonContainer`: `#331119`
- `SubtleDivider`: `#1E2534`

## 3. Typography (`Type.kt`)
Three locally bundled Google Font families (no runtime font download failures):
- **Display & Headings:** `Rajdhani` (`R.font.rajdhani`) — bold, sharp esports headers (`32sp` / `26sp` / `22sp` / `20sp`).
- **Body & UI Labels:** `Plus Jakarta Sans` (`R.font.plus_jakarta_sans`) — clean, readable titles, paragraphs, and buttons (`16sp` / `15sp` / `14sp` / `13sp` / `12sp`).
- **Numeric & Code Values:** `JetBrains Mono` (`R.font.jetbrains_mono`) — Room IDs, referral codes, timers, and micro labels (`12sp` / `11sp`).

## 4. Shapes & Layout (`ArenaShapes`)
- `small`: `10.dp` (badges, chips, small inputs)
- `medium`: `16.dp` (standard cards, buttons)
- `large`: `22.dp` (hero containers, sheets)
- `extraLarge`: `28.dp` (featured modals/dialogs)
- **Spacing Grid:** Consistent `8.dp` base rhythm with generous screen-edge padding (`16.dp`) and card gaps (`12.dp`–`16.dp`).
- **Edge-to-Edge:** `enableEdgeToEdge()` with safe `WindowInsets` handling across notches and gesture bars.

## 5. Core Reusable Components (`ui/components/`)
- **Onboarding & Auth:** `AuthOnboardingSteps`, `AuthVisuals`, `LoginAgreementComponents`, `StartupPermissionsHelper`
- **Tournaments & Rooms:** `ArenaComponents`, `ClashSquadCustomDialog`, `CsMatchStageStrip`, `FullMapSlotSheet`, `ManageUserClashSquadDialog`, `ManageStaffTournamentDialog`, `WinningScreenshotDialogs`
- **Wallet & Finance:** `EsewaQrCard` (`BankQrCard` for deposit-only bank QR), `WalletQueueComponents`, `DailyFinanceReportCard`, `VerificationHistoryTable`
- **Social & Support:** `ReferralAndDisputesComponents`, `DisputesReviewContent`, `AdminDisputeTicketsContent`
- **Moderation & System:** `AdminAgreementsAndAlerts`, `FullMapSettlementContent`, `ManualPenaltyDialog`, `AppUpdateDialog`, `InAppNotificationBanner`, `NotificationCenterDialog`

## 6. Key UX & Accessibility Rules
- **Minimum Touch Targets:** `48.dp × 48.dp` on all buttons, icon actions, checkboxes, and clickable chips.
- **Clarity Over Dark Patterns:** 18+ checkbox starts unchecked; Clash Squad platform fee is explicitly shown beneath Winner Prize; account deletion sits clearly inside Profile.
- **Icons & Semantics:** Material Icons (`Icons.Filled` for primary actions, `Icons.Outlined` for secondary controls) with non-null `contentDescription` on meaningful icons/images.
- **Testing Hooks:** Primary interactive controls carry unique `snake_case` `Modifier.testTag(...)` identifiers.
- **Background Music Toggle:** Clean mute/unmute card in Profile (defaults ON, ducks for notifications, pauses on background).
- **Zero Reminder Clutter:** Automatic 5-minute match reminders stay permanently active in the background without cluttering the User Panel.
