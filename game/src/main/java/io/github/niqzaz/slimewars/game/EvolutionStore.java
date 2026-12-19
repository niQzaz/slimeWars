package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.evolution.EvolutionRun;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.channels.FileChannel;
import java.util.zip.CRC32;

/** Separate, checksummed atomic checkpoint. Failed writes leave the previous run intact. */
final class EvolutionStore {
    private final Path file;
    private EvolutionRun run;
    private boolean unreadable;
    private String warning="";
    EvolutionStore(Path file){
        this.file=file;
        try{
            if(Files.exists(file)){
                if(Files.size(file)>1024)throw new IOException("Oversized checkpoint");
                String s=new String(Files.readAllBytes(file),StandardCharsets.UTF_8);
                int split=s.lastIndexOf('\n');
                if(split<0||!checksum(s.substring(0,split)).equals(s.substring(split+1)))throw new IOException("Checksum mismatch");
                run=EvolutionRun.decode(s.substring(0,split));
            }
        }catch(IOException|RuntimeException e){unreadable=true;warning="Run save unavailable; original preserved.";}
    }
    EvolutionRun run(){return run;}
    String warning(){return warning;}
    boolean blocked(){return unreadable;}
    boolean save(EvolutionRun next){
        if(unreadable)return false;
        Path temp=null;
        try{
            Files.createDirectories(file.toAbsolutePath().getParent());
            temp=Files.createTempFile(file.toAbsolutePath().getParent(),"evolution-",".tmp");
            String data=next.encode();
            Files.write(temp,(data+"\n"+checksum(data)).getBytes(StandardCharsets.UTF_8));
            try(FileChannel channel=FileChannel.open(temp,StandardOpenOption.WRITE)){channel.force(true);}
            Files.move(temp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
            run=next;warning="";return true;
        }catch(IOException|RuntimeException e){
            warning="Run could not be saved. Try again.";
            return false;
        }finally{if(temp!=null)try{Files.deleteIfExists(temp);}catch(IOException ignored){}}
    }
    private static String checksum(String s){
        CRC32 crc=new CRC32();crc.update(s.getBytes(StandardCharsets.UTF_8));return Long.toHexString(crc.getValue());
    }
}
