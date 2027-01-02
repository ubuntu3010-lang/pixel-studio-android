package fr.pixelstudio.community;
import static fr.pixelstudio.community.Handler.advance;

public class HealthTest extends Reconnect {
    public static void main(String[] args){
        panel.start(0);advance(0);succeed(0);
        PanelHealth h=panel.health;
        assert h.recoveries==0&&h.lastLoss==0&&h.events.isEmpty();
        panel.checkPanel();
        BluetoothGatt g=current();
        assert g.pending.data[2]==4&&g.pending.data[4]==15;
        panel.checkPanel(); // Don't duplicate a pending check.
        advance(37);g.written(0);assert h.test==2;
        advance(14);g.ack(4,1);
        assert h.test==3&&h.testMs==51&&g.pending==null;
        state(g,22,0);assert h.lastLoss>0&&h.since<0;
        long loss=h.lastLoss;
        retry(0,2);advance(LinkPolicy.connectionTimeout(1));
        assert h.lastLoss==loss&&h.recoveries==0;
        retry(1,2);succeed(2);
        assert h.recoveries==1&&h.events.split(",").length==3;
        panel.dispose();assert h.recoveries==1&&h.lastLoss==loss;
        SharedPreferences store=new SharedPreferences();
        PanelHealth journal=new PanelHealth(store);
        for(int i=0;i<30;i++){
            journal.received(false,0);
            assert journal.latency==-1;
            journal.failure(PanelHealth.WRITE);
        }
        journal.received(true,7);
        PanelHealth restored=new PanelHealth(store);
        assert restored.recoveries==30&&restored.lastLoss==journal.lastLoss;
        assert restored.events.split(",").length==20&&restored.events.matches("[0-9:,]+");
        assert restored.since<0&&restored.latency<0&&restored.test==0;
        assert new PanelHealth(new SharedPreferences()).events.isEmpty();
        SharedPreferences second=new SharedPreferences();
        PanelHealth link=new PanelHealth(second);
        assert link.lastRecoveryMs==-1;
        link.received(true,0);link.failure(PanelHealth.LOST);
        advance(5012);link.failure(PanelHealth.CONNECT);
        advance(500);link.received(true,1);link.received(true,4);
        assert link.lastRecoveryMs==-1;
        advance(273);link.received(true,0);
        assert link.lastRecoveryMs==5785 && link.recoveries==1;
        advance(1000);link.received(true,7);
        assert new PanelHealth(second).lastRecoveryMs==5785;
        assert new PanelHealth(new SharedPreferences()).lastRecoveryMs==-1;
        System.out.println("PASS: real ACK required, no duplicate checks, separate profiles, bounded numeric history and restart");
    }
}
