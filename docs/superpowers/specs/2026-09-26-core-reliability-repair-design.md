# Core Reliability Repair Design

## Goal

Repair the existing direct-message, post-image, and realtime-notification flows without adding group chat or real audio transport. The JavaFX client must remain a TCP-only client and must never access the database directly.

## Scope

- Clicking **Nhắn tin** from a friend card opens the chat view and selects that friend.
- A friend with no previous conversation opens as an empty draft; the first sent message creates the direct conversation on the server.
- Post images are uploaded and downloaded over the existing authenticated TCP connection.
- Realtime listeners are removed when a view is replaced so navigating repeatedly cannot multiply handlers.
- Message and social notification badges reflect server data instead of being local-only counters.
- Realtime social events use one push path and one toast per event.
- Asynchronous network failures produce a user-visible error and restore disabled controls.

## Out of Scope

- Group conversations.
- Real microphone/speaker audio transport.
- Video calls.
- A new HTTP server.
- Broad visual redesign.

## Architecture

### View lifecycle and navigation

`MainController` owns navigation. It injects a message callback into `FriendsController`, which passes the selected `User` from `UserCard` back to `MainController`. `MainController` loads `chat.fxml`, obtains `ChatController`, and calls `openChatWithUser(User)`.

Controllers that subscribe to `ClientEventDispatcher` implement `DisposableController`. `MainController` disposes the old content controller before replacing its view and disposes its own application-level subscriptions on logout.

### Direct-message opening

`ChatController` resolves the target against `GET_CONVERSATIONS`. If an existing direct conversation is found, it selects it. Otherwise it builds an in-memory draft `Conversation` with id `0` and the friend's display data. The existing `SEND_MESSAGE` server behavior creates the real conversation; the controller replaces the draft id with the returned conversation id after the first successful send.

The client-side call to `new ChatService()` is removed because `ChatService` and its DAOs belong to the server.

### Post media

`PostCard` stops constructing an HTTP URL. A new authenticated `GET_POST_IMAGE` packet takes a post id. The server verifies that the post is visible to the authenticated user, resolves the server-owned image path, and returns Base64 data plus MIME type. The client decodes the response into a JavaFX `Image` asynchronously. Missing or unreadable files show a quiet placeholder instead of leaving a broken image node.

Post upload continues using Base64 over TCP. File reads use complete byte reads rather than assuming one `read()` fills the buffer.

### Notifications and badges

The server exposes `GET_UNREAD_COUNTS`, returning persisted social notification count and unread message count. The client loads these values after login/main initialization and refreshes them after read operations.

Social actions create a `Notification` once and push that same notification as `NEW_NOTIFICATION` when the recipient is online. Legacy friend event packets may remain for compatibility but are not also surfaced as a second toast.

`MainController` is the single toast/badge coordinator:

- `NEW_MESSAGE`: increment chat count; show one toast only when the chat view is not active.
- `NEW_NOTIFICATION`: increment notification count; show its content only when the notifications view is not active.
- Opening chat clears the local message badge after the server-backed conversation list is loaded.
- Opening notifications marks all displayed notifications read and refreshes the server-backed count.

`SceneManager` queues toast requests and suppresses identical requests received within a short deduplication window, so simultaneous events do not overlap.

## Error Handling

Every asynchronous request used by the repaired flows handles exceptional completion. Buttons disabled during a request are always restored. Server errors are shown once; expected absence of an image is represented by a placeholder.

## Verification

Add JUnit 5 tests for pure policy/resolver behavior and DAO/service logic that does not require JavaFX rendering. Manually verify two-client TCP scenarios for navigation, first-message creation, image loading, realtime badges, and repeated navigation. The current environment does not expose `mvn` on `PATH`; verification must locate an installed Maven executable or clearly report that limitation.
