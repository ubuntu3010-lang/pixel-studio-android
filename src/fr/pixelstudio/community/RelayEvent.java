package fr.pixelstudio.community;

import java.io.*;

// One notification update. A device-local notification key may contain private
// metadata, so only a session token crosses the link. No replay or disk queue.
final class RelayEvent {
    static final java.util.UUID SERVICE=java.util.UUID.fromString("6e1d78f5-73d2-48b4-9eef-fb62f41b4c97");
    static boolean possiblePhone(String name){
        String lower=name==null?"":name.toLowerCase(java.util.Locale.ROOT);
        return !lower.contains("iphone")&&!lower.contains("ipad")&&!lower.contains("apple watch");
    }
    private static final int HELLO=0x50534101;
    static int negotiate(DataInputStream in,DataOutputStream out,int role,int flags)throws IOException{
        out.writeInt(HELLO);out.writeByte(role);out.writeByte(flags);out.flush();
        if(in.readInt()!=HELLO||in.readUnsignedByte()!=3-role)throw new IOException();
        int other=in.readUnsignedByte();
        if(other<1||other>3||(flags&other)==0)throw new IOException();
        return flags&other;
    }
    static final int REMOVE=0;
    final int type,token;
    final String pkg,name,title,body;
    RelayEvent(int type,int token,String pkg,String name,CharSequence title,CharSequence body){
        this.type=type;
        this.token=token;
        this.pkg=pkg;
        this.name=AndroidAlert.clean(name);
        this.title=AndroidAlert.clean(title);
        this.body=type==AndroidAlert.REMINDERS?"":AndroidAlert.clean(body);
    }
    static RelayEvent remove(int token){return new RelayEvent(REMOVE,token,"","",null,null);}
    void write(DataOutputStream out)throws IOException{
        out.writeByte(type);out.writeInt(token);
        if(type!=REMOVE){
            out.writeUTF(pkg);out.writeUTF(name);out.writeUTF(title);out.writeUTF(body);
        }
        out.flush();
    }
    static RelayEvent read(DataInputStream in)throws IOException{
        int type=in.readUnsignedByte(),token=in.readInt();
        if(type==REMOVE)return remove(token);
        if(type!=AndroidAlert.NOTIFICATIONS&&type!=AndroidAlert.REMINDERS)throw new IOException();
        String pkg=in.readUTF();
        if(!pkg.matches("[A-Za-z0-9_][A-Za-z0-9_.]{0,254}"))throw new IOException();
        return new RelayEvent(type,token,pkg,in.readUTF(),in.readUTF(),in.readUTF());
    }
    String key(){return "relay:"+token;}
}
