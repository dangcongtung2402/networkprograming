package com.dituvippro.viewmodel;

import com.dituvippro.client.*;
import com.dituvippro.protocol.*;
import javafx.beans.property.*;
import javafx.concurrent.Task;
import java.net.IDN;

public final class AuthViewModel {
    public final BooleanProperty busy = new SimpleBooleanProperty();
    public final BooleanProperty verified = new SimpleBooleanProperty();
    public record Address(String host,int port) {
        public static Address parse(String raw) {
            String[] bits=raw.trim().split(":",-1);
            String host=IDN.toASCII(bits[0], IDN.USE_STD3_ASCII_RULES);
            if (bits.length>2 || host.isBlank() || host.length()>253) throw new IllegalArgumentException();
            if (host.matches("[0-9.]+")) {
                String[] bytes=host.split("\\.",-1);
                if (bytes.length!=4) throw new IllegalArgumentException();
                for (String b:bytes) if(b.length()>3 || Integer.parseInt(b)>255) throw new IllegalArgumentException();
            }
            int port=bits.length==1 ? 5000 : Integer.parseInt(bits[1]);
            if (port<1 || port>65535) throw new IllegalArgumentException();
            return new Address(host,port);
        }
    }
    public static boolean emailValid(String email) {
        return email.length()<=190 && email.matches("[^\\s@]+@[^\\s@.]+(?:\\.[^\\s@.]+)+");
    }
    public static Task<Long> check(Address address,boolean reconnect) {
        return new Task<>() {
            protected Long call() throws Exception {
                NetworkClient net=NetworkClient.getInstance();
                long start=System.nanoTime();
                if(reconnect && !net.connect(address.host(),address.port())) throw new java.io.IOException();
                Packet p=net.sendRequest(new Packet(PacketType.PING),4500);
                if(!p.isSuccess() || p.getType()!=PacketType.PONG) throw new java.io.IOException();
                return (System.nanoTime()-start)/1_000_000;
            }
        };
    }
}
