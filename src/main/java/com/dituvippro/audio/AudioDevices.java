package com.dituvippro.audio;

import javax.sound.sampled.*;
import java.util.*;
import java.util.prefs.Preferences;

/** Use the same device selection for calls, recordings and voice messages. */
public final class AudioDevices {
    private AudioDevices(){}
    private static final Preferences prefs = Preferences.userRoot()
            .node(System.getProperty("dtpro.preferences","dtpro/social")).node("audio");
    private static String key(boolean input){return input?"microphone":"speaker";}
    private static DataLine.Info spec(boolean input){
        return new DataLine.Info(input?TargetDataLine.class:SourceDataLine.class, AudioFormats.callFormat());
    }
    private static Map<String,Mixer> devices(boolean input) {
        Map<String,Mixer> result=new LinkedHashMap<>();
        var format=spec(input);
        for(var info:AudioSystem.getMixerInfo()){
            var mixer=AudioSystem.getMixer(info);
            if(mixer.isLineSupported(format))result.putIfAbsent(info.getName(),mixer);
        }
        return result;
    }
    public static List<String> names(boolean input){return List.copyOf(devices(input).keySet());}
    static int priority(String device){
        var name=device.toLowerCase(Locale.ROOT);
        if(name.contains("virtual") || name.contains("cable") || name.contains("voicemeeter") || name.contains("stereo mix"))return 4;
        if(name.startsWith("primary sound"))return 2;
        if(name.contains("realtek") || name.contains("headset") || name.contains("headphone") || name.contains("usb"))return 0;
        return 1;
    }
    public static String selected(boolean input, List<String> names){
        var choice=prefs.get(key(input),"");
        return names.contains(choice)?choice:names.stream().min(Comparator.comparingInt(AudioDevices::priority)).orElse("");
    }
    public static void choose(boolean input,String name){prefs.put(key(input),name);}
    private static DataLine line(boolean input)throws LineUnavailableException {
        var devices=devices(input);
        var name=selected(input,List.copyOf(devices.keySet()));
        if(name.isBlank())throw new LineUnavailableException(input?"Không tìm thấy micro.":"Không tìm thấy loa.");
        return (DataLine)devices.get(name).getLine(spec(input));
    }
    public static TargetDataLine openMicrophone()throws LineUnavailableException{
        // Windows can briefly retain the capture line after stopping a recording.
        for(int attempt=0;;attempt++){
            TargetDataLine mic=(TargetDataLine)line(true);
            try{
                mic.open(AudioFormats.callFormat());
                return mic;
            }catch(LineUnavailableException busy){
                mic.close();
                if(attempt>=4)throw new LineUnavailableException("Micro đang bận hoặc không khả dụng. Kiểm tra thiết bị trong Cài đặt.");
                try{Thread.sleep(100);}catch(InterruptedException interrupted){
                    Thread.currentThread().interrupt();throw busy;
                }
            }
        }
    }
    public static SourceDataLine speaker()throws LineUnavailableException{return (SourceDataLine)line(false);}
    public static int peak(byte[] pcm){
        int peak=0;
        for(int i=1;i<pcm.length;i+=2)peak=Math.max(peak,Math.abs((short)((pcm[i]<<8)|(pcm[i-1]&255))));
        return peak;
    }
}
