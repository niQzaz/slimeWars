package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Disposable;
import io.github.niqzaz.slimewars.model.Faction;

/** Shared atlases. Frames are inset or padded to prevent neighbouring-cell bleed. */
final class GelArt implements Disposable {
    private final Texture hero=load("gel-garden-hero.jpg"), biomes=load("biomes-v9.jpg"),
        colonies=load("towers-citadel.png"), infantry=load("garden.png"), effects=load("effects-v9.png");
    static final int TOWER_CELL=256;
    private final TextureRegion[][] nests=new TextureRegion[3][4];
    private final TextureRegion[][] slimes=new TextureRegion[2][4];
    private final TextureRegion buds=new TextureRegion(infantry,0,192,96,96);
    private final TextureRegion wall=new TextureRegion(infantry,96,192,96,96);
    private final TextureRegion spires=new TextureRegion(infantry,192,192,96,96);
    final TextureRegion shadow=new TextureRegion(infantry,288,192,96,96);
    TextureRegion wings(io.github.niqzaz.slimewars.model.BaseRole role){
        return switch(role){
            case NURSERY->buds;
            case FORTRESS->wall;
            case RELAY->spires;
            case STANDARD->null;
        };
    }
    private final TextureRegion glow=new TextureRegion(effects,0,0,128,128);
    private final TextureRegion ripple=new TextureRegion(effects,128,0,128,128);
    private final TextureRegion dust=new TextureRegion(colonies,0,3*TOWER_CELL,TOWER_CELL,TOWER_CELL);
    GelArt(){
        for(int faction=0;faction<3;faction++)for(int level=0;level<4;level++)
            nests[faction][level]=new TextureRegion(colonies,level*TOWER_CELL,faction*TOWER_CELL,TOWER_CELL,TOWER_CELL);
        for(int i=0;i<2;i++)for(int v=0;v<4;v++)slimes[i][v]=new TextureRegion(infantry,v*96,i*96,96,96);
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
    TextureRegion slime(Faction faction){return slime(faction,0);}
    TextureRegion slime(Faction faction,int variant){return slimes[faction==Faction.ENEMY?1:0][variant&3];}
    TextureRegion glow(){return glow;}
    TextureRegion ripple(){return ripple;}
    TextureRegion dust(){return dust;}
    void hero(SpriteBatch batch,float x,float y,float width,float height){
        cover(batch,hero,0,0,hero.getWidth(),hero.getHeight(),x,y,width,height);
    }
    void floor(SpriteBatch batch,Biome biome,float x,float y,float width,float height){
        cover(batch,biomes,biome.column()*640+1,biome.row()*320+1,638,318,x,y,width,height);
    }
    private static void cover(SpriteBatch batch,Texture t,int sx,int sy,int sw,int sh,float x,float y,float w,float h){
        float ratio=w/h;
        int cw=Math.min(sw,Math.round(sh*ratio)), ch=Math.min(sh,Math.round(sw/ratio));
        batch.draw(t,x,y,w,h,sx+(sw-cw)/2,sy+(sh-ch)/2,cw,ch,false,false);
    }
    @Override public void dispose(){hero.dispose();biomes.dispose();colonies.dispose();infantry.dispose();effects.dispose();}
}
