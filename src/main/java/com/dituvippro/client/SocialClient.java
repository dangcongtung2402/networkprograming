package com.dituvippro.client;

import com.dituvippro.protocol.*;
import com.dituvippro.util.*;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.scene.Node;
import java.util.function.Consumer;

public final class SocialClient {
    public static void get(PacketType type,Object data,Consumer<Packet> success) {
        run(null,Packet.createRequest(type,data),success,null);
    }
    public static Packet message(PacketType type,int id) {
        Packet p=new Packet(type);
        p.setMessage(String.valueOf(id));
        return p;
    }
    public static void run(Node trigger,Packet p,Consumer<Packet> success,Consumer<String> error) {
        if(trigger!=null) {
            if(trigger.isDisabled()) return;
            trigger.setDisable(true);
        }
        Task<Packet> task=new Task<>() {
            protected Packet call() throws Exception {
                var res=NetworkClient.getInstance().sendRequest(p,30000);
                if(!res.isSuccess()) throw new IllegalArgumentException(res.getMessage());
                return res;
            }
        };
        task.setOnSucceeded(e->{
            if(trigger!=null) trigger.setDisable(false);
            success.accept(task.getValue());
        });
        task.setOnFailed(e->{
            if(trigger!=null) trigger.setDisable(false);
            String msg=AsyncErrors.message(task.getException());
            if(error==null) SceneManager.showToast(msg,true);else error.accept(msg);
        });
        Thread.startVirtualThread(task);
    }
}
