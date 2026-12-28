package fr.pixelstudio.community;

// Identifiers from iPixel's time-sync response. Never guess dimensions from a BLE name.
final class PanelProfile {
    static final PanelProfile DEFAULT=new PanelProfile(0x83,64,16);
    // Protocol-specific preference keys are outside the iPixel ID byte range.
    static final PanelProfile IDOT=new PanelProfile(0x100,32,32);
    static PanelProfile cool(int w,int h){
        return h==16 && w>=32 && w<=248 && w%8==0 ? new PanelProfile(0x200+w,w,h) : null;
    }
    static PanelProfile stored(int id){
        if(id==IDOT.type)return IDOT;
        return id>=0x200?cool(id-0x200,16):identify(id);
    }
    static PanelProfile candidate(String name,byte[] manufacturer){
        if(name==null)return null;
        if(name.startsWith("IDM-"))return IDOT; // user must confirm the model
        if(!name.startsWith("CoolLEDX")||manufacturer==null||manufacturer.length<9)return null;
        return cool(manufacturer[8]&255,manufacturer[6]&255);
    }
    boolean cool(){return type>=0x200;}
    boolean experimentalDriver(){return this==IDOT||cool();}
    String family(){return cool()?"CoolLEDX":this==IDOT?"iDotMatrix":"iPixel";}
    final int type,width,height,rows,scale,logicalWidth,block,limit;
    private PanelProfile(int type,int width,int height){
        this.type=type;
        this.width=width;
        this.height=height;
        // The 20-line model accepts 16-line text. Double the font on wide 32-line panels.
        rows=height==20?16:height;
        block=rows/2;
        scale=rows==32 && width>=128?2:1;
        logicalWidth=width/scale;
        // Stay within one 12 KiB payload and the one-byte glyph count.
        limit=Math.min(255,(12288-14)/(4+rows*block/8))*block/scale;
    }
    static PanelProfile identify(int type){
        switch(type){
            case 0x81:return new PanelProfile(type,32,32);
            case 0x82:return new PanelProfile(type,32,16);
            case 0x83:return DEFAULT;
            case 0x84:return new PanelProfile(type,96,16);
            case 0x85:return new PanelProfile(type,64,20);
            case 0x86:case 0x8c:return new PanelProfile(type,128,32);
            case 0x87:return new PanelProfile(type,144,16);
            case 0x88:return new PanelProfile(type,192,16);
            case 0x8a:return new PanelProfile(type,64,32);
            case 0x8b:case 0x8d:return new PanelProfile(type,96,32);
            case 0x8e:return new PanelProfile(type,160,32);
            case 0x8f:return new PanelProfile(type,192,32);
            case 0x90:case 0x91:case 0x92:case 0x93:
                return new PanelProfile(type,256+64*(type-0x90),32);
            default:return null;
        }
    }
    String size(){return width+" × "+height;}
}
