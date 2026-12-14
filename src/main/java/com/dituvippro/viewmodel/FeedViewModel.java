package com.dituvippro.viewmodel;

import com.dituvippro.model.Social.Query;
import com.dituvippro.model.Post;
import com.dituvippro.client.SocialClient;
import com.dituvippro.protocol.*;
import javafx.beans.property.*;
import java.util.*;

public final class FeedViewModel {
    public final BooleanProperty busy=new SimpleBooleanProperty();
    public final BooleanProperty more=new SimpleBooleanProperty();
    public final StringProperty error=new SimpleStringProperty("");
    public final List<Post> posts=new ArrayList<>();
    private final Set<Integer> ids=new HashSet<>();
    public void load(Query query,Runnable render){
        if(busy.get())return;
        busy.set(true);error.set("");
        int cursor=posts.isEmpty()?0:posts.getLast().getId();
        var page=new Query(query.mode(),query.id(),query.text(),cursor);
        SocialClient.run(null,Packet.createRequest(PacketType.GET_FEED,page),res->{
            Post[] data=res.getDataAs(Post[].class);
            for(Post p:data) if(ids.add(p.getId()))posts.add(p);
            more.set(data.length==12);
            busy.set(false);
            render.run();
        },message->{busy.set(false);error.set(message);more.set(true);});
    }
}
