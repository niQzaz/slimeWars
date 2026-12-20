package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Disposable;

/** Dedicated fantasy-styled digits, with a subtle baked outline rather than a HUD plate. */
final class GarrisonTypography implements Disposable {
    private final BitmapFont font=new BitmapFont(Gdx.files.classpath("ui/garrison-digits.fnt"),
        Gdx.files.classpath("ui/garrison-digits.png"),false);
    private final GlyphLayout glyph=new GlyphLayout();
    GarrisonTypography(){
        font.getRegion().getTexture().setFilter(Texture.TextureFilter.Linear,Texture.TextureFilter.Linear);
        font.setColor(Color.WHITE);
    }
    void draw(SpriteBatch batch,String value,float x,float y){
        float size=value.length()>6?17:value.length()>4?23:value.length()>3?27:value.length()==3?32:36;
        font.getData().setScale(size/64);
        glyph.setText(font,value);
        if(glyph.width>71){
            font.getData().setScale(size/64*71/glyph.width);
            glyph.setText(font,value);
        }
        font.draw(batch,glyph,x-glyph.width/2,y+glyph.height/2);
    }
    @Override public void dispose(){font.dispose();}
}
