package io.github.niqzaz.slimewars.game;
import io.github.niqzaz.slimewars.campaign.*;
import io.github.niqzaz.slimewars.ai.Difficulty;
import java.util.EnumSet;
import java.io.File;
import javax.imageio.ImageIO;
public class VisualProbe {
    static int checks;
    static void check(boolean c,String message){checks++;if(!c)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        var seen=EnumSet.noneOf(Biome.class);
        for(var level:CampaignLevel.values()){
            var b=Biome.forLevel(level);
            check(level.hasSpecializations()?seen.contains(b):seen.add(b),"valid biome");check(!UiText.RU.t(b.title).equals(b.title),"translation");
            check(b.row()<4&&b.column()<2,"atlas cell");
        }
        check(seen.size()==8,"eight missions");
        var old=PresentationSettings.decode("v2|011|EN|HARD");
        check(old.quality()==GraphicsQuality.MEDIUM&&old.language()==UiText.EN&&old.difficulty()==Difficulty.HARD&&!old.music()&&old.reducedMotion(),"legacy v2 migration");
        check(PresentationSettings.decode("v1|111").quality()==GraphicsQuality.MEDIUM,"legacy v1 migration");
        for(var q:GraphicsQuality.values()){
            var p=new PresentationSettings(false,true,true,UiText.EN,Difficulty.HARD,q);
            check(PresentationSettings.decode(p.encode()).equals(p),"v3");
            check(p.cycleQuality().cycleQuality().cycleQuality().quality()==q,"cycle");
            check(p.toggleMusic().quality()==q&&p.toggleLanguage().quality()==q,"preserve");
            for(long n:new long[]{1,299,300,301,900,10000})
                check((n+SwarmLayout.stride(n,q.swarmSprites)-1)/SwarmLayout.stride(n,q.swarmSprites)<=q.swarmSprites,"sprite budget");
        }
        check(VisualMotion.revealedStars(3,0,false)==0&&VisualMotion.revealedStars(3,1,false)==3,"stars");
        check(VisualMotion.displayedTime(1234,0,true)==1234&&VisualMotion.displayedTime(1234,1,false)==1234,"time");
        check(VisualMotion.pulse(185,3,true)==1,"reduced animation");
        for(int i=1;i<4;i++)check(VisualMotion.colonySize(i)<VisualMotion.colonySize(i+1),"colony tier size");
        var a=MenuLayout.QUALITY;
        for(float width:new float[]{1100,1555,1400})check(MenuLayout.pick(MenuLayout.Page.SETTINGS,a.centerX(),a.centerY(),new CampaignProgress(),width).action()==MenuLayout.Action.QUALITY,"quality touch");
        for(String file:new String[]{"biomes-v9.jpg","colonies-v9.png","swarm-v9.png","effects-v9.png"}){
            var image=ImageIO.read(new File("game/src/main/resources/art/"+file));
            check(image!=null,"image decodes");
            System.out.printf("%s: %dx%d alpha=%s%n",file,image.getWidth(),image.getHeight(),image.getColorModel().hasAlpha());
        }
        System.out.println("VisualProbe: "+checks+" checks passed.");
    }
}
