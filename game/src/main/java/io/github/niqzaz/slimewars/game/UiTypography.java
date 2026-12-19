package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Disposable;

/** One font family, two licensed atlas weights and one measurement/baseline implementation. */
final class UiTypography implements Disposable {
    static final float DISPLAY=54, TITLE=48, SECTION=30, ACTION=30, BODY=24, LABEL=20, BASE_SIZE=40;
    private final BitmapFont regular=load("slime-ui"), bold=load("slime-ui-bold");
    private final GlyphLayout glyph=new GlyphLayout();
    private static BitmapFont load(String name){
        BitmapFont font=new BitmapFont(Gdx.files.classpath("ui/"+name+".fnt"),Gdx.files.classpath("ui/"+name+".png"),false);
        font.getRegion().getTexture().setFilter(Texture.TextureFilter.Linear,Texture.TextureFilter.Linear);
        return font;
    }
    private BitmapFont select(boolean emphasized,float size){
        BitmapFont font=emphasized?bold:regular;
        font.getData().setScale(size/BASE_SIZE);
        return font;
    }
    float width(String value,float size,boolean emphasized){
        glyph.setText(select(emphasized,size),value);return glyph.width;
    }
    private float fit(String value,float size,float maxWidth,boolean emphasized){
        if(maxWidth==Float.MAX_VALUE)return size;
        float w=width(value,size,emphasized);
        return w>maxWidth?size*maxWidth/w:size;
    }
    void left(SpriteBatch batch,String value,float x,float y,float size,float maxWidth,Color color,boolean emphasized){
        BitmapFont font=select(emphasized,fit(value,size,maxWidth,emphasized));
        font.setColor(color);font.draw(batch,value,x,y);
    }
    void center(SpriteBatch batch,String value,float x,float y,float size,float maxWidth,Color color,boolean emphasized){
        BitmapFont font=select(emphasized,fit(value,size,maxWidth,emphasized));
        font.setColor(color);glyph.setText(font,value);
        font.draw(batch,glyph,x-glyph.width/2,y+glyph.height/2);
    }
    @Override public void dispose(){regular.dispose();bold.dispose();}
}
