package com.dituvippro.service;

import com.dituvippro.database.MessageDAO;
import com.dituvippro.database.UserDAO;
import com.dituvippro.database.FriendDAO;
import com.dituvippro.model.Conversation;
import com.dituvippro.model.GroupMember;
import com.dituvippro.model.Message;
import com.dituvippro.model.User;

import java.util.List;

public class ChatService {
    private final MessageDAO messageDAO;
    private final UserDAO userDAO;
    private final FriendDAO friendDAO;

    public ChatService() {
        this.messageDAO = new MessageDAO();
        this.userDAO = new UserDAO();
        this.friendDAO = new FriendDAO();
    }

    public List<Conversation> getConversations(int userId) {
        return messageDAO.getConversationsForUser(userId);
    }

    public int getOrCreateDirectConversation(int user1Id, int user2Id) {
        return messageDAO.getOrCreateDirectConversation(user1Id, user2Id);
    }

    public List<Message> getMessages(int conversationId, int limit) {
        return messageDAO.getMessages(conversationId, limit);
    }

    public List<Message> getMessages(int conversationId, int userId, int limit) {
        if (!messageDAO.isMember(conversationId, userId)) {
            throw new IllegalArgumentException("Bạn không phải thành viên của cuộc trò chuyện này.");
        }
        return messageDAO.getMessages(conversationId, limit);
    }

    public Conversation createGroupConversation(int creatorId, String name, List<Integer> rawMemberIds) {
        // Simple validation logic
        if (name == null || name.trim().length() < 2) throw new IllegalArgumentException("Tên nhóm quá ngắn.");
        
        for (Integer memberId : rawMemberIds) {
            if (!friendDAO.areFriends(creatorId, memberId)) {
                throw new IllegalArgumentException("Chỉ có thể thêm bạn bè vào nhóm.");
            }
        }
        int conversationId = messageDAO.createGroupConversation(creatorId, name, rawMemberIds);
        if (conversationId <= 0) throw new IllegalStateException("Không thể tạo nhóm chat.");
        return messageDAO.getConversationsForUser(creatorId).stream()
                .filter(conversation -> conversation.getId() == conversationId)
                .findFirst().orElseThrow(() -> new IllegalStateException("Không thể tải nhóm vừa tạo."));
    }

    public boolean addGroupMember(int conversationId, int userId, int actorId) {
        if (conversationId <= 0 || userId <= 0 || actorId <= 0) {
            throw new IllegalArgumentException("Thông tin nhóm hoặc thành viên không hợp lệ.");
        }
        if(com.dituvippro.database.ChatExtras.blocked(actorId,userId))throw new IllegalArgumentException("Không thể thêm liên hệ đã chặn.");
        GroupMemberAdditionValidator.validate(
                messageDAO.isGroupConversation(conversationId),
                messageDAO.isMember(conversationId, actorId),
                messageDAO.isMember(conversationId, userId),
                friendDAO.areFriends(actorId, userId));
        return messageDAO.addGroupMember(conversationId, userId);
    }

    public List<GroupMember> getGroupMembers(int conversationId, int actorId) {
        if (!messageDAO.isGroupConversation(conversationId)) {
            throw new IllegalArgumentException("Cuộc trò chuyện không phải nhóm.");
        }
        if (!messageDAO.isMember(conversationId, actorId)) {
            throw new IllegalArgumentException("Bạn không phải thành viên của nhóm này.");
        }
        return messageDAO.getGroupMembers(conversationId);
    }

    public boolean removeGroupMember(int conversationId, int actorId, int targetId) {
        GroupMemberRemovalPolicy.validate(
                messageDAO.isGroupConversation(conversationId),
                messageDAO.getGroupRole(conversationId, actorId),
                messageDAO.isMember(conversationId, targetId),
                actorId, targetId);
        if (!messageDAO.removeGroupMemberAsOwner(conversationId, actorId, targetId)) {
            throw new IllegalStateException("Không thể xóa thành viên khỏi nhóm.");
        }
        return true;
    }

    public Message sendMessage(int senderId, int conversationId, int receiverId, String type, String content, Integer fileId, String fileName, Long fileSize) throws Exception {
        if (conversationId <= 0 && receiverId > 0) {
            conversationId = messageDAO.getOrCreateDirectConversation(senderId, receiverId);
        }
        if (conversationId <= 0 || !messageDAO.isMember(conversationId, senderId)) {
            throw new IllegalArgumentException("Bạn không phải thành viên của cuộc trò chuyện này.");
        }

        Message msg = new Message();
        msg.setConversationId(conversationId);
        msg.setSenderId(senderId);
        msg.setType(type != null ? type : "TEXT");
        msg.setContent(content);
        msg.setFileId(fileId);
        msg.setStatus("SENT");

        boolean ok = messageDAO.saveMessage(msg);
        if (!ok) {
            throw new Exception("Lỗi khi lưu tin nhắn vào CSDL!");
        }

        User sender = userDAO.findById(senderId);
        if (sender != null) {
            msg.setSenderFullName(sender.getFullName());
            msg.setSenderUsername(sender.getUsername());
            msg.setSenderAvatar(sender.getAvatarPath());
        }
        msg.setFileName(fileName);
        msg.setFileSize(fileSize);

        return msg;
    }

    public void markSeen(int conversationId, int userId) {
        messageDAO.markMessagesAsSeen(conversationId, userId);
    }

    public int getOtherParticipant(int conversationId, int currentUserId) {
        return messageDAO.getOtherParticipant(conversationId, currentUserId);
    }

    public List<Integer> getParticipantIds(int conversationId) {
        return messageDAO.getParticipantIds(conversationId);
    }

    public boolean isMember(int conversationId, int userId) {
        return messageDAO.isMember(conversationId, userId);
    }
}
