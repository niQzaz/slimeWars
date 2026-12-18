package io.github.niqzaz.slimewars.game;
import io.github.niqzaz.slimewars.model.BaseRole;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class BaseRolePresentationTest {
    @Test void eachRoleHasDistinctLocalizedIdentity(){
        for(BaseRole role:BaseRole.values()){
            assertNotEquals(BaseRolePresentation.name(role,UiText.EN),BaseRolePresentation.name(role,UiText.RU));
            assertNotEquals(BaseRolePresentation.effect(role,UiText.EN,true),BaseRolePresentation.effect(role,UiText.RU,true));
        }
        assertNotEquals(BaseRolePresentation.effect(BaseRole.RELAY,UiText.RU,true),BaseRolePresentation.effect(BaseRole.RELAY,UiText.RU,false));
        assertNotEquals(BaseRolePresentation.legend(UiText.EN,true),BaseRolePresentation.legend(UiText.EN,false));
    }
}
