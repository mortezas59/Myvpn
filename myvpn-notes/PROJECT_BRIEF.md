# Project: My VPN (custom v2rayNG fork for Android)

## Goal
A v2rayNG fork named "My VPN" with the user's two subscriptions preloaded. Reply in Persian, simple wording. Subscription links may go in the public GitHub repo (user 2026-12-26); still never print proxy credentials in chat.

## Status
- v1 delivered 2026-12-25; v2 built and delivered 2026-12-26 14:20 (work/MyVPN_v2_arm64-v8a.apk + zip, 4000769, cert matches v1, 249 tests pass, commit "MyVPN v2"). User tested v2 on phone 16:56: themes, speed, stability great.
- History and the full v2 feature list (themes, ad blocker, favourites, smart connect, per-app, battery, reports, reset, drawer cleanup, hard UI rules): memory/v2-history.md. Build notes: work/vpnbuild/MYVPN_BUILD_NOTES.md. Signing key work/vpnbuild/myvpn.jks (never echo/push).
- Build tip: gradle needs background shell (>120s); unit tests :app:testPlaystoreDebugUnitTest.
- HARD RULE: UI/theme work must not touch connection logic or Xray core.

## Current build: 1.0.0 (v3) — BUILD APPROVED 2026-12-27 09:45
- Full spec (old items + N1-N10 + corrections): memory/v3-spec.md. New changes override old items. Final 14-point list = summary sent 09:31 + 09:35/09:36 smart/connect correction + 09:43 clipboard chip + hide empty Default.
- Scope now: build ONLY arm64-v8a for user's phone, test, deliver APK+zip. armeabi-v7a + public GitHub repo/Releases wait until user tests on phone.
- BUILT 10:34: work/MyVPN_1.0.0_arm64-v8a.apk (+zip), versionCode 4000800, cert matches, 269 tests pass, commit ae8eaa4. Sent to user; waiting for phone test. About: update-check/share/source point to Telegram/upstream until GitHub repo exists (set MyVpnPrefs.GITHUB_REPO and rebuild). Search button removed (toolbar gone).

## Phone test progress (checklist sent 16:56)
- 1 per-app OK; 2 ad blocker: Aparat bug; 3 smart connect OK but slow w/o favourites. Items 4-11 all OK (user 17:50). Phone test complete.

## Requirements (keep for any rebuild)
- Name "My VPN"; About shows "طراحی و ساخت: مهندس صفی‌زاده"; icon myvpn_icon.png.
- Default subscriptions: MORTAZA_AZAD (4n0nymou3 proxy_configs.txt) and MORTEZA_AZAD (hiddify mahsa list, expanded to its 8 sub-links).
- Persian default, auto-update every 3h (from v3; was 6h), fastest-server test after update, error reporting now inside the 'گزارشات' (Logcat) section (item 10), jsDelivr fallback, auto-reconnect (60s, 2 failures, toggle).

## Rules
- RULE (user 2026-12-27 09:18): ask questions CLEARLY — name the exact button/screen being asked about, no vague references.
- RULE (user 2026-12-27 09:08): when user asks for a picture/mockup, make exactly the number of images the user says: "one" = one image in one theme only; "two" = two. With no number named, make one (one theme). Saves credit.
- User collects changes first; build only when they explicitly say to build.
- Connection problem: ask for the error report text; if app bug, fix and rebuild with same key.
- Download fails on phone: send a .zip copy.

- 2026-12-28 09:19: user wants source pushed to a PRIVATE GitHub repo (for continuing in another Hark account) + guide text; signing key delivered separately as work/MyVPN_signing_key.zip (never on GitHub). Public later after test.
