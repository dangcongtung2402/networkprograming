package com.dituvippro.protocol;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import javax.net.ssl.SSLHandshakeException;
import javax.net.ssl.SSLSocket;
import java.net.*;
import java.nio.file.*;
import java.security.cert.*;
import java.util.Set;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

class SecureTransportTest {
    @TempDir Path dir;

    private X509Certificate certificate() throws Exception {
        try(var input=Files.newInputStream(dir.resolve("dtpro.cer"))){
            return (X509Certificate)CertificateFactory.getInstance("X.509").generateCertificate(input);
        }
    }

    @Test void newAddressKeepsTheKeyAndExistingNamesAndStillRequiresAnExactPin() throws Exception {
        var loopback=InetAddress.getByName("127.0.0.1");
        var original=Set.of("dns:localhost","ip:192.168.104.2","ip:0:0:0:0:0:0:0:1");
        var changed=Set.of("ip:127.0.0.1","ip:10.157.211.180");
        var oldPin=dir.resolve("old.cer");
        String prior=System.getProperty("dtpro.cert");
        try {
            System.setProperty("dtpro.cert",dir.resolve("dtpro.cer").toString());
            X509Certificate before;
            try(var first=SecureTransport.listen(0,loopback,dir,original)){
                before=certificate();
                Files.copy(dir.resolve("dtpro.cer"),oldPin);
                assertThrows(SSLHandshakeException.class,()->handshake(first));
                assertThrows(BindException.class,()->{
                    try(var ignored=SecureTransport.listen(first.getLocalPort(),loopback,dir,changed)){}
                });
                assertEquals(before,certificate());
            }
            X509Certificate after;
            try(var second=SecureTransport.listen(0,loopback,dir,changed)){
                after=certificate();
                assertNotEquals(before,after);
                assertEquals(before.getPublicKey(),after.getPublicKey());
                var names=after.getSubjectAlternativeNames();
                for(String name:new String[]{"localhost","192.168.104.2","10.157.211.180","127.0.0.1"})
                    assertTrue(names.stream().anyMatch(entry->name.equals(entry.get(1))));
                handshake(second);
                System.setProperty("dtpro.cert",oldPin.toString());
                assertThrows(SSLHandshakeException.class,()->handshake(second));
            }
            try(var third=SecureTransport.listen(0,loopback,dir,original)){
                assertEquals(after,certificate());
            }
        } finally {
            if(prior==null)System.clearProperty("dtpro.cert");
            else System.setProperty("dtpro.cert",prior);
        }
    }

    private void handshake(ServerSocket server) throws Exception {
        server.setSoTimeout(6000);
        var peer=new FutureTask<Void>(()->{
            try(var socket=(SSLSocket)server.accept()){
                socket.setSoTimeout(6000);
                socket.startHandshake();
            }catch(SSLHandshakeException expected){ /* rejected by client */ }
            return null;
        });
        Thread.startVirtualThread(peer);
        try(var client=SecureTransport.connect("127.0.0.1",server.getLocalPort())){
            assertTrue(client.getSession().getProtocol().startsWith("TLSv1."));
        } finally {peer.get(8,TimeUnit.SECONDS);}
    }
}
