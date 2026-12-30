package fr.pixelstudio.community;

import java.util.*;

public final class PanelLayoutTest {
    private static boolean dot(byte[] data,int x,int y,PanelProfile p){
        int stride=4+p.block*p.rows/8;
        return (data[33+x/p.block*stride+y*p.block/8+x%p.block/8]&(1<<(x%8)))!=0;
    }
    private static int count(byte[] f,PanelProfile p,int y0,int y1){
        int n=0;
        for(int y=y0;y<y1;y++)for(int x=0;x<p.width;x++)if(dot(f,x,y,p))n++;
        return n;
    }
    private static void stationary(byte[] f,PanelProfile p){
        assert f[19]==0&&((f[15]&255)*p.block)==p.width:p.size();
        assert count(f,p,0,p.rows)>6;
        assert count(f,p,0,1)+count(f,p,p.rows-1,p.rows)==0;
    }
    private static byte[] message(String s,PanelProfile p){
        return PanelLayout.message(s,0xffffff,40,p,LedFont::raster);
    }
    public static void main(String[] args){
        List<PanelProfile> profiles=new ArrayList<>();
        profiles.add(PanelProfile.IDOT);
        for(int i=0;i<256;i++){
            PanelProfile p=PanelProfile.identify(i);
            if(p!=null)profiles.add(p);
            p=PanelProfile.cool(i,16);
            if(p!=null)profiles.add(p);
        }
        String longText=new String(new char[700]).replace((char)0,'W');
        for(PanelProfile p:profiles){
            Set<String> styles=new HashSet<>();
            for(int face=0;face<3;face++){
                byte[] sample=PanelLayout.clock("17:20:08",0xffffff,40,p,face,false);
                stationary(sample,p);
                assert styles.add(Arrays.toString(sample)):"Duplicate clock style on "+p.size();
            }
            for(String s:new String[]{"00:00","10:20:02","11:09:09","23:59:59","59:59","08:08:08"}){
                byte[] clock=PanelLayout.clock(s,0xffffff,40,p);
                stationary(clock,p);
                stationary(PanelLayout.clock(s,0xffffff,40,p,2,false),p);
                byte[] timer=PanelLayout.clock(s,0xffffff,40,p,0,true);
                stationary(timer,p);
                assert count(timer,p,0,2)==0 && count(timer,p,p.rows-2,p.rows)==0:p.size();
                assert !PanelWire.encode(p,timer).isEmpty();
                if(p.rows==32&&s.length()==8){
                    assert count(clock,p,0,8)>0&&count(clock,p,24,32)>0:p.size();
                }
            }
            for(String s:new String[]{"0 - 0","9 - 10","99 - 99","12 - 8"})stationary(message(s,p),p);
            byte[] scrolling=message(longText,p);
            assert scrolling[19]==1&&scrolling.length<=12303;
            assert (scrolling[15]&255)*p.block>p.width;
            assert !PanelWire.encode(p,scrolling).isEmpty();

            char[] bits=new char[p.width*p.rows];
            Arrays.fill(bits,'0');
            bits[0]=bits[p.width-1]=bits[bits.length-p.width]=bits[bits.length-1]='1';
            String encoded=p.width+"x"+p.rows+":"+new String(bits);
            LiveSession live=new LiveSession();
            assert live.command("art",encoded,10);
            assert PanelArt.read(encoded).fit(p).equals(new String(bits));
            byte[] frame=LiveSession.art(live.text(20,""),0xffffff,40,p);
            assert frame[19]==0&&count(frame,p,0,p.rows)==4;
            assert dot(frame,0,0,p)&&dot(frame,p.width-1,p.rows-1,p);
        }
        PanelProfile square=PanelProfile.IDOT;
        byte[] twoLines=message("Au lit",square);
        assert twoLines[19]==0&&count(twoLines,square,0,16)>0&&count(twoLines,square,16,32)>0;
        assert message("Au lit",PanelProfile.cool(32,16))[19]==1;
        assert message("Temps de lire",PanelProfile.identify(0x8a))[19]==0;
        assert message("Temps de lire",PanelProfile.DEFAULT)[19]==1;
        // A 64x16 drawing is letterboxed on a square, with both boundary marks intact.
        String legacy="1"+new String(new char[1022]).replace((char)0,'0')+"1";
        String squareBits=PanelArt.read(legacy).fit(square);
        assert squareBits.charAt(12*32)=='1'&&squareBits.charAt(20*32-1)=='1';
        assert PanelArt.read("64x32:"+legacy)==null;
        assert PanelArt.read("32x32:"+legacy)!=null;
        assert PanelArt.read("64x20:"+legacy)==null;
        assert PanelArt.read("9999999999x16:1")==null;
        assert PanelArt.read("32x32:"+legacy.substring(1)+"Z")==null;
        assert Arrays.equals(message("Météo • 18 °C",PanelProfile.DEFAULT),
                PixelFrame.text(LedFont.raster("Météo • 18 °C"),LedFont.raster("Météo • 18 °C").length/16,0xffffff,40));
        System.out.println("OK: "+profiles.size()+" adaptive profiles, clocks, scores, wrapping, scroll limits, artwork, legacy drafts");
    }
}
