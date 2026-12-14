# Chat Media and Audio Call Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Render chat images, record/play real voice messages, and carry live one-to-one audio calls over the existing TCP server.

**Architecture:** Add focused Java Sound capture/playback classes, extend call DTOs and signaling, and keep file media on the existing upload/download path. UI controllers only coordinate state and never block on audio I/O.

**Tech Stack:** Java 17, JavaFX 17, Java Sound, Gson JSON over TCP, JUnit 5

**Spec:** `docs/superpowers/specs/2026-09-26-chat-media-call-design.md`

## Global Constraints

- Preserve the existing LAN/TCP architecture and Java 17 compatibility.
- PCM calls use 16 kHz, 16-bit, mono, little-endian frames.
- Images max 10 MB, voice max 10 MB/60 seconds, files max 25 MB.
- Group calls are out of scope.

## Review Focus

- Missing microphone/speaker must produce a recoverable Vietnamese error and release resources.
- A malformed Base64 audio frame must be dropped without killing a client handler.
- A media download arriving after a bubble is detached must not mutate another bubble.
- Ending a call twice must remain idempotent.
- Oversize attachments must be rejected before allocation or persistence.

---

### Task 1: Audio primitives and media validation

**Files:**
- Create: `src/main/java/com/dituvippro/audio/AudioFormats.java`
- Create: `src/main/java/com/dituvippro/audio/VoiceRecorder.java`
- Create: `src/main/java/com/dituvippro/audio/AudioCallEngine.java`
- Create: `src/test/java/com/dituvippro/audio/AudioFormatsTest.java`
- Modify: `src/main/java/com/dituvippro/util/FileUtils.java`

**Interfaces:**
- Produces: `AudioFormats.callFormat()`, `VoiceRecorder.start()/stop()`, `AudioCallEngine.start(Consumer<byte[]>)/play(byte[])/setMuted(boolean)/setSpeakerMuted(boolean)/close()`.

- [ ] Write failing tests for exact PCM format, WAV header/duration calculation, and attachment size limits.
- [ ] Run the focused tests and verify failure.
- [ ] Implement the minimal audio primitives with daemon capture/playback threads and idempotent close.
- [ ] Run focused tests and verify pass.

### Task 2: Inline image and voice message UI

**Files:**
- Create: `src/main/java/com/dituvippro/client/MediaDownloadClient.java`
- Modify: `src/main/java/com/dituvippro/component/MessageBubble.java`
- Modify: `src/main/java/com/dituvippro/controller/ChatController.java`
- Modify: `src/main/resources/fxml/chat.fxml`
- Test: `src/test/java/com/dituvippro/protocol/VoiceMessageRequestTest.java`

**Interfaces:**
- Consumes: audio primitives from Task 1 and existing `DOWNLOAD_FILE` response.
- Produces: real inline `ImageView`, voice play/pause, and microphone button state.

- [ ] Write failing tests that a VOICE request contains WAV bytes, duration text, filename, and size.
- [ ] Run the focused tests and verify failure.
- [ ] Implement cached media download, inline rendering, playback, and toggle recording with the exact limits.
- [ ] Run focused tests and verify pass.

### Task 3: Live call transport and UI lifecycle

**Files:**
- Modify: `src/main/java/com/dituvippro/protocol/PacketType.java`
- Modify: `src/main/java/com/dituvippro/protocol/Request.java`
- Modify: `src/main/java/com/dituvippro/server/ClientHandler.java`
- Modify: `src/main/java/com/dituvippro/database/CallDAO.java`
- Modify: `src/main/java/com/dituvippro/controller/CallController.java`
- Modify: `src/main/java/com/dituvippro/controller/MainController.java`
- Modify: `src/main/resources/fxml/call.fxml`
- Test: `src/test/java/com/dituvippro/protocol/CallAudioFrameTest.java`

**Interfaces:**
- Consumes: `AudioCallEngine` from Task 1.
- Produces: `CallSignalRequest.callId/durationSeconds`, `CallAudioFrame`, caller and receiver overlay lifecycle.

- [ ] Write failing tests for audio frame round-trip and complete signaling fields.
- [ ] Run the focused tests and verify failure.
- [ ] Implement authenticated frame relay and acknowledged call state transitions.
- [ ] Implement outgoing/incoming overlay, subscriptions, mute/speaker toggles, and cleanup.
- [ ] Run all tests and package; verify success.
