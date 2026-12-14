package com.dituvippro.util;

import atlantafx.base.theme.*;
import javafx.application.Application;
import javafx.scene.text.Font;
import javafx.scene.Scene;
import java.util.prefs.Preferences;

public final class Theme {
    public static final Preferences prefs = Preferences.userRoot().node(System.getProperty("dtpro.preferences","dtpro/social"));
    public static boolean dark = prefs.getBoolean("dark", false);
    public static void init() {
        for (String weight : new String[]{"Regular", "Bold"})
            Font.loadFont(SceneManager.findResource("/assets/BeVietnamPro-"+weight+".ttf").toExternalForm(),14);
        apply(null);
    }
    public static void toggle(Scene scene) {
        dark = !dark;
        prefs.putBoolean("dark", dark);
        apply(scene);
    }
    public static void apply(Scene scene) {
        Application.setUserAgentStylesheet((dark ? new PrimerDark() : new PrimerLight()).getUserAgentStylesheet());
        if (scene != null) scene.getRoot().pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("dark"), dark);
    }
}
