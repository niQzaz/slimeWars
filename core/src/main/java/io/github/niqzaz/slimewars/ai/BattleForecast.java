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
    /** Hold-map planning only. Never project through a capture or past a truncated event list. */
    int availableAt(int wait) { return projectedSource(wait,0); }
    boolean safeDelayedDeparture(int wait,int units) { return projectedSource(wait,units) >= 0; }

    private int projectedSource(int wait, int departure) {
        if (!complete || wait > MAX_TICKS) return -1;
        Base copy = target.copyForForecast();
        int event = 0, end = departure == 0 ? wait : Math.max(wait,lastTick);
        for (int t = 1; t <= end; t++) {
            copy.produce(GameSimulation.FIXED_STEP_SECONDS);
            while (event < events.size() && events.get(event).tick() == t) {
                Arrival a = events.get(event++);
                CombatSystem.resolveWave(copy,a.owner(),a.units());
                if (copy.getOwner() != Faction.ENEMY) return -1;
            }
            if (t == wait && departure > 0) {
                if (copy.getGarrison() < departure) return -1;
                copy.removeUnits(departure);
            }
        }
        return copy.getGarrison();
    }

    /** First end-of-tick control after all visible and proposed waves on that tick.
     * Combat precedes the hold check, so an exact deadline arrival can still interrupt. */
    int captureTick(int first,double eta,int second,double eta2,int deadline) {
        if (!complete) return 0;
        int n = first == 0 ? 0 : Army.waveCountFor(first);
        int m = second == 0 ? 0 : Army.waveCountFor(second);
        int end = Math.min(deadline, MAX_TICKS);
        Base copy = target.copyForForecast();
        int event = 0, a = 0, b = 0;
        long ta = n == 0 ? Long.MAX_VALUE : DefenseForecast.arrivalTick(eta);
        long tb = m == 0 ? Long.MAX_VALUE : DefenseForecast.arrivalTick(eta2);
        for (int t = 1; t <= end; t++) {
            if (event == events.size() && a == n && b == m) break;
            copy.produce(GameSimulation.FIXED_STEP_SECONDS);
            while (event < events.size() && events.get(event).tick() == t) {
                Arrival e = events.get(event++);
                CombatSystem.resolveWave(copy,e.owner(),e.units());
            }
            if (t == ta) {
                CombatSystem.resolveWave(copy,Faction.ENEMY,first/n+(a<first%n?1:0));
                ta = ++a == n ? Long.MAX_VALUE : DefenseForecast.arrivalTick(eta+a*Army.WAVE_INTERVAL_SECONDS);
            }
            if (t == tb) {
                CombatSystem.resolveWave(copy,Faction.ENEMY,second/m+(b<second%m?1:0));
                tb = ++b == m ? Long.MAX_VALUE : DefenseForecast.arrivalTick(eta2+b*Army.WAVE_INTERVAL_SECONDS);
            }
            if (copy.getOwner() == Faction.ENEMY) return t;
        }
        return 0;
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
