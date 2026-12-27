package fr.pixelstudio.community;
import java.util.Arrays;
import static java.nio.charset.StandardCharsets.UTF_8;
public class AncsTest implements Ancs.Sink {
    Ancs a=new Ancs(this);
    byte[] cmd;
    String label;
    int removed;
    boolean bad;
    public void request(byte[] bytes){cmd=bytes;}
    String app;
    int choice=1;
    public int fields(String app,String name){
        assert !name.contains("Alice") && !name.contains("Bonjour");
        return choice;
    }
    boolean reminders=true;
    public boolean remindersEnabled(){return reminders;}
    public void display(int id,String source,String text){app=source;label=text;}
    public void remove(int id){removed=id;}
    public void invalid(){bad=true;}
    public void complete(){}
    void send(int event,int flags,int id){a.event(new byte[]{(byte)event,(byte)flags,0,1,(byte)id,0,0,0});}
    void reply(String s){
        byte[] data=s.getBytes(UTF_8);
        int n=cmd[0]==0?6:cmd.length;
        byte[] answer=Arrays.copyOf(cmd,n+2+data.length);
        answer[n]=(byte)data.length;
        answer[n+1]=(byte)(data.length>>8);
        System.arraycopy(data,0,answer,n+2,data.length);
        cmd=null;
        for(byte b:answer)a.fragment(new byte[]{b});
    }
    void test(){
        send(0,4,1);send(0,1,2);send(1,0,3);
        assert cmd==null;
        send(0,0,4);
        assert Arrays.equals(cmd,new byte[]{0,4,0,0,0,0});
        send(0,0,5);
        reply("com.apple.MobileSMS");
        assert cmd[0]==1 && cmd[cmd.length-1]==0;
        reply("Messages");
        assert label.equals("Messages") && app.equals("com.apple.MobileSMS");
        assert cmd[1]==5;
        reply("com.apple.reminders");
        assert Arrays.equals(cmd,new byte[]{0,5,0,0,0,1,120,0});
        reply("Préparer le sac 🎒");
        assert label.equals("Rappels · Préparer le sac 🎒");
        send(2,0,5);
        assert removed==5;
        send(0,0,6);send(2,0,6);reply("com.apple.reminders");
        assert cmd==null && !bad;
        send(0,0,8);reply("com.chess.iphone");
        assert label.equals("Chess.com") && cmd==null;
        send(0,0,9);reply("com.apple.MobileSMS");
        assert label.equals("Messages") && cmd==null;
        send(0,0,10);reply("fr.demo.école");
        assert cmd[0]==1 && cmd[cmd.length-1]==0;
        reply("École · 日本語 🎒");
        assert label.equals("École · 日本語 🎒");
        send(0,0,11);reply("org.demo.anonyme");reply("");
        assert label.equals("org.demo.anonyme");
        send(0,0,12);reply("org.demo.anonyme");reply("Nouveau nom");
        assert label.equals("Nouveau nom");
        send(0,0,13);reply("org.autre");send(0,0,14);a.unavailable();
        assert label.equals("org.autre") && cmd[1]==14;
        reply("com.apple.reminders");reply("Second rappel");
        assert label.equals("Rappels · Second rappel");
        for(int i=0;i<300;i++){
            send(0,0,15);reply("fr.demo.application."+i);
            assert cmd[0]==1 && cmd[cmd.length-1]==0;
            reply("Appli "+i);
            assert label.equals("Appli "+i);
        }
        reminders=false;
        send(0,0,16);reply("com.apple.reminders");
        assert cmd==null && label.equals("Appli 299");
        send(0,0,17);reply("com.chess.iphone");
        assert app.equals("com.chess.iphone") && label.equals("Chess.com");
        for(int i=1;i<=7;i++){
            choice=i;
            send(0,0,20+i);reply("com.chess.iphone");
            if((i&2)!=0){assert cmd[5]==1 && cmd[6]==120;reply("Alice");}
            if((i&4)!=0){assert cmd[5]==3 && (cmd[6]&255)==180 && cmd[7]==0;reply("Bonjour");}
            assert label.contains("Chess.com")==((i&1)!=0);
            assert label.contains("Alice")==((i&2)!=0);
            assert label.contains("Bonjour")==((i&4)!=0);
            assert cmd==null;
        }
        choice=0;send(0,0,30);reply("com.chess.iphone");assert cmd==null;
        choice=6;send(0,0,31);reply("com.chess.iphone");reply("");reply("");
        assert label.equals("Notification iPhone");
        choice=7;send(0,0,32);reply("com.chess.iphone");reply("Alice");
        a.discardDetails();reply("Bonjour");assert label.equals("Notification iPhone");
        send(0,0,33);reply("com.chess.iphone");a.unavailable();reply("Bonjour");
        assert label.equals("Chess.com · Bonjour");
        send(0,0,7);a.fragment(new byte[1025]);assert bad;
        System.out.println("OK: privacy, fragmentation, queue, UTF8, dismissal, flags, limits");
    }
    public static void main(String[] args){new AncsTest().test();}
}
