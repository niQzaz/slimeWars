package io.github.niqzaz.slimewars.ai;

import io.github.niqzaz.slimewars.model.*;
import io.github.niqzaz.slimewars.simulation.CombatSystem;
import io.github.niqzaz.slimewars.simulation.GameSimulation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Bounded visible-order what-if simulation; mutations are confined to a detached base snapshot.
 * Existing arrivals on a tick always precede a hypothetical new order (later army ID).
 */
final class BattleForecast {
    static final int MAX_TICKS=360; // 18 s; all normal dispatches fit the board.
    static final int MAX_EVENTS=4096; // pathological in-flight counts fall back to waiting.
    record Arrival(long tick,long id,int wave,Faction owner,int units){}
    record Result(Faction owner,int garrison,int firstLossTick,boolean complete) {
        boolean holds(Faction expected){return complete&&owner==expected&&firstLossTick==0;}
    }
    private static final Comparator<Arrival> ORDER=Comparator.comparingLong(Arrival::tick)
        .thenComparingLong(Arrival::id).thenComparingInt(Arrival::wave);
    private final Base target;
    private final List<Arrival> events=new ArrayList<>();
    private boolean complete=true;
    private int lastTick;

    BattleForecast(GameWorld world,Base target) {
        this.target=target;
        outer: for(Army army:world.getArmies())if(army.getTargetBaseId()==target.getId()){
            for(int i=army.getResolvedWaves();i<army.getWaveCount();i++){
                long tick=DefenseForecast.arrivalTick(army.getSecondsUntilWaveArrival(i));
                if(tick>MAX_TICKS||events.size()>=MAX_EVENTS){complete=false;break outer;}
                events.add(new Arrival(tick,army.getId(),i,army.getOwner(),army.getWaveSize(i)));
                lastTick=Math.max(lastTick,(int)tick);
            }
        }
        events.sort(ORDER);
    }
    boolean hasArrivals(){return !events.isEmpty()||!complete;}
    Result baseline(){return project(0,0,0);}
    Result afterDeparture(int units){return project(units,0,0);}
    Result withReinforcement(int units,double eta){return project(0,units,eta);}

    /** Forecast only the known waves and the candidate; no assumptions about future player commands. */
    private Result project(int departure,int arrivalUnits,double eta){
        int waves=arrivalUnits==0?0:eta==0?1:Army.waveCountFor(arrivalUnits);
        long tail=waves==0?0:DefenseForecast.arrivalTick(eta+(waves-1)*Army.WAVE_INTERVAL_SECONDS);
        if(!complete||tail>MAX_TICKS)return new Result(target.getOwner(),target.getGarrison(),0,false);
        Base copy=target.copyForForecast();
        copy.removeUnits(departure);
        Faction initial=copy.getOwner();
        int end=Math.max(lastTick,(int)tail),event=0,wave=0,firstLoss=0;
        long next=waves==0?Long.MAX_VALUE:DefenseForecast.arrivalTick(eta);
        for(int t=1;t<=end;t++){
            copy.produce(GameSimulation.FIXED_STEP_SECONDS);
            while(event<events.size()&&events.get(event).tick()==t){
                Arrival a=events.get(event++);
                CombatSystem.resolveWave(copy,a.owner(),a.units());
                if(copy.getOwner()!=initial&&firstLoss==0)firstLoss=t;
            }
            while(wave<waves&&next==t){
                CombatSystem.resolveWave(copy,Faction.ENEMY,arrivalUnits/waves+(wave<arrivalUnits%waves?1:0));
                if(copy.getOwner()!=initial&&firstLoss==0)firstLoss=t;
                wave++;
                next=wave==waves?Long.MAX_VALUE:DefenseForecast.arrivalTick(eta+wave*Army.WAVE_INTERVAL_SECONDS);
            }
        }
        return new Result(copy.getOwner(),copy.getGarrison(),firstLoss,true);
    }
}
