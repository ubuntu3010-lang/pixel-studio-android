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
        int previous=0;
        for(int i=0;i<1000;i++){
            int delay=LinkPolicy.retrySeconds(i);
            assert delay>=previous&&delay<=15;
            previous=delay;
        }
        System.out.println("OK: staggered BLE startup, absent panel, bounded retries");
    }
}
