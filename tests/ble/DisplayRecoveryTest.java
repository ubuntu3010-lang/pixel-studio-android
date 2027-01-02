package fr.pixelstudio.community;
import static fr.pixelstudio.community.Handler.advance;

// The panel answers the handshake, then goes silent before displaying anything.
public class DisplayRecoveryTest extends Reconnect {
    public static void main(String[] args) {
        panel.start(0);advance(0);succeed(0);
        state(current(),22,0);
        long loss=Handler.now;
        retry(0,2);
        for(int i=1;i<=5;i++){
            discovery(i);services();subscribe();
            BluetoothGatt g=current();
            g.written(0);g.ack(1,0x83);
            assert panel.ready&&panel.health.since<0;
            assert g.pending.data[2]==4;
            if(i%2==0){
                g.written(0);g.ack(4,1);
                assert g.pending.data[2]==0;
                for(int j=0;j<10;j++)g.written(0);
            }else g.written(0);
            advance(6000);
            assert !panel.ready&&panel.health.recoveries==0;
            retry(i,2);
        }
        succeed(6);
        assert panel.health.recoveries==1;
        assert panel.health.since-loss>60000;
        assert panel.health.lastRecoveryMs==panel.health.since-loss;
        state(current(),22,0);retry(0,2);succeed(1);
        assert panel.health.recoveries==2;
        panel.dispose();advance(360000);
        assert Handler.events.isEmpty()&&PowerManager.held==0;
        System.out.println("PASS: missing brightness/frame acknowledgements preserve backoff until first display");
    }
}
