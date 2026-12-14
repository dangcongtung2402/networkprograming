package com.dituvippro.model;

import java.util.List;

public record LiveRoom(int id,int host,String name,String title,String avatar,int viewers,int hearts,String invitedBy,boolean canInviteGuests) {
    public record Comment(long sequence,int author,String name,String avatar,String text) {}
    public record Update(int id,long sequence,int viewers,int hearts,Comment comment,String likedBy) {}
    public record Snapshot(Update state,List<Comment> comments) {}
    public String link(){return "dtpro://live/"+id;}
    public static int linkId(String text){
        if(text==null || !text.matches("dtpro://live/[1-9][0-9]{0,8}"))return 0;
        return Integer.parseInt(text.substring("dtpro://live/".length()));
    }
}
