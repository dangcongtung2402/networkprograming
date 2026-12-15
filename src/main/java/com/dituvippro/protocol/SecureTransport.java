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
        return listen(port,address,DIR,localNames());
    }

    static SSLServerSocket listen(int port,InetAddress address,Path dir,Set<String> names)throws IOException {
        Path staged=null;
        char[] password=null;
        try {
            SSLContext context=SSLContext.getInstance("TLS");
            var manager=KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
            Files.createDirectories(dir);
            Path store=dir.resolve("server.p12");
            Path key=dir.resolve("store.key");
            if(!Files.exists(store) && !Files.exists(key)){
                byte[] random=new byte[32];new SecureRandom().nextBytes(random);
                Files.writeString(key,HexFormat.of().formatHex(random),StandardOpenOption.CREATE_NEW);
                restrict(key);
                generate(store,key,names,false);
            }
            password=Files.readString(key).strip().toCharArray();
            KeyStore ks=KeyStore.getInstance("PKCS12");
            try(var in=Files.newInputStream(store)){ks.load(in,password);}
            var cert=(X509Certificate)ks.getCertificate("dtpro");
            cert.checkValidity();
            // Only reissue the self-signed DTPRO identity. Never replace a custom CA chain.
            if("CN=DTPRO Social".equals(cert.getSubjectX500Principal().getName())
                    && cert.getSubjectX500Principal().equals(cert.getIssuerX500Principal())
                    && !certificateNames(cert).containsAll(names)){
                cert.verify(cert.getPublicKey());
                Set<String> updated=certificateNames(cert);
                updated.addAll(names);
                staged=Files.createTempFile(dir,"renew-",".p12");
                Files.copy(store,staged,StandardCopyOption.REPLACE_EXISTING);
                restrict(staged);
                generate(staged,key,updated,true);
                try(var in=Files.newInputStream(staged)){ks.load(in,password);}
                var renewed=(X509Certificate)ks.getCertificate("dtpro");
                renewed.checkValidity();
                renewed.verify(cert.getPublicKey());
                if(!renewed.getPublicKey().equals(cert.getPublicKey()) || !certificateNames(renewed).containsAll(updated))
                    throw new GeneralSecurityException("Chứng chỉ mới không khớp khóa hoặc địa chỉ máy chủ.");
                cert=renewed;
            }
            manager.init(ks,password);
            context.init(manager.getKeyManagers(),null,null);
            SSLServerSocket server=(SSLServerSocket)context.getServerSocketFactory().createServerSocket(port,64,address);
            // Publish only after binding. A duplicate startup must not change the live server's pin.
            try {
                server.setEnabledProtocols(VERSIONS);
                if(staged!=null){
                    replace(staged,store);
                    System.out.println("[TLS] Đã cập nhật địa chỉ. Chép lại dtpro.cer sang các máy khách khác.");
                }
                Path pub=Files.createTempFile(dir,"public-",".cer");
                try {
                    Files.write(pub,cert.getEncoded());
                    replace(pub,dir.resolve("dtpro.cer"));
                } finally {Files.deleteIfExists(pub);}
                return server;
            }catch(Exception e){server.close();throw e;}
        }catch(GeneralSecurityException ex){throw new IOException("Không mở được chứng chỉ TLS.",ex);}
        finally {
            if(password!=null)Arrays.fill(password,'\0');
            if(staged!=null)Files.deleteIfExists(staged);
        }
    }
    private static void replace(Path from,Path to)throws IOException{
        try {Files.move(from,to,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
        catch(AtomicMoveNotSupportedException ex){Files.move(from,to,StandardCopyOption.REPLACE_EXISTING);}
    }
    private static Set<String> certificateNames(X509Certificate cert)throws CertificateParsingException{
        Set<String> names=new LinkedHashSet<>();
        var entries=cert.getSubjectAlternativeNames();
        if(entries!=null)for(var entry:entries){
            if(entry.get(0).equals(2))names.add("dns:"+entry.get(1));
            if(entry.get(0).equals(7))names.add("ip:"+entry.get(1));
        }
        return names;
    }
    private static void restrict(Path path)throws IOException{
        if(Files.getFileStore(path).supportsFileAttributeView("posix"))
            Files.setPosixFilePermissions(path,java.nio.file.attribute.PosixFilePermissions.fromString("rw-------"));
    }
    private static Set<String> localNames()throws SocketException{
        Set<String> san=new LinkedHashSet<>(List.of("dns:localhost","ip:127.0.0.1","ip:0:0:0:0:0:0:0:1"));
        for(var network:Collections.list(NetworkInterface.getNetworkInterfaces())){
            if(network.isUp()) for(var ip:Collections.list(network.getInetAddresses()))
                if(ip instanceof Inet4Address)san.add("ip:"+ip.getHostAddress());
        }
        String dns=System.getenv("DTPRO_TLS_DNS");
        if(dns!=null && dns.matches("[a-zA-Z0-9.-]+"))san.add("dns:"+dns);
        return san;
    }
    private static void generate(Path store,Path key,Set<String> san,boolean renew)throws IOException{
        String bin=System.getProperty("os.name").startsWith("Windows")?"keytool.exe":"keytool";
        var args=new ArrayList<String>();
        args.add(Path.of(System.getProperty("java.home"),"bin",bin).toString());
        if(renew)args.add("-selfcert");
        else Collections.addAll(args,"-genkeypair","-keyalg","EC","-groupname","secp256r1");
        Collections.addAll(args,"-alias","dtpro","-validity","825",
            "-dname","CN=DTPRO Social","-ext","SAN="+String.join(",",san),"-ext","EKU=serverAuth",
            "-storetype","PKCS12","-keystore",store.toString(),"-storepass:file",key.toString());
        var job=new ProcessBuilder(args).redirectErrorStream(true).start();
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
