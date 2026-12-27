package fr.pixelstudio.community;

import java.util.Arrays;

public final class LedFontTest {
    private static boolean ink(int[] pixels,int x){
        int w=pixels.length/16;
        for(int y=0;y<16;y++)if(pixels[y*w+x]!=0)return true;
        return false;
    }
    public static void main(String[] args) {
        for(char c:"abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789ÉÀêçèàéùô°«»".toCharArray()){
            int[] mask=LedFont.raster(String.valueOf(c));
            assert mask.length==1024;
            assert !Arrays.equals(mask,LedFont.raster("?")):c;
            assert !Arrays.equals(mask,LedFont.raster("")):c;
        }
        assert Arrays.equals(LedFont.raster("été"),LedFont.raster("e\u0301te\u0301"));
        assert !Arrays.equals(LedFont.raster("école"),LedFont.raster("ecole"));
        int[] pair=LedFont.raster("oo");
        assert !ink(pair,31)&&!ink(pair,32)&&ink(pair,30)&&ink(pair,33);
        for(String text:new String[]{"Paris · 8,5 °C · Ciel couvert","Rappels · Exemple","9h00 Dessin • 13h00 Atelier", "C’est l’été à Noël."}){
            int[] p=LedFont.raster(text);
            assert p.length>64*16&&p.length%128==0;
            byte[] data=PixelFrame.text(p,p.length/16,0x82dfff,50);
            assert data[19]==1;
        }
        for(int n=225;n<=258;n++){
            int[] pixels=LedFont.raster(new String(new char[n]).replace((char)0,'W')+"     à Noël");
            assert pixels.length<=2040*16;
        }
        System.out.println("OK: 16-row LED type, spacing, French accents, scroll, long messages");
    }
}
