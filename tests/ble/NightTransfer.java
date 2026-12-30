package fr.pixelstudio.community;
import static fr.pixelstudio.community.Handler.advance;

public class NightTransfer extends Reconnect {
    static void confirm(int command,int size){
        BluetoothGatt g=current();
        assert g.pending!=null;
        byte[] first=g.pending.data;
        assert first[2]==command&&first.length==size : first[2]+" size="+first.length+" expected="+size;
        int left=(first[0]&255)+256*(first[1]&255);
        while(left>size){g.written(0);left-=size;}
        assert g.pending.data.length==left;
        g.written(0);
        g.ack(command,1);
    }
    static void connect(){
        panel.start(0);advance(0);succeed(0);
        PanelScope.simulated.mode="Maison";
    }
    public static void main(String[] args){
        connect();
        if(args.length!=0&&args[0].equals("timer")){
            PanelScope.simulated.mode="Direct";
            BluetoothGatt g=current();
            g.allowMtu=true;
            Direct.live.tool="timer";Direct.live.text="00:04";Direct.live.delay=250;
            Direct.live.timerColor=0xff2100;
            panel.update();confirm(0,20);
            assert g.mtuRequests==1;
            g.cb.onMtuChanged(g,192,0);advance(0);
            for(int i=0;i<16;i++){
                Direct.live.timerColor=i%2==0?0x8c1100:0xff2100;
                advance(253);confirm(0,189);
            }
            Direct.live.tool="message";Direct.live.text="Hello";Direct.live.timerColor=-1;
            panel.update();confirm(0,20);
            panel.dispose();
            System.out.println("PASS: timer pulses use one negotiated write, messages keep standard writes");
            return;
        }
        if(args.length!=0&&args[0].equals("direct")){
            PanelScope.simulated.mode="Direct";
            panel.nightTest(true,false);
            assert panel.nightTestSeconds()==0;
            Direct.clock=true;
            panel.nightTest(true,false);
            assert panel.nightTestSeconds()==30;
            confirm(4,5);confirm(0,20);
            Direct.clock=false;panel.update();
            assert panel.nightTestSeconds()==0;
            confirm(4,5);confirm(0,20);
            panel.dispose();
            System.out.println("PASS: night preview in Live only during clock, cancels for tools");
            return;
        }
        // Timeout and failed writes both disable large writes for this session.
        int[] scenarios=args.length==0?new int[]{0,2,3,4,5}:new int[]{1};
        for(int variant:scenarios){
            BluetoothGatt g=current();
            g.allowMtu=variant!=0;
            panel.nightTest(true,true);
            assert panel.nightTestSeconds()==45;
            confirm(4,5);confirm(0,20);
            assert g.mtuRequests==1;
            if(variant==1){
                advance(1501); // No reply, then an obsolete callback.
                g.cb.onMtuChanged(g,192,0);
            }else if(variant>1)g.cb.onMtuChanged(g,variant==2?23:192,variant==3?1:0);
            advance(0);
            if(g.pending==null)advance(1003);
            if(variant==5){
                assert g.pending.data.length==189;
                PanelScope.simulated.mode="Direct";g.written(1);
                assert !panel.ready;
                retry(0,0);succeed(1);
                PanelScope.simulated.mode="Maison";g=current();g.allowMtu=true;
                panel.nightTest(true,false);confirm(4,5);confirm(0,20);
                assert g.mtuRequests==0&&panel.nightTestSeconds()==30;
                advance(1003);confirm(0,20);
                break;
            }
            int width=variant==4?189:20;
            confirm(0,width);
            // An incoming notification cannot brighten the running preview.
            PanelScope.simulated.alert=new AlertPriority.Alert();
            PanelScope.simulated.alert.text="alert";
            panel.update();
            assert g.pending==null&&panel.nightTestSeconds()>0;
            PanelScope.simulated.alert=null;
            while(panel.nightTestSeconds()>29){
                advance(1000);
                if(g.pending!=null)confirm(0,width);
            }
            advance(12000);
            assert g.pending==null;
            advance(4000);
            assert g.pending!=null;while(g.pending!=null)confirm(0,width);
            panel.nightTest(false,false);confirm(4,5);confirm(0,20);
            assert panel.nightTestSeconds()==0;
            PanelScope.simulated.mode="Direct";
            state(g,22,0);retry(0,0);succeed(1);
            PanelScope.simulated.mode="Maison";
        }
        panel.dispose();
        System.out.println("PASS: night preview, silent alerts, static interval, 189-byte write and MTU fallbacks");
    }
}
