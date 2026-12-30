package io.github.niqzaz.slimewars.campaign;

import io.github.niqzaz.slimewars.match.BattleSession;
import io.github.niqzaz.slimewars.match.DispatchShare;
import io.github.niqzaz.slimewars.model.*;
import java.util.Comparator;
import java.util.List;

/** Read-only lesson state for one match. Hints never gate orders, mutate the
 * world, affect the clock or add a new win condition. */
public final class TutorialGuide {
    public enum Cue { NONE, ROUTE, SHARE_QUARTER, SHARE_ALL, BASE, GROUP }
    public record Hint(String title,String detail,int sourceId,int targetId,Cue cue,int viaId) {
        public Hint(String title,String detail,int sourceId,int targetId) {
            this(title,detail,sourceId,targetId,Cue.ROUTE,0);
        }
    }
    private final CampaignLevel level;
    private boolean captured, usedQuarterBoost, upgraded, grouped;
    public TutorialGuide(){this(CampaignLevel.FIRST_CONTACT);}
    public TutorialGuide(CampaignLevel level) {
        if(!supports(level))throw new IllegalArgumentException("No onboarding lesson for this mission");
        this.level=level;
    }
    public static boolean supports(CampaignLevel level){
        return level==CampaignLevel.FIRST_CONTACT||level==CampaignLevel.SPLIT_STREAM;
    }
    /** Actual successful dispatches, not UI touches or attempted commands. */
    public void onAction(BattleSession.Action action,BattleSession session) {
        if(action==BattleSession.Action.GROUP_SENT||action==BattleSession.Action.GROUP_SENT_BOOSTED)grouped=true;
        if((action==BattleSession.Action.SENT_BOOSTED||action==BattleSession.Action.GROUP_SENT_BOOSTED)
            && session.getShare()==DispatchShare.QUARTER
            && session.getWorld().getBase(2).getOwner()==Faction.PLAYER)usedQuarterBoost=true;
    }
    /** Called even while hints are hidden so re-enabling them resumes the correct step. */
    public Hint hint(BattleSession session) {
        GameWorld world=session.getWorld();
        if(level==CampaignLevel.SPLIT_STREAM)return groupHint(world);
        Base mid=world.getBase(2),start=world.getBase(1),enemy=world.getBase(3);
        captured|=mid.getOwner()==Faction.PLAYER;
        upgraded|=world.getBases().stream().anyMatch(b->b.getOwner()==Faction.PLAYER&&b.getLevel().getNumber()>1);
        if(!captured){
            if(marching(world,2))return plain("1/4  Capture a neutral base","Wait until the waves capture the base.");
            return new Hint("1/4  Capture a neutral base","Drag 1 to 2, or tap 1 then 2.",1,2);
        }
        if(!usedQuarterBoost){
            if(mid.getOwner()!=Faction.PLAYER)
                return new Hint("2/4  Restore the link","Recapture the center to reconnect your bases.",1,2);
            if(session.getShare()!=DispatchShare.QUARTER)
                return new Hint("2/4  Choose the dispatch size","Open SEND and choose 25%.",0,0,Cue.SHARE_QUARTER,0);
            if(world.hasTrail(Faction.PLAYER,1,2)) {
                if(start.getGarrison()==0)return plain("2/4  Use a living trail","Wait for your base to produce more slimes.");
                return new Hint("2/4  Use a living trail","Send 1 to 2 again: the trail speeds up your army.",1,2);
            }
            if(marching(world,2))return plain("2/4  Create a living trail","Wait for the last wave to arrive.");
            if(session.sendSizeFrom(start)<2)return plain("2/4  Create a living trail","Wait for at least 2 slimes in the outgoing army.");
            return new Hint("2/4  Create a living trail","Reinforce 2 from 1 to create a fresh trail.",1,2);
        }
        if(!upgraded){
            Base building=world.getBases().stream().filter(b->b.getOwner()==Faction.PLAYER&&b.isConstructing()).findFirst().orElse(null);
            if(building!=null)return new Hint("3/4  Upgrade a base","Wait for construction to finish (3.5 s).",building.getId(),building.getId(),Cue.BASE,0);
            Base source=strongest(world);
            if(source==null)return plain("3/4  Upgrade a base","Recover a friendly base first.");
            if(!source.canUpgrade(Faction.PLAYER))
                return new Hint("3/4  Upgrade a base","Wait until a base has 15 slimes to invest.",source.getId(),source.getId(),Cue.BASE,0);
            return new Hint("3/4  Upgrade a base","Tap the same friendly base twice. Cost: 15 slimes.",source.getId(),source.getId(),Cue.BASE,0);
        }
        if(marching(world,3))return plain("4/4  Defeat the rival","Wait for the attack to resolve; send more if needed.");
        Base strongest=strongest(world);
        if(strongest==null||enemy.getOwner()==Faction.PLAYER)return plain("4/4  Defeat the rival","Capture all rival bases.");
        if(session.sendSizeFrom(strongest)<=enemy.getGarrison()&&session.getShare()!=DispatchShare.ALL)
            return new Hint("4/4  Defeat the rival","Choose a larger share for the final attack.",0,0,Cue.SHARE_ALL,0);
        if(session.sendSizeFrom(strongest)<=enemy.getGarrison())
            return plain("4/4  Defeat the rival","Build up your reserve, then attack the rival.");
        return new Hint("4/4  Defeat the rival","Send a stronger army to the coral base.",strongest.getId(),3);
    }
    private Hint groupHint(GameWorld world){
        if(grouped)return plain("Group order successful","Keep expanding and capture all rival bases.");
        List<Base> owned=world.getBases().stream().filter(b->b.getOwner()==Faction.PLAYER&&b.getGarrison()>0).collect(java.util.stream.Collectors.toList());
        if(owned.size()<2)return plain("Combine your forces","Capture a second base to send a group.");
        Base a=owned.get(0),b=owned.get(1);
        Base target=world.getBases().stream().filter(t->t.getOwner()!=Faction.PLAYER)
            .min(Comparator.comparingDouble(t->b.getPosition().distanceTo(t.getPosition()))).orElse(null);
        if(target==null)return plain("Combine your forces","Capture all rival bases.");
        return new Hint("Combine your forces","Hold and drag across both mint bases, then release on the target.",a.getId(),target.getId(),Cue.GROUP,b.getId());
    }
    private static Base strongest(GameWorld world){
        return world.getBases().stream().filter(b->b.getOwner()==Faction.PLAYER)
            .max(Comparator.comparingInt(Base::getGarrison)).orElse(null);
    }
    private static boolean marching(GameWorld world,int target){
        return world.getArmies().stream().anyMatch(a->a.getOwner()==Faction.PLAYER&&a.getTargetBaseId()==target);
    }
    private static Hint plain(String title,String detail){return new Hint(title,detail,0,0,Cue.NONE,0);}
}
