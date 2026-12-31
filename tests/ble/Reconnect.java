package fr.pixelstudio.community;
import static fr.pixelstudio.community.Handler.advance;

public class Reconnect {
    static final BluetoothAdapter bt=BluetoothAdapter.instance;
    static final LedService owner=new LedService();
    static final PanelLink panel=new PanelLink(owner,"panel",new SharedPreferences());
    static BluetoothGatt current(){return BluetoothDevice.current;}
    static void state(BluetoothGatt g,int code,int state){
        g.cb.onConnectionStateChange(g,code,state); advance(0);
    }
    static void discovery(int failures){
        BluetoothGatt g=current();
        state(g,0,2);state(g,0,2);
        advance(LinkPolicy.discoveryDelay(failures));
        assert g.discovery&&!panel.ready;
    }
    static void services(){
        BluetoothGatt g=current();
        g.cb.onServicesDiscovered(g,0); advance(0);assert g.desc!=null;
        g.cb.onServicesDiscovered(g,129);advance(0);assert !g.closed;
    }
    static void subscribe(){
        BluetoothGatt g=current();
        g.cb.onDescriptorWrite(g,g.desc,0); advance(0);
        assert g.pending!=null&&!panel.ready;
    }
    static int recoveries;
    static void succeed(int failures){
        discovery(failures);finishDiscovery();
    }
    static void finishDiscovery(){
        services();subscribe();
        BluetoothGatt g=current();
        for(int cmd:new int[]{1,4,0,7}){
            assert g.pending!=null&&g.pending.data[2]==cmd;
            int len=(g.pending.data[0]&255)+256*(g.pending.data[1]&255);
            assert len==(cmd==0?189:cmd==1?8:5);
            // Wrong confirmation should never advance the transaction.
            g.ack(42,1);
            while(len>20){g.written(0);len-=20;}
            assert g.pending.data.length==len;
            boolean first=(recoveries%2==0);
            if(!first)g.written(0);
            g.ack(cmd,cmd==1?0x83:1);
            if(first)g.written(0);
        }
        assert panel.ready&&g.pending==null&&PowerManager.held==0;
        advance(60000);
        assert current()==g&&!g.closed&&panel.ready&&Handler.events.isEmpty();
        recoveries++;
    }
    static void retry(int previous,int variant){
        retry(previous,variant,false);
    }
    static void retry(int previous,int variant,boolean background){
        BluetoothGatt stale=current();
        int delay=LinkPolicy.retrySeconds(previous);
        if(background)delay=Math.max(delay,LinkPolicy.RECOVERY_PAUSE_SECONDS);
        long wait=1000L*delay;
        if(!stale.closed){
            assert stale.disconnecting;
            BluetoothGattDescriptor previousDescriptor=stale.desc;
            stale.cb.onServicesDiscovered(stale,0);advance(0);
            assert stale.desc==previousDescriptor;
            if(variant%2==0)state(stale,0,0);
            else {
                advance(LinkPolicy.DISCONNECT_GRACE_MS-1);assert !stale.closed;
                advance(1);wait-=LinkPolicy.DISCONNECT_GRACE_MS;
            }
        }
        assert stale.closed&&!panel.ready&&PowerManager.held==0;
        int n=BluetoothDevice.opens;
        advance(wait-1);
        assert bt.scanner.active==null&&BluetoothDevice.opens==n;
        advance(1);
        if(!background&&owner.permission==0){
            ScanCallback cb=bt.scanner.active;assert cb!=null;
            cb.onScanResult(1,new ScanResult("stranger"));advance(0);
            assert current()==stale;
            if(variant%3==0)cb.onScanFailed(2);
            if(variant%3==1)advance(5000);
            if(variant%3==2)cb.onScanResult(1,new ScanResult("panel"));
            advance(0);
            cb.onScanResult(1,new ScanResult("panel"));advance(variant%3==2?LinkPolicy.PROBE_SETTLE_MS:0);
        }
        assert current().background==background;state(stale,133,0);
        stale.cb.onServicesDiscovered(stale,0);advance(0);
        assert bt.scanner.active==null&&BluetoothDevice.opens==n+1&&!current().closed;
    }
    public static void main(String[] args){
        panel.start(0);advance(0);
        for(int i=0;i<100;i++){
            discovery(i);
            advance(LinkPolicy.discoveryTimeout(i)-LinkPolicy.discoveryDelay(i));
            assert panel.status.contains("Identification");
            retry(i,i,i%2==1);
        }
        // Even if Android never establishes the background connection, revert to direct.
        assert current().background;
        advance(LinkPolicy.AUTO_CONNECT_MS-1);assert !current().closed;
        advance(1);retry(100,2);succeed(101);
        state(current(),22,0);retry(0,2);
        for(int i=1;i<=2;i++){
            discovery(i);
            // Some stacks disconnect before the discovery deadline.
            if(i==1)state(current(),22,0);
            else advance(LinkPolicy.discoveryTimeout(i)-LinkPolicy.discoveryDelay(i));
            retry(i,i,i==2);
        }
        succeed(3);
        System.out.println("PASS: bounded background connection, fallback to direct, recovery reset after success");
        System.out.println("PASS: 100 lost discovery callbacks in a row, delayed callbacks ignored, display restored");
        for(int i=0;i<200;i++){
            state(current(),22,0);owner.permission=i%4==0?-1:0;retry(0,i);
            BluetoothGatt g=current();
            switch(i%10){
                case 0:state(g,133,0);break;
                case 1:advance(LinkPolicy.connectionTimeout(1));break;
                case 2:discovery(1);g.empty=true;g.cb.onServicesDiscovered(g,0);break;
                case 3:discovery(1);g.cb.onServicesDiscovered(g,129);break;
                case 4:discovery(1);services();advance(12000);break;
                case 5:discovery(1);services();g.cb.onDescriptorWrite(g,g.desc,1);break;
                case 6:discovery(1);services();subscribe();g.written(1);break;
                case 7:discovery(1);services();subscribe();g.written(0);advance(24000);break;
                case 8:discovery(1);services();subscribe();g.written(0);g.ack(1,0x83);g.written(0);g.ack(4,0);break;
                case 9:discovery(1);services();subscribe();g.written(0);g.ack(1,0x83);g.written(0);g.ack(4,1);g.written(0);state(g,8,0);break;
            }
            advance(0);retry(i%10>=8?0:1,i+1);
            succeed(i%10>=8?1:2);
        }
        System.out.println("PASS: 200 drops and retries across 10 failures, scan fallback, both notification/write orders");
        owner.permission=0;
        state(current(),22,0);retry(0,2);
        advance(LinkPolicy.connectionTimeout(1));retry(1,2);
        advance(LinkPolicy.connectionTimeout(2));retry(2,2,true);
        succeed(3);
        System.out.println("PASS: two timed-out connections to a visible panel trigger Android background recovery");
        for(int i=0;i<100;i++){
            if(i%2==0){state(current(),133,0);advance(2000);assert bt.scanner.active!=null;}
            bt.enabled=false;panel.radio(13);panel.radio(10);
            advance(90000);assert current().closed&&bt.scanner.active==null&&Handler.events.size()==1&&Handler.events.peek().when+panel.outage()==Handler.now+PanelLink.LONG_LOSS;
            bt.enabled=true;panel.radio(12);panel.radio(12);advance(1500);succeed(0);
        }
        BluetoothGatt old=current();
        state(old,133,0);advance(2000);ScanCallback scan=bt.scanner.active;
        int before=BluetoothDevice.opens;
        panel.dispose();scan.onScanResult(1,new ScanResult("panel"));state(old,0,2);advance(60000);
        assert BluetoothDevice.opens==before&&bt.scanner.active==null&&PowerManager.held==0&&Handler.events.isEmpty();
        // Suspending a panel during a stuck disconnect must cancel the pending restart.
        PanelLink paused=new PanelLink(owner,"panel",new SharedPreferences());
        paused.start(0);advance(0);
        BluetoothGatt stale=current();
        state(stale,0,2);
        advance(LinkPolicy.discoveryTimeout(0));
        assert stale.disconnecting&&!stale.closed;
        paused.dispose();assert stale.closed;
        state(stale,0,0);advance(60000);
        assert current()==stale&&Handler.events.isEmpty()&&PowerManager.held==0;
        assert recoveries==303;
        System.out.println("PASS: 100 Bluetooth restarts, suspension during scan, no orphan sessions or locks");
        System.out.println("PASS: "+recoveries+" display recoveries, "+BluetoothDevice.opens+" virtual GATT sessions");
    }
}
