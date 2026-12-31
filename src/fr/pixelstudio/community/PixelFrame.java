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
    // The text protocol stores one RGB triple per 8- or 16-column block.
    static final int[] SPECTRUM={0xff6060,0xffb536,0xffed63,0x50ed99,0x54d8ff,0xa893ff,0xff80ca};
    static void spectrum(byte[] frame,PanelProfile p){
        if(p==PanelProfile.IDOT)return; // This driver only supports a global tint.
        int stride=4+p.rows*p.block/8;
        ByteBuffer b=ByteBuffer.wrap(frame).order(ByteOrder.LITTLE_ENDIAN);
        for(int i=0;i<(frame[15]&255);i++){
            b.position(30+i*stride);
            rgb(b,SPECTRUM[i%SPECTRUM.length]);
        }
        CRC32 crc=new CRC32();
        crc.update(frame,15,frame.length-15);
        b.putInt(9,(int)crc.getValue());
    }
    public static byte[] text(int[] pixels,int width,int color,int speed){
        return text(pixels,width,color,speed,PanelProfile.DEFAULT);
    }
    static byte[] text(int[] pixels,int width,int color,int speed,PanelProfile p){
        int stride=p.block/p.scale;
        if(width<p.logicalWidth || width>p.limit || width%stride!=0 || pixels.length!=16*width)
            throw new IllegalArgumentException("Invalid raster for "+p.size());
        if(p.rows==16)return nativeRaster(pixels,width,color,speed,p);
        int target=width*p.scale,top=(p.rows-16*p.scale)/2;
        int[] output=new int[target*p.rows];
        for(int y=0;y<16*p.scale;y++)for(int x=0;x<target;x++)
            output[(y+top)*target+x]=pixels[y/p.scale*width+x/p.scale];
        return nativeRaster(output,target,color,speed,p);
    }

    // One source pixel per addressable LED. No centering or scaling at transport time.
    static byte[] nativeRaster(int[] pixels,int width,int color,int speed,PanelProfile p){
        if(width<p.width||width>p.limit*p.scale||width%p.block!=0||pixels.length!=p.rows*width)
            throw new IllegalArgumentException("Invalid native raster for "+p.size());
        int count=width/p.block;
        ByteBuffer b=ByteBuffer.allocate(29+(4+p.rows*p.block/8)*count).order(ByteOrder.LITTLE_ENDIAN);
        b.position(15);
        b.put((byte)count).put(new byte[]{0,1,1,(byte)(width>p.width?1:0),(byte)speed,0});
        rgb(b,color);
        b.putInt(0);
        for(int x=0;x<width;x+=p.block){
            b.put((byte)(p.rows==32?2:0));
            rgb(b,color);
            for(int y=0;y<p.rows;y++)for(int col=0;col<p.block;col+=8){
                int bits=0,start=y*width+x+col;
                for(int bit=0;bit<8;bit++)if((pixels[start+bit]>>>24)>95)bits|=1<<bit;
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
