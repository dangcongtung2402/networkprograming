# Group Chat Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Create named friend groups and support realtime text/media chat for every member.

**Architecture:** Extend the existing conversation/member tables and make DAO/service/server routing type-aware. Keep the current chat view and switch its presentation using conversation display helpers.

**Tech Stack:** Java 17, JavaFX 17, Gson JSON over TCP, MySQL 8, JUnit 5

**Spec:** `docs/superpowers/specs/2026-09-26-group-chat-design.md`

## Global Constraints

- Group name is 2–60 trimmed characters.
- At least one current friend is selected; creator is automatic.
- Text, image, file, and voice messages are supported; group calls are not.

## Review Focus

- Duplicate member ids and the creator id must not create duplicate rows.
- A non-member must be denied reads and writes.
- One group must produce exactly one conversation-list row.
- Offline members must receive unread messages on next login.
- Deleted/missing last messages must not hide the group.

---

### Task 1: Group contracts and validation

**Files:**
- Modify: `src/main/java/com/dituvippro/protocol/PacketType.java`
- Modify: `src/main/java/com/dituvippro/protocol/Request.java`
- Modify: `src/main/java/com/dituvippro/model/Conversation.java`
- Create: `src/main/java/com/dituvippro/service/GroupConversationValidator.java`
- Test: `src/test/java/com/dituvippro/service/GroupConversationValidatorTest.java`

**Interfaces:**
- Produces: `GroupConversationRequest`, normalized member ids, and `Conversation.isGroup()/getDisplayName()`.

- [ ] Write failing validation/display tests for boundaries, duplicates, and self id.
- [ ] Run focused tests and verify failure.
- [ ] Implement the contracts and pure validator.
- [ ] Run focused tests and verify pass.

### Task 2: Persistence, authorization, and realtime fan-out

**Files:**
- Modify: `src/main/java/com/dituvippro/database/MessageDAO.java`
- Modify: `src/main/java/com/dituvippro/database/FriendDAO.java`
- Modify: `src/main/java/com/dituvippro/service/ChatService.java`
- Modify: `src/main/java/com/dituvippro/server/ClientHandler.java`

**Interfaces:**
- Consumes: normalized request from Task 1.
- Produces: `createGroupConversation`, `isMember`, and `getParticipantIds`.

- [ ] Implement transaction-safe group creation after verifying every selected id is a friend.
- [ ] Rewrite listing to emit one type-aware row per conversation.
- [ ] Enforce membership on reads/sends and fan out messages/seen events to online peers.
- [ ] Run all tests and verify pass.

### Task 3: Group creation and chat presentation

**Files:**
- Modify: `src/main/java/com/dituvippro/controller/ChatController.java`
- Modify: `src/main/java/com/dituvippro/component/ConversationCell.java`
- Modify: `src/main/resources/fxml/chat.fxml`

**Interfaces:**
- Consumes: `CREATE_GROUP_CONVERSATION` and conversation display helpers.
- Produces: create-group dialog and group-aware active chat header.

- [ ] Add the create-group toolbar action and local validation.
- [ ] Open the server-created group, render member count, and hide the call button.
- [ ] Verify FXML loading, run all tests, and build the shaded JAR.
