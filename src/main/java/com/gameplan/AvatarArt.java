package com.gameplan;

import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.Shape;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.transform.Scale;

import java.util.ArrayList;
import java.util.List;

// Draws the avatars out of simple shapes. Each avatar is drawn on a 100 x 100 grid, back to
// front, and every stage switches on one more part ("if (stage >= 2) wings").
// To change a part, edit its shape below; to add an avatar, add a draw method and a case in parts().
public final class AvatarArt {

    private static final Color OUTLINE = Color.web("#2B2B3A");
    private static final Color GOLD = Color.web("#F2C14E");
    private static final Color WHITE = Color.web("#FFFFFF");

    private AvatarArt() {}

    // The avatar at the given stage, scaled to size x size pixels
    public static Pane draw(Avatar avatar, int stage, boolean sleepy, double size) {
        Group art = new Group(parts(avatar, stage, sleepy).toArray(Node[]::new));
        art.getTransforms().add(new Scale(size / 100, size / 100, 0, 0));
        Pane pane = new Pane(art);
        pane.setPrefSize(size, size);
        pane.setMinSize(size, size);
        pane.setMaxSize(size, size);
        return pane;
    }

    private static List<Node> parts(Avatar avatar, int stage, boolean sleepy) {
        List<Node> n = new ArrayList<>();
        switch (avatar) {
            case SLIME -> slime(n, stage, sleepy);
            case KNIGHT -> knight(n, stage, sleepy);
            case MUSHROOM -> mushroom(n, stage, sleepy);
            case ROBOT -> robot(n, stage, sleepy);
            case GHOST -> ghost(n, stage, sleepy);
            case DRAGON -> dragon(n, stage, sleepy);
        }
        return n;
    }

    // ---- Avatars ----

    private static void slime(List<Node> n, int stage, boolean sleepy) {
        Color body = Color.web("#6BCB77");
        Color dark = Color.web("#3E9E52");
        if (stage >= 4) n.add(glow(50, 60, 46, GOLD));
        if (stage >= 2) {
            n.add(path("M26,58 C8,42 2,62 10,72 C14,67 19,69 25,67 Z", Color.web("#F4F8FF")));
            n.add(path("M74,58 C92,42 98,62 90,72 C86,67 81,69 75,67 Z", Color.web("#F4F8FF")));
        }
        if (stage >= 1) {
            n.add(path("M28,52 L14,38 L38,40 Z", dark));
            n.add(path("M72,52 L86,38 L62,40 Z", dark));
            if (stage < 3) n.add(path("M42,36 L50,20 L58,36 Z", dark));
        }
        n.add(path("M18,86 C14,60 30,32 50,32 C70,32 86,60 82,86 Z", body));
        Ellipse shine = plain(new Ellipse(36, 46, 6, 3.5), Color.web("#FFFFFF", 0.6));
        shine.setRotate(-35);
        n.add(shine);
        if (stage >= 4) n.add(glowing(plain(new Circle(50, 77, 5), Color.web("#FFF3B0")), GOLD));
        face(n, 50, 58, 10, 5, sleepy, true);
        if (stage >= 3) n.add(crown(34, GOLD));
    }

    private static void knight(List<Node> n, int stage, boolean sleepy) {
        Color skin = Color.web("#F2C9A0");
        Color metal = stage >= 4 ? Color.web("#E8B730") : Color.web("#A7B3C1");
        Color tunic = stage >= 4 ? Color.web("#E8B730") : Color.web("#4A78C2");
        if (stage >= 4) n.add(glow(50, 56, 46, GOLD));
        if (stage >= 3) n.add(path("M34,54 L66,54 L76,90 L24,90 Z", Color.web("#C0392B")));
        n.add(outlined(new Rectangle(39, 78, 9, 11), Color.web("#4B4B5A")));
        n.add(outlined(new Rectangle(52, 78, 9, 11), Color.web("#4B4B5A")));
        n.add(path("M34,56 Q50,50 66,56 L68,82 L32,82 Z", tunic));
        n.add(outlined(new Rectangle(32.5, 70, 35, 4), Color.web("#7A4A2A")));
        n.add(outlined(new Circle(31, 68, 4.5), skin));
        n.add(outlined(new Circle(69, 68, 4.5), skin));
        n.add(outlined(new Circle(50, 40, 15), skin));
        if (stage == 0) n.add(path("M35,38 C35,21 65,21 65,38 C60,31 40,31 35,38 Z", Color.web("#7A4A2A")));
        face(n, 50, 42, 6, 3.5, sleepy, true);
        if (stage >= 1) {
            n.add(path("M50,25 C47,12 60,7 67,13 C59,14 55,18 53,26 Z", Color.web("#C0392B")));
            n.add(path("M33,41 C33,20 67,20 67,41 L67,46 L61,46 L61,35 L39,35 L39,46 L33,46 Z", metal));
        }
        if (stage >= 2) {
            n.add(outlined(new Rectangle(72, 42, 4, 24), Color.web("#DDE3EA")));
            n.add(outlined(new Rectangle(67, 64, 14, 3.5), Color.web("#7A4A2A")));
            n.add(path("M18,58 L36,58 L36,72 C36,80 27,85 27,85 C27,85 18,80 18,72 Z", Color.web("#2F5597")));
            n.add(path("M27,62 L29,68 L27,78 L25,68 Z", GOLD));
        }
    }

    private static void mushroom(List<Node> n, int stage, boolean sleepy) {
        if (stage >= 4) {
            n.add(glow(50, 56, 46, Color.web("#F7E08A")));
            double[][] spores = {{12, 30, 2.5}, {88, 26, 2}, {8, 62, 2}, {92, 60, 2.5}, {22, 12, 1.8}, {78, 10, 2}};
            for (double[] s : spores) n.add(plain(new Circle(s[0], s[1], s[2]), Color.web("#F7E08A", 0.9)));
        }
        if (stage >= 2) {
            n.add(path("M36,64 C14,48 4,66 14,78 C22,80 30,74 36,69 Z", Color.web("#6BBF59")));
            n.add(path("M64,64 C86,48 96,66 86,78 C78,80 70,74 64,69 Z", Color.web("#6BBF59")));
        }
        n.add(path("M34,52 C30,70 30,86 50,88 C70,86 70,70 66,52 Z", Color.web("#F5E6C8")));
        face(n, 50, 66, 8, 4, sleepy, true);
        n.add(path("M14,54 C14,22 86,22 86,54 C70,61 30,61 14,54 Z", Color.web("#E04848")));
        if (stage >= 1) {
            n.add(plain(new Circle(32, 42, 5), WHITE));
            n.add(plain(new Circle(52, 35, 6), WHITE));
            n.add(plain(new Circle(70, 44, 4.5), WHITE));
            n.add(plain(new Circle(46, 50, 3), WHITE));
        }
        if (stage >= 3) {
            flower(n, 30, 32, Color.web("#F7A1C4"));
            flower(n, 50, 26, WHITE);
            flower(n, 70, 32, Color.web("#C9A7F5"));
        }
    }

    private static void robot(List<Node> n, int stage, boolean sleepy) {
        Color body = Color.web("#8FA3BF");
        Color dark = Color.web("#5E7290");
        Color cyan = Color.web("#4FE3F0");
        if (stage >= 4) n.add(glow(50, 50, 46, cyan));
        if (stage >= 2) {
            n.add(outlined(rect(20, 54, 11, 22, 4), dark));
            n.add(outlined(rect(69, 54, 11, 22, 4), dark));
            n.add(path("M21,77 L25.5,90 L30,77 Z", Color.web("#F39C34")));
            n.add(path("M70,77 L74.5,90 L79,77 Z", Color.web("#F39C34")));
        }
        if (stage >= 1) {
            n.add(outlined(new Rectangle(49, 14, 2, 11), dark));
            n.add(outlined(new Circle(50, 13, 3.5), Color.web("#E04848")));
        }
        n.add(outlined(new Rectangle(38, 80, 8, 8), dark));
        n.add(outlined(new Rectangle(54, 80, 8, 8), dark));
        n.add(outlined(rect(22, 58, 8, 18, 6), body));
        if (stage >= 3) {
            n.add(outlined(rect(66, 60, 22, 10, 4), dark));
            n.add(outlined(new Rectangle(87, 61.5, 6, 7), Color.web("#3A4558")));
            n.add(glowing(plain(new Circle(93, 65, 2.5), cyan), cyan));
        } else {
            n.add(outlined(rect(70, 58, 8, 18, 6), body));
        }
        n.add(outlined(rect(30, 54, 40, 28, 8), body));
        n.add(plain(new Circle(42, 66, 2.5), Color.web("#E04848")));
        n.add(plain(new Circle(50, 66, 2.5), Color.web("#F2C14E")));
        n.add(plain(new Circle(58, 66, 2.5), Color.web("#6BCB77")));
        n.add(outlined(new Rectangle(46, 50, 8, 5), dark));
        n.add(outlined(rect(28, 24, 44, 28, 10), body));
        n.add(outlined(rect(33, 29, 34, 18, 6), Color.web("#1F2A3A")));
        if (stage >= 4) {
            Rectangle visor = plain(rect(35, sleepy ? 36 : 33, 30, sleepy ? 2.5 : 8, 4), cyan);
            n.add(sleepy ? visor : glowing(visor, cyan));
        } else if (sleepy) {
            n.add(plain(new Rectangle(39, 36, 7, 2), cyan));
            n.add(plain(new Rectangle(54, 36, 7, 2), cyan));
        } else {
            n.add(plain(rect(39, 33, 7, 8, 2), cyan));
            n.add(plain(rect(54, 33, 7, 8, 2), cyan));
        }
        n.add(line("M44,44 L56,44", cyan, 1.5));
    }

    private static void ghost(List<Node> n, int stage, boolean sleepy) {
        Color glowCyan = Color.web("#7FE7FF");
        Color purple = Color.web("#B79CFF");
        if (stage >= 4) n.add(glow(50, 50, 46, purple));
        if (stage >= 3) n.add(glow(84, 70, 14, Color.web("#FFD966")));
        SVGPath body = path("M24,84 L24,48 C24,26 76,26 76,48 L76,84 L68,78 L59,86 L50,78 L41,86 L32,78 Z",
                Color.web("#EEF0FF"));
        n.add(body);
        n.add(outlined(new Ellipse(77, 60, 5, 4), Color.web("#EEF0FF")));
        if (sleepy) {
            n.add(line("M38,55 Q42,58 46,55", OUTLINE, 2));
            n.add(line("M54,55 Q58,58 62,55", OUTLINE, 2));
        } else if (stage >= 1) {
            n.add(glowing(plain(new Ellipse(42, 54, 4, 6), glowCyan), glowCyan));
            n.add(glowing(plain(new Ellipse(58, 54, 4, 6), glowCyan), glowCyan));
        } else {
            n.add(plain(new Ellipse(42, 54, 4, 6), OUTLINE));
            n.add(plain(new Ellipse(58, 54, 4, 6), OUTLINE));
        }
        n.add(plain(new Ellipse(50, 67, sleepy ? 2 : 3, sleepy ? 2 : 4), OUTLINE));
        if (stage >= 2) {
            // A chain draped across the body: links alternate flat and upright
            for (int i = 0; i < 7; i++) {
                double x = 26 + i * 8;
                double y = 72 + i * 1.8;
                Ellipse link = new Ellipse(x, y, i % 2 == 0 ? 4.5 : 2.5, i % 2 == 0 ? 2.5 : 4);
                link.setFill(null);
                link.setStroke(Color.web("#7D8297"));
                link.setStrokeWidth(2);
                n.add(link);
            }
        }
        if (stage >= 3) {
            n.add(line("M80,60 L84,64", OUTLINE, 1.5));
            n.add(outlined(rect(79, 64, 10, 14, 3), Color.web("#4B4B5A")));
            n.add(glowing(plain(rect(81, 66, 6, 10, 2), Color.web("#FFD966")), Color.web("#FFD966")));
        }
        if (stage >= 4) {
            SVGPath crown = crown(30, purple);
            crown.setOpacity(0.85);
            n.add(glowing(crown, purple));
        }
    }

    private static void dragon(List<Node> n, int stage, boolean sleepy) {
        Color body = Color.web("#E05A47");
        Color dark = Color.web("#A83A2C");
        Color belly = Color.web("#F6D7A7");
        Color horn = Color.web("#F3E9D2");
        Color flame = Color.web("#F39C34");
        if (stage >= 4) n.add(glow(50, 56, 46, flame));
        if (stage >= 3) {
            n.add(path("M62,72 C80,78 88,72 89,60 L94,63 C93,80 80,87 60,81 Z", body));
            n.add(path("M74,78 L77,70 L81,77 Z", dark));
            n.add(path("M83,73 L88,66 L89,74 Z", dark));
            n.add(stage >= 4
                    ? glowing(path("M89,60 C85,52 91,46 93,38 C98,46 101,54 95,62 Z", flame), flame)
                    : path("M88,62 L96,53 L95,66 Z", dark));
        }
        if (stage >= 2) {
            n.add(path("M36,56 L10,34 L14,46 L6,50 L16,58 L12,64 L34,66 Z", Color.web("#B8423A")));
            n.add(path("M64,56 L90,34 L86,46 L94,50 L84,58 L88,64 L66,66 Z", Color.web("#B8423A")));
        }
        if (stage >= 1) {
            n.add(path("M38,30 C33,22 33,16 35,10 C40,17 43,22 45,28 Z", horn));
            n.add(path("M62,30 C67,22 67,16 65,10 C60,17 57,22 55,28 Z", horn));
        }
        n.add(outlined(new Ellipse(40, 86, 7, 4), body));
        n.add(outlined(new Ellipse(60, 86, 7, 4), body));
        n.add(outlined(new Ellipse(50, 68, 20, 18), body));
        n.add(plain(new Ellipse(50, 72, 12, 12), belly));
        n.add(outlined(new Ellipse(50, 40, 17, 15), body));
        n.add(outlined(new Ellipse(50, 48, 9, 6), Color.web("#F08A72")));
        n.add(plain(new Circle(47, 47, 1.1), OUTLINE));
        n.add(plain(new Circle(53, 47, 1.1), OUTLINE));
        face(n, 50, 37, 7, 4, sleepy, false);
    }

    // ---- Shared parts ----

    // Two eyes (closed when sleepy) and, if wanted, a small smile
    private static void face(List<Node> n, double cx, double eyeY, double gap, double eyeR,
                             boolean sleepy, boolean mouth) {
        for (double x : new double[]{cx - gap, cx + gap}) {
            if (sleepy) {
                n.add(line("M" + (x - eyeR) + "," + eyeY + " Q" + x + "," + (eyeY + eyeR * 0.7)
                        + " " + (x + eyeR) + "," + eyeY, OUTLINE, 2));
            } else {
                n.add(outlined(new Circle(x, eyeY, eyeR), WHITE));
                n.add(plain(new Circle(x + eyeR * 0.15, eyeY + eyeR * 0.1, eyeR * 0.55), OUTLINE));
            }
        }
        if (mouth) {
            double y = eyeY + eyeR * 1.8;
            n.add(sleepy
                    ? plain(new Circle(cx, y + 1, 1.8), OUTLINE)
                    : line("M" + (cx - 4) + "," + y + " Q" + cx + "," + (y + 3.5) + " " + (cx + 4) + "," + y, OUTLINE, 2));
        }
    }

    // A three-pointed crown whose base sits at baseY
    private static SVGPath crown(double baseY, Color color) {
        double t = baseY - 16;
        return path("M38," + baseY + " L38," + (t + 4) + " L44," + (t + 10) + " L50," + t + " L56," + (t + 10)
                + " L62," + (t + 4) + " L62," + baseY + " Z", color);
    }

    private static void flower(List<Node> n, double cx, double cy, Color petal) {
        for (int i = 0; i < 5; i++) {
            double a = Math.toRadians(i * 72 - 90);
            n.add(outlined(new Circle(cx + Math.cos(a) * 3.2, cy + Math.sin(a) * 3.2, 2.6), petal));
        }
        n.add(plain(new Circle(cx, cy, 2), Color.web("#F2C14E")));
    }

    // A soft round glow behind an evolved avatar
    private static Circle glow(double cx, double cy, double r, Color color) {
        Circle c = new Circle(cx, cy, r);
        c.setFill(new RadialGradient(0, 0, 0.5, 0.5, 0.5, true, CycleMethod.NO_CYCLE,
                new Stop(0, color.deriveColor(0, 1, 1, 0.6)), new Stop(1, color.deriveColor(0, 1, 1, 0))));
        return c;
    }

    private static <T extends Node> T glowing(T node, Color color) {
        DropShadow shine = new DropShadow(8, color);
        shine.setSpread(0.4);
        node.setEffect(shine);
        return node;
    }

    // ---- Shape helpers ----

    private static SVGPath path(String content, Color fill) {
        SVGPath p = new SVGPath();
        p.setContent(content);
        return outlined(p, fill);
    }

    // An unfilled stroke, for eyelids and smiles
    private static SVGPath line(String content, Color color, double width) {
        SVGPath p = new SVGPath();
        p.setContent(content);
        p.setFill(null);
        p.setStroke(color);
        p.setStrokeWidth(width);
        p.setStrokeLineCap(StrokeLineCap.ROUND);
        return p;
    }

    // A rectangle with rounded corners
    private static Rectangle rect(double x, double y, double w, double h, double arc) {
        Rectangle r = new Rectangle(x, y, w, h);
        r.setArcWidth(arc);
        r.setArcHeight(arc);
        return r;
    }

    private static <T extends Shape> T outlined(T shape, Color fill) {
        shape.setFill(fill);
        shape.setStroke(OUTLINE);
        shape.setStrokeWidth(2);
        shape.setStrokeLineJoin(StrokeLineJoin.ROUND);
        return shape;
    }

    private static <T extends Shape> T plain(T shape, Color fill) {
        shape.setFill(fill);
        shape.setStroke(null);
        return shape;
    }
}
