package com.dituvippro.demo;

import com.dituvippro.model.*;
import com.dituvippro.model.Social.*;
import com.dituvippro.protocol.*;
import com.dituvippro.audio.AudioDevices;
import com.dituvippro.audio.AudioCallEngine;
import java.util.concurrent.*;
import com.dituvippro.util.VideoFiles;
import com.dituvippro.video.CameraStream;
import com.dituvippro.demo.DemoServer.Peer;
import java.util.*;
import java.nio.file.*;
import java.io.*;
import static com.dituvippro.protocol.PacketType.*;
import static com.dituvippro.demo.CheckFlows.check;

final class MediaCheck {
    static void clips(Peer a,Peer b,Peer other)throws Exception{
        b.ok(FOLLOW,new Query("add",a.id));
        Path file=Files.createTempFile("Bài thử DTPRO-",".webm");
        try{
            var encoder=new ProcessBuilder(VideoFiles.tool("ffmpeg"),"-loglevel","error","-y","-f","lavfi",
                "-i","testsrc2=size=320x180:rate=12","-f","lavfi","-i","sine=frequency=450:sample_rate=44100",
                "-t","2","-vcodec","libvpx-vp9","-c:a","libopus","-pix_fmt","yuv420p",file.toString()).inheritIO().start();
            check(encoder.waitFor()==0);
            var normalized=VideoFiles.prepare(file,true);
            Files.deleteIfExists(file);
            file=normalized;
            String mp4=Base64.getEncoder().encodeToString(Files.readAllBytes(file));
            var d=new Draft("Video thử","FOLLOWERS",List.of(new Photo("clip.mp4",mp4)));
            a.request(CREATE_POST,new Draft("","PUBLIC",List.of(new Photo("broken.mp4",DemoServer.photo(6)))),false);
            var post=a.ok(CREATE_POST,d).getDataAs(Post.class);
            check(VideoFiles.video(post.getImagePath()));
            var payload=b.ok(GET_POST_IMAGE,post.getId()).getDataAs(Response.PostImageResponse.class);
            check(mp4.equals(payload.getBase64Data()) && "video/mp4".equals(payload.getMimeType()));
            other.request(GET_POST_IMAGE,post.getId(),false);
            a.ok(DELETE_POST,post.getId());
            a.ok(CREATE_STORY,d);
            Story story=Arrays.stream(b.ok(STORIES,new Query("",0)).getDataAs(Story[].class))
                .filter(t->t.author()==a.id && t.video()).findFirst().orElseThrow();
            check(b.ok(STORY_IMAGE,new Query("",story.id())).getDataAs(Response.PostImageResponse.class).getBase64Data().equals(mp4));
            other.request(STORY_IMAGE,new Query("",story.id()),false);
            a.ok(DELETE_STORY,new Query("",story.id()));
            System.out.println("OK WebM VP9/Opus to MP4: valid and invalid uploads, post and story, visibility, download integrity");
        }finally{Files.deleteIfExists(file);}
    }
    private static Packet incoming(Peer p,PacketType type)throws Exception{
        for(int i=0;i<120;i++){
            Packet event=Packet.fromJson(p.in.readLine());
            if(event.getType()==type)return event;
        }
        throw new AssertionError(type);
    }
    private static void send(Peer a,PacketType type,Object data){
        a.out.println(Packet.createRequest(type,data).toJson());
    }
    private static Request.CallSignalRequest signal(int peer,int id){
        var s=new Request.CallSignalRequest();s.setReceiverId(peer);s.setCallId(id);s.setCallType("VIDEO");return s;
    }
    private static byte[] roundtrip(Peer from,Peer to,int call,byte[] pcm)throws Exception{
        var frame=new Request.CallAudioFrame(call,to.id,Base64.getEncoder().encodeToString(pcm));
        send(from,CALL_AUDIO_FRAME,frame);
        var audio=incoming(to,CALL_AUDIO_FRAME).getDataAs(Request.CallAudioFrame.class);
        check(audio.getCallId()==call && Arrays.equals(pcm,audio.decodeAudio()));
        return audio.decodeAudio();
    }
    static void calls(Peer a,Peer b,Peer other)throws Exception{
        int call=a.ok(CALL_REQUEST,signal(b.id,0)).getData().getAsInt();
        check(incoming(b,CALL_INCOMING).getData().getAsJsonObject().get("callType").getAsString().equals("VIDEO"));
        a.request(CALL_ACCEPT,signal(b.id,call),false);
        other.request(CALL_ACCEPT,signal(a.id,call),false);
        b.ok(CALL_ACCEPT,signal(a.id,call));incoming(a,CALL_ACCEPT);
        var encoder=new ProcessBuilder(VideoFiles.tool("ffmpeg"),"-loglevel","error","-f","lavfi","-i",
            "testsrc2=size=480x270:rate=10","-frames:v","4","-q:v","6","-vcodec","mjpeg","-f","image2pipe","pipe:1").start();
        try(var stream=new BufferedInputStream(encoder.getInputStream())){
            for(int i=0;i<4;i++){
                byte[] frame=CameraStream.readFrame(stream);
                check(frame!=null);
                Peer from=i%2==0?a:b,to=i%2==0?b:a;
                VideoFrame v=new VideoFrame(call,to.id,Base64.getEncoder().encodeToString(frame));
                send(from,CALL_VIDEO_FRAME,v);
                VideoFrame result=incoming(to,CALL_VIDEO_FRAME).getDataAs(VideoFrame.class);
                check(result.callId()==call && Arrays.equals(result.decode(),frame));
                Thread.sleep(105);
            }
        }finally{encoder.destroy();}
        byte[] sound=new byte[3200];new Random(12).nextBytes(sound);
        roundtrip(a,b,call,sound);new Random(45).nextBytes(sound);roundtrip(b,a,call,sound);
        if("1".equals(System.getenv("DTPRO_HARDWARE_CHECK")))hardware(a,b,call);
        a.ok(CALL_END,signal(b.id,call));incoming(b,CALL_END);
        b.request(CALL_ACCEPT,signal(a.id,call),false);
        System.out.println("OK bidirectional video + PCM over TLS, call consent, hangup");
    }
    static void social(Peer a,Peer b,Peer c,Peer other,int chat)throws Exception{
        Message m=a.send(chat,b.id,"Nháp","TEXT");
        int mid=m.getId();
        var typing=new Packet(CHAT_TYPING);typing.setMessage(""+chat);a.out.println(typing.toJson());
        check(incoming(b,CHAT_TYPING).getDataAs(Query.class).before()==a.id);
        send(b,MESSAGE_DELIVERED,new Query("",chat,"",mid));
        check(incoming(a,MESSAGE_DELIVERED).getDataAs(Query.class).before()==mid);
        var edit=new Query("edit",chat,"Đã sửa",mid);
        b.request(CHAT_ACTION,edit,false);
        check(a.ok(CHAT_ACTION,edit).getDataAs(Message.class).edited);
        b.ok(CHAT_ACTION,new Query("react",chat,"👍",mid));
        a.ok(CHAT_ACTION,new Query("pin",chat,"",mid));
        var pin=b.ok(CHAT_ACTION,new Query("info",chat)).getDataAs(ChatState.class).pin();
        check(pin.getId()==mid && pin.reactions.contains("👍") && pin.getContent().equals("Đã sửa"));
        b.request(CHAT_ACTION,new Query("recall",chat,"",mid),false);
        check(a.ok(CHAT_ACTION,new Query("recall",chat,"",mid)).getDataAs(Message.class).recalled);
        check(b.ok(CHAT_ACTION,new Query("info",chat)).getDataAs(ChatState.class).pin()==null);
        check(b.ok(CHAT_ACTION,new Query("media",chat)).getDataAs(Message[].class).length>0);
        System.out.println("OK typing, delivery, edit, reactions, pin, recall and media");
        int gid=a.ok(CREATE_GROUP_CONVERSATION,new Request.GroupConversationRequest("Camera",List.of(b.id,c.id))).getDataAs(Conversation.class).getId();
        c.request(CHAT_ACTION,new Query("invite",gid),false);
        a.ok(GROUP_MANAGE,new Query("admin",gid,"",b.id));
        b.request(REMOVE_GROUP_MEMBER,new Request.RemoveGroupMemberRequest(gid,a.id),false);
        a.ok(GROUP_MANAGE,new Query("admin",gid,"",c.id));
        b.request(REMOVE_GROUP_MEMBER,new Request.RemoveGroupMemberRequest(gid,c.id),false);
        a.ok(GROUP_MANAGE,new Query("member",gid,"",c.id));
        b.ok(CHAT_ACTION,new Query("notice",gid,"Thông báo",0));
        c.ok(CHAT_ACTION,new Query("mute",gid,"on",0));
        ChatState state=c.ok(CHAT_ACTION,new Query("info",gid)).getDataAs(ChatState.class);
        check(state.muted() && state.notice().equals("Thông báo"));
        c.ok(CHAT_ACTION,new Query("mute",gid,"off",0));
        var link=b.ok(CHAT_ACTION,new Query("invite",gid)).getData().getAsString();
        var join=new Query("join",0,link,0);
        check(other.ok(CHAT_ACTION,join).getData().getAsInt()==gid);
        b.ok(REMOVE_GROUP_MEMBER,new Request.RemoveGroupMemberRequest(gid,other.id));
        other.request(CHAT_ACTION,join,false);
        System.out.println("OK mute, announcement, admin invite, kick and token invalidation");
        var offer=new Request.GroupCallSignalRequest(0,gid);offer.video=true;
        int call=a.ok(GROUP_CALL_START,offer).getDataAs(GroupCallSession.class).getCallId();
        var accept=new Request.GroupCallSignalRequest(call,gid);
        for(Peer p:List.of(b,c)){
            check(incoming(p,GROUP_CALL_INCOMING).getDataAs(GroupCallSession.class).video);
            p.ok(GROUP_CALL_JOIN,accept);
        }
        String jpeg=DemoServer.photo(7);
        if(new VideoFrame(call,gid,jpeg).decode()==null){
            var out=new ByteArrayOutputStream();
            javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(48,36,1),"jpeg",out);
            jpeg=Base64.getEncoder().encodeToString(out.toByteArray());
        }
        send(b,GROUP_VIDEO,new VideoFrame(call,gid,jpeg));
        for(Peer p:List.of(a,c))check(incoming(p,GROUP_VIDEO).getDataAs(VideoFrame.class).receiverId()==b.id);
        b.ok(GROUP_CALL_LEAVE,accept);
        for(Peer p:List.of(a,c))check(incoming(p,GROUP_CALL_ENDED).getDataAs(GroupCallSession.class).getCallId()==call);
        c.request(GROUP_CALL_JOIN,accept,false);
        System.out.println("OK three-way video and non-host hangup for everyone");
        String tag="#ĐàNẵng_21"+gid;
        var post=b.ok(CREATE_POST,new Draft("Đăng trạng thái "+tag,"PUBLIC",List.of())).getDataAs(Post.class);
        b.ok(CREATE_POST,new Draft("Sai "+tag+"2","PUBLIC",List.of()));
        check(Arrays.stream(a.ok(DISCOVER,null).getDataAs(String[].class)).anyMatch(topic->topic.equalsIgnoreCase(tag)));
        var found=a.ok(GET_FEED,new Query("tag",0,tag.toLowerCase(Locale.ROOT),0)).getDataAs(Post[].class);
        check(found.length==1 && found[0].getId()==post.getId());
        a.ok(REPOST,new Query("repost",post.getId(),"Hay",0));
        a.send(chat,b.id,"dtpro://post/"+post.getId(),"TEXT");
        a.send(gid,0,"dtpro://post/"+post.getId(),"TEXT");
        System.out.println("OK Vietnamese hashtag exact match, discover, reshare, group and direct sharing");
        b.ok(CREATE_STORY,new Draft("Trạng thái 24 giờ","FOLLOWERS",List.of()));
        var story=Arrays.stream(a.ok(STORIES,new Query("",0)).getDataAs(Story[].class))
            .filter(s->s.author()==b.id && s.textOnly()).findFirst().orElseThrow();
        check(a.ok(STORY_IMAGE,new Query("",story.id())).getData().getAsBoolean());
        other.request(STORY_IMAGE,new Query("",story.id()),false);
        b.ok(DELETE_STORY,new Query("",story.id()));
        System.out.println("OK text-only story, visibility and removal");
        // A is a friend but not a follower. C follows only.
        a.ok(FOLLOW,new Query("remove",b.id));
        c.ok(FOLLOW,new Query("add",b.id));
        var room=b.ok(LIVE_CONTROL,new Query("start",0,"Live",0)).getDataAs(LiveRoom.class);
        var watch=new Query("join",room.id());
        other.request(LIVE_CONTROL,watch,false);
        check(incoming(a,LIVE_FEED).getData().getAsBoolean());
        var list=new Query("list",0);
        check(Arrays.stream(a.ok(LIVE_CONTROL,list).getDataAs(LiveRoom[].class)).anyMatch(x->x.id()==room.id()));
        check(other.ok(LIVE_CONTROL,list).getDataAs(LiveRoom[].class).length==0);
        var comment=new Query("comment",room.id(),"Xin chào",0);
        var heart=new Query("heart",room.id());
        other.request(LIVE_CONTROL,comment,false);other.request(LIVE_CONTROL,heart,false);
        a.request(LIVE_CONTROL,comment,false);
        b.send(chat,a.id,room.link(),"TEXT");
        check(!a.ok(LIVE_CONTROL,list).getDataAs(LiveRoom[].class)[0].invitedBy().isBlank());
        a.ok(LIVE_CONTROL,watch);
        check(incoming(b,LIVE_UPDATE).getDataAs(LiveRoom.Update.class).viewers()==1);
        a.ok(LIVE_CONTROL,comment);
        var first=incoming(b,LIVE_UPDATE).getDataAs(LiveRoom.Update.class).comment();
        check(first.author()==a.id && first.text().equals("Xin chào"));
        b.ok(LIVE_CONTROL,new Query("comment",room.id(),"Chào bạn",0));
        LiveRoom.Update reply;
        do{reply=incoming(a,LIVE_UPDATE).getDataAs(LiveRoom.Update.class);}
        while(reply.comment()==null || reply.comment().author()!=b.id);
        check(reply.comment().text().equals("Chào bạn"));
        a.ok(LIVE_CONTROL,heart);
        check(incoming(b,LIVE_UPDATE).getDataAs(LiveRoom.Update.class).hearts()==1);
        a.send(gid,0,room.link(),"TEXT");
        c.ok(LIVE_CONTROL,watch);
        var history=new Query("history",room.id());
        var snapshot=c.ok(LIVE_CONTROL,history).getDataAs(LiveRoom.Snapshot.class);
        check(snapshot.state().hearts()==1 && snapshot.state().viewers()==2 && snapshot.comments().size()==2);
        c.request(LIVE_CONTROL,new Query("comment",room.id()," ",0),false);
        c.request(LIVE_CONTROL,new Query("comment",room.id(),"x".repeat(301),0),false);
        c.ok(LIVE_CONTROL,new Query("leave",room.id()));
        c.request(LIVE_CONTROL,heart,false);
        other.request(LIVE_CONTROL,history,false);
        check(a.ok(LIVE_CONTROL,history).getDataAs(LiveRoom.Snapshot.class).state().viewers()==1);
        System.out.println("OK friend live discovery, invite, viewer and host chat, hearts, history, group share and leave");
        send(b,LIVE_FRAME,new VideoFrame(room.id(),b.id,jpeg));
        check(incoming(a,LIVE_FRAME).getDataAs(VideoFrame.class).jpeg().equals(jpeg));
        send(b,LIVE_AUDIO,new Request.CallAudioFrame(room.id(),b.id,"AAAAAA=="));
        check(incoming(a,LIVE_AUDIO).getDataAs(Request.CallAudioFrame.class).getCallId()==room.id());
        b.ok(CHAT_ACTION,new Query("block",a.id));
        check(incoming(a,LIVE_ENDED).getData().getAsInt()==room.id());
        a.request(LIVE_CONTROL,watch,false);
        b.ok(LIVE_CONTROL,new Query("stop",room.id()));
        c.request(LIVE_CONTROL,watch,false);
        c.ok(FOLLOW,new Query("remove",b.id));
        a.request(CALL_REQUEST,signal(b.id,0),false);
        var msg=new Request.SendMessageRequest();msg.setConversationId(chat);msg.setReceiverId(b.id);msg.setType("TEXT");msg.setContent("test");
        a.request(SEND_MESSAGE,msg,false);
        b.ok(CHAT_ACTION,new Query("unblock",a.id));
        a.ok(SEND_MESSAGE,msg);
        a.ok(FOLLOW,new Query("add",b.id));b.ok(FOLLOW,new Query("add",a.id));
        c.ok(FOLLOW,new Query("remove",b.id));
        var guestRoom=b.ok(LIVE_CONTROL,new Query("start",0,"Mời khách",1)).getDataAs(LiveRoom.class);
        var joinGuest=new Query("join",guestRoom.id());
        a.ok(LIVE_CONTROL,joinGuest);c.request(LIVE_CONTROL,joinGuest,false);
        var invitation=new Request.SendMessageRequest();
        invitation.setReceiverId(c.id);invitation.setType("TEXT");invitation.setContent(guestRoom.link());
        a.request(SEND_MESSAGE,invitation,false);
        invitation.liveInvite=true;
        a.ok(SEND_MESSAGE,invitation);
        check(!c.ok(LIVE_CONTROL,joinGuest).getDataAs(LiveRoom.class).canInviteGuests());
        b.ok(LIVE_CONTROL,new Query("stop",guestRoom.id()));
        check(incoming(c,LIVE_ENDED).getData().getAsInt()==guestRoom.id());
        System.out.println("OK opt-in guest invitation, link alone does not grant access");
        a.ok(GROUP_MANAGE,new Query("delete",gid));
        System.out.println("OK follower live video and audio, disconnect on block, chat/call block and unblock");
    }
    static byte[] sample(BlockingQueue<byte[]> frames)throws Exception{
        byte[] pcm=frames.poll(1,TimeUnit.SECONDS);
        check(pcm!=null && pcm.length>0);
        // Reduce the volume in this same-device test to avoid feedback.
        for(int i=0;i<pcm.length-1;i+=2){
            int v=(short)((pcm[i]&255)|(pcm[i+1]<<8));
            v/=12;pcm[i]=(byte)v;pcm[i+1]=(byte)(v>>8);
        }
        return pcm;
    }
    /** Opt-in only. Test both client engines with live capture, playback and TLS on loopback. */
    private static void hardware(Peer a,Peer b,int id)throws Exception{
        check(a.socket.getInetAddress().isLoopbackAddress() && b.socket.getInetAddress().isLoopbackAddress());
        for(boolean input:new boolean[]{true,false})
            System.out.println("Hardware "+AudioDevices.selected(input,AudioDevices.names(input)));
        var left=new ArrayBlockingQueue<byte[]>(4);
        var jvm=Path.of(System.getProperty("java.home"),"bin","java.exe");
        var child=new ProcessBuilder(jvm.toString(),"-cp",System.getProperty("java.class.path"),
            AudioPeer.class.getName(),"local-test").redirectError(ProcessBuilder.Redirect.INHERIT).start();
        try(var first=new AudioCallEngine();
            var out=new DataOutputStream(child.getOutputStream());
            var in=new DataInputStream(child.getInputStream())){
            first.start(left::offer);
            int peakA=0,peakB=0;
            for(int i=0;i<12;i++){
                var x=sample(left);
                int n=in.readInt();
                check(n>0 && n<=3200);
                var y=in.readNBytes(n);
                peakA=Math.max(peakA,AudioDevices.peak(x));
                peakB=Math.max(peakB,AudioDevices.peak(y));
                var delivered=roundtrip(a,b,id,x);
                out.writeInt(delivered.length);out.write(delivered);out.flush();
                first.play(roundtrip(b,a,id,y));
            }
            first.setMuted(true);
            long secondFrames=in.readLong();
            check(child.waitFor(3,TimeUnit.SECONDS) && child.exitValue()==0);
            System.out.println("Hardware duplex: 12 packets each way; peaks="+peakA+","+peakB+
                "; speaker frames="+first.playedFrames()+","+secondFrames);
            check(peakA>0 && peakB>0 && first.playedFrames()>0 && secondFrames>0);
        }finally{if(child.isAlive())child.destroyForcibly();}
    }
}
