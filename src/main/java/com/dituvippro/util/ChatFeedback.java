package com.dituvippro.util;

import com.dituvippro.model.Message;

public final class ChatFeedback {
    private ChatFeedback(){}
    public static boolean emojiOnly(String text){
        if(text==null || text.isBlank())return false;
        return text.codePoints().anyMatch(c->c>=0x1F000 && c<=0x1FAFF || c>=0x2600 && c<=0x27BF)
                && text.codePoints().allMatch(c->Character.isWhitespace(c) || c==0xfe0f || c==0x200d
                || c>=0x1F000 && c<=0x1FAFF || c>=0x2600 && c<=0x27BF);
    }
    public static String action(Message m){
        if(com.dituvippro.model.LiveRoom.linkId(m.getContent())>0)return "đã mời bạn xem trực tiếp";
        return switch(String.valueOf(m.getType())){
            case "IMAGE" -> "đã gửi ảnh";
            case "FILE" -> "đã gửi tệp "+shorten(m.getFileName());
            case "VOICE" -> "đã gửi tin nhắn thoại";
            default -> emojiOnly(m.getContent()) ? "đã gửi biểu tượng "+shorten(m.getContent()) : "";
        };
    }
    public static String shorten(String text){
        if(text==null)return "";
        String s=text.replaceAll("\\s+"," ").strip();
        return s.codePointCount(0,s.length())<=56?s:s.substring(0,s.offsetByCodePoints(0,55))+"…";
    }
    public static String groupAction(String mode){
        return switch(mode){
            case "avatar" -> "đã đổi ảnh nhóm";
            case "rename" -> "đã đổi tên nhóm";
            case "admin" -> "đã bổ nhiệm quản trị viên";
            case "member" -> "đã gỡ quyền quản trị";
            case "owner" -> "đã chuyển quyền trưởng nhóm";
            case "leave" -> "đã rời nhóm";
            case "delete" -> "đã xóa nhóm";
            default -> "đã cập nhật nhóm";
        };
    }
}
