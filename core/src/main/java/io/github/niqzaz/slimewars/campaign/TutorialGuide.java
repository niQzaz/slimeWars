package io.github.niqzaz.slimewars.campaign;

import io.github.niqzaz.slimewars.match.BattleSession;
import io.github.niqzaz.slimewars.model.*;

/** Non-blocking, reactive guidance. Never grants troops or overrides commands. */
public final class TutorialGuide {
    public record Hint(String title,String detail,int sourceId,int targetId) {}
    private boolean usedBoost;
    public void onAction(BattleSession.Action action) {
        if(action==BattleSession.Action.SENT_BOOSTED||action==BattleSession.Action.GROUP_SENT_BOOSTED) usedBoost=true;
    }
    public Hint hint(GameWorld world) {
        Base mid=world.getBase(2);
        boolean marching=world.getArmies().stream().anyMatch(a->a.getOwner()==Faction.PLAYER&&a.getTargetBaseId()==2);
        if(mid.getOwner()!=Faction.PLAYER) return new Hint("1/3  Capture the free nest",
            marching?"Watch your waves arrive.":"Drag mint 1 to grey 2. Tap-tap also works.",1,2);
        if(!usedBoost) {
            if(world.hasTrail(Faction.PLAYER,1,2)) return new Hint("2/3  Ride the living trail",
                "Send 1 to 2 again while the trail is active.",1,2);
            return new Hint("2/3  Create a living trail",
                marching?"Wait for the last wave to arrive.":"Send 1 to 2 to renew the route.",1,2);
        }
        return new Hint("3/3  Defeat the rival",
            "Tap a selected tower again to upgrade, or attack coral 3.",2,3);
    }
}
