package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.mastery.MasteryProfile;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.channels.FileChannel;
import java.util.zip.CRC32;

/** Independently versioned profile and transfer; previous campaign codes remain identical. */
final class MasteryStore {
    static final String PREFIX="SLIME-MASTERY-1:";
    private final Path file;
    private MasteryProfile profile=new MasteryProfile();
    private boolean blocked,dirty;
    private String warning="";
    MasteryStore(Path file){
        this.file=file;
        try {
            if(Files.exists(file)){
                if(Files.size(file)>1024)throw new IOException("Oversized profile");
                profile=decodeCode(new String(Files.readAllBytes(file),StandardCharsets.UTF_8));
            }
        }catch(IOException|RuntimeException e){blocked=true;warning="Profile unavailable; original preserved.";}
    }
    MasteryProfile profile(){return profile;}
    boolean blocked(){return blocked;}
    String warning(){return warning;}
    /** Monotonic observations remain in memory for a retry if disk is temporarily unavailable. */
    void observe(MasteryProfile value){
        if(blocked)return;
        MasteryProfile next=profile.merge(value);
        if(!next.equals(profile)){profile=next;dirty=true;}
        if(dirty&&write(profile)){dirty=false;warning="";}
    }
    String exportCode(){return blocked?null:encodeCode(profile);}
    enum ImportResult { IMPORTED, UNCHANGED, INVALID, UNAVAILABLE, WRITE_FAILED }
    ImportResult importCode(String code){
        if(blocked)return ImportResult.UNAVAILABLE;
        MasteryProfile incoming;
        try{incoming=decodeCode(code);}catch(RuntimeException e){return ImportResult.INVALID;}
        MasteryProfile merged=profile.merge(incoming);
        if(merged.equals(profile)&&!dirty)return ImportResult.UNCHANGED;
        if(!write(merged))return ImportResult.WRITE_FAILED;
        profile=merged;dirty=false;warning="";return ImportResult.IMPORTED;
    }
    static String encodeCode(MasteryProfile p){String data=p.encode();return PREFIX+checksum(data)+":"+data;}
    static MasteryProfile decodeCode(String code){
        if(code==null||code.length()>1024)throw new IllegalArgumentException("Invalid profile code");
        String value=code.trim();
        if(!value.startsWith(PREFIX))throw new IllegalArgumentException("Invalid profile code");
        int split=value.indexOf(':',PREFIX.length());
        if(split<0)throw new IllegalArgumentException("Invalid profile code");
        String data=value.substring(split+1);
        if(!checksum(data).equals(value.substring(PREFIX.length(),split)))throw new IllegalArgumentException("Checksum mismatch");
        return MasteryProfile.decode(data);
    }
    private boolean write(MasteryProfile value){
        Path temp=null;
        try{
            Path folder=file.toAbsolutePath().getParent();
            Files.createDirectories(folder);
            temp=Files.createTempFile(folder,"mastery-",".tmp");
            Files.write(temp,encodeCode(value).getBytes(StandardCharsets.UTF_8));
            try(FileChannel channel=FileChannel.open(temp,StandardOpenOption.WRITE)){channel.force(true);}
            Files.move(temp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
            return true;
        }catch(IOException|RuntimeException e){warning="Profile could not be saved. Try again.";return false;}
        finally{if(temp!=null)try{Files.deleteIfExists(temp);}catch(IOException ignored){}}
    }
    private static String checksum(String value){CRC32 crc=new CRC32();crc.update(value.getBytes(StandardCharsets.UTF_8));return Long.toHexString(crc.getValue());}
}
