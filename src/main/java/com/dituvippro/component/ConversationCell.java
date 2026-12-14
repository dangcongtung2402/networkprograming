package com.dituvippro.component;

import com.dituvippro.model.Conversation;
import com.dituvippro.util.TimeUtils;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class ConversationCell extends HBox {

    private final Conversation conversation;
    private final boolean isSelected;

    public ConversationCell(Conversation conv, boolean isSelected) {
        this.conversation = conv;
        this.isSelected = isSelected;

        this.setAlignment(Pos.CENTER_LEFT);
        this.setPadding(new Insets(10, 14, 10, 14));
        this.setSpacing(8);
        getStyleClass().add(isSelected?"conversation-selected":"conversation");

        AvatarView avatar = new AvatarView(20);
        avatar.setUser(conv.isGroup()?-conv.getId():conv.getOtherUserId(), conv.getDisplayName(), conv.getDisplayAvatar(), conv.isOtherOnline());

        VBox centerBox = new VBox(2);
        centerBox.setMinWidth(0);HBox.setHgrow(centerBox,Priority.ALWAYS);
        Label nameLabel = new Label(conv.getDisplayName());
        nameLabel.getStyleClass().add("strong");

        String preview = conv.getLastMessage() != null ? conv.getLastMessage() : "Bắt đầu cuộc trò chuyện...";
        if (com.dituvippro.model.LiveRoom.linkId(preview)>0)preview="Lời mời xem trực tiếp";
        else if ("IMAGE".equalsIgnoreCase(conv.getLastMessageType())) preview = "Đã gửi một ảnh";
        else if ("FILE".equalsIgnoreCase(conv.getLastMessageType())) preview = "Đã gửi một tệp đính kèm";
        else if ("VOICE".equalsIgnoreCase(conv.getLastMessageType())) preview = "Tin nhắn thoại";

        Label msgPreview = new Label(preview);
        msgPreview.getStyleClass().add(conv.getUnreadCount()>0?"strong":"meta");
        msgPreview.setMaxWidth(144);
        centerBox.setPrefWidth(136);

        centerBox.getChildren().addAll(nameLabel, msgPreview);

        Region spacer = new Region();
        spacer.setMaxWidth(0);

        VBox rightBox = new VBox(4);
        rightBox.setMinWidth(48);
        rightBox.setAlignment(Pos.TOP_RIGHT);

        String timeStr = conv.getLastMessageTime() != null ? TimeUtils.formatTimeOnly(conv.getLastMessageTime()) : "";
        Label timeLabel = new Label(timeStr);
        timeLabel.getStyleClass().add("meta");
        rightBox.getChildren().add(timeLabel);

        if (conv.getUnreadCount() > 0) {
            Label unreadBadge = new Label(String.valueOf(conv.getUnreadCount()));
            unreadBadge.getStyleClass().add("badge");
            rightBox.getChildren().add(unreadBadge);
        }

        this.getChildren().addAll(avatar, centerBox, rightBox);
    }

    public Conversation getConversation() {
        return conversation;
    }
}
