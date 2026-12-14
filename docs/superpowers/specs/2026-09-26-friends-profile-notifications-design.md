# Friends, Profile, and Notification State Design

## Scope

Merge discovery into Friends, make avatar changes visible, synchronize friendship state after acceptance, and prevent noisy or duplicated notification behavior.

## Decisions

- Remove the Explore sidebar entry. Friends gains a fourth `Tìm bạn` tab that embeds the existing live user search and actions.
- Friends listens for `FRIEND_REQUEST_RECEIVED` and `FRIEND_ACCEPTED` and reloads only the active tab. Sent requests are loaded from a real server endpoint instead of a placeholder.
- Accepting from either a friend card or notification immediately replaces the action state with `Bạn bè`. Old friend-request notifications remain as history but no longer show an actionable Accept button.
- Notification loading no longer marks every row read automatically. Rows are read when clicked; the explicit `Đánh dấu đã đọc tất cả` action remains.
- Notification queries collapse repeated rows with the same user, sender, type, and reference to the newest entry, and creation refreshes an existing equivalent notification rather than adding spam.
- Avatar upload uses `avatarName` and `avatarData`. The server validates and stores the image under `server-data/avatars`, saves the resulting path, and exposes bytes through an authenticated avatar endpoint.
- `AvatarView` keeps the initial fallback, loads real images asynchronously by user id/path, and caches them. Profile updates refresh both the profile card and the persistent sidebar identity.

## Validation and limits

- Avatar files accept PNG/JPEG only and are limited to 5 MB.
- A failed upload does not overwrite the previous avatar path.
- Friendship requests use correctly parenthesized SQL so accepted or rejected history cannot be mistaken for pending state.

## Verification

- Unit tests pin avatar validation, notification collapse keys, and pending-friend state logic.
- FXML loading, Maven tests, and packaging must pass; manual verification uses two clients for realtime state transitions.
