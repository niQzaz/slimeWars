package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Disposable;
import io.github.niqzaz.slimewars.model.Faction;

/** One shared set of managed textures, reused through screen changes. */
final class GelArt implements Disposable {
    private final Texture hero=load("gel-garden-hero.jpg"), floor=load("gel-garden-floor.jpg"),
        colonies=load("colonies.png"), infantry=load("gel-swarm.png");
    private final TextureRegion[][] nests=new TextureRegion[3][4];
    private final TextureRegion[] slimes=new TextureRegion[2];
    GelArt(){
        for(int faction=0;faction<3;faction++)for(int level=0;level<4;level++)
            nests[faction][level]=new TextureRegion(colonies,level*128,faction*128,128,128);
        for(int i=0;i<2;i++)slimes[i]=new TextureRegion(infantry,i*96,0,96,96);
    }
    private static Texture load(String name) {
        Texture t=new Texture(Gdx.files.classpath("art/"+name));
        t.setFilter(Texture.TextureFilter.Linear,Texture.TextureFilter.Linear);
        return t;
    }
    TextureRegion nest(Faction faction,int level) {
        int row=switch(faction){case PLAYER->0;case ENEMY->1;case NEUTRAL->2;};
        return nests[row][faction==Faction.NEUTRAL?0:Math.max(0,Math.min(3,level-1))];
    }
    TextureRegion slime(Faction faction){return slimes[faction==Faction.ENEMY?1:0];}
    void hero(SpriteBatch batch,float x,float y,float width,float height){cover(batch,hero,x,y,width,height);}
    void floor(SpriteBatch batch,float x,float y,float width,float height){cover(batch,floor,x,y,width,height);}
    /** Crop, don't distort the painterly art on wider displays or different cards. */
    private static void cover(SpriteBatch batch,Texture t,float x,float y,float w,float h){
        int sw=t.getWidth(),sh=t.getHeight();
        float ratio=w/h;
        int cw=Math.min(sw,Math.round(sh*ratio)), ch=Math.min(sh,Math.round(sw/ratio));
        batch.draw(t,x,y,w,h,(sw-cw)/2,(sh-ch)/2,cw,ch,false,false);
    }
    @Override public void dispose(){hero.dispose();floor.dispose();colonies.dispose();infantry.dispose();}
}
