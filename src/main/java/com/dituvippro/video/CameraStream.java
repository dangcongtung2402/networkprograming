package com.dituvippro.video;

import com.dituvippro.util.VideoFiles;
import java.io.*;
import java.util.*;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/** FFmpeg emits bounded JPEG frames; input is opened only after the camera is enabled. */
public final class CameraStream implements AutoCloseable {
    private volatile Process process;
    private volatile boolean closed;
    public static List<String> devices()throws IOException,InterruptedException{
        String configured=System.getenv("DTPRO_CAMERA");
        if(configured!=null && !configured.isBlank())return List.of(configured);
        if(!System.getProperty("os.name").startsWith("Windows"))return List.of("/dev/video0");
        var probe=new ProcessBuilder(VideoFiles.tool("ffmpeg"),"-hide_banner","-list_devices","true","-f","dshow","-i","dummy")
            .redirectErrorStream(true).start();
        try{
            if(!probe.waitFor(5,java.util.concurrent.TimeUnit.SECONDS))throw new IOException("Không tìm thấy camera.");
            var names=new ArrayList<String>();
            var pattern=Pattern.compile("\"([^\"]+)\" \\((video|none)\\)");
            var m=pattern.matcher(new String(probe.getInputStream().readAllBytes(),java.nio.charset.StandardCharsets.UTF_8));
            while(m.find())names.add(m.group(1));
            return names;
        }finally{probe.destroy();}
    }
    public void start(String device,Consumer<byte[]> frame,Consumer<String> failure){
        Thread.startVirtualThread(()->{
            try{
                boolean win=System.getProperty("os.name").startsWith("Windows");
                var proc=new ProcessBuilder(VideoFiles.tool("ffmpeg"),"-hide_banner","-nostdin","-loglevel","error",
                    "-f",win?"dshow":"v4l2","-i",win?"video="+device:device,"-an",
                    "-vf","fps=10,scale=480:270:force_original_aspect_ratio=decrease,pad=480:270:(ow-iw)/2:(oh-ih)/2",
                    "-q:v","6","-vcodec","mjpeg","-f","image2pipe","pipe:1")
                    .redirectError(ProcessBuilder.Redirect.DISCARD).start();
                process=proc;
                if(closed){proc.destroy();return;}
                try(var in=new BufferedInputStream(proc.getInputStream())){
                    while(!closed){
                        byte[] jpg=readFrame(in);
                        if(jpg==null)break;
                        if(!closed)frame.accept(jpg);
                    }
                }
                if(!closed)failure.accept("Camera ngừng gửi hình. Hãy kiểm tra quyền camera hoặc chọn thiết bị khác.");
            }catch(Exception ex){if(!closed)failure.accept("Không mở được camera. Kiểm tra FFmpeg và quyền camera.");}
            finally{close();}
        });
    }
    public static byte[] readFrame(InputStream input)throws IOException{
        int last=-1,n;
        ByteArrayOutputStream jpeg=new ByteArrayOutputStream(16384);
        while((n=input.read())!=-1){
            if(jpeg.size()==0){
                if(last==255 && n==216){jpeg.write(255);jpeg.write(216);}
            }else{
                jpeg.write(n);
                if(jpeg.size()>98304)throw new IOException("Khung hình quá lớn.");
                if(last==255 && n==217)return jpeg.toByteArray();
            }
            last=n;
        }
        return null;
    }
    public void close(){closed=true;Process p=process;if(p!=null && p.isAlive())p.destroy();}
}
