package fr.pixelstudio.community;

// A short window for panel discovery before starting a second GATT connection.
// A missing panel must never prevent an otherwise usable iPhone connection.
final class LinkPolicy {
    static final int PANEL_WINDOW_MS=8500;
    static int phoneDelay(boolean panelWanted,boolean ready,long remaining){
        return panelWanted&&!ready&&remaining>0?(int)Math.min(250,remaining):0;
    }
    static int connectionTimeout(int failures){
        return failures<2?12000:16000;
    }
    // Give Android time to finish a pending GATT discovery before reconnecting.
    static int discoveryDelay(int failures){return failures==0?600:1800;}
    static int discoveryTimeout(int failures){return failures==0?15000:38000;}
    static int retrySeconds(int failures){
        return Math.min(15,2<<Math.min(3,failures));
    }
}
