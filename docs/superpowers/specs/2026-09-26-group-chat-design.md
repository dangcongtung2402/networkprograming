# Group Chat Design

## Scope

Allow a user to create a named group from friends and use the existing chat screen for group text, image, file, and voice messages.

## Decisions

- `CREATE_GROUP_CONVERSATION` accepts a trimmed name and selected friend ids. The creator is added automatically.
- A group requires a name of 2–60 characters and at least one selected friend. Duplicate/self ids are removed. Every selected member must currently be a friend of the creator.
- Conversation listing becomes type-aware. Direct rows expose the other user; group rows expose name and member count without multiplying one group into several list rows.
- Message reads and sends require conversation membership. Group messages are pushed to every online member except the sender.
- The chat header and list cell use the group name and member count. The one-to-one call button is hidden for groups.
- The chat toolbar adds `Tạo nhóm`; its dialog loads current friends, supports selecting members, validates locally, and opens the new group after creation.
- Group membership management, group avatars, group calls, roles, and leaving groups are outside this version.

## Verification

- Unit tests pin group request normalization and display semantics.
- Service/DAO behavior is covered through pure validation tests plus compile/package verification; end-to-end confirmation uses three logged-in LAN clients.
