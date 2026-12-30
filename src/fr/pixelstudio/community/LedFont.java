package fr.pixelstudio.community;

import java.text.Normalizer;
import java.util.HashMap;
import java.util.Map;

// Draw at the physical resolution. Each row is a bit mask, most significant pixel on the left.
final class LedFont {
    private static final Map<Character,Glyph> alphabet=new HashMap<>();
    private static final class Glyph {
        final int top,width;
        final int[] rows;
        Glyph(int y,int[] data){
            top=y;rows=data;
            int bits=0;
            for(int r:data)bits|=r;
            width=32-Integer.numberOfLeadingZeros(bits);
        }
    }
    private static void add(char c,int y,int... rows){alphabet.put(c,new Glyph(y,rows));}
    static {
        add('A',3,28,62,99,99,99,127,127,99,99,99);
        add('B',3,126,127,99,99,126,126,99,99,127,126);
        add('C',3,30,63,97,96,96,96,96,97,63,30);
        add('D',3,124,126,103,99,99,99,99,103,126,124);
        add('E',3,63,63,48,48,62,62,48,48,63,63);
        add('F',3,63,63,48,48,62,62,48,48,48,48);
        add('G',3,30,63,97,96,96,103,103,99,63,30);
        add('H',3,99,99,99,99,127,127,99,99,99,99);
        add('I',3,15,15,6,6,6,6,6,6,15,15);
        add('J',3,15,15,3,3,3,3,3,51,63,30);
        add('K',3,99,103,110,124,120,120,124,110,103,99);
        add('L',3,48,48,48,48,48,48,48,48,63,63);
        add('M',3,195,231,255,255,219,219,195,195,195,195);
        add('N',3,99,99,115,123,123,111,111,103,99,99);
        add('O',3,28,62,99,99,99,99,99,99,62,28);
        add('P',3,126,127,99,99,99,126,124,96,96,96);
        add('Q',3,28,62,99,99,99,99,107,103,62,31,3);
        add('R',3,126,127,99,99,99,126,124,110,103,99);
        add('S',3,31,63,96,96,62,31,3,3,126,124);
        add('T',3,63,63,12,12,12,12,12,12,12,12);
        add('U',3,99,99,99,99,99,99,99,99,62,28);
        add('V',3,99,99,99,99,99,54,54,54,28,8);
        add('W',3,195,195,195,195,219,219,219,255,102,102);
        add('X',3,99,99,54,54,28,28,54,54,99,99);
        add('Y',3,51,51,51,51,30,12,12,12,12,12);
        add('Z',3,127,127,7,14,28,56,112,96,127,127);
        add('a',5,62,63,3,63,99,99,63,59);
        add('b',2,96,96,96,110,127,99,99,99,99,127,110);
        add('c',5,14,31,48,48,48,48,31,14);
        add('d',2,3,3,3,59,127,99,99,99,99,127,59);
        add('e',5,28,62,99,127,96,96,63,30);
        add('f',2,7,15,12,31,31,12,12,12,12,12,12);
        add('g',5,59,127,99,99,99,99,127,59,3,63,62);
        add('h',2,96,96,96,110,127,99,99,99,99,99,99);
        add('i',2,3,3,0,3,3,3,3,3,3,3,3);
        add('j',2,3,3,0,3,3,3,3,3,3,3,3,3,15,14);
        add('k',2,96,96,96,99,102,108,120,120,108,102,99);
        add('l',2,3,3,3,3,3,3,3,3,3,3,3);
        add('m',5,438,511,347,347,347,347,347,347);
        add('n',5,110,127,99,99,99,99,99,99);
        add('o',5,28,62,99,99,99,99,62,28);
        add('p',5,110,127,99,99,99,99,127,110,96,96,96);
        add('q',5,59,127,99,99,99,99,127,59,3,3,3);
        add('r',5,23,31,24,24,24,24,24,24);
        add('s',5,31,63,48,62,31,3,63,62);
        add('t',3,12,12,31,31,12,12,12,12,15,7);
        add('u',5,99,99,99,99,99,99,127,59);
        add('v',5,99,99,99,99,54,54,28,8);
        add('w',5,387,387,387,411,411,219,254,102);
        add('x',5,99,99,54,28,28,54,99,99);
        add('y',5,99,99,99,99,99,99,127,59,3,63,62);
        add('z',5,63,63,6,12,24,48,63,63);
        add('0',3,28,62,99,99,99,99,99,99,62,28);
        add('1',3,6,14,30,6,6,6,6,6,31,31);
        add('2',3,62,127,99,3,7,14,28,56,127,127);
        add('3',3,62,127,3,3,30,30,3,3,127,62);
        add('4',3,6,14,30,54,102,102,127,127,6,6);
        add('5',3,127,127,96,96,126,63,3,3,127,126);
        add('6',3,30,62,96,96,126,127,99,99,62,28);
        add('7',3,127,127,3,6,6,12,12,24,24,24);
        add('8',3,62,127,99,99,62,62,99,99,127,62);
        add('9',3,28,62,99,99,127,63,3,3,62,60);
        add('.',11,3,3);add(',',11,3,3,1,2);
        add(':',5,3,3,0,0,0,3,3);add(';',5,3,3,0,0,0,3,3,1,2);
        add('!',3,3,3,3,3,3,3,3,0,3,3);
        add('?',3,30,63,51,3,6,12,12,0,12,12);
        add('(',2,3,6,12,12,12,12,12,12,12,12,6,3);
        add(')',2,12,6,3,3,3,3,3,3,3,3,6,12);
        add('°',2,14,17,17,17,14);
        add('·',7,3,3);add('•',6,6,15,15,6);
        add('-',7,31,31);add('+',5,12,12,63,63,12,12);
        add('/',3,3,3,6,6,12,12,24,24,48,48);
        add('’',2,3,3,1,2);add('"',2,27,27,27);
        add('«',5,9,18,36,36,18,9);add('»',5,36,18,9,9,18,36);
        add('%',3,99,99,6,12,12,24,24,48,99,99);
        add('…',11,219,219);
        add('&',3,28,62,54,28,56,123,111,102,127,59);
        add('=',6,31,31,0,31,31);
        add('€',3,15,31,48,62,48,62,48,48,31,15);
        add('_',12,63);
    }

    private static int normal(int ch){
        switch(ch){
            case '–':case '—':case '−':case '‑':return '-';
            case 39:case '‘':return '’';
            case '“':case '”':return '"';
            case '[':return '(';
            case ']':return ')';
            default:return ch;
        }
    }
    private static void stamp(int[] columns,int x,int y,int width,int[] rows){
        for(int i=0;i<rows.length;i++)for(int k=0;k<width;k++){
            if(x+k>=0 && x+k<columns.length && (rows[i]&(1<<(width-k-1)))!=0)columns[x+k]|=1<<(y+i);
        }
    }
    private static void accent(int[] columns,int center,int base,int mark){
        switch(mark){
            case 0x301:stamp(columns,center-1,base-3,3,new int[]{3,6});break;
            case 0x300:stamp(columns,center-1,base-3,3,new int[]{6,3});break;
            case 0x302:stamp(columns,center-2,base-3,5,new int[]{14,27});break;
            case 0x308:stamp(columns,center-2,base-3,5,new int[]{27,27});break;
            case 0x327:stamp(columns,center-1,13,3,new int[]{2,3,6});break;
        }
    }
    static int[] raster(String message){return raster(message,PanelProfile.DEFAULT);}
    static int[] raster(String message,PanelProfile profile){
        return raster(message,profile.logicalWidth,profile.block/profile.scale,profile.limit);
    }
    static int[] raster(String message,int minimum,int stride,int limit){
        String s=Normalizer.normalize(message.replace("œ","oe").replace("Œ","OE"),Normalizer.Form.NFD);
        int[] columns=new int[limit];
        int x=0;
        for(int i=0;i<s.length();){
            int ch=s.codePointAt(i);
            i+=Character.charCount(ch);
            if(Character.isWhitespace(ch)||Character.isSpaceChar(ch)){
                x=Math.min(limit-9,x+4);
                continue;
            }
            int mark=0;
            if(i<s.length() && Character.getType(s.charAt(i))==Character.NON_SPACING_MARK)mark=s.charAt(i++);
            Glyph g=alphabet.get((char)normal(ch));
            if(g==null)g=alphabet.get('?');
            boolean dotted=ch=='i'&&mark!=0;
            int width=dotted?5:g.width;
            if(x+width>limit-11){
                stamp(columns,x,11,8,alphabet.get('…').rows);
                x+=10;
                break;
            }
            if(dotted)stamp(columns,x+1,5,2,new int[]{3,3,3,3,3,3,3,3});
            else stamp(columns,x,g.top,width,g.rows);
            if(mark!=0)accent(columns,x+width/2,dotted?5:g.top,mark);
            x+=width+2;
        }
        int used=Math.max(0,x-2),w=Math.max(minimum,(used+stride-1)/stride*stride);
        int[] pixels=new int[w*16];
        int left=w==minimum?(w-used)/2:0;
        for(int i=0;i<used;i++)for(int y=0;y<16;y++){
            if((columns[i]&(1<<y))!=0)pixels[y*w+left+i]=-1;
        }
        return pixels;
    }
    private static final int[][] TINY={
        {7,5,5,5,7},{2,6,2,2,7},{7,1,7,4,7},{7,1,7,1,7},{5,5,7,1,1},
        {7,4,7,1,7},{7,4,7,5,7},{7,1,2,2,2},{7,5,7,5,7},{7,5,7,1,7}
    };
    // 32 columns cannot fit the full-size clock. Keep all six digits stationary.
    static int[] narrowClock(int width,String time){return narrowClock(width,time,0);}
    private static final int[][] TINY_PIXEL={
        {2,5,5,5,2},{2,6,2,2,2},{6,1,2,4,7},{6,1,2,1,6},{5,5,7,1,1},
        {7,4,6,1,6},{3,4,7,5,7},{7,1,2,4,4},{2,5,2,5,2},{7,5,7,1,6}
    };
    static int[] narrowClock(int width,String time,int face){
        int[] pixels=new int[width*16];
        int left=(width-(time.length()*4-1))/2;
        for(int i=0;i<time.length();i++){
            int x=left+4*i;
            if(time.charAt(i)==':'){
                pixels[(i==2?6:8)*width+x+1]=-1;
                pixels[10*width+x+1]=-1;
                continue;
            }
            int[] mask=(face==1?TINY_PIXEL:TINY)[time.charAt(i)-'0'];
            if(face==2&&time.charAt(i)=='1')mask=new int[]{1,1,1,1,1};
            if(face==2&&time.charAt(i)=='7')mask=new int[]{7,1,1,1,1};
            int h=i<5?7:5;
            for(int y=0;y<h;y++)for(int k=0;k<3;k++){
                if((mask[(y*4+(h-1)/2)/(h-1)]&(4>>k))!=0)
                    pixels[(12-h+y)*width+x+k]=-1;
            }
        }
        return pixels;
    }
}
