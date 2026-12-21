package io.github.niqzaz.slimewars.ai;

import io.github.niqzaz.slimewars.model.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class FrontForecastTest {
    @Test void aSingleTickChangesWhetherTwoOrdersCanContestBeforeTheDeadline() {
        var w=new GameWorld();
        var relay=new Base(1,new Position(200,350),Faction.PLAYER,5,0);
        w.addBase(relay);
        var forecast=new BattleForecast(w,relay);
        assertEquals(0,forecast.captureTick(3,1,3,2,39));
        assertEquals(40,forecast.captureTick(3,1,3,2,40));
        assertEquals(0,forecast.captureTick(3,1,3,19,400));
        assertEquals(5,relay.getGarrison());
    }
}
