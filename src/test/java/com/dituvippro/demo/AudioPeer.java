package com.dituvippro.demo;

import com.dituvippro.audio.AudioCallEngine;
import java.io.*;
import java.util.concurrent.*;

/** Isolated process like run-demo-peer.bat. Only used by the opt-in local audio test. */
public final class AudioPeer {
    public static void main(String[] args)throws Exception {
        if(!"1".equals(System.getenv("DTPRO_HARDWARE_CHECK")) || !"local-test".equals(args[0]))return;
        var right=new ArrayBlockingQueue<byte[]>(4);
        try(var second=new AudioCallEngine();
            var in=new DataInputStream(System.in);
            var out=new DataOutputStream(System.out)){
            second.start(right::offer);
            for(int i=0;i<12;i++){
                byte[] chunk=MediaCheck.sample(right);
                out.writeInt(chunk.length);out.write(chunk);out.flush();
                int n=in.readInt();
                CheckFlows.check(n>0 && n<=3200);
                second.play(in.readNBytes(n));
            }
            second.setMuted(true);
            Thread.sleep(180);
            out.writeLong(second.playedFrames());out.flush();
        }
    }
}
