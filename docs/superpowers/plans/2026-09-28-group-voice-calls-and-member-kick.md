# Group Voice Calls and Member Kick Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add server-relayed group voice calls and owner-only member removal to existing group conversations while preserving direct calls and existing chat behavior.

**Architecture:** Keep direct calls unchanged and introduce separate group-call packets, an in-memory thread-safe `GroupCallRegistry`, and a JavaFX `GroupCallController`. Store group ownership in `conversation_members.role`; the server remains authoritative for membership and role checks. Group audio is fanned out by the server and mixed as 16-bit little-endian PCM on each client.

**Tech Stack:** Java 17, JavaFX 17, TCP JSON packets with Gson, MySQL 8/JDBC, JUnit 5, Java Sound API.

**Spec:** `docs/superpowers/specs/2026-09-28-group-voice-calls-design.md`

## Global Constraints

- Preserve all existing direct-call packet types, database history, and UI behavior.
- Only a persisted `OWNER` may remove a `MEMBER`; no client-supplied role or sender ID is trusted.
- Existing databases must be upgraded idempotently without deleting conversations, messages, or members.
- Group audio frames decode to 1–8,192 bytes and use `AudioFormats.callFormat()` (16 kHz, 16-bit, mono, little-endian).
- A client owns at most one active direct or group audio engine.
- Active group-call state is ephemeral and is not written to the `calls` table.
- The workspace currently has no `.git` directory, so task checkpoints record changed files and test output instead of commits.
- PowerShell test command uses `$MAVEN = 'C:\Users\ADMIN\.m2\wrapper\dists\apache-maven-3.9.16\0daed3be3ebd1c706f0e69e8b07c6b73f5cc4ea3dfce72a8d0ec2e849ca2ddb0\bin\mvn.cmd'`.

## Review Focus

- A kicked user retaining a stale chat/call screen must be rejected by server membership checks; covered in Tasks 2, 4, and 7.
- Simultaneous starts for one conversation must create exactly one call; covered in Task 3 concurrency tests.
- Concurrent audio send, leave, kick, and disconnect must not throw or route frames to removed users; covered in Tasks 3 and 4.
- Mixed PCM must saturate rather than overflow and must not grow latency when a speaker queue is full; covered in Task 5.
- Loading the new FXML from `src/main/resources` when IntelliJ skips resource copying must still work; covered in Task 7.

---

### Task 1: Define Protocol and Model Contracts

**Files:**
- Modify: `src/main/java/com/dituvippro/protocol/PacketType.java`
- Modify: `src/main/java/com/dituvippro/protocol/Request.java`
- Create: `src/main/java/com/dituvippro/model/GroupCallSession.java`
- Create: `src/main/java/com/dituvippro/model/GroupMember.java`
- Create: `src/main/java/com/dituvippro/model/GroupMemberRemovedEvent.java`
- Test: `src/test/java/com/dituvippro/protocol/GroupCallProtocolTest.java`
- Test: `src/test/java/com/dituvippro/protocol/GroupMemberProtocolTest.java`

**Interfaces:**
- Produces: `PacketType.GROUP_CALL_START`, `GROUP_CALL_INCOMING`, `GROUP_CALL_JOIN`, `GROUP_CALL_REJECT`, `GROUP_CALL_LEAVE`, `GROUP_CALL_STATE`, `GROUP_CALL_ENDED`, `GROUP_CALL_AUDIO_FRAME`, `GET_GROUP_MEMBERS`, `REMOVE_GROUP_MEMBER`, and `GROUP_MEMBER_REMOVED`.
- Produces: `Request.GroupCallSignalRequest(int callId, int conversationId)` with bean accessors.
- Produces: `Request.GroupCallAudioFrame(int callId, String audioBase64)`, `setSenderId(int)`, `isValidClientFrame(int)`, `isValidServerFrame(int)`, and `decodeAudio()`.
- Produces: `Request.RemoveGroupMemberRequest(int conversationId, int userId)` with bean accessors.
- Produces: immutable-data-style Java beans `GroupCallSession`, `GroupMember`, and `GroupMemberRemovedEvent` with no-argument constructors for Gson.

- [ ] **Step 1: Write failing protocol round-trip tests**

Test literal values for call ID `1_000_000_007`, conversation ID `42`, sender ID `9`, participant IDs `[2, 9]`, role `OWNER`, and removed user ID `11`. Assert `GroupCallAudioFrame` accepts a client frame without a sender, requires a sender after server enrichment, and rejects empty, malformed, and 8,193-byte audio.

- [ ] **Step 2: Run tests and verify RED**

Run: `& $MAVEN -Dtest=GroupCallProtocolTest,GroupMemberProtocolTest test`

Expected: test compilation fails because the packet types and DTOs do not exist.

- [ ] **Step 3: Implement the minimal packet enums and DTO/model classes**

Do not modify `Request.CallSignalRequest` or `Request.CallAudioFrame`; group calls use the new isolated contracts.

- [ ] **Step 4: Run tests and verify GREEN**

Run: `& $MAVEN -Dtest=GroupCallProtocolTest,GroupMemberProtocolTest test`

Expected: all Task 1 tests pass with zero failures.

- [ ] **Step 5: Record checkpoint**

Record the five changed/created production files, two test files, and the passing test count in the execution notes.

---

### Task 2: Persist Group Ownership and Owner-Only Removal

**Files:**
- Modify: `src/main/resources/database/dituvippro.sql`
- Modify: `src/main/java/com/dituvippro/database/MessageDAO.java`
- Modify: `src/main/java/com/dituvippro/service/ChatService.java`
- Create: `src/main/java/com/dituvippro/service/GroupMemberRemovalPolicy.java`
- Test: `src/test/java/com/dituvippro/service/GroupMemberRemovalPolicyTest.java`

**Interfaces:**
- Consumes: `GroupMember` and `Request.RemoveGroupMemberRequest` from Task 1.
- Produces: `GroupMemberRemovalPolicy.validate(boolean group, String actorRole, boolean targetMember, int actorId, int targetId)`; throws `IllegalArgumentException` with the user-facing reason.
- Produces: `MessageDAO.getGroupMembers(int conversationId) -> List<GroupMember>`.
- Produces: `MessageDAO.getGroupRole(int conversationId, int userId) -> String`.
- Produces: `MessageDAO.removeGroupMemberAsOwner(int conversationId, int actorId, int targetId) -> boolean`, using one transaction and a role-guarded delete.
- Produces: `ChatService.getGroupMembers(int conversationId, int actorId)` (requires the actor to be a current member) and `ChatService.removeGroupMember(int conversationId, int actorId, int targetId)`.

- [ ] **Step 1: Write failing policy tests**

Cover: `OWNER` removes a distinct current `MEMBER`; `MEMBER` actor is rejected; self-removal is rejected; a missing target is rejected; and direct conversations are rejected. Assert literal Vietnamese error messages from the spec.

- [ ] **Step 2: Run policy tests and verify RED**

Run: `& $MAVEN -Dtest=GroupMemberRemovalPolicyTest test`

Expected: test compilation fails because `GroupMemberRemovalPolicy` does not exist.

- [ ] **Step 3: Implement the pure policy and verify GREEN**

Run: `& $MAVEN -Dtest=GroupMemberRemovalPolicyTest test`

Expected: all policy branches pass.

- [ ] **Step 4: Add the idempotent schema upgrade and DAO operations**

Add `role ENUM('OWNER','MEMBER') NOT NULL DEFAULT 'MEMBER'` to the SQL schema. In `MessageDAO`, add a synchronized one-time upgrader that adds the column when missing and assigns exactly one `OWNER` to each legacy group using earliest `joined_at`, then smallest membership `id`. New group creation must insert the creator as `OWNER`; added users remain `MEMBER`.

The removal transaction must confirm group type, actor `OWNER`, target `MEMBER`, and distinct IDs in SQL before deleting the membership and its `conversation_reads` row. Existing messages remain.

- [ ] **Step 5: Add service methods and run related tests**

Run: `& $MAVEN -Dtest=GroupConversationValidatorTest,GroupMemberAdditionValidatorTest,GroupMemberRemovalPolicyTest test`

Expected: all group membership tests pass.

- [ ] **Step 6: Verify migration against the configured MySQL when available**

Start the server twice against the same existing database and query `conversation_members` to confirm the column exists, each group has one owner, and the second startup makes no further changes. If MySQL is unavailable, report this verification as pending rather than claiming it passed.

- [ ] **Step 7: Record checkpoint**

Record schema/service files, policy tests, and whether live MySQL migration verification ran.

---

### Task 3: Implement Thread-Safe Group Call State

**Files:**
- Create: `src/main/java/com/dituvippro/service/GroupCallRegistry.java`
- Test: `src/test/java/com/dituvippro/service/GroupCallRegistryTest.java`

**Interfaces:**
- Consumes: `GroupCallSession` from Task 1.
- Produces: `GroupCallRegistry(int firstCallId)` for deterministic construction and a production singleton initialized at `1_000_000_000`.
- Produces: `start(int conversationId, String groupName, int initiatorId, Collection<Integer> eligibleMemberIds) -> StartResult`.
- Produces: `join(int callId, int userId)`, `reject(int callId, int userId)`, `leave(int callId, int userId)`, and `removeMember(int conversationId, int userId) -> SessionChange`.
- Produces: `disconnect(int userId) -> List<SessionChange>`, `audioRecipients(int callId, int senderId) -> Set<Integer>`, and `find(int callId) -> Optional<GroupCallSession>`.
- `StartResult` states whether the session was newly created. `SessionChange` contains the latest snapshot, users to notify, and `ended`.

- [ ] **Step 1: Write failing lifecycle tests**

Cover one session per conversation, deterministic positive IDs, initiator auto-join, a call with no other eligible online user, invited-member join/reject, inability to join after rejection, independent leave, caller leave without ending while another participant remains, end on last participant, kick from invited/active sets, and audio recipients excluding sender.

- [ ] **Step 2: Write failing concurrency tests**

Run two simultaneous starts for conversation `42` and assert one call ID. Concurrently request recipients while another thread removes or disconnects a participant; assert no exception and no removed user in the final recipient set.

- [ ] **Step 3: Run registry tests and verify RED**

Run: `& $MAVEN -Dtest=GroupCallRegistryTest test`

Expected: test compilation fails because `GroupCallRegistry` does not exist.

- [ ] **Step 4: Implement the minimal synchronized registry**

Store IDs and immutable snapshots, never `ClientHandler` instances. Release registry locks before callers perform network sends. Reject users who were not in the original eligible-member set.

- [ ] **Step 5: Run registry tests and verify GREEN**

Run: `& $MAVEN -Dtest=GroupCallRegistryTest test`

Expected: lifecycle and concurrency tests pass with zero failures.

- [ ] **Step 6: Record checkpoint**

Record the registry API and passing lifecycle/concurrency test count.

---

### Task 4: Route Group Membership and Calls on the Server

**Files:**
- Modify: `src/main/java/com/dituvippro/server/ClientHandler.java`
- Modify: `src/main/java/com/dituvippro/server/OnlineUserManager.java`
- Create: `src/main/java/com/dituvippro/server/GroupCallPacketRouter.java`
- Test: `src/test/java/com/dituvippro/server/GroupCallPacketRouterTest.java`

**Interfaces:**
- Consumes: Task 1 packet/model contracts, Task 2 `ChatService` methods, and Task 3 registry.
- Produces: `OnlineUserManager.getOnlineUserIds() -> Set<Integer>` as an immutable snapshot.
- Produces: `GroupCallPacketRouter` helpers that build recipient-to-packet maps for incoming invites, state changes, ended events, kicked-member events, and audio fan-out.
- Produces: `ClientHandler` cases and handlers for every new packet type.

- [ ] **Step 1: Write failing router tests**

Using real `Packet` objects and literal user sets, assert: invite excludes caller/offline users; state goes to active participants; ended goes to active/invited users; kick event goes to remaining members plus the target; audio goes only to active recipients and carries the authenticated sender ID.

- [ ] **Step 2: Run router tests and verify RED**

Run: `& $MAVEN -Dtest=GroupCallPacketRouterTest test`

Expected: test compilation fails because the router and online-user snapshot do not exist.

- [ ] **Step 3: Implement routing helpers and online-user snapshots**

Keep helpers free of sockets so tests exercise real packet payloads without mocks.

- [ ] **Step 4: Implement `GET_GROUP_MEMBERS` and `REMOVE_GROUP_MEMBER` handlers**

On successful kick, remove the target from the registry before broadcasting `GROUP_MEMBER_REMOVED`. Broadcast a new call state or ended event as returned by the registry. A stale kicked client must fail existing `ChatService.isMember` checks for messages/history.

- [ ] **Step 5: Implement group-call signal and audio handlers**

Validate group membership on start/join/reject/leave. On inbound audio, call `isValidClientFrame(8_192)`, obtain recipients from the registry, overwrite `senderId` with `authenticatedUserId`, and fan out without echoing to the sender.

- [ ] **Step 6: Integrate disconnect cleanup**

Before unregistering the authenticated user, call `GroupCallRegistry.disconnect(userId)` and send each resulting state/ended event. Make `cleanup()` idempotent so duplicate close paths do not broadcast twice.

- [ ] **Step 7: Run server and protocol tests**

Run: `& $MAVEN -Dtest=GroupCallPacketRouterTest,GroupCallRegistryTest,GroupCallProtocolTest,GroupMemberProtocolTest test`

Expected: all routing, registry, and packet tests pass.

- [ ] **Step 8: Record checkpoint**

Record the server dispatch cases, cleanup behavior, and passing server test count.

---

### Task 5: Mix and Play Multiple Audio Streams

**Files:**
- Create: `src/main/java/com/dituvippro/audio/GroupPcmMixer.java`
- Create: `src/main/java/com/dituvippro/audio/GroupAudioCallEngine.java`
- Test: `src/test/java/com/dituvippro/audio/GroupPcmMixerTest.java`

**Interfaces:**
- Consumes: `AudioFormats.callFormat()` and 3,200-byte capture frames.
- Produces: `GroupPcmMixer(int maxFramesPerSpeaker)`, `offer(int senderId, byte[] frame)`, `takeMixedFrame(int maxFrameBytes)`, and `clear()`.
- Produces: `GroupAudioCallEngine.start(Consumer<byte[]> outboundFrame)`, `play(int senderId, byte[] bytes)`, mute/speaker accessors, and idempotent `close()`.

- [ ] **Step 1: Write failing PCM tests**

Use hand-encoded little-endian samples. Assert `1000 + 2000 = 3000`, `30000 + 10000 = 32767`, `-30000 + -10000 = -32768`, one silent/missing stream leaves the other unchanged, odd trailing bytes are ignored safely, and a full per-speaker queue drops the oldest frame.

- [ ] **Step 2: Run mixer tests and verify RED**

Run: `& $MAVEN -Dtest=GroupPcmMixerTest test`

Expected: test compilation fails because `GroupPcmMixer` does not exist.

- [ ] **Step 3: Implement the bounded, blocking mixer**

Copy offered frames, keep bounded per-sender queues, consume at most one frame per sender per mix, sum signed 16-bit little-endian samples in `int`, then saturate to the signed-short range.

- [ ] **Step 4: Run mixer tests and verify GREEN**

Run: `& $MAVEN -Dtest=GroupPcmMixerTest test`

Expected: all arithmetic and queue tests pass.

- [ ] **Step 5: Implement the group audio engine**

Follow `AudioCallEngine` lifecycle and daemon-thread patterns. Capture publishes one frame; playback obtains mixed frames. Muting suppresses outbound frames, speaker mute clears mixer queues, and close stops/clears both lines and threads.

- [ ] **Step 6: Run all audio tests**

Run: `& $MAVEN -Dtest=AudioFormatsTest,GroupPcmMixerTest test`

Expected: existing audio format tests and new mixer tests pass.

- [ ] **Step 7: Record checkpoint**

Record mixer/engine files, test vectors, and passing audio test count.

---

### Task 6: Add Group Member Management UI

**Files:**
- Modify: `src/main/resources/fxml/chat.fxml`
- Modify: `src/main/java/com/dituvippro/controller/ChatController.java`
- Create: `src/main/java/com/dituvippro/controller/GroupMemberActions.java`
- Test: `src/test/java/com/dituvippro/controller/GroupMemberActionsTest.java`

**Interfaces:**
- Consumes: Task 1 member DTO/events and Task 2 server APIs.
- Produces: `GroupMemberActions.canKick(int currentUserId, List<GroupMember> members, int targetUserId) -> boolean`.
- Produces: `ChatController.onShowGroupMembers()` FXML handler and a modal list with owner labels and conditional kick buttons.
- Produces: a `GROUP_MEMBER_REMOVED` subscription closed by `dispose()`.

- [ ] **Step 1: Write failing action-visibility tests**

Assert only an `OWNER` may kick a distinct `MEMBER`; no user may kick the owner, themselves, or a missing member.

- [ ] **Step 2: Run tests and verify RED**

Run: `& $MAVEN -Dtest=GroupMemberActionsTest test`

Expected: test compilation fails because `GroupMemberActions` does not exist.

- [ ] **Step 3: Implement the action policy and verify GREEN**

Run: `& $MAVEN -Dtest=GroupMemberActionsTest test`

Expected: all visibility rules pass.

- [ ] **Step 4: Add the member-list UI and kick request**

Show the “Thành viên” button only for group conversations. Load `GET_GROUP_MEMBERS`; display avatar/name/username/role. For an allowed target, confirm then send `REMOVE_GROUP_MEMBER`. Do not rely on hidden buttons for security.

- [ ] **Step 5: Handle `GROUP_MEMBER_REMOVED` in chat**

Remaining members refresh conversations and the open header. If the removed ID equals the signed-in user, clear `currentConversation`, show the empty state, reload the sidebar list, and show “Bạn đã bị xóa khỏi nhóm”.

- [ ] **Step 6: Compile and run controller tests**

Run: `& $MAVEN -Dtest=GroupMemberActionsTest,ChatTargetResolverTest,MainControllerResourceLoadingTest test`

Expected: all controller tests pass and FXML compilation succeeds.

- [ ] **Step 7: Record checkpoint**

Record UI files, event subscription cleanup, and controller test results.

---

### Task 7: Add Group Call JavaFX Flow

**Files:**
- Create: `src/main/resources/fxml/group-call.fxml`
- Create: `src/main/java/com/dituvippro/controller/GroupCallController.java`
- Create: `src/main/java/com/dituvippro/controller/GroupCallStatus.java`
- Modify: `src/main/java/com/dituvippro/controller/ChatController.java`
- Modify: `src/main/java/com/dituvippro/controller/MainController.java`
- Test: `src/test/java/com/dituvippro/controller/GroupCallStatusTest.java`
- Modify: `src/test/java/com/dituvippro/controller/MainControllerResourceLoadingTest.java`

**Interfaces:**
- Consumes: Task 1 group-call models/packets and Task 5 `GroupAudioCallEngine`.
- Produces: `ChatController.GroupOutgoingCallHandler.open(GroupCallSession session)` and the group branch of `onInitiateCall()`.
- Produces: `GroupCallController.initOutgoing(GroupCallSession, Runnable)` and `initIncoming(GroupCallSession, Runnable)`.
- Produces: `GroupCallStatus.statusText(boolean connected, int seconds)` and `participantText(int participantCount)` for deterministic status labels.
- Produces: `MainController.showOutgoingGroupCall`, `showIncomingGroupCall`, and one shared busy check covering direct/group calls.

- [ ] **Step 1: Write failing status and resource tests**

Assert `statusText(false, 0)` is “Đang chờ thành viên tham gia”, `statusText(true, 65)` is “Đang đàm thoại • 01:05”, `participantText(2)` is “2 người tham gia”, and `participantText(3)` is “3 người tham gia”. Extend the source-resource fallback test to resolve and load `/fxml/group-call.fxml`.

- [ ] **Step 2: Run tests and verify RED**

Run: `& $MAVEN -Dtest=GroupCallStatusTest,MainControllerResourceLoadingTest test`

Expected: status test compilation fails and/or the new FXML resource cannot load.

- [ ] **Step 3: Implement status helper and `group-call.fxml`**

The FXML must expose group name, status/time, participant count, incoming accept/reject actions, and active mic/speaker/leave actions. Use `SceneManager.findResource` through `MainController.createFxmlLoader`.

- [ ] **Step 4: Implement `GroupCallController`**

Outgoing starts audio immediately. Incoming starts only after successful `GROUP_CALL_JOIN`. Subscribe to state, ended, audio, and member-removed events; filter by call/conversation ID. On kicked-self, ended, device failure, or leave, close audio and every subscription exactly once.

- [ ] **Step 5: Wire ChatController and MainController**

Show the call button for direct and group conversations. Direct calls retain current packets/callbacks. Group starts send `GROUP_CALL_START`. Incoming group invitations use the same overlay. When any call is active, reject another invitation and show the busy message.

- [ ] **Step 6: Run controller/resource tests**

Run: `& $MAVEN -Dtest=GroupCallStatusTest,MainControllerResourceLoadingTest,GroupMemberActionsTest,ChatTargetResolverTest test`

Expected: all tests pass and the new FXML loads without missing handlers or fields.

- [ ] **Step 7: Record checkpoint**

Record group-call UI files, busy-state behavior, subscription cleanup, and test results.

---

### Task 8: Full Verification and LAN Smoke Test

**Files:**
- Modify only files required to correct failures found by verification.
- Record: `docs/superpowers/plans/2026-09-28-group-voice-calls-and-member-kick-verification.md`

**Interfaces:**
- Consumes: all tasks.
- Produces: a verification record with commands, test counts, build artifact, MySQL migration status, and manual LAN outcomes.

- [ ] **Step 1: Run the complete automated suite**

Run: `& $MAVEN test`

Expected: zero failures and zero errors. Report every failure by name before changing code.

- [ ] **Step 2: Build the application artifact**

Run: `& $MAVEN package`

Expected: `target/LTM-MXH-DiTuVippro-1.0.0.jar` is created and Maven exits `0`.

- [ ] **Step 3: Verify database upgrade**

Start the server twice against the user's configured MySQL. Confirm legacy groups retain all data, have exactly one owner, and no second-run migration error occurs.

- [ ] **Step 4: Run a three-client LAN smoke test**

Create/select one group with an owner and two members. Start a group call, accept from both members, confirm two-way audio and participant count `3`, mute/unmute, then have one member leave while the remaining two continue.

- [ ] **Step 5: Verify kick during a live call**

The owner kicks one active member. Confirm that client immediately loses the group/chat/call, cannot send a stale message or frame, participant count drops, and remaining users continue hearing each other.

- [ ] **Step 6: Verify permission and regression paths**

Confirm a normal member cannot kick via UI or a crafted packet, the owner cannot kick themselves, direct voice calls still work, and closing/reconnecting a client removes it from active group-call state.

- [ ] **Step 7: Write the verification record**

Include exact commands, automated counts, artifact timestamp/size, tested accounts, and any environment-limited check labeled explicitly as not run.

