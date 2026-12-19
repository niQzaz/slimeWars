package io.github.niqzaz.slimewars.ai;

import io.github.niqzaz.slimewars.command.SendArmyCommand;
import io.github.niqzaz.slimewars.match.LevelFactory;
import io.github.niqzaz.slimewars.model.*;
import java.util.Arrays;
import java.util.Locale;

/** Reproducible host-JVM decision CPU probe. Not a handset FPS or thermal measurement. */
public final class StrategicAiPerfProbe {
    public static void main(String[] args){
        run(24,6,300);
        run(300,72,100);
    }
    private static void run(int armies,int units,int samples){
        GameWorld world=LevelFactory.createSpecializedSkirmish(true);
        world.getBase(1).addUnits(armies*units);
        world.getBase(3).addUnits(armies*units);
        for(int i=0;i<armies;i++){
            boolean player=i%2==0;
            new SendArmyCommand(player?Faction.PLAYER:Faction.ENEMY,player?1:3,player?3:1,units).execute(world);
        }
        var settings=new EnemyAi.Settings(0,40,8,2,true).withStrategy();
        for(int i=0;i<50;i++)StrategicAi.choose(world,settings);
        long[] time=new long[samples];
        for(int i=0;i<samples;i++){
            long start=System.nanoTime();StrategicAi.choose(world,settings);time[i]=System.nanoTime()-start;
        }
        Arrays.sort(time);
        System.out.printf(Locale.ROOT,"%d armies x %d units, %d decisions: p50 %.3f ms, p95 %.3f ms, p99 %.3f ms, max %.3f ms%n",
            armies,units,samples,time[samples/2]/1e6,time[(int)(samples*.95)-1]/1e6,time[(int)(samples*.99)-1]/1e6,time[samples-1]/1e6);
    }
}
