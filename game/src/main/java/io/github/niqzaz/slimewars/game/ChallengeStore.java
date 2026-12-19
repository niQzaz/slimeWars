package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.challenge.*;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.zip.CRC32;

/** One atomic file per code: no expiration, no shared-slot overwrite, corruption isolated. */
final class ChallengeStore {
    private final Path directory;
    private final Map<ChallengeSpec,ChallengeAttempt> attempts=new HashMap<>();
    private final Set<ChallengeSpec> blocked=new HashSet<>(), missing=new HashSet<>();
    private final List<ChallengeSpec> recent=new ArrayList<>();
    private final List<ChallengeSpec> view=Collections.unmodifiableList(recent);
    private boolean archiveBlocked;
    private String warning="";
    ChallengeStore(Path directory){
        this.directory=directory;
        try{
            if(Files.exists(directory)){
                try(var files=Files.list(directory)){
                    files.filter(p->p.getFileName().toString().endsWith(".run"))
                        .sorted(Comparator.comparingLong(ChallengeStore::modified).reversed().thenComparing(Path::toString))
                        .forEach(p->{try{String name=p.getFileName().toString();recent.add(specFromName(name.substring(0,name.length()-4)));}catch(RuntimeException ignored){}});
                }
            }
        }catch(IOException|RuntimeException e){archiveBlocked=true;warning="Challenge archive unavailable; original preserved.";}
    }
    private static long modified(Path p){try{return Files.getLastModifiedTime(p).toMillis();}catch(IOException e){return 0;}}
    List<ChallengeSpec> recent(){return view;}
    private static String fileKey(ChallengeSpec spec){
        StringBuilder b=new StringBuilder(52);
        for(char c:spec.code().toCharArray())b.append(Character.forDigit(c>>>4,16)).append(Character.forDigit(c&15,16));
        return b.toString();
    }
    private static ChallengeSpec specFromName(String name){
        if(name.length()!=52)throw new IllegalArgumentException("Invalid challenge file");
        StringBuilder b=new StringBuilder(26);
        for(int i=0;i<name.length();i+=2){
            int a=Character.digit(name.charAt(i),16),c=Character.digit(name.charAt(i+1),16);
            if(a<0||c<0)throw new IllegalArgumentException("Invalid challenge file");
            b.append((char)(a*16+c));
        }
        ChallengeSpec spec=ChallengeSpec.decode(b.toString());
        if(!fileKey(spec).equals(name))throw new IllegalArgumentException("Invalid challenge file");
        return spec;
    }
    private Path path(ChallengeSpec spec){return directory.resolve(fileKey(spec)+".run");}
    ChallengeAttempt get(ChallengeSpec spec){
        if(archiveBlocked||blocked.contains(spec)||missing.contains(spec))return null;
        if(attempts.containsKey(spec))return attempts.get(spec);
        Path file=path(spec);
        try{
            if(!Files.exists(file)){missing.add(spec);return null;}
            if(Files.size(file)>4096)throw new IOException("Oversized checkpoint");
            String s=new String(Files.readAllBytes(file),StandardCharsets.UTF_8);int split=s.lastIndexOf('\n');
            if(split<0||!checksum(s.substring(0,split)).equals(s.substring(split+1)))throw new IOException("Checksum mismatch");
            ChallengeAttempt a=ChallengeAttempt.decode(s.substring(0,split));
            if(!a.spec().equals(spec))throw new IOException("Wrong identity");
            attempts.put(spec,a);return a;
        }catch(IOException|RuntimeException e){blocked.add(spec);warning="Challenge save unavailable; original preserved.";return null;}
    }
    boolean blocked(ChallengeSpec spec){get(spec);return archiveBlocked||blocked.contains(spec);}
    String warning(){return warning;}
    void clearWarning(){warning="";}
    boolean save(ChallengeAttempt attempt){
        ChallengeSpec spec=attempt.spec();
        missing.remove(spec);
        if(blocked(spec))return false;
        Path temp=null;
        try{
            Files.createDirectories(directory);
            temp=Files.createTempFile(directory,"challenge-",".tmp");
            String data=attempt.encode();
            Files.write(temp,(data+"\n"+checksum(data)).getBytes(StandardCharsets.UTF_8));
            try(FileChannel channel=FileChannel.open(temp,StandardOpenOption.WRITE)){channel.force(true);}
            Files.move(temp,path(spec),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
            missing.remove(spec);attempts.put(spec,attempt);recent.remove(spec);recent.add(0,spec);warning="";return true;
        }catch(IOException|RuntimeException e){warning="Challenge could not be saved. Try again.";return false;}
        finally{if(temp!=null)try{Files.deleteIfExists(temp);}catch(IOException ignored){}}
    }
    private static String checksum(String s){CRC32 crc=new CRC32();crc.update(s.getBytes(StandardCharsets.UTF_8));return Long.toHexString(crc.getValue());}
}
