package desktop;

import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.*;
import javafx.util.StringConverter;
import java.util.*;
import java.util.function.Function;

final class Ui {
    private Ui() {}
    static <T extends Node> T css(T node,String style) {
        if (!style.isBlank()) node.getStyleClass().addAll(style.split(" "));
        return node;
    }
    static Label text(String value,String style) {
        var t=css(new Label(value),style);
        t.setWrapText(true);
        t.setMinHeight(Region.USE_PREF_SIZE);
        return t;
    }
    static Label note(String value) {return text(value,"muted");}
    static Label title(String value) {return text(value,"title");}
    static VBox col(double gap,Node... items) {
        var box=new VBox(gap,items);
        box.setMinHeight(Region.USE_PREF_SIZE);
        return box;
    }
    static HBox row(double gap,Node... items) {
        var box=new HBox(gap,items);
        box.setAlignment(Pos.CENTER_LEFT);
        box.setMinHeight(Region.USE_PREF_SIZE);
        return box;
    }
    static <T extends Region> T grow(T n) {
        HBox.setHgrow(n,Priority.ALWAYS);
        n.setMaxWidth(Double.MAX_VALUE);
        return n;
    }
    static Region gap() {return grow(new Region());}
    static Region verticalGap() {var n=new Region(); VBox.setVgrow(n,Priority.ALWAYS);return n;}
    static VBox card(Node... children) {return css(col(15,children),"card");}
    static Label chip(String s) {return css(text(s,"chip"),"");}
    static Label avatar(String name) {
        var a=text(name.substring(0,1).toUpperCase(Locale.FRENCH),"avatar");
        a.setAlignment(Pos.CENTER);
        a.setMinSize(42,42);
        a.setPrefSize(42,42);
        return a;
    }
    static Button btn(String label,String style,Runnable action) {
        var b=css(new Button(label),style);
        b.setMinSize(Region.USE_PREF_SIZE,Region.USE_PREF_SIZE);
        b.setOnAction(e -> action.run());
        return b;
    }
    static Button primary(String label,Runnable action){return btn(label,"primary",action);}
    static Button soft(String label,Runnable action){return btn(label,"soft",action);}
    static Button link(String label,Runnable action){return btn(label,"link",action);}
    static TextField input(String prompt) {
        var t=new TextField();
        t.setPromptText(prompt);
        return t;
    }
    static VBox field(String title,Control c) {
        c.setMaxWidth(Double.MAX_VALUE);
        var t=text(title,"caption");
        t.setLabelFor(c);
        return col(6,t,c);
    }
    static <T> ComboBox<T> select(List<T> options, Function<T,String> display) {
        var c=new ComboBox<T>();
        c.getItems().addAll(options);
        c.setConverter(new StringConverter<>() {
            public T fromString(String s) {throw new UnsupportedOperationException();}
            public String toString(T value){return value==null?"":display.apply(value);}
        });
        c.setMaxWidth(Double.MAX_VALUE);
        c.getSelectionModel().selectFirst();
        return c;
    }
    static ScrollPane scroll(Node content) {
        var pane=new ScrollPane(content);
        pane.setFitToWidth(true);
        pane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        pane.setMinWidth(0);
        return pane;
    }
    static HBox brand(){
        var mark=css(new StackPane(icon("swap","#F1FCD8")),"mark");
        mark.setMinSize(37,37);
        return row(10,mark,text("SkillSwap","brand"));
    }
    static Node icon(String key,String color) {
        String path=switch(key) {
            case "home" -> "M3 4 H10 V10 H3 Z M14 4 H21 V10 H14 Z M3 14 H10 V21 H3 Z M14 14 H21 V21 H14 Z";
            case "search" -> "M18 10.5 A7.5 7.5 0 1 1 3 10.5 A7.5 7.5 0 1 1 18 10.5 M16 16 L21 21";
            case "book" -> "M12 6 Q8 3 2 5 V19 Q8 17 12 20 Q16 17 22 19 V5 Q16 3 12 6 V20";
            case "swap" -> "M3 8 H21 L16 3 M21 16 H3 L8 21";
            case "chat" -> "M5 4 H19 Q22 4 22 7 V15 Q22 18 19 18 H10 L4 22 V18 Q2 18 2 15 V7 Q2 4 5 4 M7 10 H17 M7 14 H13";
            case "wallet" -> "M20 8 H5 A2 2 0 0 1 5 4 H18 V8 M3 6 V18 Q3 21 6 21 H21 V8 M21 12 H16 Q13 15 16 17 H21";
            case "profile" -> "M16 7 A4 4 0 1 1 8 7 A4 4 0 1 1 16 7 M4 21 Q4 14 12 14 Q20 14 20 21";
            case "exit" -> "M10 3 H4 V21 H10 M9 12 H22 L17 7 M22 12 L17 17";
            case "calendar" -> "M3 5 H21 V21 H3 Z M7 3 V8 M17 3 V8 M3 11 H21 M8 15 H10 M14 15 H16";
            case "refresh" -> "M20 10 A8 8 0 1 0 19 17 M20 4 V10 H14";
            case "plus" -> "M12 4 V20 M4 12 H20";
            case "check" -> "M3 12 L9 18 L21 5";
            default -> "M4 12 H20 L13 5 M20 12 L13 19";
        };
        var p=new SVGPath();
        p.setContent(path);
        p.setFill(Color.TRANSPARENT);
        p.setStroke(Color.web(color));
        p.setStrokeLineCap(StrokeLineCap.ROUND);
        p.setStrokeLineJoin(StrokeLineJoin.ROUND);
        p.setStrokeWidth(1.9);
        p.setScaleX(.86);
        p.setScaleY(.86);
        var wrap=new StackPane(p);
        wrap.setMinSize(22,22);
        wrap.setPrefSize(22,22);
        return wrap;
    }

    // Original, resolution-independent illustration for the welcome and learning panels.
    private static SVGPath shape(String color,String path) {
        var s=new SVGPath(); s.setContent(path); s.setFill(Color.web(color)); return s;
    }
    static Group illustration() {
        var g=new Group();
        g.getChildren().addAll(
            new Circle(150,91,78,Color.web("#327063")),
            new Circle(158,84,60,Color.web("#ffce73")),
            shape("#a6cf91","M78 119 Q117 30 165 117 Q213 57 250 126 Z"),
            shape("#589d84","M66 124 Q135 60 180 112 Q208 85 245 128 Z"),
            shape("#c6f287","M62 133 Q16 124 13 89 Q50 85 62 133 M62 128 Q29 72 56 45 Q82 72 62 128 M65 129 Q57 89 93 80 Q90 110 65 129"),
            shape("#80ca9c","M226 132 Q216 94 244 64 Q260 94 226 132 M227 134 Q247 92 278 96 Q269 129 227 134"),
            shape("#fb9872","M48 104 L139 127 L239 97 L244 139 L145 168 L42 143 Z"),
            shape("#fbce75","M45 101 L144 127 L241 96 L235 134 L145 162 L48 139 Z"),
            shape("#f8e9c8","M47 97 Q91 102 140 126 L145 159 Q97 138 50 134 Z"),
            shape("#fffbed","M55 88 Q99 79 144 119 L145 159 Q97 126 54 128 Z"),
            shape("#fae8bf","M144 119 Q184 82 232 90 L235 131 Q196 128 145 159 Z"),
            shape("#fffbed","M144 119 Q172 75 218 76 L225 121 Q177 118 145 159 Z"),
            shape("#d0af88","M144 119 L147 154 L144 158 L142 119 Z"),
            shape("#ff905c","M157 136 L170 128 L173 164 L166 160 L159 169 Z"),
            shape("#e48a56","M98 25 L111 17 L136 85 L134 104 L121 89 Z"),
            shape("#ffdc85","M98 25 L105 21 L129 87 L121 89 Z"),
            shape("#ffeacc","M121 89 L136 85 L134 104 Z"),
            shape("#113e37","M129 98 L135 96 L134 104 Z"),
            shape("#d4fc90","M246 20 L250 32 L262 36 L250 40 L246 53 L242 40 L230 36 L242 32 Z M29 33 L32 41 L40 44 L32 47 L29 55 L26 47 L18 44 L26 41 Z"),
            shape("#fff5d1","M182 33 L185 41 L193 44 L185 47 L182 55 L179 47 L171 44 L179 41 Z"),
            new Circle(74,25,3,Color.web("#fff1c8")),new Circle(265,68,3,Color.web("#ffbf75")));
        return g;
    }
}
