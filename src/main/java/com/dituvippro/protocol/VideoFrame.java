package com.dituvippro.protocol;

import java.util.Base64;
import java.io.ByteArrayInputStream;
import javax.imageio.ImageIO;

public record VideoFrame(int callId,int receiverId,String jpeg) {
    public byte[] decode(){
        if(callId<=0 || receiverId<=0 || jpeg==null || jpeg.length()>131072)return null;
        try{
            byte[] bytes=Base64.getDecoder().decode(jpeg);
            if(bytes.length<4 || bytes[0]!=-1 || bytes[1]!=(byte)216)return null;
            try(var input=new javax.imageio.stream.MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))){
                var reader=ImageIO.getImageReadersByFormatName("JPEG").next();
                try{
                    reader.setInput(input);
                    return reader.getWidth(0)<=640 && reader.getHeight(0)<=480 ? bytes:null;
                }finally{reader.dispose();}
            }
        }catch(Exception e){return null;}
    }
}
