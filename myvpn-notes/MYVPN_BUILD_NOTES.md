# My VPN (v2rayNG 2.4.8 fork) — build notes

Output: /workspace/projects/548893a6-9f83-4d82-99c6-d7f996f37486/work/MyVPN.apk (arm64-v8a)
Also:   /workspace/projects/548893a6-9f83-4d82-99c6-d7f996f37486/work/MyVPN_armeabi-v7a.apk
applicationId com.myvpn.app (namespace stays com.v2ray.ang), versionName 2.4.8, versionCode 4000768, minSdk 24, targetSdk 37.
Signed (APK sig v2) with vpnbuild/myvpn.jks, alias myvpn, passwords in vpnbuild/keystore.txt.

## Rebuild
    cd vpnbuild/v2rayNG/V2rayNG && . ../../env.sh
    ./gradlew --no-daemon assemblePlaystoreRelease -x lint 2>&1 | grep -v "Picked up JAVA_TOOL_OPTIONS"
(env.sh derives proxy JVM flags from $HTTPS_PROXY at runtime; never write those logs unfiltered — they echo the proxy token.)

## Toolchain workarounds (aarch64 host, no root)
- SDK packages downloaded manually from dl.google.com (sdkmanager can't auth through the proxy); hand-written package.xml for platforms/android-37.1 and build-tools/37.0.0.
- aapt2/aapt/aidl/zipalign replaced by lzhiyong/android-sdk-tools 37.0.0 static aarch64 builds; gradle.properties android.aapt2FromMavenOverride points to it.
- buildToolsVersion = "37.0.0" set in app/build.gradle.kts; lint { checkReleaseBuilds=false } (lint-vital crashed on this host).
- Native: libv2ray.aar from AndroidLibXrayLite v26.12.22 (matches submodule commit 00e805b date); libhev-socks5-tunnel.so + libhevsockstun.so extracted from official v2rayNG 2.4.8 universal APK into app/libs/<abi>/.
- ABI_FILTERS=arm64-v8a;armeabi-v7a in gradle.properties.

## Customizations (files)
- res/values*/strings.xml: app_name "My VPN"; new strings title_error_report, title/summary_pref_auto_reconnect.
- res/mipmap-*/ic_launcher*.png regenerated from myvpn_icon.png; mipmap-anydpi-v26/ic_launcher(.xml|_round.xml) removed (ic_banner kept).
- ui/mobile/AboutActivity.kt: credit line "طراحی و ساخت: مهندس صفی‌زاده" at top.
- handler/DefaultSubscriptions.kt (new) + MainActivity.onCreate: adds MORTAZA_AZAD (4n0nymou3 proxy_configs.txt) and MORTEZA_AZAD (hiddify mahsa) once / if both missing, then updates & auto-tests.
- dto/entities/SubscriptionItem.kt: defaults autoUpdate=true, updateInterval=360.
- AngApplication.kt: crash handler; first-run defaults (language fa, PREF_UPDATE_SUBSCRIPTION, PREF_AUTO_TEST_AFTER_UPDATE_SUBSCRIPTION, PREF_AUTO_RECONNECT).
- handler/ErrorReport.kt (new), ui/mobile/ErrorReportActivity.kt (new), drawer entry (MainDrawer.kt, MainActivity.kt, TvMainActivity.kt), manifest.
- handler/SubscriptionMirror.kt (new) + AngConfigManager.updateConfigViaSub: jsDelivr fallback, nested-URL-list expansion, error logging.
- handler/ServerAutoSelect.kt (new); vm/MainViewModel.kt: auto test-all + select fastest after updates; service/SubscriptionUpdateService.kt: select after background test.
- core/CoreServiceManager.kt: 60 s watchdog, switch after 2 failures, core-start failures logged.
- ui/mobile/SettingsActivity.kt: auto-reconnect toggle.
- app/src/test/.../handler/MyVpnFeaturesTest.kt (new unit tests).

## v2 (2.4.8-myvpn2, versionCode 769 -> 4000769 for arm64) — status 2026-12-26 13:35 +0330
Source work COMPLETE but NOT YET COMPILED (uncommitted on top of bab7c95 "MyVPN v1").
Done 2026-12-26 (on top of the 2026-12-25 v2 work):
- ui/mobile/ReportsActivity.kt (new): گزارشات — timestamped cards, filter همه/فقط خطاها, copy/share/clear (confirm), link to raw Logcat; loads on IO.
- ui/mobile/PerAppProxyActivity.kt rewritten: حالت مسیریابی radios (PREF_BYPASS_APPS), "انتخاب اپلیکیشن‌ها" opens existing AppPickerActivity (has search), "N اپلیکیشن انتخاب شد"; saves PREF_PER_APP_PROXY_SET and sets PREF_PER_APP_PROXY = (selection non-empty); calls LauncherManager.restartService (restarts only if VPN running) on every change. Old PerAppProxyViewModel kept for TV.
- ui/mobile/SettingsActivity.kt: red battery card (only while not exempt, rechecked onResume, opens system dialog), top cards: ad blocker / auto-reconnect / auto-update (PREF_UPDATE_SUBSCRIPTION) / display mode (روشن/تاریک only, values 1/2) / language; all upstream groups folded under "تنظیمات پیشرفته" (collapsed); dynamic-colour switch removed; reset card + confirm dialog at bottom (ResetDefaults.reset, ThemeManager.refresh, restart flag, recreate).
- RoutingSettingActivity: "فایل‌های منبع جغرافیایی" row -> UserAssetActivity.
- AndroidManifest: ReportsActivity, FavoritesActivity, IpTestActivity + REQUEST_IGNORE_BATTERY_OPTIMIZATIONS.
- values-fa per_app_proxy_settings = "تفکیک برنامه".
- EventLog.add now writes on a single low-priority background thread (never blocks connect/disconnect).
- About: left as v1 (user skipped restyle 2026-12-26). New unit tests: skipped by user 2026-12-26.
Connect/disconnect paths vs v1: LauncherManager, CoreVpnService, requestServiceStart unchanged. Only hooks: AdBlock.apply in CoreConfigManager (no-op when off), EventLog/ErrorReport logging lines in CoreServiceManager, per-app + ad-block restarts via existing restartService.

### BLOCKER 2026-12-26
This session's sandbox kills background processes and caps each command at 120 s; Gradle configuration alone takes >114 s here (2 CPUs), so no task ever ran (3 attempts). Build needs a session with background execution (previous v1 builds took ~6-7 min).
Next steps: `cd vpnbuild/v2rayNG/V2rayNG && . ../../env.sh && ./gradlew --no-daemon -PABI_FILTERS=arm64-v8a assemblePlaystoreRelease testPlaystoreReleaseUnitTest -x lint 2>&1 | grep -v "Picked up JAVA_TOOL_OPTIONS"`; fix compile errors; run tests (249 expected); xray run -test with blocker on/off and per-app modes; apksigner cert vs work/MyVPN.apk; aapt2 badging; libs; copy to work/MyVPN_v2_arm64-v8a.apk + zip; commit "MyVPN v2".
Delete gradle-home/daemon/*/daemon-*.out.log after builds (it records JVM proxy flags).

## 1.0.0 (internally v3) — built 2026-12-27
versionName 1.0.0, base versionCode 800 -> arm64 APK versionCode 4000800 (> v2 4000769). arm64-v8a only.
Build: background shell is REQUIRED (gradle > 120 s). Working recipe this session:
    setsid nohup /tmp/runb.sh :app:testPlaystoreDebugUnitTest > /tmp/b1.raw 2>&1 < /dev/null & disown
  where runb.sh = cd V2rayNG && . ../../env.sh && ./gradlew --no-daemon -PABI_FILTERS=arm64-v8a "$@" -x lint
  (plain `nohup ... &` gets killed when the tool call ends; setsid + disown survives). Unit tests ~18 min, release ~10-15 min.
Output: app/build/outputs/apk/playstore/release/MyVPN_1.0.0_arm64-v8a.apk -> work/MyVPN_1.0.0_arm64-v8a.apk (+ .zip).
Tests: 269 pass (249 old + 20 new in app/src/test/.../handler/MyVpnV3Test.kt).

### Changes (files)
Logic
- handler/AdBlock.kt: ALLOW_DOMAINS (aparat.com, aparat.cloud, aparatcdn.com, sabaidea.cloud, sabaidea.com) and
  FORCE_BLOCK_DOMAINS (ads.cdn.asset.aparat.com, dsp.aparat.com). ruleSet() inserted at rule index 0 in order:
  block(Aparat ad hosts) -> direct(allow-list) -> block(ext:myvpn-adblock.dat:*). Allowed domains are also stripped
  from the rule file (filterAllowed, so DNS hosts never map them to 127.0.0.1); BUNDLED_VERSION 2, PREF_FILTER_VERSION
  re-filters files installed/downloaded by v2. Forced ad hosts also -> 127.0.0.1 in DNS hosts.
- handler/GeoSiteSubset.kt: filterDomains() (protobuf rewrite) + domains() helper.
- handler/SmartConnect.kt rewritten: priority (last working + favourites + recent working) -> phase FAVORITES, rest -> ALL;
  testOrder reuses results < 30 min (fresh failures skipped, fresh good first); first server < 1.5 s wins (MainViewModel
  cancels the test and connects). handler/RecentServers.kt (hidden recent list, by fingerprint; recorded when the
  post-connect IP check succeeds). dto/entities/ServerAffiliationInfo.testTimeMillis set in MmkvManager.encodeServerTestDelayMillis.
- Power button (MainActivity.handleFabAction): selected server only; no server -> toast myvpn_pick_server_hint.
  Lightning (MainAction.SmartConnect) -> mainViewModel.smartConnect(); while connected it switches via restartService.
- Subscription toggle: handler/SubscriptionFilter.kt + MmkvManager.decodeEnabledServerList(); used by main tabs
  (MainViewModel.getSubscriptions/getServerGuidList), Favorites, ServerAutoSelect, CoreTestService (full tests), smart
  connect. Toggle change -> SettingsChangeManager.makeSetupGroupTab (SubscriptionsViewModel.update). Servers never deleted.
- handler/AutoClean.kt: auto-delete invalid guard (skip unless >= 20 % of tested passed), sortedByDelay. Used by
  AngConfigManager.removeInvalidServer/sortByTestResultsForSub. CoreTestService also runs remove/sort after a full test
  of all enabled subscriptions (not after smart-connect lists).
- handler/MyVpnPrefs.kt: V3_DEFAULTS_BOOL (auto-delete, auto-sort, IPv6, local DNS, speed, confirm delete, 2 columns,
  show ping, show smart button ON; prefer IPv6 + FakeDNS OFF) applied once (DEFAULTS_V3_KEY, also on upgrade from v2)
  and by ResetDefaults; subscriptions 360 -> 180 min (SubscriptionItem default, DefaultSubscriptions, one-time migration
  + reschedule in AngApplication). GITHUB_REPO = "" (set "owner/repo" once the public repo exists).
UI
- main/component/MyVpnHome.kt (new): SubscriptionInfoCard (count + last update + 4 chips: update, restart, TCPing,
  add from clipboard), MyVpnServerCard (2-col), MyVpnConnectBar (status/ping/flag, ⚡ + GlowPowerButton with pulsing
  rings, colour by state, haptics), MyVpnPingPill. MainScreen uses them; bottom nav + SmartConnectCard removed;
  MainTopBar 3-dot menu removed. handler/ServerFlag.kt (flag emoji from remarks).
- MainDrawer: order اشتراک‌ها، سرورهای منتخب، تست IP، تفکیک برنامه، تنظیمات کلی برنامه | گزارش اتصال و خطا،
  پشتیبان‌گیری و بازیابی، درباره برنامه; chevron on every row.
- ui/mobile/GeneralSettingsActivity.kt (new, manifest): theme, language, advanced (SettingsActivity), routing, ad block,
  auto-reconnect, auto-update, show ping, show smart button, reset. SettingsActivity = advanced only (no My VPN cards).
- AboutActivity rewritten (header card, Telegram card + عضویت, check update via handler/MyVpnUpdate.kt, share app,
  source code, licences). SubSettingActivity: 3-dot removed, empty Default hidden.
- RTL: ic_arrow_back_24dp autoMirrored; new ic_chevron_forward_24dp (autoMirrored) in drawer, SettingsMenuItem,
  MyVpnNavCard, ChevronCard. New icons: ic_restart, ic_speed, ic_bolt, ic_star, ic_ip, ic_content_paste.
- Strings: res/values{,-fa}/strings_myvpn3.xml; favourites title now "سرورهای منتخب"; auto-update summary "هر ۳ ساعت".

## 1.0.1 — built 2026-12-28
versionName 1.0.1, base versionCode 802 -> arm64 APK versionCode 4000802. arm64-v8a only, playstore flavor.
Build (background required): work/vpnbuild/runb.sh :app:testPlaystoreDebugUnitTest :app:assemblePlaystoreRelease
(runb.sh = cd V2rayNG && . ../../vpnbuild/env.sh && ./gradlew --no-daemon -PABI_FILTERS=arm64-v8a "$@" -x lint;
start with setsid nohup ... & disown). No NDK in the sandbox: stripPlaystoreReleaseDebugSymbols warns and packages the
native libs unstripped (unchanged libs). Tests: 294 pass (269 old + MyVpn101Test, MyVpn101UiTest, AdBlockRealConfigTest).
Output: app/build/outputs/apk/playstore/release/MyVPN_1.0.1_arm64-v8a.apk -> project root MyVPN-1.0.1-arm64-v8a.apk.
Screenshots: not possible here (Robolectric native runtime / Paparazzi layoutlib / emulator have no linux-arm64 build).
Ad-block real test: work/adtest (run_test.py + RESULTS.md, Xray 26.12.22 linux-arm64, config from AdBlock.apply()).

### Files (1.0.1)
- handler/MyVpn101.kt (new): SettingsStore + MyVpn101 migration (local DNS off, Shecan domestic DNS, auto test on, light
  theme; key myvpn_migration_101), SubBrand (الماس/یاقوت rename by URL + gem icons), BackgroundTest (first 100, stop at 12
  good), ConnectGuard (no-internet), AdBlockStats (runtime domain count), SettingsBackup (settings-only zip + auto-backup
  pruning), ServerName (Persian country + number, ping classes, timer/speed text).
- handler/AutoBackup.kt (new): weekly full backup to Download/MyVPN (RemoteWorkManager), keep 3.
- AppConfig.DNS_DIRECT = 178.22.122.100; TG_CHANNEL_URL / MyVpnPrefs.TELEGRAM_URL = https://t.me/AIAppStudio.
- MyVpnPrefs: local DNS default false, DEFAULT_UI_MODE "1", normalizeUiMode -> light unless "2"; new pref keys.
- ResetDefaults: migration keys + domestic DNS; Theme.resolveDarkTheme = mode == "2".
- SubscriptionUpdateService: auto test default ON, fast test, notification cancelled at the end.
- AdBlock: updateIfDue(requireEnabled=false) for the manual button, stats(), lastUpdateTime().
- UI: compose/MyVpnDesign.kt (glass, GlossyIconSquare, GlassRow/Group, PrimaryButton, SecondaryButton, chips, switch,
  StatusBadge); main/component/MyVpnHome.kt rewritten; MainScreen (3 glass cards in the list header, recents, capsule,
  coach marks, failure sheet, live timer/speed via TrafficStats, green tint); MainGroupTab (equal tabs + gems);
  MainDrawer (2 glass groups, 3D logo, status capsule, ad-block item); MainTopBar (sun/moon toggle).
- New screens: BasicSettingsActivity (تنظیمات اولیه), AdBlockActivity (مسدودسازی تبلیغات). Rewritten: GeneralSettings,
  About, Backup (+ settings-only backup/restore, weekly auto), Reports, IpTest. QSTileService: "M" icon + "My VPN".
- Drawables: drawable/ic_mv_*.xml, drawable-nodpi/myvpn_3d.png + myvpn_ic_{github,telegram,share,update}.png.
- Strings: res/values{,-fa}/strings_myvpn101.xml.

## 1.0.2 — built 2026-12-29
versionName 1.0.2, base versionCode 803 -> arm64 APK versionCode 4000803. arm64-v8a only, playstore flavor, same key.
Build: work/vpnbuild/runb.sh :app:testPlaystoreDebugUnitTest, then :app:assemblePlaystoreRelease (background).
Tests: 311 pass (294 old + MyVpn102Test 17). Changed old assertions (user decision #45 / #30): MyVpnV3Test
adblockAllowRuleComesBeforeBlockRule -> adblockBlockRulesComeBeforeAllowRule (block rules before the Aparat allow
rule; sabaidea.cloud blocked), adblockAllowListMatching (sabaidea.cloud not allowed), geositeFilter... (sabaidea.cloud
kept in the list). Ad-block real test: work/adtest102 (run_test.py + RESULTS.md; configs from MyVpn102Test).

### Files (1.0.2)
- handler/MyVpn102.kt (new): IranDirect (#44: pref myvpn_iran_direct_enabled default off; rules domain:ir +
  geosite:category-ir / geoip:ir -> direct prepended to the user's rules for the running config only; updateLists
  downloads geosite/geoip from the geo-files source), NotifySpeed (#32), NewServers (#40/#49, pref myvpn_new_servers,
  24 h), WidgetState (#43), DecorAnimations (#46), TextFit (#33/#34), CoachSteps (#36), GlowFrame (#41).
- core/CoreConfigManager + CoreConfigContextBuilder: routing rule lists read through IranDirect.routingRulesets().
- handler/AdBlock: rule order force-block -> lists -> Aparat allow; FORCE_BLOCK += ads.asset.aparat.com,
  sabavision.com, sabaidea.cloud, ads.saba-e.com; ALLOW -= sabaidea.cloud; BUNDLED_VERSION 3, FILTER_VERSION 2.
- handler/NotificationManager + helper/NotificationHelper: small icon ic_mv_qs_m; speed text via NotifySpeed.
- receiver/WidgetProvider (rewritten, same start/stop calls) + layout/widget_myvpn.xml + xml/app_widget_provider.xml
  (4x1, previewLayout) + drawable/widget_*; WidgetProvider.requestPin() for the settings row.
- UI: MyVpnHome (FitText shrink-to-fit, chips weighted by label, status not shortened, MyVpnServerTile + long-press
  menu, shimmerSweep, connectedGlowFrame, new CoachMarksOverlay), MainServerPager (3-column grid, new badge, filters
  bypass for new servers), MainScreen (no search card, clears an old search, frame, shimmer), MainViewModel
  (import pin + locate, testServer), MainContract (TestServer), BasicSettings (widget row + IranDirectCard, routing row
  moved to SettingsActivity), Backup (3 rows removed), SubEdit (switch removed), About (about_1.0.2c), MyVpnDesign
  (GlassRow full text, rememberDecorAnimationsOn).
- Strings: res/values{,-fa}/strings_myvpn102.xml. Drawables: ic_mv_widgets, ic_mv_split, ic_mv_power.
Screenshots: still not possible on linux-arm64 (no Robolectric native runtime / layoutlib / emulator) — code-reviewed only.

## 1.0.0 (versionCode 804) — built 2026-12-29
versionName 1.0.0 (user decision; the name went DOWN from 1.0.2, versionCode keeps rising) -> arm64 APK versionCode 4000804.
arm64-v8a only, playstore flavor, same key. Build: work/vpnbuild/run100.sh <log> <tasks> (wraps runb.sh, background).
Tests: 323 pass (311 + MyVpn100Test 9 + MainImportMenu100Test 3).

### Files (1.0.0)
- handler/MyVpn100.kt (new): MyVpn100 (filter empty state #50, picker languages #63, what's-new key "name (code)" #62,
  support report + t.me/AIAppStudio?direct #59, tab widths / scroll target #54, tile title clean-up #55, chip colouring #61),
  AboutWave (#65 wave timing).
- UI: MainScreen (header order, no recents), MyVpnHome (HomeChipsRow capsules, fixed-height tile, frostedBar, FitText server
  name), MainGroupTab (FitOrScrollRow + selected tab centring), MainServerPager (FilterEmptyState), MainImportMenu (green /
  orange rows + «افزودن دستی»), About (one-line cards + wave, WHATS_NEW_100), Reports (chip labels, sendToSupport),
  GeneralSettings (fa/en picker, reset card, ic_mv_lang_fa), SettingsActivity (routing row inside «تنظیمات VPN»),
  ErrorReportActivity (string resources), MyVpnDesign.SegmentChip (shrink to fit).
- Widget: drawable-nodpi/widget_app_icon.png (rounded launcher icon) replaces the «M» circle in layout/widget_myvpn.xml.
- Strings: res/values{,-fa}/strings_myvpn100.xml; values/strings.xml title_error_report / auto-reconnect now English.
