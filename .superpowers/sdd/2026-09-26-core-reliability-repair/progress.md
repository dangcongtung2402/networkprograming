# SDD ledger — plan: docs/superpowers/plans/2026-09-26-core-reliability-repair.md

Setup: no Git repository is present, so worktree creation, task commits, and Git-based review packaging are unavailable; work proceeds in place with Maven verification.
Pre-flight: Task 1 produces ChatTargetResolver, NotificationDisplayPolicy, and DisposableController consumed by Tasks 2 and 4; signatures agree.
Pre-flight: Task 2 produces disposable subscriptions consumed by Task 2 view controllers; signatures agree.
Pre-flight: Task 3 produces GET_POST_IMAGE consumed by PostCard; request and response shapes agree.
Pre-flight: Task 4 produces GET_UNREAD_COUNTS consumed by MainController; response keys agree.
Task 1: complete (tests: ChatTargetResolverTest, NotificationDisplayPolicyTest — 4/4 pass).
Task 2: complete (tests: ClientEventDispatcherTest, ChatTargetResolverTest — 3/3 pass; Maven compile succeeded).
Task 3: complete (tests: PostImageResponseTest — 2/2 pass; authenticated TCP image path compiled).
Task 4: complete (tests: UnreadCountsResponseTest, NotificationDisplayPolicyTest, ToastQueuePolicyTest — 6/6 pass).
Task 5: complete (tests: full Maven suite — 13/13 pass before final review).
Final: fixed MESSAGE_SEEN payload mismatch and prevented seen-event feedback loops; RealtimePacketsTest was RED before implementation.
Final review: self-review because subagent delegation was not requested and this directory has no Git review range.
Final verification: `mvn clean package` succeeded; 14 tests passed with 0 failures and 0 errors; shaded JAR produced.
