import io.github.niqzaz.slimewars.campaign.*;
import io.github.niqzaz.slimewars.match.*;
public class LearnProbe {
 public static void main(String[] args){
    for(int delay:new int[]{0,20,40,60,80})for(boolean lesson:new boolean[]{false,true}){
        var l=CampaignLevel.FIRST_CONTACT;
        var s=l.newSession();var guide=new TutorialGuide();
        String prev="";
        int next=delay;
        while(s.getState()==MatchState.RUNNING&&s.getTick()<1200){
            var h=guide.hint(s);
            if(!prev.equals(h.detail())){prev=h.detail();System.out.println(s.getTick()+" "+prev);}
            if(s.getTick()>=next){
                if(!lesson && next==delay)s.dispatchFrom(1,3);
                if(lesson)switch(h.cue()){
                    case ROUTE -> guide.onAction(s.dispatchFrom(h.sourceId(),h.targetId()),s);
                    case BASE -> {if(!s.getWorld().getBase(h.sourceId()).isConstructing())guide.onAction(s.upgradeBase(h.sourceId()),s);}
                    case SHARE_QUARTER -> s.setShare(DispatchShare.QUARTER);
                    case SHARE_ALL -> s.setShare(DispatchShare.ALL);
                    default -> {}
                }
                next+=20;
            }
            s.update(.05);
        }
        System.out.println("RESULT "+delay+" "+lesson+" "+s.getState()+" "+s.getTick()+" "+l.stars(s.getTick()));
    }
 }
}
