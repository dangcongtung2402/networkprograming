# Core Reliability Repair Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Make direct messaging, post images, notifications, badges, and view-bound realtime listeners reliable over the existing TCP client/server architecture.

**Architecture:** MainController owns navigation and application-level notification policy; content controllers own disposable view subscriptions. Post media is fetched through an authenticated TCP request, and direct chats begin as client-side drafts until the first message creates the server conversation.

**Tech Stack:** Java 17, JavaFX 17, TCP JSON packets, Gson, JDBC/MySQL, JUnit 5

**Spec:** `docs/superpowers/specs/2026-09-26-core-reliability-repair-design.md`

## Global Constraints

- The JavaFX client must never access MySQL or instantiate server services/DAOs.
- All post media transfer remains on the authenticated TCP connection; do not add HTTP.
- Do not add group chat, microphone audio transport, video calls, or unrelated redesign.
- One realtime event produces at most one toast and one badge increment.
- Existing database installations must continue to work without a destructive migration.

## Review Focus

- A friend with no existing conversation opens a usable empty chat and the first message adopts the returned conversation id.
- A missing post image file does not crash the feed or leave a permanently loading node.
- Reopening chat repeatedly does not multiply `NEW_MESSAGE` or `MESSAGE_SEEN` callbacks.
- A failed asynchronous request restores the disabled post button and shows one error.
- Two identical realtime events with distinct identities are retained, while delivery of the same event twice is suppressed.

---

### Task 1: Test foundation and pure behavior policies

**Files:**
- Modify: `pom.xml`
- Create: `src/main/java/com/dituvippro/controller/DisposableController.java`
- Create: `src/main/java/com/dituvippro/controller/ChatTargetResolver.java`
- Create: `src/main/java/com/dituvippro/util/NotificationDisplayPolicy.java`
- Test: `src/test/java/com/dituvippro/controller/ChatTargetResolverTest.java`
- Test: `src/test/java/com/dituvippro/util/NotificationDisplayPolicyTest.java`

**Interfaces:**
- Produces: `Conversation ChatTargetResolver.resolve(User, Conversation[])`
- Produces: `boolean NotificationDisplayPolicy.shouldToast(PacketType, String activeView)`
- Produces: `boolean NotificationDisplayPolicy.isDuplicate(String eventKey, long nowMillis)`
- Produces: `void DisposableController.dispose()`

- [ ] Write failing tests for existing-conversation resolution, draft resolution, active-view toast suppression, and deduplication window behavior.
- [ ] Run the focused tests and confirm failures are caused by missing production types.
- [ ] Implement the minimal resolver, policy, and lifecycle interface.
- [ ] Run the focused tests and confirm they pass.

### Task 2: Direct-message navigation and listener lifecycle

**Files:**
- Modify: `src/main/java/com/dituvippro/client/ClientEventDispatcher.java`
- Modify: `src/main/java/com/dituvippro/component/UserCard.java`
- Modify: `src/main/java/com/dituvippro/controller/FriendsController.java`
- Modify: `src/main/java/com/dituvippro/controller/MainController.java`
- Modify: `src/main/java/com/dituvippro/controller/ChatController.java`
- Test: `src/test/java/com/dituvippro/client/ClientEventDispatcherTest.java`

**Interfaces:**
- Consumes: `ChatTargetResolver.resolve`, `DisposableController.dispose`
- Produces: `ClientEventDispatcher.Subscription addListener(PacketType, Consumer<Packet>)`
- Produces: `void FriendsController.setOnOpenChat(Consumer<User>)`
- Produces: `void ChatController.openChatWithUser(User)`

- [ ] Write a failing dispatcher test proving a closed subscription no longer receives events.
- [ ] Run the test and confirm the current void listener API cannot satisfy it.
- [ ] Return subscription handles from the dispatcher and add deterministic dispatch support for tests without changing JavaFX delivery in production.
- [ ] Wire friend cards through `FriendsController` to `MainController`, then open and select/draft the target in `ChatController`.
- [ ] Adopt the saved conversation id after the first text/image/file/voice message and remove all client-side service/DAO access.
- [ ] Dispose view subscriptions before replacing content and on logout.
- [ ] Run focused and full available tests.

### Task 3: Authenticated post-image download over TCP

**Files:**
- Modify: `src/main/java/com/dituvippro/protocol/PacketType.java`
- Modify: `src/main/java/com/dituvippro/server/ClientHandler.java`
- Modify: `src/main/java/com/dituvippro/service/PostService.java`
- Modify: `src/main/java/com/dituvippro/database/PostDAO.java`
- Modify: `src/main/java/com/dituvippro/service/FileService.java`
- Modify: `src/main/java/com/dituvippro/component/PostCard.java`
- Modify: `src/main/java/com/dituvippro/controller/FeedController.java`
- Test: `src/test/java/com/dituvippro/service/PostImageResponseTest.java`

**Interfaces:**
- Produces: `GET_POST_IMAGE` request with post id in `Packet.message`
- Produces: response data `{base64Data, mimeType}`
- Produces: `Post PostService.getVisiblePost(int postId, int viewerId)`

- [ ] Write a failing test for image response encoding and a missing-file result.
- [ ] Run it and confirm failure is caused by the absent TCP media response helper.
- [ ] Add visibility-aware post lookup and safe server-owned file reads.
- [ ] Add the packet handler and replace HTTP image construction with async TCP decoding.
- [ ] Replace partial `FileInputStream.read` upload code with complete reads.
- [ ] Run focused and full available tests.

### Task 4: Unified notification events and server-backed badges

**Files:**
- Modify: `src/main/java/com/dituvippro/protocol/PacketType.java`
- Modify: `src/main/java/com/dituvippro/database/MessageDAO.java`
- Modify: `src/main/java/com/dituvippro/database/NotificationDAO.java`
- Modify: `src/main/java/com/dituvippro/service/NotificationService.java`
- Modify: `src/main/java/com/dituvippro/service/FriendService.java`
- Modify: `src/main/java/com/dituvippro/service/PostService.java`
- Modify: `src/main/java/com/dituvippro/server/ClientHandler.java`
- Modify: `src/main/java/com/dituvippro/controller/MainController.java`
- Modify: `src/main/java/com/dituvippro/controller/NotificationController.java`
- Modify: `src/main/java/com/dituvippro/util/SceneManager.java`
- Test: `src/test/java/com/dituvippro/util/ToastQueuePolicyTest.java`

**Interfaces:**
- Produces: `GET_UNREAD_COUNTS` response `{messages, notifications}`
- Produces: `Notification` payload for `NEW_NOTIFICATION`
- Consumes: `NotificationDisplayPolicy`

- [ ] Write failing tests for unread-count aggregation and toast queue/dedup behavior using pure policy/state classes.
- [ ] Run them and verify expected failures.
- [ ] Add unread message DAO count and combined service response.
- [ ] Push the exact persisted notification for friend, like, and comment actions through `NEW_NOTIFICATION`.
- [ ] Initialize/refresh badges from server counts and suppress toasts on the active destination view.
- [ ] Queue toast display and remove duplicates without dropping distinct events.
- [ ] Run focused and full available tests.

### Task 5: Network error completion and end-to-end verification

**Files:**
- Modify: `src/main/java/com/dituvippro/controller/FeedController.java`
- Modify: `src/main/java/com/dituvippro/controller/ChatController.java`
- Modify: `src/main/java/com/dituvippro/controller/FriendsController.java`
- Modify: `src/main/java/com/dituvippro/controller/NotificationController.java`
- Modify: `README.md`

**Interfaces:**
- Consumes: repaired request/response and lifecycle interfaces from Tasks 1-4.

- [ ] Add exceptional-completion coverage for pure request-state helpers where practical.
- [ ] Ensure every repaired asynchronous operation restores controls and shows one actionable error.
- [ ] Locate an installed Maven executable; run all tests and package compilation.
- [ ] Manually inspect the two-client scenario checklist and update README behavior claims to match the implementation.
- [ ] Record any verification blocked by unavailable MySQL, JavaFX display, or Maven without claiming it passed.
