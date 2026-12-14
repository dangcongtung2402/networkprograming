package com.dituvippro.audio;

import java.util.concurrent.*;
import java.util.function.Consumer;

public final class LiveAudio implements AutoCloseable {
    private final BlockingQueue<byte[]> queue=new ArrayBlockingQueue<>(10);
    private volatile boolean closed;
    private volatile javax.sound.sampled.DataLine line;
    public void offer(byte[] pcm){
        if(!closed && !queue.offer(pcm)){queue.poll();queue.offer(pcm);}
    }
    public void start(Consumer<byte[]> send,Consumer<String> error){
        Thread.startVirtualThread(()->{
            try{
                if(send!=null){
                    try(var mic=AudioDevices.openMicrophone()){
                        line=mic;
                        if(closed)return;
                        mic.start();
                        while(!closed){
                            byte[] frame=new byte[640];
                            if(mic.read(frame,0,frame.length)!=frame.length)break;
                            if(!closed)send.accept(frame);
                        }
                    }
                }else{
                    try(var speaker=AudioDevices.speaker()){
                        line=speaker;
                        if(closed)return;
                        speaker.open(AudioFormats.callFormat(),3200);
                        speaker.start();
                        while(!closed){
                            var pcm=queue.poll(100,TimeUnit.MILLISECONDS);
                            if(pcm!=null)speaker.write(pcm,0,pcm.length);
                        }
                    }
                }
            }catch(Exception e){if(!closed)error.accept(send==null?"Không mở được loa.":"Không phát được âm thanh từ micro.");}
        });
    }
    public void close(){
        closed=true;
        var device=line;
        if(device!=null)Thread.startVirtualThread(device::close);
    }
}
