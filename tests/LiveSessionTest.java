package fr.pixelstudio.community;
import java.util.Arrays;

public final class LiveSessionTest {
    static String show(LiveSession s,long now){
        s.advance(now);return s.text(now,"18:25:09");
    }
    public static void main(String[] args){
        assert LiveSession.clockDelay(false,123456)==56544;
        assert LiveSession.clockDelay(false,120000)==60000;
        assert LiveSession.clockDelay(true,123456)==544;
        assert DisplayWindow.until("Lecture",1000,901000)==31000;
        assert DisplayWindow.until("Coucher",1000,61000)==31000;
        assert DisplayWindow.until("Lecture",1000,17000)==17000;
        assert DisplayWindow.until("Météo",1000,121000)==121000;
        assert DisplayWindow.until("Emploi du temps",1000,781000)==781000;
        assert DisplayWindow.until("Perso#0",1000,1801000)==1801000;
        assert DisplayWindow.after("Coucher",true).equals("Nuit");
        assert DisplayWindow.after("Coucher",false).equals("Maison");
        assert DisplayWindow.after("Lecture",true).equals("Maison");
        assert DisplayWindow.remaining(30000,31000)==1;
        LiveSession s=new LiveSession();
        assert s.command("message","Hello",0);
        assert show(s,29999).equals("Hello");
        assert show(s,30000).equals("18:25:09");
        s=new LiveSession();
        assert show(s,0).equals("18:25:09");
        s.command("seconds","",1);
        assert show(s,10).equals("18:25");
        for(String invalid:new String[]{"","-1","1.5","0","86400","99999999"})
            assert !s.command("timer",invalid,100);
        assert s.command("timer","300",100);
        assert show(s,100).equals("05:00");
        assert show(s,101).equals("05:00");
        assert s.nextChange(101,123456)==999;
        assert s.nextChange(275,123630)==825;
        assert show(s,1100).equals("04:59");
        assert s.command("toggle","",1101);
        assert show(s,120000).equals("04:59");
        assert s.command("toggle","",120000);
        assert s.command("message","Silence",120001);
        assert show(s,150000).equals("Silence");
        assert show(s,150001).equals("04:29");
        assert s.nextChange(150001,333333)==998;
        assert show(s,418998).equals("00:01");
        s.command("message","Text",418998);
        assert show(s,418999).equals("00:00");
        assert s.nextChange(418999,0)==8000;
        assert s.nextChange(426998,0)==1;
        assert show(s,426998).equals("00:00");
        assert show(s,426999).equals("18:25");
        s.command("timer","86399",500000);
        assert show(s,500000).equals("23:59:59");
        s.command("stopwatch","",600000);
        assert show(s,600999).equals("00:00");
        assert s.nextChange(600999,100)==1;
        assert show(s,4199999).equals("59:59");
        assert show(s,4200000).equals("01:00:00");
        s.command("toggle","",4200100);
        assert show(s,5200000).equals("01:00:00");
        s.command("toggle","",5200000);
        assert show(s,5200900).equals("01:00:01");
        assert show(s,120000000).equals("23:59:59")&&!s.running;
        assert s.command("score","12,7",120000000);
        assert !s.command("score","100,0",120000000);
        assert show(s,120000001).equals("12 - 7");
        assert !s.command("art","111",120000001);
        char[] pixels=new char[1024];Arrays.fill(pixels,'0');
        assert !s.command("art",new String(pixels),120000001);
        pixels[0]=pixels[1023]='1';
        String bits=new String(pixels);
        assert s.command("art",bits,120000002);
        assert show(s,120000003).equals(bits);
        for(int i=0x81;i<=0x93;i++){
            PanelProfile p=PanelProfile.identify(i);
            if(p==null)continue;
            byte[] data=LiveSession.art(bits,0xffffff,40,p);
            assert data.length<12288&&data[19]==0;
            if(p==PanelProfile.DEFAULT){
                assert data[33]==1;
                assert (data[data.length-1]&255)==128;
            }
        }
        assert s.command("message","Bonjour",120000004);
        assert s.command("dismiss","",120000005);
        assert show(s,120000006).equals(bits);
        LiveSession alerts=new LiveSession();
        assert alerts.alertWindow(0)==30000;
        alerts.command("timer","40",1000);
        assert alerts.alertWindow(2000)==30000;
        assert alerts.alertWindow(37250)==3750;
        assert alerts.alertWindow(41000)==0&&alerts.alertWindow(48999)==0;
        assert alerts.alertWindow(49000)==30000&&alerts.tool.equals("clock");
        alerts.command("message","Hello",50000);
        assert alerts.alertWindow(50001)==0&&alerts.alertWindow(80000)==30000;
        assert LiveSession.hour(0,true)==12&&LiveSession.hour(12,true)==12;
        assert LiveSession.hour(13,true)==1&&LiveSession.hour(23,false)==23;
        LiveSession extra=new LiveSession();
        assert !extra.command("extend","",0);
        assert extra.command("timer","10",0)&&extra.value(300)==9700&&extra.value(5000)==5000;
        assert extra.command("extend","",5000)&&extra.value(5000)==35000;
        assert extra.command("toggle","",6000)&&extra.command("extend","",8000);
        assert !extra.running&&extra.value(10000)==64000&&extra.total==70000;
        assert extra.command("toggle","",10000)&&extra.value(74000)==0;
        assert !extra.command("extend","",74000);
        assert extra.command("timer","86399",83000)&&!extra.command("extend","",83000);
        LiveSession pulse=new LiveSession();
        assert pulse.command("timer","31",0);
        int amber=0xffbf57;
        assert LiveSession.timerColor(amber,30001,true)==amber;
        assert LiveSession.timerColor(amber,240,true)==0x3d0000;
        assert LiveSession.timerColor(amber,240,false)==0xff0000;
        int previous=amber;
        for(int second=30;second>0;second--){
            long left=second*1000L;
            int color=LiveSession.timerColor(amber,left,false);
            assert (color&65535)<(previous&65535);
            previous=color;
            long time=31000-left;
            int half=second>20?1000:second>5?500:250;
            assert pulse.nextChange(time,0)==half;
            assert pulse.nextChange(time+half-1,0)==1;
            int first=LiveSession.timerColor(amber,left,true);
            int next=LiveSession.timerColor(amber,left-half,true);
            assert first!=0&&next!=0&&first!=next;
        }
        assert LiveSession.timerColor(amber,0,true)==0xff0000;
        assert pulse.command("toggle","",29555)&&pulse.nextChange(29600,0)==0;
        assert pulse.command("extend","",30000);
        assert LiveSession.timerColor(amber,pulse.value(30001),false)==amber;
        LiveSession saved=new LiveSession();
        saved.command("timer","300",1000);
        saved.command("message","Hello",1500);
        saved.suspend(2345);
        assert !saved.running&&saved.value(999999)==298655&&saved.message.isEmpty();
        assert saved.command("toggle","",1000000)&&saved.value(1000100)==298555;
        saved.command("stopwatch","",2000000);
        saved.suspend(2002400);
        assert !saved.running&&saved.value(3000000)==2400;
        saved.command("score","12,8",3000000);saved.suspend(3000001);
        assert saved.text(4000000,"").equals("12 - 8");
        saved.command("art",bits,4000000);saved.suspend(4000001);
        assert saved.text(5000000,"").equals(bits);
        System.out.println("OK: live tools, overlay, sleep gaps, limits, timer expiry and drawing frames");
    }
}
