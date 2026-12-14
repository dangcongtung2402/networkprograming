package com.dituvippro.demo;

import java.nio.file.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Windows/XAMPP local demo. Uses a separate data directory and loopback ports. */
public final class DemoLauncher {
    private static final Path mysql=Path.of(System.getenv().getOrDefault("DTPRO_MYSQL_BIN","C:\\xampp\\mysql\\bin"));
    private static final Path here=Path.of("").toAbsolutePath();
    private static final String javaExe=Path.of(System.getProperty("java.home"),"bin","java.exe").toString();
    private static final String cp=Arrays.stream(System.getProperty("java.class.path").split(";"))
        .map(s->Path.of(s).toAbsolutePath().toString()).collect(java.util.stream.Collectors.joining(";"));
    private static Process start(Path dir,String log,String... args)throws Exception{
        return new ProcessBuilder(args).directory(dir.toFile()).redirectErrorStream(true)
            .redirectOutput(dir.resolve(log).toFile()).start();
    }
    private static void waitFor(Process p,Path log,String text)throws Exception{
        for(int i=0;i<240;i++){
            if(!p.isAlive())break;
            if(Files.exists(log) && new String(Files.readAllBytes(log),javaCharset()).contains(text))return;
            Thread.sleep(125);
        }
        throw new IllegalStateException("Check "+log);
    }
    private static java.nio.charset.Charset javaCharset(){return java.nio.charset.StandardCharsets.ISO_8859_1;}
    private static void stop(Process p)throws Exception{
        if(p==null || !p.isAlive())return;
        p.destroy();p.waitFor(5,TimeUnit.SECONDS);
    }
    public static void main(String[] args)throws Exception{
        boolean verify=args.length==1 && args[0].equals("--verify");
        Path dir=here.resolve(verify?"target/phase/validation":".dtpro-demo");
        Path db=dir.resolve("mariadb"),key=dir.resolve(".demo-key");
        Files.createDirectories(dir);
        int mysqlPort=verify?33839:33838,serverPort=verify?53839:53838;
        if(!Files.exists(mysql.resolve("mysqld.exe")))throw new IllegalStateException("Set DTPRO_MYSQL_BIN to MariaDB bin.");
        for(int port:List.of(mysqlPort,serverPort)){
            try(ServerSocket probe=new ServerSocket(port,1,InetAddress.getByName("127.0.0.1"))){}
        }
        if(!Files.exists(db)){
            String token=UUID.randomUUID().toString().replace("-","");
            Files.writeString(key,token,StandardOpenOption.CREATE_NEW);
            Process init=start(dir,"init.log",mysql.resolve("mysql_install_db.exe").toString(),"--datadir="+db,"--port="+mysqlPort,"--password="+token);
            if(init.waitFor()!=0)throw new IllegalStateException("Check "+dir.resolve("init.log"));
        }
        String secret=Files.readString(key).strip();
        Process database=null,server=null;
        try{
            database=start(dir,"mysql.log",mysql.resolve("mysqld.exe").toString(),"--no-defaults","--datadir="+db,
                "--port="+mysqlPort,"--bind-address=127.0.0.1","--console");
            waitFor(database,dir.resolve("mysql.log"),"ready for connections");
            var builder=new ProcessBuilder(javaExe,"-Ddtpro.test="+verify,"-cp",cp,DemoServer.class.getName(),""+mysqlPort,""+serverPort)
                .directory(dir.toFile()).redirectErrorStream(true).redirectOutput(dir.resolve("server.log").toFile());
            builder.environment().put("DT_DEMO_DB_PASSWORD",secret);
            server=builder.start();
            waitFor(server,dir.resolve("server.log"),"READY DTPRO DEMO");
            String trust="-Ddtpro.cert="+dir.resolve("server-data/tls/dtpro.cer");
            int exit;
            if(verify){
                exit=new ProcessBuilder(javaExe,trust,"-cp",cp,CheckFlows.class.getName(),""+serverPort).inheritIO().start().waitFor();
            }else{
                System.out.println("DTPRO Demo  |  127.0.0.1:53838  |  hoangnam  /  DtDemo21!");
                exit=new ProcessBuilder(javaExe,trust,"-Ddtpro.host=127.0.0.1:53838","-Ddtpro.preferences=dtpro/local-demo","-cp",cp,
                        "com.dituvippro.client.ClientApplication").inheritIO().start().waitFor();
            }
            if(exit!=0)throw new IllegalStateException("DTPRO process exited with "+exit);
        }finally{
            stop(server);
            if(database!=null && database.isAlive()){
                var admin=new ProcessBuilder(mysql.resolve("mysqladmin.exe").toString(),"--no-defaults","-h127.0.0.1","-P"+mysqlPort,"-uroot","shutdown");
                admin.environment().put("MYSQL_PWD",secret);
                admin.start().waitFor(5,TimeUnit.SECONDS);
                database.waitFor(8,TimeUnit.SECONDS);
                stop(database);
            }
        }
    }
}
