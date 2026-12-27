package io.github.niqzaz.slimewars.campaign;

import io.github.niqzaz.slimewars.model.*;

/** Optional tactical guidance from observed state; no extra win conditions or troop grants. */
public final class AdvancedMissionGuide {
    private AdvancedMissionGuide() {}
    public static TutorialGuide.Hint hint(CampaignLevel level, GameWorld world) {
        return switch (level) {
            case ROOTWORKS -> capture(world,BaseRole.NURSERY,"Grow your reserve","Nurseries produce 35% more at the same level.");
            case SHELL_PASS -> capture(world,BaseRole.FORTRESS,"Break the shield","Fortresses absorb every third enemy slime. Send a larger force.");
            case CURRENT_GATE -> relay(world);
            case MYCELIAL_SIEGE -> network(world);
            case AMBER_BREACH,BIFURCATED_FRONT,CITADEL_BREACH -> gates(world);
            case FLOODED_FLANK -> capture(world,BaseRole.NURSERY,"Grow your reserve","Secure the nursery and protect your exposed relay.");
            default -> null;
        };
    }

    private static TutorialGuide.Hint capture(GameWorld world,BaseRole role,String title,String detail) {
        Base target=null;
        for(Base base:world.getBases())if(base.getRole()==role&&base.getOwner()!=Faction.PLAYER) {
            if(target==null||base.getGarrison()<target.getGarrison())target=base;
        }
        return target==null?new TutorialGuide.Hint("Press the advantage","Reinforce your front, then finish the rival.",0,0):toward(world,target,title,detail);
    }

    private static TutorialGuide.Hint relay(GameWorld world) {
        Base source=world.getBase(1),target=world.getBase(2);
        if(source.getOwner()!=Faction.PLAYER||target.getOwner()!=Faction.PLAYER)
            return capture(world,BaseRole.RELAY,"Recover a relay","Capture a relay and connect it to a friendly base.");
        LivingTrail trail=world.getTrail(1,2);
        boolean marching=world.getArmies().stream().anyMatch(a->a.getOwner()==Faction.PLAYER&&a.getSourceBaseId()==1&&a.getTargetBaseId()==2);
        if(marching&&(trail==null||trail.level()<LivingTrail.MAX_LEVEL))
            return new TutorialGuide.Hint("Let the waves arrive","Wait for the last wave to arrive.",0,0);
        if(trail==null)return new TutorialGuide.Hint("Create a relay route","Send at least 2 slimes from relay 1 to base 2.",1,2);
        if(trail.level()<LivingTrail.MAX_LEVEL)return new TutorialGuide.Hint("Strengthen your route","Send 6+ slimes again; let the wave finish before expiry.",1,2);
        return new TutorialGuide.Hint("Use your tier III route","Relay routes last 16/20/24 s. Send reinforcements to the front.",1,2);
    }

    private static TutorialGuide.Hint network(GameWorld world) {
        Base threatened=null; int highest=0;
        for(Base b:world.getBases())if(b.getOwner()==Faction.PLAYER) {
            int importance=world.networkImportance(b.getId());
            if(importance>highest&&world.getArmies().stream().anyMatch(a->a.getOwner()==Faction.ENEMY&&a.getTargetBaseId()==b.getId())){
                highest=importance;threatened=b;
            }
        }
        if(threatened!=null)return toward(world,threatened,"Defend the junction","Losing a hub destroys every trail attached to it.");
        Base hub=null; highest=0;
        for(Base b:world.getBases())if(b.getOwner()==Faction.ENEMY) {
            int importance=world.networkImportance(b.getId());
            if(importance>highest){highest=importance;hub=b;}
        }
        if(hub!=null)return toward(world,hub,"Sever the rival network","Capture the connected hub to break its incoming and outgoing routes.");
        return capture(world,BaseRole.RELAY,"Build a living network","Secure relays and link friendly bases; protect the junctions.");
    }

    private static TutorialGuide.Hint gates(GameWorld world) {
        for (Border.Gate gate:world.border().gates()) {
            Base near=world.getBase(gate.leftId()), far=world.getBase(gate.rightId());
            if(near.getOwner()!=Faction.PLAYER)
                return toward(world,near,"Recover the post","Recover your gate post before crossing.");
            if(far.getOwner()==Faction.PLAYER)continue;
            long need=far.rawForDamage(far.getGarrison()+5);
            if(near.getGarrison()>=need)
                return new TutorialGuide.Hint("Cross the gate","Send a separate order between the facing posts.",near.getId(),far.getId());
            return toward(world,near,"Supply the gate","Reinforce the near post, then cross with a separate order.");
        }
        for(Base target:world.getBases())if(target.getOwner()!=Faction.PLAYER)
            for(Base source:world.getBases())if(source.getOwner()==Faction.PLAYER&&source.getGarrison()>1&&world.canMarch(source,target))
                return new TutorialGuide.Hint("Secure the far bank","Use the captured post to attack the rival rear.",source.getId(),target.getId());
        return new TutorialGuide.Hint("Press the advantage","Reinforce your front, then finish the rival.",0,0);
    }

    private static TutorialGuide.Hint toward(GameWorld world,Base target,String title,String detail) {
        Base source=null;
        for(Base b:world.getBases())if(world.canMarch(b,target)&&b.getOwner()==Faction.PLAYER&&b.getGarrison()>1) {
            if(source==null||b.getPosition().distanceTo(target.getPosition())<source.getPosition().distanceTo(target.getPosition()))source=b;
        }
        return new TutorialGuide.Hint(title,detail,source==null?0:source.getId(),target.getId());
    }
}
