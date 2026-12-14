package com.dituvippro.audio;

import java.io.*;
import java.util.function.*;
import javax.sound.sampled.*;

/** Each play starts a fresh output line. The resume position refers to played PCM, not buffered data. */
public final class VoicePlayer {
    private VoicePlayer(){}
    public static byte[] decode(byte[] wav)throws Exception{
        try(var stream=AudioSystem.getAudioInputStream(new ByteArrayInputStream(wav));
            var audio=AudioSystem.getAudioInputStream(AudioFormats.callFormat(),stream)){
            byte[] pcm=audio.readNBytes(AudioFormats.BYTES_PER_SECOND*61);
            if(pcm.length==0 || AudioDevices.peak(pcm)<=3)
                throw new IOException("Bản ghi không có tiếng. Hãy chọn đúng micro rồi ghi lại.");
            return pcm;
        }
    }
    public static void play(byte[] pcm,int offset,BooleanSupplier active,IntConsumer progress)throws Exception{
        try(var speaker=AudioDevices.speaker()){
            speaker.open(AudioFormats.callFormat(),3200);
            speaker.start();
            try{
                for(int pos=offset;pos<pcm.length;){
                    if(!active.getAsBoolean())return;
                    int count=speaker.write(pcm,pos,Math.min(1600,pcm.length-pos));
                    if(count<=0)throw new IOException("Loa ngừng phát. Kiểm tra thiết bị trong Cài đặt.");
                    pos+=count;
                    progress.accept((int)Math.min(pcm.length,offset+2*speaker.getLongFramePosition()));
                }
                if(active.getAsBoolean())speaker.drain();
            }finally{speaker.stop();speaker.flush();}
        }
    }
}
