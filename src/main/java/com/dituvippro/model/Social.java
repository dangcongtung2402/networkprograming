package com.dituvippro.model;

public final class Social {
    private Social(){}
    public record Query(String mode,int id,String text,int before) {
        public Query(String mode,int id){ this(mode,id,"",0); }
    }
    public record Person(int id,String name,String username,String avatar,String bio,int posts,int followers,int following,boolean followed,boolean locked,boolean pending) {
        public User user() {
            User u=new User();
            u.setId(id);u.setFullName(name);u.setUsername(username);u.setAvatarPath(avatar);u.setBio(bio);
            return u;
        }
    }
    public record Photo(String name,String data){}
    public record Draft(String content,String audience,java.util.List<Photo> photos){}
    public record Story(int id,int author,String username,String name,String avatar,String caption,boolean seen,boolean video,boolean textOnly){}
}
