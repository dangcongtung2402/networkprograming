package com.dituvippro.protocol;

import javax.net.ssl.*;
import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.security.*;
import java.security.cert.*;
import java.util.*;

/** TLS only. The client needs a trusted public certificate, never the server's key store. */
public final class SecureTransport {
    private SecureTransport(){}
    private static final String[] VERSIONS={"TLSv1.3","TLSv1.2"};
    private static final Path DIR=Path.of("server-data","tls");
    public static final Path CERT=DIR.resolve("dtpro.cer");

    public static SSLServerSocket listen(int port,InetAddress address)throws IOException {
        try {
            SSLContext context=SSLContext.getInstance("TLS");
            var manager=KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
            Files.createDirectories(DIR);
            Path store=DIR.resolve("server.p12");
            Path key=DIR.resolve("store.key");
            if(!Files.exists(store) && !Files.exists(key)){
                byte[] random=new byte[32];new SecureRandom().nextBytes(random);
                Files.writeString(key,HexFormat.of().formatHex(random),StandardOpenOption.CREATE_NEW);
                restrict(key);
                generate(store,key);
            }
            char[] password=Files.readString(key).strip().toCharArray();
            KeyStore ks=KeyStore.getInstance("PKCS12");
            try(var in=Files.newInputStream(store)){ks.load(in,password);}
            manager.init(ks,password);
            Arrays.fill(password,'\0');
            var cert=(X509Certificate)ks.getCertificate("dtpro");
            cert.checkValidity();
            Files.write(CERT,cert.getEncoded());
            context.init(manager.getKeyManagers(),null,null);
            SSLServerSocket server=(SSLServerSocket)context.getServerSocketFactory().createServerSocket(port,64,address);
            server.setEnabledProtocols(VERSIONS);
            return server;
        }catch(GeneralSecurityException ex){throw new IOException("Không mở được chứng chỉ TLS.",ex);}
    }
    private static void restrict(Path path)throws IOException{
        if(Files.getFileStore(path).supportsFileAttributeView("posix"))
            Files.setPosixFilePermissions(path,java.nio.file.attribute.PosixFilePermissions.fromString("rw-------"));
    }
    private static void generate(Path store,Path key)throws IOException{
        Set<String> san=new LinkedHashSet<>(List.of("dns:localhost","ip:127.0.0.1","ip:::1"));
        for(var network:Collections.list(NetworkInterface.getNetworkInterfaces())){
            if(network.isUp()) for(var ip:Collections.list(network.getInetAddresses()))
                if(ip instanceof Inet4Address)san.add("ip:"+ip.getHostAddress());
        }
        String dns=System.getenv("DTPRO_TLS_DNS");
        if(dns!=null && dns.matches("[a-zA-Z0-9.-]+"))san.add("dns:"+dns);
        String bin=System.getProperty("os.name").startsWith("Windows")?"keytool.exe":"keytool";
        var job=new ProcessBuilder(Path.of(System.getProperty("java.home"),"bin",bin).toString(),
            "-genkeypair","-alias","dtpro","-keyalg","EC","-groupname","secp256r1","-validity","825",
            "-dname","CN=DTPRO Social","-ext","SAN="+String.join(",",san),"-ext","EKU=serverAuth",
            "-storetype","PKCS12","-keystore",store.toString(),"-storepass:file",key.toString(),"-noprompt")
            .redirectErrorStream(true).start();
        try {
            if(!job.waitFor(20,java.util.concurrent.TimeUnit.SECONDS)){job.destroy();throw new IOException("Quá thời gian tạo chứng chỉ.");}
            if(job.exitValue()!=0)throw new IOException("keytool: "+new String(job.getInputStream().readAllBytes()));
            restrict(store);
        }catch(InterruptedException e){Thread.currentThread().interrupt();throw new IOException(e);}
    }
    public static SSLSocket connect(String host,int port)throws IOException {
        Path path=Path.of(System.getProperty("dtpro.cert",
            System.getenv().getOrDefault("DTPRO_TLS_CERT",CERT.toString())));
        Socket raw=new Socket();
        try {
            // Check reachability first. No application data is sent until the TLS handshake succeeds.
            raw.connect(new InetSocketAddress(host,port),4000);
            var trust=KeyStore.getInstance("PKCS12");trust.load(null,null);
            X509Certificate certificate;
            try(var input=Files.newInputStream(path)){
                certificate=(X509Certificate)CertificateFactory.getInstance("X.509").generateCertificate(input);
            }
            certificate.checkValidity();
            trust.setCertificateEntry("dtpro",certificate);
            var tm=TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());tm.init(trust);
            var context=SSLContext.getInstance("TLS");context.init(null,tm.getTrustManagers(),null);
            var tls=(SSLSocket)context.getSocketFactory().createSocket(raw,host,port,true);
            var params=tls.getSSLParameters();
            params.setProtocols(VERSIONS);params.setEndpointIdentificationAlgorithm("HTTPS");
            tls.setSSLParameters(params);
            tls.setSoTimeout(5500);
            tls.startHandshake();
            if(!certificate.equals(tls.getSession().getPeerCertificates()[0]))throw new SSLHandshakeException("Sai chứng chỉ máy chủ.");
            tls.setSoTimeout(0);tls.setTcpNoDelay(true);
            return tls;
        }catch(Exception e){
            raw.close();
            if(e instanceof IOException io)throw io;
            throw new IOException("Không xác minh được máy chủ TLS.",e);
        }
    }
}
