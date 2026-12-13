# AGENTS.md — JUNE Scan engineering handover

## Current assignment
The owner's immediate priority is **JUNE Scan only**, a mobile-first Android document scanner. Do not expand Accounting, HR, e-Sign, Timecard, Invoice, Messenger, Dashboard or cloud AI analysis. Read `docs/CODEX_HANDOVER.md` before changing anything. Continue from the latest main commit, not the older prototype in another repository.

## Product standard
Benchmark the observable workflow and output quality of CamScanner and other mature scanners; implement independently using appropriately licensed code and models. Aim for an automatic capture → reliable paper boundary → perspective/dewarp → even illumination and readable ink → preview → local PDF save → Android share flow. Do not call heuristics a trained AI model, and do not claim commercial parity without comparative tests. No hallucinated text, invented strokes, signatures, or reconstruction of unreadable/occluded content. Preserve the original and provide reversible correction and a user-controlled fallback.

## Engineering workflow
1. Inspect current HEAD, existing instructions, scanner code and last successful APK build. Record baseline failures and reproducible tests before editing.
2. Use a development branch and small reviewable commits; preserve working capture, manual corner loupe, 200/300 DPI choices, page order, PDF output, storage, sharing and other modules.
3. Run `node tests/scan-quality.cjs` from the repo root. Add durable tests for each new change, including actual integration and browser tests, not just extracted functions. Do not weaken a test to pass a patch without explaining why.
4. Use real-world or properly licensed public test fixtures where possible. Keep separate holdout fixtures. Report genuine failures as well as passes, record exact version/commit, sample sizes and device/browser details.
5. Build Android test APK and verify the artifact, package/version, bundled web asset, SHA-256 and signing verification. Install and exercise it on a real device or emulator where available. Mark untested cases explicitly. Do not describe compilation as a successful runtime test.
6. Deliver the tested APK or exact Actions artifact link and a concise Korean changelog; clearly distinguish source commit, CI success, emulator/device tests and remaining limitations.

## Safety, privacy and release
The repository is public. Do not commit, upload or expose company documents, employee records, signatures, raw user screenshots, secrets, credentials, or production signing keys. Use synthetic or approved, non-sensitive fixtures. Keep scanning local/offline by default; no external model/API calls, network OCR, cloud uploads, billing, paid tools, new permissions, or public release without appropriate approval. Audit the Android WebView JavaScript bridge and third-party scripts before recommending real confidential document use. Do not change repository visibility or production signing keys. Never bypass a tool/security block. Preserve previously saved documents and explain test-signature reinstall limitations. No app store release or unapproved publishing; report blockers rather than pretending completion.

## Reporting
Answer the owner in Korean. Maintain a dated progress log with exact commits, tests, build links, actual outputs and unresolved items. No speculative percentage-complete scores. Prioritize measurable scan quality over adding buttons or bumping version numbers.
