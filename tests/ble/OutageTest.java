package fr.pixelstudio.community;
import static fr.pixelstudio.community.Handler.advance;

public class OutageTest extends Reconnect {
    public static void main(String[] args){
        panel.start(0);advance(0);succeed(0);
        panel.radio(BluetoothAdapter.STATE_OFF);
        advance(PanelLink.LONG_LOSS-1);
        assert owner.notices==0&&!panel.prolonged;
        advance(1);
        assert owner.notices==1&&panel.prolonged&&panel.outage()==300000;
        assert panel.health.events.split(",")[0].endsWith(":8");
        advance(60000);assert owner.notices==1&&PowerManager.held==0;
        panel.radio(BluetoothAdapter.STATE_ON);advance(1500);succeed(0);
        assert owner.notices==2&&!panel.prolonged&&panel.outage()==-1;
        panel.radio(BluetoothAdapter.STATE_OFF);panel.dispose();advance(360000);
        assert owner.notices==2;
        System.out.println("PASS: one warning after five minutes, cleared by confirmed recovery, silent after pause");
    }
}
