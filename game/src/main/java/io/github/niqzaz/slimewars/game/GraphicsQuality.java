package io.github.niqzaz.slimewars.game;

/** Hard presentation budgets, regardless of the number of simulation units. */
enum GraphicsQuality {
    LOW(12,300,3), MEDIUM(28,600,6), HIGH(52,900,10);
    final int particles, swarmSprites, burstParticles;
    GraphicsQuality(int particles,int swarmSprites,int burstParticles){
        this.particles=particles;this.swarmSprites=swarmSprites;this.burstParticles=burstParticles;
    }
    GraphicsQuality next(){return switch(this){case LOW->MEDIUM;case MEDIUM->HIGH;case HIGH->LOW;};}
    String label(){return switch(this){case LOW->"Low";case MEDIUM->"Medium";case HIGH->"High";};}
}
