package fr.pixelstudio.community;
public class LinkPolicyTest {
    public static void main(String[] args){
        assert LinkPolicy.phoneDelay(false,false,8500)==0;
        assert LinkPolicy.phoneDelay(true,true,8500)==0;
        assert LinkPolicy.phoneDelay(true,false,-1)==0;
        long remaining=LinkPolicy.PANEL_WINDOW_MS;
        while(remaining>0){
            int d=LinkPolicy.phoneDelay(true,false,remaining);
            assert d>0&&d<=250&&d<=remaining;
            remaining-=d;
        }
        assert LinkPolicy.phoneDelay(true,false,remaining)==0;
        assert LinkPolicy.connectionTimeout(0)==12000&&LinkPolicy.connectionTimeout(2)==16000;
        assert LinkPolicy.discoveryTimeout(0)==15000;
        assert LinkPolicy.discoveryTimeout(1)-LinkPolicy.discoveryDelay(1)>30000;
        assert LinkPolicy.DISCONNECT_GRACE_MS<1000*LinkPolicy.retrySeconds(0);
        LinkPolicy.Recovery first=new LinkPolicy.Recovery(),second=new LinkPolicy.Recovery();
        first.failedIdentification();
        assert !first.take();
        first.failedIdentification();
        assert first.pending()&&!second.pending();
        assert first.take()&&!first.take();
        first.failedIdentification();first.reset();first.failedIdentification();
        assert !first.pending();
        assert LinkPolicy.writeTimeout(true,189)==6000&&LinkPolicy.writeTimeout(true,409)==6000;
        assert LinkPolicy.writeTimeout(true,601)==24000&&LinkPolicy.writeTimeout(false,189)==24000;
        assert LinkPolicy.writeTimeout(true,5500)==52000;
        int previous=0;
        for(int i=0;i<1000;i++){
            int delay=LinkPolicy.retrySeconds(i);
            assert delay>=previous&&delay<=15;
            previous=delay;
        }
        System.out.println("OK: staggered BLE startup, absent panel, bounded retries");
    }
}
