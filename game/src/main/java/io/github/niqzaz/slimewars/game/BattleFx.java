package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.model.*;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/** Observe committed game state, coalesce wave events and keep at most one visual per base. */
final class BattleFx {
    enum Kind {
        REINFORCE(.36,1,SoundCue.REINFORCE), IMPACT(.32,1,SoundCue.IMPACT),
        UPGRADE(1.05,2,SoundCue.UPGRADE), CAPTURE(.86,3,SoundCue.CAPTURE);
        final double duration;
        final int priority;
        final SoundCue sound;
        Kind(double duration,int priority,SoundCue sound){this.duration=duration;this.priority=priority;this.sound=sound;}
    }
    record Cue(int baseId,Position position,Faction faction,Kind kind,double started){
        double progress(double clock){return Math.max(0,Math.min(1,(clock-started)/kind.duration));}
    }
    private record Seen(long arrival,long ownership,int level,Faction owner){
        static Seen of(Base b){return new Seen(b.getArrivalSerial(),b.getOwnershipRevision(),b.getLevel().getNumber(),b.getOwner());}
    }
    private final Map<Integer,Seen> seen=new HashMap<>();
    private final Map<Integer,Cue> cues=new HashMap<>();
    private GameWorld world;
    void reset(GameWorld world){
        this.world=world;seen.clear();cues.clear();
        for(Base base:world.getBases())seen.put(base.getId(),Seen.of(base));
    }
    SoundCue observe(GameWorld current,double clock){
        if(current!=world){reset(current);return null;}
        cues.values().removeIf(c->c.progress(clock)>=1);
        Kind best=null;
        for(Base base:current.getBases()){
            Seen old=seen.get(base.getId());
            if(old!=null && old.arrival()==base.getArrivalSerial() && old.ownership()==base.getOwnershipRevision()
                && old.level()==base.getLevel().getNumber() && old.owner()==base.getOwner())continue;
            Seen next=Seen.of(base);
            seen.put(base.getId(),next);
            if(old==null)continue;
            Kind kind=null;
            if(old.ownership()!=next.ownership())kind=Kind.CAPTURE;
            else if(next.level()>old.level())kind=Kind.UPGRADE;
            else if(next.arrival()!=old.arrival())kind=base.getLastArrivalFaction()==next.owner()?Kind.REINFORCE:Kind.IMPACT;
            if(kind==null)continue;
            Faction faction=kind==Kind.IMPACT?base.getLastArrivalFaction():next.owner();
            Cue active=cues.get(base.getId());
            if(active==null||kind==Kind.UPGRADE||kind.priority>=active.kind.priority)
                cues.put(base.getId(),new Cue(base.getId(),base.getPosition(),faction,kind,clock));
            if(best==null||kind.priority>best.priority)best=kind;
        }
        return best==null?null:best.sound;
    }
    Cue cueFor(int baseId){return cues.get(baseId);}
    Collection<Cue> active(){return cues.values();}
}
