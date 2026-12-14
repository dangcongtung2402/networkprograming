package com.dituvippro.component;

import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.geometry.Pos;
import javafx.util.Duration;
import org.kordamp.ikonli.javafx.FontIcon;
import com.dituvippro.util.*;

public final class Ui {
    public static FontIcon icon(String name) { return new FontIcon("fth-"+name+":19"); }
    public static Button action(String name, String title, Runnable run) {
        Button b = new Button("",icon(name));
        b.getStyleClass().add("quiet");
        b.setAccessibleText(title);
        b.setTooltip(new Tooltip(title));
        b.setOnAction(e->run.run());
        return b;
    }
    public static Button button(String name, String title, Runnable run) {
        Button b=action(name,title,run);
        b.setText(title);
        return b;
    }
    public static Label label(String text,String style) {
        Label l=new Label(text);
        l.getStyleClass().add(style);
        return l;
    }
    public static HBox row(Node... nodes) {
        HBox h=new HBox(8,nodes);
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }
    public static Region space() {
        Region r=new Region();
        HBox.setHgrow(r,Priority.ALWAYS);
        return r;
    }
    public static void show(Node n,boolean visible) {
        n.setVisible(visible);
        n.setManaged(visible);
    }
    public static void fade(Node n) {
        if(n.getScene()==null)return;
        var fade=new javafx.animation.FadeTransition(Duration.millis(180),n);
        fade.setFromValue(0.35);
        fade.setToValue(1);
        fade.play();
    }
    public static Dialog<Void> dialog(String title,Node content) {
        Dialog<Void> d=new Dialog<>();
        d.setTitle(title);
        d.initOwner(SceneManager.getPrimaryStage());
        var pane=d.getDialogPane();
        pane.getStylesheets().add(SceneManager.findResource("/css/global.css").toExternalForm());
        pane.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("dark"),Theme.dark);
        pane.getButtonTypes().add(ButtonType.CLOSE);
        ((Button)pane.lookupButton(ButtonType.CLOSE)).setText("Đóng");
        pane.setContent(content);
        d.setOnShown(e->fade(pane));
        return d;
    }
}
