import io.github.niqzaz.slimewars.challenge.ChallengeSpec;
import io.github.niqzaz.slimewars.evolution.EvolutionRun;
import java.time.LocalDate;
public class CalendarProbe{
 public static void main(String[] args){
    System.out.println("date,first,second,third,layout,goal");
    for(int i=1;i<=365;i++){
        var day=LocalDate.ofYearDay(2026,i);
        var r=(EvolutionRun)ChallengeSpec.daily(day).start();
        var s=r.begin().newSession();
        System.out.println(day+","+r.expedition().number()+","+EvolutionRun.sector(r.seed(),1)+","+EvolutionRun.sector(r.seed(),2)+","+r.expedition().layout()+","+s.objective());
    }
 }
}
