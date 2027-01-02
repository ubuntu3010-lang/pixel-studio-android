package fr.pixelstudio.community;
import static fr.pixelstudio.community.Handler.advance;

public class OutageTest extends Reconnect {
    static void wake(boolean found){
        int n=BluetoothDevice.opens;
        panel.radio(BluetoothAdapter.STATE_ON);panel.radio(BluetoothAdapter.STATE_ON);
        advance(1500);
        ScanCallback scan=bt.scanner.active;
        assert scan!=null&&panel.prolonged;
        scan.onScanResult(1,new ScanResult("other"));advance(0);
        assert BluetoothDevice.opens==n;
        if(found){
            scan.onScanResult(1,new ScanResult("panel"));
            advance(LinkPolicy.PROBE_SETTLE_MS);
        }else advance(5000);
        assert BluetoothDevice.opens==n+1&&bt.scanner.active==null;
        assert panel.prolonged&&panel.health.since<0;
        succeed(0);
        assert !panel.prolonged&&panel.outage()==-1;
    }
    public static void main(String[] args){
        panel.start(0);advance(0);succeed(0);
        panel.radio(BluetoothAdapter.STATE_OFF);
        advance(PanelLink.LONG_LOSS-1);
        assert owner.notices==0&&!panel.prolonged;
        advance(1);
        assert owner.notices==1&&panel.prolonged&&panel.outage()==300000;
        assert panel.health.events.split(",")[0].endsWith(":8");
        advance(60000);assert owner.notices==1&&PowerManager.held==0;
        wake(true);
        assert owner.notices==2&&panel.health.recoveries==1;
        panel.radio(BluetoothAdapter.STATE_OFF);
        // Advance the elapsed clock without running the sleeping handler.
        Handler.now+=310000;
        assert !panel.prolonged;
        panel.radio(BluetoothAdapter.STATE_ON);
        assert panel.prolonged&&owner.notices==3;
        wake(false);
        assert owner.notices==4&&panel.health.recoveries==2;
        panel.radio(BluetoothAdapter.STATE_OFF);panel.dispose();advance(360000);
        panel.radio(BluetoothAdapter.STATE_ON);advance(5000);
        assert owner.notices==4&&Handler.events.isEmpty()&&PowerManager.held==0;
        System.out.println("PASS: prolonged loss, deep sleep, targeted scan, fallback and paused panel");
    }
}
