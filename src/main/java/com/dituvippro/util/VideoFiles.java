package com.dituvippro.util;

import java.nio.file.*;
import java.util.concurrent.TimeUnit;
import com.google.gson.JsonParser;

public final class VideoFiles {
    public static final int LIMIT=20*1024*1024;
    public static boolean video(String name){return name!=null && name.toLowerCase(java.util.Locale.ROOT).endsWith(".mp4");}
    public static String tool(String name){
        String dir=System.getenv("DTPRO_FFMPEG_BIN");
        String exe=System.getProperty("os.name").startsWith("Windows")?name+".exe":name;
        if(dir!=null && !dir.isBlank())return Path.of(dir,exe).toString();
        if(System.getProperty("os.name").startsWith("Windows")){
            for(String folder:java.util.List.of("tools/ffmpeg/bin","C:/Code/ffmpeg-9.0.1-essentials_build/bin","C:/ffmpeg/bin")){
                Path candidate=Path.of(folder,exe);
                if(Files.isRegularFile(candidate))return candidate.toAbsolutePath().toString();
            }
        }
        return exe;
    }
    /** Normalize phone HEVC, VP9, variable frame rate and 10-bit footage for JavaFX on Windows. */
    public static Path prepare(Path input,boolean story)throws Exception{
        if(Files.size(input)>250L*1024*1024)throw new IllegalArgumentException("Tệp nguồn quá 250 MB.");
        int limit=story?60:180;
        Path output=Files.createTempFile("dtpro-clip-",".mp4");
        Process proc=null;
        try{
            proc=new ProcessBuilder(tool("ffmpeg"),"-nostdin","-hide_banner","-loglevel","error","-y",
                "-protocol_whitelist","file","-i",input.toAbsolutePath().toString(),"-t",""+(limit+1),
                "-map","0:v:0","-map","0:a:0?","-map_metadata","-1","-sn","-dn",
                "-vf","scale=w=min(1280\\,iw):h=min(1280\\,ih):force_original_aspect_ratio=decrease:force_divisible_by=2,setsar=1,fps=30",
                "-c:v","libx264","-profile:v","main","-level","4.0","-pix_fmt","yuv420p","-preset","veryfast","-threads","3",
                "-crf","23","-maxrate",story?"2250k":"760k","-bufsize","1200k","-g","60","-tag:v","avc1",
                "-c:a","aac","-ac","2","-ar","44100","-b:a","96k","-movflags","+faststart",output.toString())
                .redirectOutput(ProcessBuilder.Redirect.DISCARD).redirectError(ProcessBuilder.Redirect.DISCARD).start();
            if(!proc.waitFor(180,TimeUnit.SECONDS) || proc.exitValue()!=0)
                throw new IllegalArgumentException("Không chuyển đổi được video. Hãy thử tệp MP4 hoặc MOV khác.");
            validate(output,story);
            output.toFile().deleteOnExit();return output;
        } catch(Exception e){
            if(proc!=null && proc.isAlive()){proc.destroyForcibly();proc.waitFor(2,TimeUnit.SECONDS);}
            Files.deleteIfExists(output);
            if(proc==null)throw new IllegalArgumentException("Không tìm thấy FFmpeg. Kiểm tra DTPRO_FFMPEG_BIN.");
            throw e;
        }
    }
    public static void validate(Path file,boolean story)throws Exception{
        if(Files.size(file)>LIMIT || Files.size(file)<16)throw new IllegalArgumentException("Video không hợp lệ hoặc quá 20 MB.");
        try(var in=Files.newInputStream(file)){
            byte[] h=in.readNBytes(8);
            if(h.length<8 || h[4]!='f' || h[5]!='t' || h[6]!='y' || h[7]!='p')
                throw new IllegalArgumentException("Tệp không phải video MP4.");
        }
        Process p;
        try{
            p=new ProcessBuilder(tool("ffprobe"),"-v","error","-protocol_whitelist","file","-f","mov",
                "-show_entries","stream=codec_name,codec_type,width,height:format=duration","-of","json",
                file.toAbsolutePath().toString()).redirectError(ProcessBuilder.Redirect.DISCARD).start();
        }catch(java.io.IOException e){throw new IllegalStateException("Thiếu ffprobe để xác minh video.");}
        try{
            if(!p.waitFor(8,TimeUnit.SECONDS) || p.exitValue()!=0)throw new IllegalArgumentException("Không đọc được video MP4.");
            var json=JsonParser.parseString(new String(p.getInputStream().readAllBytes())).getAsJsonObject();
            int videos=0;
            for(var stream:json.getAsJsonArray("streams")){
                var s=stream.getAsJsonObject();
                String codec=s.get("codec_name").getAsString();
                if("video".equals(s.get("codec_type").getAsString())){
                    videos++;
                    int w=s.get("width").getAsInt(),h=s.get("height").getAsInt();
                    if(!codec.equals("h264") || w<=0 || h<=0 || Math.max(w,h)>1920 || Math.min(w,h)>1080)
                        throw new IllegalArgumentException("Chọn video H.264 tối đa 1080p.");
                }else if(!codec.equals("aac"))throw new IllegalArgumentException("Chỉ hỗ trợ âm thanh AAC.");
            }
            double duration=json.getAsJsonObject("format").get("duration").getAsDouble();
            int max=story?60:180;
            if(videos!=1 || !Double.isFinite(duration) || duration<=0 || duration>max)
                throw new IllegalArgumentException("Chọn một video dài tối đa "+max+" giây.");
        }catch(NullPointerException|NumberFormatException e){throw new IllegalArgumentException("Không đọc được định dạng video.");}
        finally{if(p.isAlive())p.destroyForcibly();}
    }
}
