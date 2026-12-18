package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.ai.Difficulty;
import java.util.Objects;

/** Local presentation and next-match preferences, separate from campaign records. */
record PresentationSettings(boolean music,boolean effects,boolean reducedMotion,UiText language,Difficulty difficulty,GraphicsQuality quality) {
    static final PresentationSettings DEFAULT=new PresentationSettings(true,true,false);
    PresentationSettings(boolean music,boolean effects,boolean reducedMotion){
        this(music,effects,reducedMotion,UiText.RU,Difficulty.NORMAL);
    }
    PresentationSettings(boolean music,boolean effects,boolean reducedMotion,UiText language,Difficulty difficulty){
        this(music,effects,reducedMotion,language,difficulty,GraphicsQuality.MEDIUM);
    }
    PresentationSettings {Objects.requireNonNull(language);Objects.requireNonNull(difficulty);Objects.requireNonNull(quality);}
    String encode(){return "v3|"+bit(music)+bit(effects)+bit(reducedMotion)+"|"+language.name()+"|"+difficulty.name()+"|"+quality.name();}
    private static String bit(boolean on){return on?"1":"0";}
    static PresentationSettings decode(String value){
        if(value==null)return DEFAULT;
        if(value.matches("v1\\|[01]{3}"))return new PresentationSettings(value.charAt(3)=='1',value.charAt(4)=='1',value.charAt(5)=='1');
        boolean v2=value.matches("v2\\|[01]{3}\\|(EN|RU)\\|(EASY|NORMAL|HARD)");
        if(!v2&&!value.matches("v3\\|[01]{3}\\|(EN|RU)\\|(EASY|NORMAL|HARD)\\|(LOW|MEDIUM|HIGH)"))return DEFAULT;
        String[] parts=value.split("\\|");
        return new PresentationSettings(value.charAt(3)=='1',value.charAt(4)=='1',value.charAt(5)=='1',
            UiText.valueOf(parts[2]),Difficulty.valueOf(parts[3]),v2?GraphicsQuality.MEDIUM:GraphicsQuality.valueOf(parts[4]));
    }
    PresentationSettings toggleMusic(){return new PresentationSettings(!music,effects,reducedMotion,language,difficulty,quality);}
    PresentationSettings toggleEffects(){return new PresentationSettings(music,!effects,reducedMotion,language,difficulty,quality);}
    PresentationSettings toggleMotion(){return new PresentationSettings(music,effects,!reducedMotion,language,difficulty,quality);}
    PresentationSettings toggleLanguage(){return new PresentationSettings(music,effects,reducedMotion,language==UiText.RU?UiText.EN:UiText.RU,difficulty,quality);}
    PresentationSettings withDifficulty(Difficulty next){return new PresentationSettings(music,effects,reducedMotion,language,next,quality);}
    PresentationSettings cycleQuality(){return new PresentationSettings(music,effects,reducedMotion,language,difficulty,quality.next());}
}
