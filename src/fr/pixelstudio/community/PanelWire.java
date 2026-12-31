package fr.pixelstudio.community;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.*;
import java.util.zip.CRC32;

// The local preview and all transports share PixelFrame's 1-bit raster.
// Only the transport changes. Each returned entry is one protocol packet.
final class PanelWire {
    private PanelWire(){}
    static List<byte[]> encode(PanelProfile p,byte[] frame){
        if(p==null||!p.experimentalDriver())return Collections.singletonList(frame);
        int cmd=frame[2]&255;
        if(cmd==7||cmd==4){
            int level=frame[4]&255;
            if(p.cool())return Collections.singletonList(cmd==7?control(9,level):control(8,(level*255+50)/100));
            return Collections.singletonList(cmd==7?frame:PixelFrame.light(Math.max(5,level)));
        }
        if(cmd!=0||frame.length!=29+(frame[15]&255)*(4+p.rows*p.block/8))
            throw new IllegalArgumentException("Unexpected raster");
        return p.cool()?coolRaster(frame):Collections.singletonList(iDotRaster(frame));
    }
    private static byte[] iDotRaster(byte[] f){
        ByteBuffer b=ByteBuffer.allocate(f.length+1).order(ByteOrder.LITTLE_ENDIAN);
        b.putShort((short)b.capacity()).putShort((short)3).put((byte)0).putInt(b.capacity()-16);
        b.position(15);
        b.put((byte)12).putShort((short)(f[15]&255)).put((byte)0).put((byte)1);
        b.put(f[19]).put(f[20]).put((byte)1).put(f,22,3).putInt(0);
        for(int i=29;i<f.length;i+=68)b.putInt(0xffffff05).put(f,i+4,64);
        CRC32 crc=new CRC32();
        crc.update(b.array(),16,b.capacity()-16);
        b.putInt(9,(int)crc.getValue());
        return b.array();
    }
    private static byte[] control(int cmd,int value){
        return envelope(new byte[]{(byte)cmd,(byte)value});
    }
    // CoolLEDX escapes the delimiters 01, 02 and 03. Zero stays literal.
    private static byte[] envelope(byte[] data){
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        out.write(1);
        for(int i=-2;i<data.length;i++){
            int v=i==-2?data.length>>>8:i==-1?data.length&255:data[i]&255;
            if(v>=1&&v<=3){out.write(2);v+=4;}
            out.write(v);
        }
        out.write(3);
        return out.toByteArray();
    }
    private static List<byte[]> coolRaster(byte[] f){
        boolean scroll=f[19]!=0;
        List<byte[]> packets=new ArrayList<>();
        packets.add(control(6,scroll?2:1));
        if(scroll)packets.add(control(7,f[20]&255));
        int blocks=f[15]&255,width=blocks*8,plane=2*width;
        int offset=scroll?107:26;
        byte[] data=new byte[offset+3*plane];
        if(scroll){
            int count=Math.min(80,blocks);
            data[24]=(byte)count;
            Arrays.fill(data,25,25+count,(byte)0x30);
        }
        ByteBuffer.wrap(data).putShort(offset-2,(short)(3*plane));
        // One bit per channel. Preserve the strongest channel for very dim colors.
        for(int x=0;x<width;x++){
            int at=30+(x/8)*20;
            int max=Math.max(f[at]&255,Math.max(f[at+1]&255,f[at+2]&255));
            for(int c=0;c<3;c++)if(max>0&&(f[at+c]&255)>=Math.min(128,max))for(int y=0;y<16;y++){
                if((f[33+(x/8)*20+y]&(1<<(x%8)))!=0)
                    data[offset+c*plane+2*x+y/8]|=(byte)(128>>(y%8));
            }
        }
        for(int pos=0;pos<data.length;pos+=128){
            int len=Math.min(128,data.length-pos);
            ByteBuffer b=ByteBuffer.allocate(8+len);
            b.put((byte)(scroll?2:3)).put((byte)0).putShort((short)data.length)
                .putShort((short)(pos/128)).put((byte)len).put(data,pos,len);
            byte check=0;
            for(int i=1;i<b.position();i++)check^=b.get(i);
            b.put(check);
            packets.add(envelope(b.array()));
        }
        return packets;
    }
}
