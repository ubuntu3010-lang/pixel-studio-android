package fr.pixelstudio.community;
public class NightLightTest {
    public static void main(String[] args){
        assert NightLight.dim("Nuit")&&NightLight.dim("Heure seule")&&NightLight.dim("Coucher");
        for(String mode:new String[]{"Direct","Maison","Météo","Horloge","Lecture","Cours"})
            assert !NightLight.dim(mode);
        assert NightLight.level(1,NightLight.DEFAULT_DIVISOR)==0.125;
        assert NightLight.level(2,NightLight.DEFAULT_DIVISOR)==2;
        for(int i=1;i<=100;i++){
            assert NightLight.valid(i);
            assert NightLight.rgb(0xffffbf57,NightLight.divisor(i))==0xffffbf57;
        }
        assert !NightLight.valid(0)&&!NightLight.valid(0.13)&&!NightLight.valid(101);
        int[] mask=new int[64*16];mask[0]=-1;
        assert !NightLight.valid(1.0/128);
        for(int d:new int[]{48,64}){
            assert !NightLight.valid(1.0/d);
            assert NightLight.divisor(NightLight.level(1,d))==32;
            assert NightLight.level(2,d)==2;
        }
        for(int d:new int[]{2,4,8,16,32}){
            double value=NightLight.level(1,d);
            assert NightLight.divisor(value)==d;
            assert NightLight.rgb(0x000001,d)!=0;
            int color=NightLight.rgb(0xffffbf57,d);
            byte[] data=PixelFrame.text(mask,64,color,40);
            // Header RGB starts after the reserved byte at index 21.
            for(int i=0;i<3;i++)assert data[22+i]==(byte)(color>>(16-i*8));
            for(int offset=30;offset<data.length;offset+=20)
                for(int i=0;i<3;i++)assert data[offset+i]==data[22+i];
            if(d==8)assert color==0x20180b;
            if(d==32)assert color==0x080603;
            assert (data[33]&1)==1;
        }
        System.out.println("OK: night minimum 1% / 32, legacy settings, amber RGB, bit masks, day and direct untouched");
    }
}
