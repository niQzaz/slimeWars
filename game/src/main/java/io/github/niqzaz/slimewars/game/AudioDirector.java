package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Disposable;
import java.util.EnumMap;

/** One streaming music voice and bounded, short effects. Missing audio never blocks a battle. */
final class AudioDirector implements Disposable {
    private final EnumMap<SoundCue,Sound> sounds=new EnumMap<>(SoundCue.class);
    private final AudioRateLimiter limiter=new AudioRateLimiter();
    private Music music;
    private PresentationSettings settings=PresentationSettings.DEFAULT;
    private boolean foreground=true;
    AudioDirector(){
        if(Gdx.audio==null)return;
        try{
            music=Gdx.audio.newMusic(asset("garden-loop"));
            music.setLooping(true);music.setVolume(.20f);
        }catch(RuntimeException failure){Gdx.app.log("Audio","Music unavailable",failure);}
        for(SoundCue cue:SoundCue.values()){
            try{sounds.put(cue,Gdx.audio.newSound(asset(cue.asset)));}
            catch(RuntimeException failure){Gdx.app.log("Audio","Cue unavailable: "+cue.asset,failure);}
        }
    }
    private static FileHandle asset(String name){
        String path="audio/"+name+".ogg";
        // Android MediaPlayer/SoundPool need a native AssetFileDescriptor; desktop reads a JAR resource.
        return Gdx.app.getType()==Application.ApplicationType.Android?Gdx.files.internal(path):Gdx.files.classpath(path);
    }
    void apply(PresentationSettings options){
        settings=options;
        if(!settings.effects())stopSounds();
        syncMusic();
    }
    private void syncMusic(){
        if(music==null)return;
        try{
            if(foreground&&settings.music()){if(!music.isPlaying())music.play();}
            else music.pause();
        }catch(RuntimeException failure){Gdx.app.log("Audio","Music playback unavailable",failure);}
    }
    void play(SoundCue cue){
        if(cue==null||!foreground||!settings.effects())return;
        Sound effect=sounds.get(cue);
        if(effect==null||!limiter.allow(cue,System.nanoTime()))return;
        try{
            effect.stop(); // At most one active voice per event type, at most nine voices.
            effect.play(cue.volume);
        }catch(RuntimeException failure){Gdx.app.log("Audio","Playback unavailable",failure);}
    }
    private void stopSounds(){for(Sound sound:sounds.values())try{sound.stop();}catch(RuntimeException ignored){}}
    void pause(){foreground=false;stopSounds();syncMusic();}
    void resume(){foreground=true;limiter.reset();syncMusic();}
    @Override public void dispose(){
        pause();for(Sound sound:sounds.values())sound.dispose();sounds.clear();
        if(music!=null){music.dispose();music=null;}
    }
}
