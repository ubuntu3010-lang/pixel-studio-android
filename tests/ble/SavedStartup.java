package fr.pixelstudio.community;
import static fr.pixelstudio.community.Handler.advance;

public class SavedStartup extends Reconnect {
    public static void main(String[] args){
        int delay=1200+LinkPolicy.STARTUP_SETTLE_MS;
        for(int i=0;i<50;i++){
            PanelLink paused=new PanelLink(owner,"panel",new SharedPreferences());
            paused.startSaved(1200);
            advance(delay-1);
            assert bt.scanner.active==null&&current()==null;
            advance(1);
            ScanCallback cb=bt.scanner.active;
            cb.onScanResult(1,new ScanResult("panel"));
            advance(LinkPolicy.PROBE_SETTLE_MS-1);
            assert bt.scanner.active==null&&current()==null;
            if(i%2==0)paused.radio(BluetoothAdapter.STATE_OFF);
            paused.dispose();
            cb.onScanResult(1,new ScanResult("panel"));
            advance(60000);
            assert current()==null&&Handler.events.isEmpty()&&PowerManager.held==0;
        }
        panel.startSaved(1200);
        advance(delay);
        bt.scanner.active.onScanResult(1,new ScanResult("panel"));
        advance(LinkPolicy.PROBE_SETTLE_MS);
        state(current(),133,0);
        assert Iphone.releases==0;
        retry(0,2);
        discovery(1);
        advance(LinkPolicy.discoveryTimeout(1)-LinkPolicy.discoveryDelay(1));
        assert Iphone.releases==1;
        retry(1,2,true);
        succeed(2);
        assert Iphone.releases==1;
        panel.dispose();
        System.out.println("PASS: saved panel startup, 50 scan cancellations, 133 and stalled discovery, isolated recovery");
    }
}
