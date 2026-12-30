package com.tahiroubarry.histoiresvideo;

import android.os.Bundle;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle etat) {
        registerPlugin(VideoVoixPlugin.class);
        super.onCreate(etat);
    }
}
