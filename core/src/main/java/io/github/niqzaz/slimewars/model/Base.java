package io.github.niqzaz.slimewars.model;

import java.util.Objects;
import io.github.niqzaz.slimewars.evolution.EvolutionRules;

/** A stationary base. Production rate is measured in units per second. */
public final class Base {
    public static final double DEFAULT_PRODUCTION_RATE = 1.0;
    public static final double CONSTRUCTION_SECONDS = 3.5;

    private final int id;
    private final Position position;
    private final double baseProductionRate;
    private final BaseRole role;
    private int armorCarry;
    private boolean shielded;
    private EvolutionRules evolution=EvolutionRules.NONE;
    private BiomeRule biome=BiomeRule.NONE;
    private boolean playerCaptureRewarded;
    private Faction owner;
    private int garrison;
    private double productionProgress;
    private BaseLevel level;
    private double constructionRemaining;
    private long arrivalSerial;
    private long ownershipRevision;
    private Faction lastArrivalFaction;

    public Base(int id, Position position, Faction owner, int garrison) {
        this(id, position, owner, garrison, DEFAULT_PRODUCTION_RATE);
    }

    public Base(int id, Position position, Faction owner, int garrison, double productionRate) {
        this(id,position,owner,garrison,productionRate,BaseRole.STANDARD);
    }

    public Base(int id, Position position, Faction owner, int garrison, double productionRate, BaseRole role) {
        if (id <= 0 || garrison < 0 || !Double.isFinite(productionRate) || productionRate < 0) {
            throw new IllegalArgumentException("Invalid base configuration");
        }
        this.id = id;
        this.role = Objects.requireNonNull(role,"role");
        this.position = Objects.requireNonNull(position, "position");
        this.owner = Objects.requireNonNull(owner, "owner");
        this.garrison = garrison;
        this.baseProductionRate = productionRate;
        this.level = BaseLevel.ONE;
    }

    /** Isolated snapshot for read-only tactical prediction. Never inserted into a live world. */
    public Base copyForForecast() {
        Base copy=new Base(id,position,owner,garrison,baseProductionRate,role);
        copy.evolution=evolution;copy.biome=biome;
        copy.playerCaptureRewarded=playerCaptureRewarded;
        copy.level=level;
        copy.constructionRemaining=constructionRemaining;
        copy.productionProgress=productionProgress;
        copy.armorCarry=armorCarry;
        copy.shielded=shielded;
        copy.ownershipRevision=ownershipRevision;
        return copy;
    }

    public BaseRole getRole(){return role;}
    public int getArmorCarry(){return armorCarry;}
    public boolean isShielded(){return shielded;}
    void setShielded(boolean value){shielded=value;}
    void applyRules(EvolutionRules rules,BiomeRule biome){evolution=Objects.requireNonNull(rules);this.biome=Objects.requireNonNull(biome);}
    public int armorPeriod(){return evolution.armorPeriod(owner,role);}
    public long previewHostileDamage(long attackers){return previewHostileDamage(attackers,armorCarry);}
    public long previewHostileDamage(long attackers,int carry){
        if(shielded)return 0;
        int period=armorPeriod();
        return period==0?attackers:attackers-attackers/period-(attackers%period+carry)/period;
    }
    public int nextArmorCarry(long attackers,int carry){
        int period=armorPeriod();
        return period==0?0:(int)((attackers%period+carry)%period);
    }
    public long rawForDamage(long damage){
        if(damage<=0)return 0;
        if(shielded)return Long.MAX_VALUE;
        if(armorPeriod()==0)return damage;
        long lo=damage,hi=damage>Long.MAX_VALUE/2?Long.MAX_VALUE:damage*2+1;
        while(lo<hi){
            long mid=lo+(hi-lo)/2;
            if(previewHostileDamage(mid)>=damage)hi=mid;else lo=mid+1;
        }
        return lo;
    }

    /** Called only by combat, after confirming the arrival is hostile. */
    public int absorbHostileWave(int units){
        if(units<=0)throw new IllegalArgumentException("Invalid wave");
        if(shielded)return 0;
        int effective=(int)previewHostileDamage(units);
        armorCarry=nextArmorCarry(units,armorCarry);
        return effective;
    }

    public int getId() { return id; }
    public Position getPosition() { return position; }
    public Faction getOwner() { return owner; }
    public int getGarrison() { return garrison; }
    public BaseLevel getLevel() { return level; }
    public boolean isConstructing() { return constructionRemaining > 0; }
    public double getConstructionRemainingSeconds() { return constructionRemaining; }
    public double getConstructionProgress() {
        return isConstructing() ? 1 - constructionRemaining / CONSTRUCTION_SECONDS : 0;
    }
    public double getProductionRate() {
        return owner == Faction.NEUTRAL ? 0
            : Math.min(Double.MAX_VALUE, baseProductionRate * level.getProductionMultiplier() * role.productionMultiplier() * evolution.production(owner,role) * biome.production(role));
    }
    public double getProductionProgress() { return productionProgress; }
    public long getArrivalSerial() { return arrivalSerial; }
    public long getOwnershipRevision() { return ownershipRevision; }
    public Faction getLastArrivalFaction() { return lastArrivalFaction; }

    /** Read-only presentation cue for a resolved wave; never changes combat strength. */
    public void recordArrival(Faction faction) {
        lastArrivalFaction = Objects.requireNonNull(faction, "faction");
        arrivalSerial++;
    }

    /** At the representational limit, additional units are discarded rather than overflowing. */
    public void addUnits(int units) {
        if (units < 0) {
            throw new IllegalArgumentException("Cannot add a negative number of units");
        }
        garrison = (int) Math.min(Integer.MAX_VALUE, (long) garrison + units);

    }

    /** Invest actual defenders. Equal-price upgrades are legal; a neutral or shielded
     * base cannot invest. Production fraction and ownership remain untouched. */
    public boolean canUpgrade(Faction faction) {
        BaseLevel next = level.next();
        return faction != Faction.NEUTRAL && owner == faction && !shielded
            && !isConstructing() && next != null && garrison >= next.getUpgradeCost();
    }

    public boolean upgrade(Faction faction) {
        if (!canUpgrade(faction)) return false;
        BaseLevel next = level.next();
        removeUnits(next.getUpgradeCost());
        constructionRemaining = CONSTRUCTION_SECONDS;
        return true;
    }

    public void removeUnits(int units) {
        if (units < 0 || units > garrison) {
            throw new IllegalArgumentException("Not enough units in the garrison");
        }
        garrison -= units;
    }

    /** The new owner starts with a fresh production cycle. */
    public void capture(Faction newOwner, int survivors) {
        Objects.requireNonNull(newOwner, "newOwner");
        if (newOwner == owner || newOwner == Faction.NEUTRAL || survivors <= 0) {
            throw new IllegalArgumentException("Invalid capture");
        }
        owner = newOwner;
        shielded=false;
        ownershipRevision++;
        garrison = survivors;
        // A captured tower starts at level one. Survivors never buy a free level.
        level = BaseLevel.ONE;
        constructionRemaining = 0;
        productionProgress = 0.0;
        armorCarry = 0;
        if(newOwner==Faction.PLAYER&&!playerCaptureRewarded){
            playerCaptureRewarded=true;
            addUnits(evolution.captureUnits(newOwner));
        }
    }

    /** Update a fractional-unit accumulator; only complete units enter the garrison. */
    public void produce(double seconds) {
        if (!Double.isFinite(seconds) || seconds < 0) {
            throw new IllegalArgumentException("Invalid production time");
        }
        // Production continues at the old rate until the structure is complete.
        if (isConstructing() && seconds > 0) {
            double elapsed = Math.min(seconds, constructionRemaining);
            produceAtCurrentRate(elapsed);
            constructionRemaining -= elapsed;
            if (constructionRemaining <= 1e-10) {
                constructionRemaining = 0;
                level = level.next();
            }
            seconds -= elapsed;
        }
        if (seconds > 0) produceAtCurrentRate(seconds);
    }

    private void produceAtCurrentRate(double seconds) {
        double productionRate = getProductionRate();
        if (productionRate == 0) {
            return;
        }
        double accumulated = productionProgress + seconds * productionRate;
        // Correct small binary rounding errors at integer boundaries, not ordinary fractions.
        double nearestInteger = Math.rint(accumulated);
        if (nearestInteger >= 1 && Math.abs(accumulated - nearestInteger) <= 1e-12) {
            accumulated = nearestInteger;
        }
        if (accumulated >= Integer.MAX_VALUE) {
            addUnits(Integer.MAX_VALUE);
            productionProgress = Double.isFinite(accumulated) ? accumulated % 1.0 : 0.0;
            return;
        }
        int completeUnits = (int) accumulated;
        addUnits(completeUnits);
        productionProgress = accumulated - completeUnits;
    }
}
