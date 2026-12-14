package com.dituvippro.service;

import com.dituvippro.model.GroupCallSession;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class GroupCallRegistry {
    private static final GroupCallRegistry INSTANCE = new GroupCallRegistry(1_000_000_000);

    private final Map<Integer, SessionState> sessionsByCallId = new LinkedHashMap<>();
    private final Map<Integer, Integer> callIdByConversation = new LinkedHashMap<>();
    private int nextCallId;

    public GroupCallRegistry(int firstCallId) {
        if (firstCallId <= 0) throw new IllegalArgumentException("Mã cuộc gọi phải là số dương.");
        this.nextCallId = firstCallId;
    }

    public static GroupCallRegistry getInstance() {
        return INSTANCE;
    }

    public synchronized StartResult start(int conversationId, String groupName, int initiatorId,
                                          Collection<Integer> eligibleMemberIds) {
        return start(conversationId,groupName,initiatorId,eligibleMemberIds,false);
    }
    public synchronized StartResult start(int conversationId,String groupName,int initiatorId,
                                          Collection<Integer> eligibleMemberIds,boolean video){
        if (conversationId <= 0 || initiatorId <= 0) {
            throw new IllegalArgumentException("Thông tin cuộc gọi nhóm không hợp lệ.");
        }
        if (eligibleMemberIds == null || !eligibleMemberIds.contains(initiatorId)) {
            throw new IllegalArgumentException("Bạn không còn là thành viên của nhóm này.");
        }
        Integer existingCallId = callIdByConversation.get(conversationId);
        if (existingCallId != null) {
            SessionState existing = sessionsByCallId.get(existingCallId);
            if (!existing.participantIds.contains(initiatorId)) {
                if (!existing.invitedUserIds.remove(initiatorId)) {
                    throw new IllegalArgumentException("Bạn không có lời mời cho cuộc gọi nhóm này.");
                }
                existing.participantIds.add(initiatorId);
            }
            return new StartResult(snapshot(existing), false, immutable(existing.invitedUserIds));
        }

        int callId = nextCallId++;
        SessionState state = new SessionState(callId, conversationId, groupName, initiatorId);
        state.video=video;
        state.participantIds.add(initiatorId);
        if (eligibleMemberIds != null) {
            for (Integer userId : eligibleMemberIds) {
                if (userId != null && userId > 0 && userId != initiatorId) {
                    state.invitedUserIds.add(userId);
                }
            }
        }
        sessionsByCallId.put(callId, state);
        callIdByConversation.put(conversationId, callId);
        return new StartResult(snapshot(state), true, immutable(state.invitedUserIds));
    }

    public synchronized SessionChange join(int callId, int userId) {
        SessionState state = requireSession(callId);
        if (!state.invitedUserIds.remove(userId)) {
            throw new IllegalArgumentException("Bạn không còn trong danh sách được mời.");
        }
        state.participantIds.add(userId);
        return changed(state, false, allUsers(state));
    }

    public synchronized SessionChange reject(int callId, int userId) {
        SessionState state = requireSession(callId);
        if (!state.invitedUserIds.remove(userId)) {
            throw new IllegalArgumentException("Lời mời cuộc gọi không còn hiệu lực.");
        }
        if(state.invitedUserIds.isEmpty() && state.participantIds.size()<2)return endConversation(state.conversationId);
        return changed(state, false, allUsers(state));
    }

    public synchronized SessionChange end(int id,int member){
        var state=requireSession(id);
        if(!state.participantIds.contains(member))throw new IllegalArgumentException("Bạn không tham gia cuộc gọi.");
        return endConversation(state.conversationId);
    }
    public synchronized SessionChange endConversation(int conversation){
        Integer id=callIdByConversation.remove(conversation);
        if(id==null)return null;
        var state=sessionsByCallId.remove(id);
        return new SessionChange(snapshot(state),immutable(allUsers(state)),true);
    }

    public synchronized SessionChange leave(int callId, int userId) {
        SessionState state = requireSession(callId);
        Set<Integer> notify = allUsers(state);
        if (!state.participantIds.remove(userId)) {
            throw new IllegalArgumentException("Bạn không tham gia cuộc gọi này.");
        }
        return finishOrChange(state, notify);
    }

    public synchronized SessionChange removeMember(int conversationId, int userId) {
        Integer callId = callIdByConversation.get(conversationId);
        if (callId == null) return null;
        SessionState state = sessionsByCallId.get(callId);
        Set<Integer> notify = allUsers(state);
        boolean changed = state.participantIds.remove(userId) | state.invitedUserIds.remove(userId);
        if (!changed) return null;
        notify.add(userId);
        return finishOrChange(state, notify);
    }

    public synchronized List<SessionChange> disconnect(int userId) {
        List<SessionChange> changes = new ArrayList<>();
        for (SessionState state : new ArrayList<>(sessionsByCallId.values())) {
            boolean involved = state.participantIds.contains(userId) || state.invitedUserIds.contains(userId);
            if (!involved) continue;
            Set<Integer> notify = allUsers(state);
            state.participantIds.remove(userId);
            state.invitedUserIds.remove(userId);
            changes.add(finishOrChange(state, notify));
        }
        return changes;
    }

    public synchronized Set<Integer> audioRecipients(int callId, int senderId) {
        SessionState state = sessionsByCallId.get(callId);
        if (state == null || !state.participantIds.contains(senderId)) return Set.of();
        LinkedHashSet<Integer> recipients = new LinkedHashSet<>(state.participantIds);
        recipients.remove(senderId);
        return immutable(recipients);
    }

    public synchronized Optional<GroupCallSession> find(int callId) {
        SessionState state = sessionsByCallId.get(callId);
        return state == null ? Optional.empty() : Optional.of(snapshot(state));
    }

    private SessionChange finishOrChange(SessionState state, Set<Integer> notify) {
        GroupCallSession session = snapshot(state);
        boolean ended = state.participantIds.isEmpty();
        if (ended) {
            sessionsByCallId.remove(state.callId);
            callIdByConversation.remove(state.conversationId);
        }
        return new SessionChange(session, immutable(notify), ended);
    }

    private SessionChange changed(SessionState state, boolean ended, Set<Integer> notify) {
        return new SessionChange(snapshot(state), immutable(notify), ended);
    }

    private SessionState requireSession(int callId) {
        SessionState state = sessionsByCallId.get(callId);
        if (state == null) throw new IllegalArgumentException("Cuộc gọi nhóm đã kết thúc.");
        return state;
    }

    private GroupCallSession snapshot(SessionState state) {
        var session=new GroupCallSession(state.callId, state.conversationId, state.groupName,
                state.initiatorId, new ArrayList<>(state.participantIds));
        session.video=state.video;
        return session;
    }

    private Set<Integer> allUsers(SessionState state) {
        LinkedHashSet<Integer> users = new LinkedHashSet<>(state.participantIds);
        users.addAll(state.invitedUserIds);
        return users;
    }

    private Set<Integer> immutable(Collection<Integer> users) {
        return Collections.unmodifiableSet(new LinkedHashSet<>(users));
    }

    public record StartResult(GroupCallSession session, boolean created, Set<Integer> invitedUserIds) {}

    public record SessionChange(GroupCallSession session, Set<Integer> notifyUserIds, boolean ended) {}

    private static final class SessionState {
        private final int callId;
        private final int conversationId;
        private final String groupName;
        private final int initiatorId;
        private boolean video;
        private final LinkedHashSet<Integer> participantIds = new LinkedHashSet<>();
        private final LinkedHashSet<Integer> invitedUserIds = new LinkedHashSet<>();

        private SessionState(int callId, int conversationId, String groupName, int initiatorId) {
            this.callId = callId;
            this.conversationId = conversationId;
            this.groupName = groupName == null || groupName.isBlank() ? "Nhóm chat" : groupName;
            this.initiatorId = initiatorId;
        }
    }
}
