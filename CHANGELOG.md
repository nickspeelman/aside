# Changelog

Aside is currently alpha software. Privacy- and data-safety-related changes are called out explicitly rather than hidden inside generic maintenance notes.

## 2.0.0-alpha9.6

### Fixes
- Fixed enabled weekly reports not arriving by replacing the stale periodic background job with a persisted, idle-capable alarm that recovers after restarts, app updates, and clock or time-zone changes.
- Kept weekly delivery on the selected local day and time across daylight-saving changes and ensured one failed or empty report cannot end future scheduling.

### Privacy
- Weekly alarm timing stays on the device and is excluded from backup. The fix does not request exact-alarm access.

## 2.0.0-alpha9.5

- Removed the estimated check-in count from the Time of day chart.

## 2.0.0-alpha9.4

- Moved the Time of day help link below the chart’s Share and Save buttons and aligned it with the chart text.

## 2.0.0-alpha9.3

- Made the Time of day help link read like a quiet footnote.

## 2.0.0-alpha9.2

- Added a short explanation of recorded and estimated local times to the Time of day report.

## 2.0.0-alpha9.1

### Mood averages
- Period summaries, daily trends, and weekday charts now give each day with a mood rating equal weight.
- Added a one-time explanation for people upgrading with existing journal entries.

## 2.0.0-alpha9.0

### Reports and backups
- Time-of-day reports use the device's UTC offset saved with each check-in, so travel no longer shifts new check-ins into the wrong part of the day. Older entries use a marked estimate based on the device time zone at upgrade or restore.
- JSON journal backups now include a data dictionary, each entry's UTC offset, and whether it was estimated. The offset can suggest a time zone or travel pattern.

## 2.0.0-alpha8.22.1

### Distribution
- Rebuilt for Google Play with a new version code after the previous upload was abandoned. This build includes the chart button alignment fix from `2.0.0-alpha8.22`.

## 2.0.0-alpha8.22

### Fixes
- Centered the Share image and Save image buttons below charts.

## 2.0.0-alpha8.21

### Fixes
- Centered the in-app chart legends, including wrapped rows on Daily Trends and hashtag trends.

## 2.0.0-alpha8.20

### Fixes
- Wrapped the Daily Trends chart legend so the Daily average label stays visible on narrow screens.

## 2.0.0-alpha8.19

### Documentation
- Added the Claims ledger to the website navigation.

## 2.0.0-alpha8.18

### Documentation
- Simplified the website home page and expanded its navigation to Home, Commitments, Privacy Policy, and Security.

## 2.0.0-alpha8.17

### Fixes
- Kept the manual Check in button on Home so it no longer covers controls at the bottom of other screens.

## 2.0.0-alpha8.16

### Documentation
- Linked the privacy policy from the website's top navigation and home page description.

## 2.0.0-alpha8.15

### Documentation
- Expanded the project home page with a short description of Aside.

## 2.0.0-alpha8.14

### User experience
- Unanswered check-in prompts gradually become less frequent and can pause. Regular rated check-ins restore the pace in steps up to the frequency chosen in Settings.
- Check-in settings explain the current pace and offer an option to resume the chosen frequency.

### Privacy
- Adaptive prompt scheduling state stays on the device and is excluded from backups.

## 2.0.0-alpha8.13

### Fixes
- Opening Aside now preserves pending standalone monthly reports, including reports Android has delayed.

## 2.0.0-alpha8.12

### User experience
- Made manual entries easier to discover with labeled Check in actions throughout the main app sections.
- Added clear Home guidance until the first manual check-in, then returned the interface to its quieter everyday state.

## 2.0.0-alpha8.11

### Visual identity
- Inset and recentered the comma mark so its full silhouette remains visible through Android launcher masks and inside notification-icon bounds.

## 2.0.0-alpha8.10

### Visual identity
- Refined the comma mark into a natural rounded form without the squared upper cap.

## 2.0.0-alpha8.9

### Visual identity
- Replaced the Android template launcher art with Aside's serif-comma mark in the established sea-glass palette.
- Added the comma as the monochrome themed-app icon and as the status-bar icon for check-ins, reports, and backup reminders.

## 2.0.0-alpha8.8

### User experience
- Added an in-app link to Aside's public, version-controlled commitments alongside the privacy policy.
- Updated beta-feedback and optional usage-statistics email drafts to use the dedicated Aside support address.

## 2.0.0-alpha8.7

### User experience
- Matched the beta-feedback and usage-statistics actions with parallel explanations, review-focused button labels, and the same reminder that every line can be edited before sending.

## 2.0.0-alpha8.6

### Features
- Added an optional, user-initiated email for sharing aggregate usage statistics with the developer.
- Feedback and optional statistics now open as addressed email drafts rather than through the general Android share interface.

### Privacy and security
- Usage statistics are calculated locally and remain reviewable before sending; journal text, hashtag values, mood values, entry dates/times, stable identifiers, and private logs are excluded.
- Preparing journal-derived statistics requires the protected journal to be unlocked and does not add Internet permission, telemetry, or an analytics SDK.

## 2.0.0-alpha8.5

### User experience
- Added local suggestions from previously used hashtags while writing or editing a journal entry, helping keep tag names consistent.

## 2.0.0-alpha8.4

### Reliability
- Fixed the period-summary hashtag test so it validates note-only statistics without depending on presentation order.
- Updated the Android CI actions to supported Node.js 24–based releases while retaining GitHub-hosted Gradle caching.

## 2.0.0-alpha8.3

### Fixes
- Made in-app and exported period summaries count hashtags from note-only check-ins consistently, with an explicit label when a tag has no mood average.

## 2.0.0-alpha8.2

### Fixes
- Kept an in-progress check-in open through screen rotation, including its selected rating and draft note.

## 2.0.0-alpha8 — pre-alpha hardening

### Privacy and security
- Made privacy-reducing setting changes, including Android backup inclusion, go through one fresh-authentication decision when journal protection is active.
- Reworked Android-managed journal backup to serialize a consistent full-fidelity snapshot instead of copying a live SQLite/WAL file family.
- Tightened journal-lock wording to make clear that it is an in-app access gate rather than separate database encryption.
- Added an always-visible **Important privacy limits** section to the Privacy screen.
- Hardened notification reply paths so failed writes do not silently discard typed notes.
- Made legacy notification reply handling respect current lock/privacy settings.
- Neutralized spreadsheet-formula interpretation in exported CSV cells.
- Added a restore file-size safety limit.
- Added a release-build invariant that fails if the final merged manifest requests `android.permission.INTERNET`.
- Added GPLv3 licensing, a security-reporting policy, a public commitments document and verification ledger, and a version-controlled privacy policy.

### Reliability and efficiency
- Fixed Room singleton initialization so concurrent callers cannot create duplicate instances.
- Re-check pause/waking-hour rules when a delayed check-in alarm actually fires.
- Preserved backup-reminder settings when unrelated settings change.
- Only reschedule check-ins/reports whose scheduling inputs actually changed.
- Avoid redundant settings reads and obsolete scheduler cleanup on every check-in.
- Do not keep backup-reminder work scheduled while reminders are disabled.
- Use a database count query for backup-reminder checks instead of loading every journal entry.
- Reuse the shared Room entry stream for Home summaries.
- Move device-local backup-policy file access off the main thread and use atomic file writes.
- Use lifecycle-owned coroutines for Activity work.
- Added safe Compose caching for repeated filtering/formatting work.
- Added Room migration coverage and expanded privacy/scheduler/export tests.

### User experience
- Notifications are silent and non-vibrating by default while remaining visually available; Android/user channel settings remain authoritative.
- Added visible **1 · worst** / **5 · best** guidance to rating controls and equivalent guidance in notifications.
- Added the in-app link to the public, version-controlled privacy policy.

### Distribution
- Changed the permanent Play application ID to `com.nickspeelman.localjournal` before the first Play alpha.
- Added keystore/crash/local-build artifacts to `.gitignore` and removed local build artifacts from the distributable project.

## 2.0.0-alpha8.1

### Fixes
- Fixed the drawing area so input remains within the intended bounds.

### Codex support
- Added AGENTS.md, DESIGN_PRINCIPLES.md, VERSIONING.md
