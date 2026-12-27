package fr.pixelstudio.community;

import java.util.Arrays;
import java.util.Calendar;
import java.util.zip.CRC32;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public final class PixelFrameTest {
    public static void main(String[] args) {
        Calendar clock=Calendar.getInstance();
        clock.set(2026,Calendar.DECEMBER,25,11,9,59);
        assert Arrays.equals(PixelFrame.sync(clock),new byte[]{8,0,1,-128,11,9,59,0});
        assert PixelFrame.power(false)[4]==0&&PixelFrame.power(true)[4]==1;
        assert PixelFrame.light(0)[4]==1&&PixelFrame.light(105)[4]==100;
        for(int w:new int[]{64,72,256,2040}){
            int[] mask=new int[w*16];
            mask[0]=mask[7]=mask[8]=mask[w*16-1]=-1;
            byte[] data=PixelFrame.text(mask,w,0x82dfff,50);
            ByteBuffer b=ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
            assert data.length==29+20*w/8 && b.getShort(0)==data.length;
            assert b.getShort(2)==0x100 && b.getInt(5)==data.length-15 && b.getShort(13)==0;
            CRC32 crc=new CRC32();
            crc.update(data,15,data.length-15);
            assert (int)crc.getValue()==b.getInt(9);
            assert (data[15]&255)==w/8&&data[19]==(w==64?0:1);
            assert (data[33]&255)==129 && data[53]==1 && (data[data.length-1]&255)==128;
        }
        try{PixelFrame.text(new int[65*16],65,0,30);throw new AssertionError();}
        catch(IllegalArgumentException expected){}
        System.out.println("OK: ACT1033, power, time, brightness, text framing, direction and scroll");
    }
}
