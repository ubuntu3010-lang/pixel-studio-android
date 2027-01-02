package fr.pixelstudio.community;
import static fr.pixelstudio.community.Handler.advance;

// The phone radio stays on. Model a peripheral that vanishes for more than
// five minutes, then returns. This cannot test actual RF range or power loss.
public class PeripheralReturnTest extends Reconnect {
    static void absent(int status, int cycle){
        BluetoothGatt first=current();
        state(first,status,0);
        long lost=Handler.now;
        int previous=BluetoothDevice.opens;
        while(Handler.now-lost<370000 || bt.scanner.active==null){
            advance(100);
            if(bt.scanner.active!=null) {
                bt.scanner.active.onScanResult(1,new ScanResult("other"));
                advance(0);
            }
            if(current().disconnecting&&!current().closed)state(current(),0,0);
            assert !panel.ready&&Handler.now-lost<480000;
        }
        assert panel.prolonged&&owner.notices==2*cycle+1;
        assert BluetoothDevice.opens>previous&&BluetoothDevice.opens-previous<25;
        ScanCallback scan=bt.scanner.active;
        scan.onScanResult(1,new ScanResult("panel"));
        advance(LinkPolicy.PROBE_SETTLE_MS);
        BluetoothGatt fresh=current();
        assert !fresh.closed&&fresh!=first;
        state(first,0,2);
        scan.onScanResult(1,new ScanResult("panel"));advance(0);
        assert current()==fresh&&!panel.ready;
        succeed(1);
        assert panel.health.recoveries==cycle+1;
        assert panel.health.lastRecoveryMs>=370000;
        assert !panel.prolonged&&owner.notices==2*cycle+2;
        assert panel.outage()==-1&&PowerManager.held==0;
    }
    public static void main(String[] args){
        panel.start(0);advance(0);succeed(0);
        for(int i=0;i<20;i++) absent(i%2==0?8:19,i);
        System.out.println("PASS: 20 simulated peripheral outages over six minutes, radio on, stale callbacks and confirmed display");
    }
}
