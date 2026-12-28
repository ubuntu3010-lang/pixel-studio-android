package fr.pixelstudio.community;
import java.io.*;
public class RelayEventTest {
    public static void main(String[] args)throws Exception{
        assert !RelayEvent.possiblePhone("iPhone")&&!RelayEvent.possiblePhone("Test IPHONE");
        assert RelayEvent.possiblePhone("Pixel")&&RelayEvent.possiblePhone("Galaxy");
        // Exercise both halves of a connection with cross-wired streams.
        PipedInputStream left=new PipedInputStream(),right=new PipedInputStream();
        DataOutputStream sender=new DataOutputStream(new PipedOutputStream(left));
        DataOutputStream receiver=new DataOutputStream(new PipedOutputStream(right));
        DataInputStream received=new DataInputStream(left);
        java.util.concurrent.FutureTask<Integer> sending=new java.util.concurrent.FutureTask<>(()->{
            int flags=RelayEvent.negotiate(new DataInputStream(right),sender,2,3);
            new RelayEvent(1,10,"org.example.chat","Chat","A","B").write(sender);
            return flags;
        });
        new Thread(sending).start();
        assert RelayEvent.negotiate(received,receiver,1,1)==1;
        assert sending.get()==1;
        assert RelayEvent.read(received).title.equals("A");
        for(int[] bad:new int[][]{{1,1},{2,2},{2,7}}){
            ByteArrayOutputStream header=new ByteArrayOutputStream();
            try{RelayEvent.negotiate(new DataInputStream(new ByteArrayInputStream(new byte[0])),new DataOutputStream(header),bad[0],bad[1]);}
            catch(EOFException expected){}
            try{
                RelayEvent.negotiate(new DataInputStream(new ByteArrayInputStream(header.toByteArray())),new DataOutputStream(new ByteArrayOutputStream()),1,1);
                throw new AssertionError();
            }catch(IOException expected){}
        }
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        DataOutputStream out=new DataOutputStream(bytes);
        new RelayEvent(1,11,"org.example.chat","Chat","Camille","你好 !").write(out);
        new RelayEvent(2,22,"org.example.tasks","Tasks","Lire","private").write(out);
        RelayEvent.remove(22).write(out);
        new RelayEvent(1,33,"bad/key","test","test","").write(out);
        assert !bytes.toString("UTF-8").contains("private");
        DataInputStream in=new DataInputStream(new ByteArrayInputStream(bytes.toByteArray()));
        RelayEvent first=RelayEvent.read(in);
        assert first.type==1&&first.body.equals("你好 !");
        assert AndroidAlert.compose(1,false,first.name,first.title,first.body,"").equals("Chat");
        RelayEvent second=RelayEvent.read(in);
        assert second.type==2&&second.body.isEmpty()&&second.title.equals("Lire");
        RelayEvent removal=RelayEvent.read(in);
        assert removal.type==0&&removal.key().equals(second.key())&&!removal.key().equals(first.key());
        try{RelayEvent.read(in);throw new AssertionError();}catch(IOException expected){}
        System.out.println("OK: Android relay frames, field selection, reminders, dismissal, invalid package");
    }
}
