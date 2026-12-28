package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.utils.Clipboard;

final class TransferClipboard {
    private TransferClipboard(){}
    static String read(Clipboard clipboard){
        String code=clipboard.getContents();
        if(code==null||code.trim().isEmpty())throw new IllegalStateException();
        return code;
    }
    static void copy(Clipboard clipboard,String code){
        clipboard.setContents(code);
        if(!code.equals(read(clipboard)))throw new IllegalStateException();
    }
}
