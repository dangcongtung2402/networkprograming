package com.dituvippro.server;

import com.dituvippro.database.*;
import com.dituvippro.model.LiveRoom;
import com.dituvippro.model.Social.Query;
import com.dituvippro.protocol.*;
import java.util.*;
import java.util.concurrent.*;
import com.dituvippro.model.LiveRoom.*;
import static com.dituvippro.protocol.PacketType.*;

final class LiveRooms {
    private static final Map<Integer,Room> rooms=new ConcurrentHashMap<>();
    private static final class Room {
        final int id,host;
        final String name,title,avatar;
        final Set<Integer> viewers=ConcurrentHashMap.newKeySet();
        final Deque<Comment> comments=new ArrayDeque<>();
        final Map<Integer,String> invitations=new HashMap<>();
        final Map<Integer,Integer> guests=new HashMap<>();
        final boolean allowGuests;
        final Map<Integer,Long> lastHeart=new HashMap<>(),lastComment=new HashMap<>();
        volatile Set<Integer> audience;
        long sequence;
        int hearts;
        Room(int host,String name,String title,String avatar,Set<Integer> audience,boolean allowGuests){
            this.allowGuests=allowGuests;this.avatar=avatar;
            this.host=host;this.name=name;this.title=title;this.audience=audience;
            int candidate;
            do{candidate=ThreadLocalRandom.current().nextInt(100000000,1000000000);}while(rooms.containsKey(candidate));
            id=candidate;
        }
        synchronized LiveRoom info(int user){
            return new LiveRoom(id,host,name,title,avatar,viewers.size(),hearts,invitations.getOrDefault(user,""),allowGuests && !guests.containsKey(user));
        }
        void checkMember(int user){
            if(rooms.get(id)!=this || (user!=host && !viewers.contains(user)))
                throw new IllegalArgumentException("Bạn cần vào phòng trước khi tương tác.");
        }
        Update state(Comment comment,String likedBy){
            return new Update(id,sequence,viewers.size(),hearts,comment,likedBy);
        }
        void broadcast(Update update){
            OnlineUserManager.sendToUser(host,Packet.createEvent(LIVE_UPDATE,update));
            for(int viewer:viewers)OnlineUserManager.sendToUser(viewer,Packet.createEvent(LIVE_UPDATE,update));
        }
        synchronized Snapshot history(int user){
            checkMember(user);
            return new Snapshot(state(null,null),List.copyOf(comments));
        }
        void interact(int user,String author,String picture,Query q){
            Update update;
            synchronized(this){
                checkMember(user);
                boolean heart="heart".equals(q.mode());
                var rate=heart?lastHeart:lastComment;
                long now=System.currentTimeMillis();
                if(now-rate.getOrDefault(user,0L)<(heart?160:350))
                    throw new IllegalArgumentException("Bạn thao tác quá nhanh. Thử lại sau giây lát.");
                String text=Objects.toString(q.text(),"").strip();
                if(!heart && (text.isEmpty() || text.length()>300))
                    throw new IllegalArgumentException("Bình luận cần từ 1 đến 300 ký tự.");
                rate.put(user,now);
                sequence++;
                if(heart){
                    hearts++;
                    update=state(null,author);
                }else{
                    Comment comment=new Comment(sequence,user,author,picture,text);
                    comments.addLast(comment);
                    if(comments.size()>60)comments.removeFirst();
                    update=state(comment,null);
                }
            }
            broadcast(update);
        }
        void membership(int user,boolean join){
            Update update;
            synchronized(this){
                if(join){
                    if(rooms.get(id)!=this || !audience.contains(user))
                        throw new IllegalArgumentException("Chỉ bạn bè và người theo dõi người phát mới có thể xem.");
                    if(!viewers.add(user))return;
                }else if(!viewers.remove(user))return;
                sequence++;
                update=state(null,null);
            }
            broadcast(update);
        }
    }
    private static void invalidate(Collection<Integer> users){
        for(int u:users)if(OnlineUserManager.isOnline(u))
            OnlineUserManager.sendToUser(u,Packet.createEvent(LIVE_FEED,true));
    }
    private static Room requireRoom(int id){
        Room room=rooms.get(id);
        if(room==null)throw new IllegalArgumentException("Buổi phát đã kết thúc.");
        return room;
    }
    private static boolean guestAllowed(Room room,int inviter,int peer)throws Exception{
        if(!room.allowGuests || room.guests.containsKey(inviter) || !room.viewers.contains(inviter)
                || peer==room.host || ChatExtras.blocked(room.host,peer))return false;
        return friends(inviter,peer);
    }
    private static boolean friends(int a,int b)throws Exception{
        return !ChatExtras.blocked(a,b) && SocialDAO.exists("""
            SELECT 1 FROM friendships WHERE status='FRIENDS'
              AND ((user1_id=? AND user2_id=?) OR (user1_id=? AND user2_id=?))
            """,a,b,b,a);
    }
    static void verifyShare(int id,int user,int peer,boolean invite)throws Exception{
        Room room=requireRoom(id);
        synchronized(room){
            if(room.host!=user && !room.audience.contains(user))throw new IllegalArgumentException("Bạn không có quyền chia sẻ buổi phát này.");
            if(peer>0 && !room.audience.contains(peer) && !(invite && guestAllowed(room,user,peer)))
                throw new IllegalArgumentException("Người nhận cần kết bạn hoặc theo dõi người phát trước.");
        }
    }
    static void invited(int id,int user,int peer,String sender,boolean invite)throws Exception{
        Room room=rooms.get(id);
        if(room==null)return;
        synchronized(room){
            if(!room.audience.contains(peer)){
                if(!invite || !guestAllowed(room,user,peer))return;
                room.guests.put(peer,user);
                var allowed=new HashSet<>(room.audience);
                allowed.add(peer);room.audience=Set.copyOf(allowed);
            }
            room.invitations.put(peer,sender);
        }
        invalidate(List.of(peer));
    }
    static Object control(int user,Query q)throws Exception{
        var actor=Set.of("start","heart","comment").contains(q.mode())?new UserDAO().findById(user):null;
        String name=actor==null?"Thành viên":actor.getFullName();
        String picture=actor==null?null:actor.getAvatarPath();
        if("list".equals(q.mode())){
            var list=new ArrayList<LiveRoom>();
            for(var room:rooms.values())if(room.audience.contains(user))list.add(room.info(user));
            list.sort(Comparator.comparing((LiveRoom r)->r.invitedBy().isEmpty()).thenComparing(LiveRoom::name));
            return list;
        }
        if("start".equals(q.mode())){
            String title=q.text().strip();
            if(title.isEmpty()||title.length()>80)throw new IllegalArgumentException("Nhập tiêu đề từ 1 đến 80 ký tự.");
            Room room;
            synchronized(rooms){
                if(rooms.values().stream().anyMatch(r->r.host==user))
                    throw new IllegalArgumentException("Bạn đang phát trực tiếp.");
                room=new Room(user,name,title,picture,LiveAccess.audience(user),q.before()==1);
                rooms.put(room.id,room);
            }
            invalidate(room.audience);
            return room.info(user);
        }
        Room room=requireRoom(q.id());
        switch(q.mode()){
            case "join" -> {room.membership(user,true);return room.info(user);}
            case "history" -> {return room.history(user);}
            case "comment","heart" -> {room.interact(user,name,picture,q);return true;}
            case "leave" -> {room.membership(user,false);return true;}
            case "stop" -> {if(room.host==user){end(room);return true;}}
        }
        throw new IllegalArgumentException("Thao tác không được phép.");
    }
    private static void end(Room room){
        List<Integer> viewers;
        synchronized(room){
            if(!rooms.remove(room.id,room))return;
            viewers=List.copyOf(room.viewers);
            room.viewers.clear();
        }
        for(int viewer:viewers)notifyEnd(room.id,viewer);
        invalidate(room.audience);
    }
    private static void notifyEnd(int id,int viewer){
        OnlineUserManager.sendToUser(viewer,Packet.createEvent(LIVE_ENDED,id));
    }
    static void disconnect(int user){
        for(var room:rooms.values()){
            if(room.host==user)end(room);
            else room.membership(user,false);
        }
    }
    static void refresh(int user)throws Exception{
        for(var room:rooms.values()){
            Set<Integer> changed;
            synchronized(room){
                var regular=LiveAccess.audience(room.host);
                var current=new HashSet<>(regular);
                var it=room.guests.entrySet().iterator();
                while(it.hasNext()){
                    var entry=it.next();
                    int guest=entry.getKey(),inviter=entry.getValue();
                    if(regular.contains(guest) || !regular.contains(inviter) ||
                       ChatExtras.blocked(room.host,guest) || !friends(inviter,guest))it.remove();
                    else current.add(guest);
                }
                changed=new HashSet<>(room.audience);
                for(int id:current)if(!changed.add(id))changed.remove(id);
                room.audience=Set.copyOf(current);
                room.invitations.keySet().retainAll(current);
            }
            for(int viewer:changed)if(!room.audience.contains(viewer) && room.viewers.contains(viewer)){
                room.membership(viewer,false);
                notifyEnd(room.id,viewer);
            }
            invalidate(changed);
        }
    }
    private long lastVideo,lastAudio;
    void relay(int user,Packet p){
        long now=System.nanoTime();
        int id;
        Object media;
        if(p.getType()==LIVE_FRAME){
            var f=p.getDataAs(VideoFrame.class);
            if(f==null || now-lastVideo<50_000_000L || f.receiverId()!=user || f.decode()==null)return;
            lastVideo=now;id=f.callId();media=f;
        }else{
            var f=p.getDataAs(Request.CallAudioFrame.class);
            if(f==null || now-lastAudio<5_000_000L || f.getReceiverId()!=user || !f.isValid(640))return;
            lastAudio=now;id=f.getCallId();media=f;
        }
        Room room=rooms.get(id);
        if(room==null || room.host!=user)return;
        for(int viewer:room.viewers)OnlineUserManager.sendToUser(viewer,Packet.createEvent(p.getType(),media));
    }
}
