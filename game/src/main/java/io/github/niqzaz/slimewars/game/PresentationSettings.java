package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.ai.Difficulty;
import java.util.Objects;

/** Local presentation and next-match preferences, separate from campaign records. */
record PresentationSettings(boolean music,boolean effects,boolean reducedMotion,UiText language,Difficulty difficulty) {
    static final PresentationSettings DEFAULT=new PresentationSettings(true,true,false);
    PresentationSettings(boolean music,boolean effects,boolean reducedMotion){
        this(music,effects,reducedMotion,UiText.RU,Difficulty.NORMAL);
    }
    PresentationSettings {Objects.requireNonNull(language);Objects.requireNonNull(difficulty);}
    String encode(){return "v2|"+bit(music)+bit(effects)+bit(reducedMotion)+"|"+language.name()+"|"+difficulty.name();}
    private static String bit(boolean on){return on?"1":"0";}
    static PresentationSettings decode(String value){
        if(value==null)return DEFAULT;
        if(value.matches("v1\\|[01]{3}"))return new PresentationSettings(value.charAt(3)=='1',value.charAt(4)=='1',value.charAt(5)=='1');
        if(!value.matches("v2\\|[01]{3}\\|(EN|RU)\\|(EASY|NORMAL|HARD)"))return DEFAULT;
        String[] parts=value.split("\\|");
        return new PresentationSettings(value.charAt(3)=='1',value.charAt(4)=='1',value.charAt(5)=='1',UiText.valueOf(parts[2]),Difficulty.valueOf(parts[3]));
    }
    PresentationSettings toggleMusic(){return new PresentationSettings(!music,effects,reducedMotion,language,difficulty);}
    PresentationSettings toggleEffects(){return new PresentationSettings(music,!effects,reducedMotion,language,difficulty);}
    PresentationSettings toggleMotion(){return new PresentationSettings(music,effects,!reducedMotion,language,difficulty);}
    PresentationSettings toggleLanguage(){return new PresentationSettings(music,effects,reducedMotion,language==UiText.RU?UiText.EN:UiText.RU,difficulty);}
    PresentationSettings withDifficulty(Difficulty next){return new PresentationSettings(music,effects,reducedMotion,language,next);}
}
