# Group Voice Calls and Member Kick — Verification

Date: 2026-09-28 (Asia/Bangkok)

## Automated verification

- Command: Maven `package` with the project wrapper distribution.
- Result: BUILD SUCCESS.
- Tests: 69 run, 0 failures, 0 errors, 0 skipped.
- Covered areas include group-call protocol, registry lifecycle/concurrency, server packet routing, PCM mixing/saturation, member-removal permissions, controller behavior, FXML resource contracts, notifications, images, attachments, voice messages, and existing direct-call audio frames.
- Regression added during review: a user absent from the authoritative group-member snapshot cannot start a call; the server also rechecks membership and rolls back a concurrent start if an owner kick wins the race.

## Build artifact

- Path: `target/LTM-MXH-DiTuVippro-1.0.0.jar`
- Size: 15,788,123 bytes.
- Built: 2026-09-28 21:10:57 local time.
- Confirmed packaged entries: `com/dituvippro/client/Launcher.class`, `com/dituvippro/server/ServerMain.class`, `fxml/chat.fxml`, and `fxml/group-call.fxml`.

## MySQL migration verification

- Target: configured local database `localhost:3306/dituvippro`.
- Started the server on temporary port 5098 and connected a client socket to instantiate the chat services and run the migration.
- Verification after first startup: `conversation_members.role` exists; groups with an owner count other than exactly one = 0.
- Repeated server startup and connection a second time.
- Verification after second startup: same valid result and no migration error, confirming the upgrade is idempotent for the configured database.

## Environment-limited manual checks

- A true three-client LAN call could not be exercised in this single interactive execution session.
- Therefore live three-way microphone/speaker quality, participant count across three windows, and owner kick during an actively audible three-client call are marked **not run**, not claimed as passed.
- Automated tests cover the corresponding authorization, state transitions, concurrent removal, frame routing, and audio mixing logic.
