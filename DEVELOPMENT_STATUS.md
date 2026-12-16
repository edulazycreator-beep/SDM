# SDM — Development status

Last updated: 2026-12-16 · Branch: `develop` · CI: GitHub Actions (`.github/workflows/ci.yml`)

## Current phase
All seven phases of the master spec have been implemented to a first complete version. Phase 6
(hardening) is partially done: automated tests, R8 release smoke test and an end-to-end download
test pass in CI, but the multi-device matrix and long-running/stress tests on real hardware have not
been run yet (see "Not yet verified").

## Build status (CI run for commit 9a7395e, build 17)

| Check | Result |
| --- | --- |
| Compile all modules (debug + release) | Pass |
| Module dependency rules (`checkModuleDependencies`) | Pass |
| Android Lint (`:app:lintDebug`, errors abort) | Pass |
| JVM unit tests | 63 run, 0 failed |
| Instrumented tests, emulator API 34 | 10 run, 0 failed (incl. HLS → MP4 stream download) |
| Release APK (R8) installs, launches and handles a share intent without crash | Pass |
| Release APK / AAB / debug APK published to GitHub Releases | Pass (latest: [Releases › Latest](https://github.com/edulazycreator-beep/SDM/releases/latest)) |

### Unit tests (JVM)
- `core:common` — Redactor (headers, query tokens, user-info, free text), file-name sanitizing and
  path traversal, RFC 6266/5987 file names, URL validation/extraction, categories, formatting.
- `domain` — exhaustive state machine (10 states × 14 events), rule engine (priorities, first match
  per action, environment rules, serialization), schedule policy (midnight windows, days, manual
  start/stop, Wi-Fi only), Speed Intelligence (best measured count, user cap, instability back-off),
  queue ordering and estimates (no estimate without measurements), import/export validation, TXT
  import, duplicate detection (never by name alone).
- `download-engine` (against the programmable test server) — single connection, multi-connection
  with ranges, server without range support, lying Content-Range detected with no corruption,
  pause/resume from checkpoint with a new engine run (process death), mid-body disconnects,
  resource changed between runs, 403 (and expired link on resume), cookie forwarding, 404, 429 with
  Retry-After, 5xx, throttled extra connections dropped, zero-byte file (416), redirect pinning,
  chunked unknown length, speed limit enforcement, checksum pass/fail, storage full, simultaneous
  downloads, header inspection, > 4 GB segment arithmetic, live limiter changes.

### Instrumented tests (Android 14 emulator)
- `EndToEndDownloadTest` — real download through the UI: add dialog → link inspection → rules →
  queue → engine (GitHub redirect to CDN, ranges, several connections) → MediaStore → verification
  → completed.
- `NavigationTest` — all five sections, a sub-screen and back; activity recreation.
- `StorageAndSecretsTest` — out-of-order positional writes to MediaStore pending items and app
  storage read back identical; cookies encrypted at rest and decrypted correctly.
- `DatabaseTest` — insert/read/count, compare-and-set rejects stale writers, segment cascade,
  daily statistics accumulate.

## Completed features (by spec section)
- §4 Navigation: 5 sections + details, queue, analytics, scheduler, rules, network settings,
  bookmarks, history, diagnostics, storage analysis, about, search, import/export, appearance,
  download settings; bottom bar on phones, rail on ≥ 600 dp.
- §5 Dashboard with customizable, reorderable widgets and all listed quick actions.
- §6 Engine: everything listed, including recovery and the persisted state machine.
- §7 Download management: all listed actions and item fields.
- §8–§9 Link detection, confirmation dialog, clipboard monitor (focus-only, hash-only).
- §10–§11 Browser (tabs, private tabs, bookmarks, history, desktop mode, custom UA, cookies/cache,
  find, share, external browser, interception with session cookies, blob/data) and media detection.
- §12 File manager (categories, grid/list, search, sort, size filter, multi-select, batch
  rename/delete/move/share, folders, preview/open, details, checksums, duplicates, storage analysis).
- §13 Scheduler (all five profiles, hours, days, charging, battery, exact alarms, scheduled
  pause/resume); §14 rule engine with CRUD, enable/disable, priority; §15 Speed Intelligence;
  §16 queue intelligence with drag-and-drop and labelled estimates; §17 analytics with clear;
  §18 speed limiter (global/per-download/profiles/custom); §19 network settings incl. proxy and
  DNS over HTTPS; §20 duplicates; §21 import/export/backup; §22 notifications; §23 universal
  search; §24 customization; §25 diagnostics; §26 performance monitoring; §27 storage management
  incl. confirmed cleanup of leftover partial files; §28 onboarding and UX; §29 security.
- §32 Phase 7: icon, splash, R8 release config, APK/AAB generation, README, user guide,
  Play Store notes (`docs/PLAY_STORE.md`).

## Deviations from the spec (documented, not silent)
- Module layout: 8 modules instead of ~25 (ADR-0001).
- detekt not used (incompatible with Kotlin 2.4); Android Lint enforced instead (ADR-0002).
- Test server uses the JDK HTTP server instead of MockWebServer, for byte-level control of
  disconnects and lying headers.
- Universal search uses SQL `LIKE` rather than FTS4 (sufficient at expected data sizes).
- One user-initiated transfer job holds the lease for all running downloads (not one per download).
- Platform limits handled per the technical plan: background start limits, boot restrictions,
  clipboard focus rule, scoped storage (no All Files Access), private tabs need WebView
  multi-profile, POST-only downloads unsupported, no DASH or DRM (HLS supported, ADR-0007).

## Video streams and browser video detection (added 2026-11-18, ADR-0007)
- Engine: HLS parser and downloader (`download-engine/.../hls`): master/media playlists, parallel
  segments written in order, AES-128, fMP4 init segments, byte ranges, resume from checkpoints,
  segment retries, live/DRM refusal, credentials scoped to the playlist host. Unit tests: `HlsTest`.
- App: `DownloadCoordinator.runStream` (video + separate audio track, progress, pause/resume,
  cancel cleanup), remux to MP4 (`core/data/media/Remuxer`), fallback to the original format.
- Browser: detects playlists (URL, fetch/XHR content type), media elements that load or play, and
  offers "Video detected — Download" when a video starts playing; detected-media button and sheet
  with qualities, duration, estimated size and reasons when blocked; page videos can go fullscreen.
- Add dialog: quality chips for streams; pasted `.m3u8` links and playlist content types are
  recognised.
- On-device test `StreamDownloadTest`: pasted `.m3u8` (master + 3 MPEG-TS segments, H.264 + AAC,
  fixture in `testdata/hls`) → quality chip → download → MP4 with both tracks in MediaStore.
- Not yet verified on a device: real-world sites (detection while playing, remux of their streams),
  torrents with real swarms, FTP/SFTP against real servers, widget and tile on launchers.

## Responsive layout (2026-12-16)
- Screenshot workflow (`.github/workflows/screenshots.yml`, `ScreenshotTest`, `tools/screens.sh`)
  captures the main screens at five sizes (small phone, phone, phone landscape, tablet portrait and
  landscape) and publishes them to the `screens` pre-release for review.
- `SdmScaffold` centers title and content in a readable column on wide screens (lists 840 dp,
  settings and Premium 720 dp, Home 1080 dp) and provides `LocalWidthClass`.
- Home: status counters in one compact strip; adaptive grid (1 column on phones, 2–3 on wide).
- Onboarding: side-by-side picture and text in landscape; logo and text widths capped on tablets.
- Fixed: link inspection in the add dialog ran network calls on the main thread
  (NetworkOnMainThreadException, found in the screenshots); it now runs on the IO dispatcher.

## Brand, Premium and Play preparation (2026-11-19, ADR-0010)
- New logo (docs/brand/sdm-logo.png) traced to vectors: adaptive launcher icon with monochrome
  layer, animated splash icon (wordmark springs in, download arrow drops with a bounce, then zooms
  out into the app), onboarding and Premium headers. Play icon 512 px and feature graphic in docs/brand.
- Brand colors everywhere: logo blue #375C9E (dark theme #A9C2F4) and navy #10264D; wallpaper colors
  are now off by default (saved choices reset once). The home-screen widget uses the brand colors.
- Onboarding: swipeable pages with parallax, animated logo, floating icons, animated page dots and
  button label.
- Tidy-ups: bottom navigation labels stay on one line (11 sp); every text-field hint is one line
  with an ellipsis.
- Flavors `github` (complete, Premium included) and `play` (Play billing, YouTube blocked).
- SDM Premium (Play): subscription `sdm_premium` (monthly, yearly; 3-day free trial offer set in
  Play Console) and one-time `sdm_premium_lifetime`. Since 2026-11-21 it unlocks torrents,
  FTP/FTPS/SFTP, 16 connections, more than 3 simultaneous downloads, "Download files on this page",
  automatic ZIP extraction, moving files into the private folder, sending links from a computer, and
  the extra colors/AMOLED. Enforced in the UI (lock tags, upsell cards) and in the coordinator
  (`Entitlements`, `ErrorCode.REQUIRES_PREMIUM`). The GitHub build has everything. Trial and renewal terms shown before purchase;
  purchases acknowledged; restore and "Manage subscription" provided.
- CI signs release builds with the upload key when the `SDM_KEYSTORE_*` secrets exist.
- Not verified yet: real purchases (need the app on a Play testing track with the products created).

## UI tidy-up (2026-11-19)
- Poppins (bundled, SIL OFL) as the app font with adjusted type scale; outlined (minimal) icons
  throughout; settings grouped in cards with tinted icon tiles.
- Add dialog: name, destination and stream options up front; connections, network, priority,
  start time, speed limit, checksum and mirrors under "Advanced options" (summary shown).
- Browser: one toolbar row (back, address with reload, tabs, menu); forward and bookmark in the menu.
- Download details: cancel, restart and delete moved to the top-bar menu.

## UI improvements and new features (2026-11-18, second round)
- UI: two-line download rows with stream badge and estimated sizes, thumbnails for finished
  videos/images, swipe-to-delete with Undo, "Download again", actionable empty states, simpler
  Home (three primary actions + More), floating buttons move above snackbars.
- Accessibility: `AccessibilityTest` runs the Accessibility Test Framework on Home, Downloads,
  Files, Settings and Browser.
- Language: Bahasa Indonesia (ADR-0008), picker in Appearance.
- Streams: DASH (unprotected), subtitles saved as .srt (HLS/DASH WebVTT), audio only (.m4a),
  audio language choice, built-in Media3 player with subtitles and picture-in-picture.
- Downloads: "Download files on this page" in the browser, ZIP extraction (button and optional
  automatic), mirror links, FTP/FTPS/SFTP (ADR-0009), send links from a computer (local page with a
  6-digit code while the screen is open), BitTorrent (ADR-0009).
- Browser: ad/tracker blocking (StevenBlack/hosts, MIT), site settings (ads, desktop, JavaScript,
  pop-ups as tabs, third-party cookies), reader view (Mozilla Readability, Apache-2.0).
- Quick access: home-screen widget, Quick Settings tile, lock-protected private folder.
- Database v3 (migration 2→3: streamSubtitles, streamAudioOnly, mirrors).

## UI fixes (2026-11-18)
- Top bars drew under the status bar: the outer app Scaffold consumed the system-bar insets
  without applying them. It now reserves only the bottom-navigation height; each screen handles
  status/navigation bars itself. Browser content also respects the keyboard (IME) inset.

## Known issues and limits
- MediaStore removes pending items after about 7 days; a download paused that long restarts into a
  new file (detected and logged).
- Release builds are signed with the CI debug key unless signing secrets are added; such an APK
  cannot be updated by a differently signed build (uninstall first).
- Dependencies are pinned to versions verified together (AndroidX mid-2025 line); updating them is
  pending.
- Stream sizes are estimates until the download finishes; DASH-only sites cannot be downloaded.
- Browser interception, scheduling wake-ups, boot recovery and notification actions have no
  automated tests yet (they need device-level automation).

## Not yet verified (needs a real device)
- Long downloads (> 1 hour) in the background on Android 14+ (UIDT) and 8–13 (foreground service).
- Behaviour on OEM builds with aggressive battery management (Samsung, Xiaomi).
- SD-card destinations (FAT32 4 GB limit message), cloud SAF folders (copy-on-complete path).
- Files larger than 4 GB end to end.
- Large-screen layouts and Android 17 behaviour changes.

## Next tasks
1. Run the device matrix above and record results here.
2. Add release signing secrets; upload the AAB to an internal Play track.
3. UI automation for notification actions and browser interception.
4. Update AndroidX dependencies and re-run the full test suite.
