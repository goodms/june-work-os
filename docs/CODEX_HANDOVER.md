# JUNE Scan → Codex 인수인계

기준일: 2026-12-13 (Singapore). 이 문서는 공개 저장소용이며 회사 원본 문서 및 개인정보를 포함하지 않는다.

## 1. Baseline (확인 완료)
- Repository: `goodms/june-work-os`; branch: `main`.
- Last application-source commit: `0ee5191a1ddc5c7822f3985a100b2091932b42c0` — V2.0 RC6 adaptive automatic scan correction. Later documentation commits do not change this APK baseline.
- Android build #10: https://github.com/goodms/june-work-os/actions/runs/48796442362
- Verified artifact: https://github.com/goodms/june-work-os/actions/runs/48796442362/artifacts/16527567758
- Build and upload succeeded 2026-12-11 21:53 SGT; apksigner V2 and V3 both true. Artifact ZIP size 43,601 bytes. GitHub artifact digest sha256:866019f880b7cdc1de91def72cc2135ff654373ca1d70535c2db906eaf195988 (archive digest, not APK hash).
- Packaging inconsistency: HTML RC6; manifest versionCode 20, versionName 2.0-rc2; workflow artifact name still v0.9. Must correct before next test release. Do not misidentify a file based solely on its name.
- Current committed test suite: 18/18 passed in handover re-run using the same JS functions and synthetic fixtures. Earlier RC3–RC6 ad hoc checks were performed but not all persisted in tests. Actual RC6 Android install/camera/export performance is not verified by this handover.
- User tested earlier APKs and found that output remained too similar across iterations: faint upper-right table text and rules, uneven ink density, curved bottom rule, residual outer-edge marks. Later results had cleaner white margins but inadequate faint-stroke retention. Source photo versus competitor output is not available in this repository; do not assume these symptoms have been resolved. Request approved non-sensitive originals if needed.

## 2. Scope and priorities
User explicitly wants scan quality, not new office/AI-analysis features. Deliver a one-tap scanner that recognizes borders intelligently, makes wrinkled documents look flatter, and produces a uniform, legible result without erasing thin rules, handwriting, colored stamps or signatures. A4/A5/Letter/Legal/manual paper selection, receipt aspect ratio, 200/300 DPI output, mobile corner magnifier, automatic batch capture, PDF save and native sharing must remain usable. CamScanner is a quality benchmark, not a source to copy proprietary assets/code.

## 3. Repository map and actual implementation
- `index.html` (~91k characters, single-page HTML/CSS/JS, no bundler). Scanner code in `scan(panel)`; other modules coexist. Android detects `window.JuneAndroid` and opens the scanner-first UI.
- Edge pipeline: `documentEdges` gradient/Hough/region candidates, `edgeCandidates` luminance/chromatic fallbacks + narrow receipt detection, `edgeEvidence` scoring, `refineQuad` refinement, `detect`/manual drag/loupe. Scores are heuristic, not calibrated confidence.
- Geometry: `homography`/ `rectify`, `paperSpec`, `smartDimensions`, `smartPage`, `fitInfo`. A4/A5 cannot be inferred uniquely from aspect ratio. Preserve proportions unless explicitly opting in to force aspect. Native physical size is an assumption. Interpolation is not genuine captured resolution.
- Dewarp: `meshEstimate`, `meshShift`, `flattenMetric`, `independentFlattenCheck`, `estimateSafeMesh`, `safeWarpColumn`, `applyCurve`. 9×5 text-line displacement grid, vertical remap, monotonicity constraints; not general 3D surface recovery. Book split and manual curvature are beta.
- Tone: `inkPreserve` local brightness estimate and faint-stroke contrast; `toneDetail` limited sharpening; `autoScanProfile` compares three candidates on downsampled preview (up to 700 px) then `enhance` applies chosen settings to full output. Legacy tone helpers coexist. No trained segmentation/dewarp/enhancement model is bundled.
- UI: capture → corners → enhance → save. High heuristic score can skip corner screen, uncertain crop requires review. `liveTick` stable-frame auto capture, duplicate fingerprint, torch and high-resolution still capture when browser/device supports it.
- PDF: `pdf` custom JPEG-backed PDF writer; selectable paper layout and background fill, page preview/reorder/delete, quality choices, IndexedDB drafts. Image-only PDF. No searchable text layer. Drafts not encrypted.
- Android: `android/MainActivity.java` WebView with locally bundled HTML via synthetic HTTPS origin, file chooser, camera permission, save via ACTION_CREATE_DOCUMENT, share via ACTION_SEND with content URI. `android/AndroidManifest.xml`: minSdk 26, targetSdk 35. Camera picker capture flag may not launch a real camera; live camera route is separate. Validate actual behavior.
- CI: `.github/workflows/android.yml` Ubuntu 24.04, Java 17, Android SDK/build tools 35, javac/d8/aapt2/zipalign/apksigner. Builds on main changes to HTML, android files, workflow; can be dispatched manually. Current signing generates a new disposable test key per build, so updating over the previous app may fail. Do not publish a signing key or replace a real production key. Existing user may need backup/reinstall.
- Tests: `tests/scan-quality.cjs`; run `node tests/scan-quality.cjs` from repo root. It extracts functions from HTML, uses synthetic cases; no end-to-end DOM or Android test. It currently tests old normalizePaper helper even though RC6 active enhancement uses inkPreserve, a material coverage gap.

## 4. Ordered work plan
### P0 — establish trustworthy baseline and remove release blockers
- Create a development branch from current main. Reproduce full committed suite; add tests for RC6 active pipeline and verify real app integration instead of only pure functions. Capture sample result images and measurements with version and parameters.
- Fix visible/package/artifact version mismatch. Ensure regression tests are executed as a build gate. Verify actual bundled HTML and exact APK manifest version and signature. If workflow edit is blocked, report it and do not bypass.
- Audit WebView security: currently addJavascriptInterface is available to JS and optional OCR loads third-party CDN code. Before handling real confidential data, ensure trusted local assets only, no untrusted JS with native bridge access, explicit local file handling, no unintended transmission. Defer network OCR/cloud features, without weakening user safeguards.
- Add a reliable non-destructive review path: keep original, crop points, unprocessed perspective output and reversible parameters; ensure recrop/retake, save cancel, low memory, multiple pages and lifecycle don't lose data. Avoid automatic crop that removes real printed borders. Verify no stale profile is reused after geometry/filter changes.

### P1 — improve measurable scan quality
- Dataset: synthetic sheets with known ground truth + properly licensed/approved non-sensitive real photos; portrait/landscape A4/A5, narrow and small receipts, clutter, low contrast, partially clipped corners, perspective, creases, mixed fonts/tables, colored signatures, folded paper, shadows, glare, book pages. Split tuning and holdout cases. If originals are unavailable, label work synthetic only.
- Boundaries: evaluate corner error relative to image dimensions, polygon IoU, false crops and missing content. Prefer outer paper boundary over printed frame. Test low-confidence fallback and user edits. Geometry-aware paper ratio prior must not force crop or misidentify actual size.
- Dewarp: test horizontal AND vertical rule straightness and character geometry across entire page, multiple distinct local wrinkles, asymmetric curvature and book gutter. Compare actual resampled output (not just estimated profile score). Consider content-aware mesh or licensed on-device segmentation/dewarp model only if independently verified. No synthesized text; do not claim occluded text recovery.
- Tone: include faint grayscale strokes especially in already bright areas (roughly 1–5% contrast), thin rules, low-contrast thermal receipts and colored ink. Measure stroke retention/contrast per region including worst quadrant, background variation, color change, and artifacts; inspect side-by-side crop at 100%. Test against loss from downsampling profile selection. Guard against noise amplification, halos and erasing authentic content. Evaluate at full output resolution before claiming improvement.
- Performance: measure time, peak memory and responsiveness at 200/300 DPI and multi-page scan on available Android devices. Optimize worker/native paths if warranted; retain visual quality and cancelability.
- Compare same approved originals with commercial reference output if provided. Do not give invented parity percentages. Report failures and untested categories.

### P2 — delivery and UX
- Keep one-tap automatic correction with conservative review/fallback; mobile-first capture, loupe, automatic paper selection, sensible filters and local save/share.
- Exercise gallery import, single/auto capture, crop, flatten, 200/300 DPI, multiple pages, file naming, save/open/share/cancel and return to app. Confirm true PDF dimensions and effective DPI; distinguish resampled output from original captured resolution.
- Produce next test APK only after reproducible checks. Include build run, artifact link, actual file hash, test scope and install instructions. Keep public release, stable production signing, new permissions, external APIs and paid services separate decisions.

## 5. Completion criteria for next iteration
1. No regression in existing 18 synthetic tests; new persistent active-path tests cover faint ink, colored marks, extreme shadows, no-op/flat geometry, crop safety and exact page geometry.
2. At least one reproducible before/after quality improvement on approved originals, or explicitly report that only synthetic evidence exists.
3. Verified build and matching version labels, with tested vs untested runtime functions distinguished.
4. Korean summary with exact commits, APK link, test counts and blockers. Do not declare commercial quality merely because version number is 2.0.

## 6. Start command for Codex
Read AGENTS.md and docs/CODEX_HANDOVER.md. Start with P0 and the scan quality regression gap, establish evidence, then implement P1 changes in small tested increments. Do not add unrelated features. Build a test APK only after tests pass; report actual results and blockers. Use the best available coding model in the user's Codex environment; no specific model availability is assumed.
