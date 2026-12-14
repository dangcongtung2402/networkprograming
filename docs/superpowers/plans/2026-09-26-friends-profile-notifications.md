# Friends, Profile, and Notifications Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Consolidate people discovery into Friends and make avatar, friendship, and notification state reliable.

**Architecture:** Add small server endpoints for sent requests and avatar bytes, derive notification actionability on the server, and use callbacks/realtime events to refresh only affected UI state.

**Tech Stack:** Java 17, JavaFX 17, Gson JSON over TCP, MySQL 8, JUnit 5

**Spec:** `docs/superpowers/specs/2026-09-26-friends-profile-notifications-design.md`

## Global Constraints

- Avatar accepts PNG/JPEG only and is limited to 5 MB.
- Explore navigation is removed; search lives in Friends.
- Notification reads require explicit row click or mark-all action.

## Review Focus

- Re-uploading an avatar with the same original filename must still invalidate the client cache.
- Accepted/rejected historical requests must never appear pending.
- Duplicate notification collapse must not merge different reference ids.
- An offline peer must see the accepted friendship after next load.
- Sidebar identity must update without restarting the app.

---

### Task 1: Avatar storage, endpoint, and rendering

**Files:**
- Modify: `src/main/java/com/dituvippro/service/FileService.java`
- Modify: `src/main/java/com/dituvippro/server/ClientHandler.java`
- Modify: `src/main/java/com/dituvippro/protocol/PacketType.java`
- Modify: `src/main/java/com/dituvippro/component/AvatarView.java`
- Modify: avatar call sites and `ProfileController.java`/`MainController.java`
- Test: `src/test/java/com/dituvippro/service/AvatarUploadTest.java`

**Interfaces:**
- Produces: `GET_AVATAR_IMAGE` and `AvatarView.setUser(int,String,String,boolean)`.

- [ ] Write failing avatar validation and response tests.
- [ ] Run focused tests and verify failure.
- [ ] Implement validated storage, byte endpoint, async cache, and profile/sidebar callback.
- [ ] Run focused tests and verify pass.

### Task 2: Friends consolidation and realtime refresh

**Files:**
- Modify: `src/main/resources/fxml/main.fxml`
- Modify: `src/main/resources/fxml/friends.fxml`
- Modify: `src/main/java/com/dituvippro/controller/MainController.java`
- Modify: `src/main/java/com/dituvippro/controller/FriendsController.java`
- Modify: `src/main/java/com/dituvippro/database/FriendDAO.java`
- Modify: `src/main/java/com/dituvippro/server/ClientHandler.java`
- Modify: `src/main/java/com/dituvippro/protocol/PacketType.java`
- Test: `src/test/java/com/dituvippro/service/FriendRelationshipRulesTest.java`

**Interfaces:**
- Produces: `GET_SENT_FRIEND_REQUESTS`, fourth Friends tab, and realtime refresh subscriptions.

- [ ] Write failing relationship/pending-state tests.
- [ ] Run focused tests and verify failure.
- [ ] Correct SQL grouping, add sent endpoint, merge search UI, and remove Explore navigation.
- [ ] Run focused tests and verify pass.

### Task 3: Notification deduplication and action state

**Files:**
- Modify: `src/main/java/com/dituvippro/model/Notification.java`
- Modify: `src/main/java/com/dituvippro/database/NotificationDAO.java`
- Modify: `src/main/java/com/dituvippro/service/NotificationService.java`
- Modify: `src/main/java/com/dituvippro/component/NotificationCell.java`
- Modify: `src/main/java/com/dituvippro/controller/NotificationController.java`
- Test: `src/test/java/com/dituvippro/util/NotificationIdentityTest.java`

**Interfaces:**
- Produces: derived `Notification.actionable` and stable notification identity.

- [ ] Write failing tests for same/different notification identity and actionability.
- [ ] Run focused tests and verify failure.
- [ ] Implement create-time refresh, read-time collapse, derived friend actionability, and explicit read behavior.
- [ ] Run all tests and package; verify success.
