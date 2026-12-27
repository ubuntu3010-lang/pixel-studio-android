package fr.pixelstudio.community;

import java.util.zip.CRC32;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.*;

public final class PanelProfileTest {
    public static void main(String[] args) {
        int[] widths={0,32,32,64,96,64,128,144,192,0,64,96,128,96,160,192,256,320,384,448};
        int[] heights={0,32,16,16,16,20,32,16,16,0,32,32,32,32,32,32,32,32,32,32};
        Set<String> sizes=new HashSet<>();
        for(int i=0;i<256;i++){
            PanelProfile p=PanelProfile.identify(i);
            int k=i-128;
            if(k<0||k>=widths.length||widths[k]==0){assert p==null;continue;}
            assert p.width==widths[k]&&p.height==heights[k];
            sizes.add(p.size());
            for(String label:new String[]{"Été","Météo • Paris • 10 °C",new String(new char[800]).replace((char)0,'W')}){
                int[] pixels=LedFont.raster(label,p);
                int w=pixels.length/16;
                byte[] data=PixelFrame.text(pixels,w,0x82dfff,40,p);
                int blocks=data[15]&255,rows=p.height==20?16:p.height;
                int bytes=rows/16,stride=4+bytes*rows;
                assert data.length==29+blocks*stride && data.length-15<=12288;
                assert (blocks*8*bytes==p.width)==(data[19]==0);
                assert blocks*8*bytes==w*p.scale;
                assert (data[19]==1)==(w>p.logicalWidth);
                if(label.length()==3)assert data[19]==0;
                if(label.length()>500)assert data[19]==1;
                CRC32 crc=new CRC32();
                crc.update(data,15,data.length-15);
                assert (int)crc.getValue()==ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).getInt(9);
                for(int y=0;y<rows;y++)for(int x=0;x<w*p.scale;x++){
                    int start=29+x/(bytes*8)*stride;
                    assert data[start]==(rows==32?2:0);
                    boolean lit=(data[start+4+y*bytes+x/8%bytes]&(1<<(x%8)))!=0;
                    int yy=y-(rows-p.scale*16)/2;
                    boolean expected=yy>=0 && yy<p.scale*16 && pixels[(yy/p.scale)*w+x/p.scale]!=0;
                    assert lit==expected:p.size();
                }
            }
        }
        assert sizes.size()==16;
        System.out.println("OK: 16 formats, bounds, 12 KiB limit, CRC, scaling, centering, unknown IDs rejected");
    }
}
