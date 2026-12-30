package fr.pixelstudio.community;
import static fr.pixelstudio.community.Handler.advance;

public class LostConnection extends Reconnect {
    static void loseLink(){
        BluetoothGatt old=current();
        state(old,22,0);
        // Already disconnected. Do not send a redundant disconnect.
        assert old.closed&&!old.disconnecting;
        retry(0,2);
    }
    static void stall(int n,int timeout,boolean background){
        BluetoothGatt old=current();
        advance(timeout-1);assert !old.closed&&!old.disconnecting;
        advance(1);assert old.disconnecting&&!old.closed;
        // A connected event for the cancelled request must be ignored.
        state(old,0,2);
        retry(n,2,background);
        assert !old.discovery&&old.closed;
    }
    public static void main(String[] args){
        panel.start(0);advance(0);
        for(int i=0;i<50;i++){
            int failures=i==0?0:1;
            owner.manager.connected=true;
            advance(LinkPolicy.CHECK_CONNECTION_MS-1);
            assert !current().discovery&&!panel.ready;
            advance(1+LinkPolicy.discoveryDelay(failures));
            assert current().discovery&&!panel.ready;
            state(current(),0,2); // Late callback must not restart discovery.
            finishDiscovery();
            owner.manager.connected=false;
            loseLink();
        }
        for(int i=0;i<50;i++){
            stall(1,LinkPolicy.connectionTimeout(1),false);
            stall(2,LinkPolicy.connectionTimeout(2),true);
            stall(3,LinkPolicy.AUTO_CONNECT_MS,false);
            assert current().transport==BluetoothDevice.TRANSPORT_AUTO;
            if(i%2==0){
                advance(LinkPolicy.EXTENDED_CONNECT_MS-1);
                succeed(4);
            }else{
                stall(4,LinkPolicy.EXTENDED_CONNECT_MS,false);
                assert current().transport==BluetoothDevice.TRANSPORT_LE;
                succeed(5);
            }
            loseLink();
            assert current().transport==BluetoothDevice.TRANSPORT_LE;
        }
        // A stale device-level hint cannot bypass actual service verification.
        owner.manager.connected=true;
        advance(LinkPolicy.CHECK_CONNECTION_MS+LinkPolicy.discoveryDelay(1));
        assert !panel.ready&&current().discovery;
        current().empty=true;
        current().cb.onServicesDiscovered(current(),0);advance(0);
        assert !panel.ready&&current().disconnecting;
        panel.dispose();advance(90000);
        assert Handler.events.isEmpty()&&PowerManager.held==0;
        System.out.println("PASS: 50 missing callbacks, 50 stalled reconnect cycles, stale device state, cooldown and cancellation");
    }
}
