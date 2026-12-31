package fr.pixelstudio.community;

// A short window for panel discovery before starting a second GATT connection.
// A missing panel must never prevent an otherwise usable iPhone connection.
final class LinkPolicy {
    // Allow the previous process to release its GATT registrations before
    // opening a saved panel. Never wait indefinitely for an absent display.
    static final int STARTUP_SETTLE_MS=3500;
    static final int PANEL_WINDOW_MS=15000;
    static final int PROBE_SETTLE_MS=450;
    static int phoneDelay(boolean panelWanted,boolean ready,long remaining){
        return panelWanted&&!ready&&remaining>0?(int)Math.min(250,remaining):0;
    }
    // Keep a short raster from blocking its replacement for the whole alert.
    // The longer budgets remain necessary for large rasters and other drivers.
    static int writeTimeout(boolean smallPanel,int bytes){
        if(smallPanel&&bytes<=600)return 6000;
        return bytes>5100?52000:24000;
    }
    static int connectionTimeout(int failures){
        return failures<2?12000:16000;
    }
    // Let Android finish disconnecting before unregistering the old client.
    // Even when the callback never arrives this ends before the shortest retry.
    static final int DISCONNECT_GRACE_MS=1500;
    static final int CHECK_CONNECTION_MS=4000;
    static final int AUTO_CONNECT_MS=35000;
    static final int EXTENDED_CONNECT_MS=38000;
    static final int RECOVERY_PAUSE_SECONDS=8;
    static final class Recovery {
        private int incomplete;
        void failedIdentification(){incomplete++;}
        void reset(){incomplete=0;}
        boolean pending(){return incomplete>=2;}
        // One background attempt only. Always return to direct mode if it fails.
        boolean take(){
            if(!pending())return false;
            reset();
            return true;
        }
    }
    // Give Android time to finish a pending GATT discovery before reconnecting.
    static int discoveryDelay(int failures){return failures==0?600:1800;}
    static int discoveryTimeout(int failures){return failures==0?15000:38000;}
    static int retrySeconds(int failures){
        return Math.min(15,2<<Math.min(3,failures));
    }
}
