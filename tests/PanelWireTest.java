package fr.pixelstudio.community;

import java.util.*;
import java.security.MessageDigest;
import java.io.ByteArrayOutputStream;

public class PanelWireTest {
    // Reference packets for this same deterministic bitmap, generated independently
    // with idotmatrix 0.0.9 Text and coolledx 0.1.0 create_image_output + SetImage.
    static void vector(PanelProfile p,int w,String expected)throws Exception{
        int[] pixels=new int[w*16];
        for(int y=0;y<16;y++)for(int x=0;x<w;x++)if((7*x+13*y)%17<4)pixels[y*w+x]=-1;
        byte[] frame=PixelFrame.text(pixels,w,0xff00ff,40,p);
        List<byte[]> packets=PanelWire.encode(p,frame);
        MessageDigest hash=MessageDigest.getInstance("SHA-256");
        if(p.cool()){
            assert Arrays.equals(raw(packets.remove(0)),new byte[]{6,(byte)(w>p.width?2:1)});
            if(w>p.width)assert Arrays.equals(raw(packets.remove(0)),new byte[]{7,40});
        }
        for(byte[] packet:packets)hash.update(packet);
        StringBuilder actual=new StringBuilder();
        for(byte b:hash.digest())actual.append(String.format("%02x",b));
        assert expected.equals(actual.toString()):p.family()+" "+w+" "+actual;
    }
    static byte[] raw(byte[] b){
        assert b[0]==1&&b[b.length-1]==3;
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        for(int i=1;i<b.length-1;i++)out.write(b[i]==2?b[++i]-4:b[i]);
        byte[] bytes=out.toByteArray();
        assert ((bytes[0]&255)*256+(bytes[1]&255))==bytes.length-2;
        return Arrays.copyOfRange(bytes,2,bytes.length);
    }
    public static void main(String[] args)throws Exception{
        PanelProfile idot=PanelProfile.IDOT,cool=PanelProfile.cool(96,16);
        assert PanelProfile.candidate("IDM-123",null)==idot;
        assert PanelProfile.candidate("CoolLEDX",new byte[8])==null;
        assert PanelProfile.candidate("CoolLEDX",null)==null;
        byte[] adv=new byte[11];
        adv[6]=16;
        for(int w=0;w<256;w++){
            adv[8]=(byte)w;
            assert PanelProfile.candidate("CoolLEDM",adv)==null;
            assert PanelProfile.candidate("CoolLEDX",adv)!=null==(w>=32&&w%8==0);
            PanelProfile p=PanelProfile.candidate("CoolLEDX",adv);
            if(p==null)continue;
            assert PanelProfile.stored(p.type).width==w;
            for(int width:new int[]{w,p.limit}){
                int[] pixels=new int[width*16];
                pixels[0]=pixels[pixels.length-1]=-1;
                byte[] f=PixelFrame.text(pixels,width,0x010000,40,p);
                List<byte[]> parts=PanelWire.encode(p,f);
                ByteArrayOutputStream payload=new ByteArrayOutputStream();
                int count=0;
                for(int i=width==w?1:2;i<parts.size();i++){
                    byte[] body=raw(parts.get(i));
                    assert body[0]==(width==w?3:2);
                    assert ((body[4]&255)*256+(body[5]&255))==count++;
                    assert (body[6]&255)==body.length-8;
                    int xor=0;
                    for(int j=1;j<body.length;j++)xor^=body[j];
                    assert xor==0;
                    payload.write(body,7,body.length-8);
                }
                byte[] data=payload.toByteArray();
                int off=width==w?26:107;
                assert data.length==off+6*width;
                assert (data[off]&255)==128&&data[off+2*width-1]==1;
                for(int i=off+2*width;i<data.length;i++)assert data[i]==0;
            }
        }
        adv[6]=32;adv[8]=96;
        assert PanelProfile.candidate("CoolLEDX",adv)==null;
        assert PanelProfile.stored(idot.type)==idot;
        assert PanelProfile.identify(idot.type)==null&&PanelProfile.identify(cool.type)==null;
        for(int w=32;w<64;w+=8){
            int[] time=LedFont.narrowClock(w,"08:28:08");
            int left=(w-31)/2;
            assert time[7*w+left+30]!=0; // the last digit's right edge
            for(int y=0;y<16;y++){
                assert time[y*w+w-1]==0;
                for(int x=0;x<w;x++)if(y<5||y>11)assert time[y*w+x]==0;
            }
        }
        byte[] power=PixelFrame.power(true);
        assert PanelWire.encode(null,power).get(0)==power;
        assert PanelWire.encode(PanelProfile.DEFAULT,power).get(0)==power;
        assert Arrays.equals(raw(PanelWire.encode(cool,power).get(0)),new byte[]{9,1});
        assert Arrays.equals(raw(PanelWire.encode(cool,PixelFrame.light(100)).get(0)),new byte[]{8,-1});
        assert PanelWire.encode(idot,PixelFrame.light(1)).get(0)[4]==5;
        vector(cool,96,"b602b271f91438a32e21bc5789fc15d3777a01d0a4a1d3aa05ae30939861432f");
        vector(cool,120,"815d39e62d30fcbcf345a02f21825b68a1b42032808624a218f90610cb561f18");
        vector(idot,32,"6b80d99e13c8e9df05bf2ec098a0becb220e27b43c7f7879c497c0300ef827ee");
        vector(idot,80,"c407e781abf59d66662583246c48a45c78409ae9a708c9b913ff1286241775f0");
        System.out.println("OK: 4 reference vectors, all 28 CoolLEDX widths, BLE profiles, controls, checksums");
    }
}
