# Changelog

## 3.1.0

- Improve dynamic DEX discovery for X 12.51.0-prod.01 (312510001).
- Support variable playback configuration constructor lengths and derive the mask index from the verified signature.
- Discover viewer state assignments and repository calls using local instruction patterns rather than fixed total method lengths.
- Upgrade verified profile cache to schema 2; invalidate older caches automatically.
- Preserve native manual speed controls, local-only processing and fail-closed behavior.
- Verify all three supplied APK builds offline; device playback and all three hook application paths verified on 12.51.0 in Phase 5.
- Future builds are not guaranteed compatible.

## 3.0.0

- Replace fixed profiles with dynamic DEX discovery and conservative bytecode verification.
- Cache verified targets locally and invalidate on build changes or manual rescan.
- Preserve timeline, video viewer and native manual speed controls.
- Fix timeline asynchronous callback default-speed handling.
- Display installed X version and offer a rescan request.
- Remove temporary playback tracing hooks and verbose logs.
- Keep native behavior when reliable matching fails.
- No new network permissions or third-party scanner dependencies.

## 2.0.0

- Add a settings screen with four native default playback speeds (1x, 1.25x, 1.5x, 2x).
- Default remains 2x; restart X after synchronizing preferences.
- Add optional launcher icon, hidden by default; module settings entry remains enabled.
- Add adaptive and legacy launcher icons and settings header artwork.
- Retain both X compatibility profiles and native manual speed controls.
- No new network permissions or background services.

## 1.1.0

- Add support for X 12.48.1-prod.01 (312481001).
- Retain the X 12.46.1 profile.
- Select compatibility profiles by exact constructor signature; skip unmatched or ambiguous layouts.
- Preserve native manual speed controls.
- Remove per-play diagnostic logs; retain installation and error logs.

## 1.0.0

- Default 2× playback in timeline and independent video viewer.
- Preserve native manual speed controls.
- Public package namespace `io.github.zilinhero.zilinx`.
- Remove verbose diagnostic hooks and logging.
- Target X 12.46.1-prod.01; other versions are unverified.
