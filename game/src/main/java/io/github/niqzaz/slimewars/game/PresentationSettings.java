package io.github.niqzaz.slimewars.game;

/** Small, separate local settings snapshot. Never changes simulation rules. */
record PresentationSettings(boolean music,boolean effects,boolean reducedMotion) {
    static final PresentationSettings DEFAULT=new PresentationSettings(true,true,false);
    String encode(){return "v1|"+bit(music)+bit(effects)+bit(reducedMotion);}
    private static String bit(boolean on){return on?"1":"0";}
    static PresentationSettings decode(String value){
        if(value==null||!value.matches("v1\\|[01]{3}"))return DEFAULT;
        return new PresentationSettings(value.charAt(3)=='1',value.charAt(4)=='1',value.charAt(5)=='1');
    }
    PresentationSettings toggleMusic(){return new PresentationSettings(!music,effects,reducedMotion);}
    PresentationSettings toggleEffects(){return new PresentationSettings(music,!effects,reducedMotion);}
    PresentationSettings toggleMotion(){return new PresentationSettings(music,effects,!reducedMotion);}
}
