package com.dituvippro.audio;

/** A repeated double chime, played only on the user's selected output. */
public final class IncomingRing implements AutoCloseable {
    private volatile boolean closed;
    public void start(){
        Thread.startVirtualThread(()->{
            try(var out=AudioDevices.speaker()){
                if(closed)return;
                out.open(AudioFormats.callFormat(),3200);
                out.start();
                byte[] pcm=new byte[640];
                int sample=0;
                while(!closed){
                    for(int i=0;i<pcm.length;i+=2){
                        double t=(sample++%32000)/16000.0;
                        t=t>=0.32?t-0.32:t;
                        double envelope=t<0.22?Math.sin(Math.PI*t/0.22):0;
                        int v=(int)(3100*envelope*(Math.sin(2*Math.PI*660*t)+Math.sin(2*Math.PI*880*t)));
                        pcm[i]=(byte)v;pcm[i+1]=(byte)(v>>8);
                    }
                    out.write(pcm,0,pcm.length);
                }
                out.flush();
            }catch(Exception ex){System.err.println("Không phát được chuông: "+ex.getMessage());}
        });
    }
    public void close(){closed=true;}
}
