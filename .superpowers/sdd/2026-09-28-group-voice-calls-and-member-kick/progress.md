# SDD ledger — plan: docs/superpowers/plans/2026-09-28-group-voice-calls-and-member-kick.md

Setup: Ruling: workspace has no .git directory, so an isolated worktree and task commits are impossible — execute in the user-authorized E:\LTMDITU workspace and preserve progress/test evidence here — cost if wrong: changes are not isolated by Git and must be reverted manually.

Pre-flight Task 1 -> Task 2: `GroupMember` contract matches membership service consumption; no conflict.
Pre-flight Task 1 -> Task 3: `GroupCallSession` contract matches immutable registry snapshots; no conflict.
Pre-flight Tasks 1/2/3 -> Task 4: packet, membership, and registry interfaces align; no conflict.
Pre-flight Tasks 1/2 -> Task 6: member DTO/events and service request types align; no conflict.
Pre-flight Tasks 1/5 -> Task 7: group-call packets and audio-engine interfaces align; no conflict.
Pre-flight Tasks 1-7 -> Task 8: verification consumes all prior outputs; no conflict.

Baseline: `mvn test` -> 36 tests, 0 failures, 0 errors.
Task 1: Ruling: `task-start`/`task-done` scripts require Git but this workspace has no repository metadata — execute the same RED/GREEN gates manually and ledger results — cost if wrong: no automatic commit-range review package.
Task 1: complete (tests: GroupCallProtocolTest, GroupMemberProtocolTest -> 5 passed, 0 failed).
Task 2: complete (tests: GroupConversationValidatorTest, GroupMemberAdditionValidatorTest, GroupMemberRemovalPolicyTest -> 11 passed, 0 failed; live MySQL migration verification deferred to Task 8).
Task 3: complete (tests: GroupCallRegistryTest -> 7 passed, 0 failed, including concurrency coverage).
Task 3: Ruling: an invited member pressing the group-call button must join the existing session instead of opening an unauthorized sender — added RED/GREEN regression coverage; cost if wrong: a late participant could see a call UI but send no audio.
Task 3: updated complete (tests: GroupCallRegistryTest -> 8 passed, 0 failed).
Task 4: complete (tests: GroupCallPacketRouterTest, GroupCallRegistryTest, GroupCallProtocolTest, GroupMemberProtocolTest -> 17 passed, 0 failed).
Task 5: complete (tests: AudioFormatsTest, GroupPcmMixerTest -> 7 passed, 0 failed).
Task 6: complete (tests: GroupMemberActionsTest, ChatTargetResolverTest, MainControllerResourceLoadingTest -> 7 passed, 0 failed).
Task 7: complete (group-call overlay, shared direct/group busy guard, audio lifecycle and FXML contract; targeted controller tests -> 9 passed, 0 failed).
Review: Important race found between group-call start and owner kick. Added authoritative eligible-member check in `GroupCallRegistry.start`, a second membership check/rollback in `ClientHandler`, and a RED/GREEN regression test. Registry tests -> 9 passed, 0 failed.
Task 8: automated verification complete (`mvn package` -> 69 tests passed, 0 failures/errors/skips; shaded JAR built).
Task 8: live MySQL migration verified twice on `localhost:3306/dituvippro`: `conversation_members.role` exists and groups with owner count other than one = 0 after both starts.
Task 8: three-client LAN audio/kick smoke test not run because this execution environment has one interactive client session; explicitly left as environment-limited manual verification.
