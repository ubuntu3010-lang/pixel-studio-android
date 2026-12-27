package fr.pixelstudio.community;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Calendar;
import java.util.zip.CRC32;

// iPixel temporary text slot. LSB at the left within each byte.
public final class PixelFrame {
    private PixelFrame(){}
    public static byte[] sync(Calendar c){
        return new byte[]{8,0,1,(byte)128,(byte)c.get(Calendar.HOUR_OF_DAY),
                (byte)c.get(Calendar.MINUTE),(byte)c.get(Calendar.SECOND),0};
    }
    public static byte[] light(int level){
        return new byte[]{5,0,4,(byte)128,(byte)Math.min(100,Math.max(1,level))};
    }
    public static byte[] power(boolean on){return new byte[]{5,0,7,1,(byte)(on?1:0)};}
    private static void rgb(ByteBuffer b,int color){
        b.put((byte)(color>>16)).put((byte)(color>>8)).put((byte)color);
    }
    public static byte[] text(int[] pixels,int width,int color,int speed){
        return text(pixels,width,color,speed,PanelProfile.DEFAULT);
    }
    static byte[] text(int[] pixels,int width,int color,int speed,PanelProfile p){
        int stride=p.block/p.scale;
        if(width<p.logicalWidth || width>p.limit || width%stride!=0 || pixels.length!=16*width)
            throw new IllegalArgumentException("Invalid raster for "+p.size());
        int count=width/stride, top=(p.rows-16*p.scale)/2;
        ByteBuffer b=ByteBuffer.allocate(29+(4+p.rows*p.block/8)*count).order(ByteOrder.LITTLE_ENDIAN);
        b.position(15);
        b.put((byte)count).put(new byte[]{0,1,1,(byte)(width>p.logicalWidth?1:0),(byte)speed,0});
        rgb(b,color);
        b.putInt(0);
        for(int x=0;x<width;x+=stride){
            b.put((byte)(p.rows==32?2:0));
            rgb(b,color);
            for(int y=0;y<p.rows;y++)for(int col=0;col<p.block;col+=8){
                int bits=0;
                if(y>=top && y<p.rows-top){
                    int start=(y-top)/p.scale*width+x;
                    for(int bit=0;bit<8;bit++)
                        if((pixels[start+(col+bit)/p.scale]>>>24)>95)bits|=1<<bit;
                }
                b.put((byte)bits);
            }
        }
        CRC32 crc=new CRC32();
        crc.update(b.array(),15,b.capacity()-15);
        b.rewind();
        b.putShort((short)b.capacity()).putShort((short)0x0100).put((byte)0)
            .putInt(b.capacity()-15).putInt((int)crc.getValue()).putShort((short)0);
        return b.array();
    }
}
