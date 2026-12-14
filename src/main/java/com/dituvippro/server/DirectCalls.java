package com.dituvippro.server;

import com.dituvippro.protocol.*;
import java.util.concurrent.*;
import java.util.*;
import static com.dituvippro.service.SocialService.require;

/** Only the invited account may accept. No media before consent or after hang-up. */
final class DirectCalls {
    record Session(int id,int caller,int callee,boolean video,boolean active) {
        boolean pair(int a,int b){return (a==caller && b==callee)||(a==callee && b==caller);}
    }
    private static final ConcurrentMap<Integer,Session> calls=new ConcurrentHashMap<>();
    static synchronized void offer(int id,int caller,int callee,boolean video){
        require(id>0 && caller!=callee);
        calls.put(id,new Session(id,caller,callee,video,false));
    }
    static synchronized void signal(PacketType type,int id,int from,int to){
        var call=calls.get(id);
        require(call!=null && call.pair(from,to));
        if(type==PacketType.CALL_ACCEPT || type==PacketType.CALL_REJECT)
            require(!call.active && from==call.callee);
        if(type==PacketType.CALL_ACCEPT)
            calls.put(id,new Session(id,call.caller,call.callee,call.video,true));
        else calls.remove(id);
    }
    static boolean allowed(int id,int from,int to,boolean video){
        var call=calls.get(id);
        return call!=null && call.active && call.pair(from,to) && (!video || call.video);
    }
    static synchronized List<Session> detachPair(int a,int b){
        var matches=calls.values().stream().filter(s->s.pair(a,b)).toList();
        matches.forEach(s->calls.remove(s.id));
        return matches;
    }
    static synchronized List<Session> detach(int user){
        var removed=new ArrayList<Session>();
        for(var call:calls.values())if((call.caller==user || call.callee==user) && calls.remove(call.id,call))removed.add(call);
        return removed;
    }
}
