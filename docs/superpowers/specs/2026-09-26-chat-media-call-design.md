# Chat Media and Audio Call Design

## Scope

Complete chat images, voice messages, and one-to-one audio calls while preserving the existing Java 17, JavaFX 17, JSON-over-TCP LAN architecture.

## Decisions

- Image messages remain stored through `files` and `server-data/chat`; the receiver downloads bytes with `DOWNLOAD_FILE` and renders them inline at a bounded size, with a save button as fallback.
- The microphone button toggles recording. Audio is captured as PCM 16 kHz, 16-bit, mono, little-endian and encoded as a WAV attachment. A recording stops on the second click or automatically at 60 seconds.
- Voice bubbles download the WAV attachment and provide play/pause through Java Sound. The duration comes from the message content and is never hard-coded.
- Calls are one-to-one only. The existing call signaling is extended with a stable `callId`; accept, reject, and end are acknowledged to the sender and pushed as independent realtime events to the peer.
- Live call audio uses 100 ms PCM frames relayed by the existing authenticated TCP server. Frames are queued and played on a background audio thread so the JavaFX thread never blocks on the sound device.
- Muting the microphone stops outbound frames. Muting the speaker drops inbound frames. Closing either side stops and releases all audio lines and listener subscriptions.
- Call audio is unavailable for group conversations. Device-open errors are reported in Vietnamese and close the call cleanly.

## Validation and limits

- Images: 10 MB maximum. Voice: 10 MB and 60 seconds maximum. Generic files: 25 MB maximum.
- Audio relay packets are accepted only for authenticated call participants and decoded frames no larger than 8192 bytes.
- File downloads keep the existing file identifier contract; missing or malformed media shows a recoverable error instead of breaking the message list.

## Verification

- Unit tests pin the audio format, WAV generation, call frame payload, limits, and signaling DTO fields.
- Maven tests and packaging must pass. Real microphone/speaker verification is documented as a two-client manual LAN check because CI has no audio devices.
