package io.github.niqzaz.slimewars.model;

/** Fixed map identity, independent of ownership and automatic production levels. */
public enum BaseRole {
    STANDARD(1.0,0), NURSERY(1.35,0), FORTRESS(0.85,0), RELAY(1.0,80);

    private final double productionMultiplier;
    private final int trailExtensionTicks;
    BaseRole(double productionMultiplier,int trailExtensionTicks) {
        this.productionMultiplier=productionMultiplier;this.trailExtensionTicks=trailExtensionTicks;
    }
    public double productionMultiplier(){return productionMultiplier;}
    public int trailExtensionTicks(){return trailExtensionTicks;}

    /** Each third hostile unit is absorbed. Carry persists across orders and waves,
     * so splitting a dispatch cannot bypass armor. Inputs are nonnegative. */
    public long hostileDamage(long attackers,int carry) {
        if(this!=FORTRESS)return attackers;
        return attackers-attackers/3-(attackers%3+carry)/3;
    }
    public int nextArmorCarry(long attackers,int carry) {
        return this==FORTRESS?(int)((attackers%3+carry)%3):0;
    }
    /** Smallest raw force producing the desired damage, with the current carry.
     * Saturate at long range; real orders remain limited to integer garrisons. */
    public long rawForDamage(long damage,int carry) {
        if(damage<=0)return 0;
        if(this!=FORTRESS)return damage;
        long lo=damage,hi=damage>Long.MAX_VALUE/2?Long.MAX_VALUE:damage*2+1;
        while(lo<hi) {
            long mid=lo+(hi-lo)/2;
            if(hostileDamage(mid,carry)>=damage)hi=mid;else lo=mid+1;
        }
        return lo;
    }
}
