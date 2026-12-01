import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.lang.reflect.*;
import java.nio.file.*;
import javax.imageio.ImageIO;
import javax.swing.*;

public class StoreMedia {
    static final String[] SHOTS = {"01-solve", "02-graphing", "03-calculator", "04-math-tutor",
        "05-college-math", "06-tools", "07-formulas"};
    static final String[][] COPY = {
        {"Solve complex equations", "Read the reasoning behind each answer."},
        {"Explore functions", "Plot multiple curves and zoom in on the details."},
        {"Calculate with precision", "Enter expressions with the math keyboard."},
        {"Work through the steps", "Use Math Tutor to break down a problem."},
        {"Practice college math", "Explore 48,800 computational challenges."},
        {"Choose a specialized tool", "Work with exact matrices, integrals, series and more."},
        {"Find the formula you need", "Keep key formulas close to your worksheet."},
    };
    static final Color INK = new Color(8, 29, 30);
    static final Color MINT = new Color(124, 237, 191);
    static final Color WHITE = new Color(240, 252, 247);
    static final Color SUB = new Color(184, 211, 204);
    static Path dest, stills;
    static JFrame window;
    static JTabbedPane tabs;

    public static void main(String[] args) throws Exception {
        dest = Path.of(args[0]);
        stills = Path.of(args[1]);
        Files.createDirectories(dest.resolve("screenshots"));
        Files.createDirectories(stills);
        if (args.length > 2 && args[2].equals("keyboard")) {
            try {
                openApp();
                var keyboard = captureKeyboard();
                write(keyboard, dest.resolve("screenshots/08-pop-out-keyboard.png"));
                write(slide(new String[]{"Pop out the math keyboard",
                    "Keep your expression and worked solution in view while you enter symbols."}, keyboard),
                    stills.resolve("keyboard.png"));
            } catch (Exception failure) {
                failure.printStackTrace();
                System.exit(1);
            }
            System.exit(0);
        }
        write(artwork(), dest.resolve("Fennarith-super-hero-4K.png"));
        if (args.length > 2 && args[2].equals("art-only")) return;
        try {
            captureApp();
            var logo = ImageIO.read(StoreMedia.class.getResource("/fennarith.png"));
            write(scaled(title(logo, false), 1920, 1080), dest.resolve("Fennarith-trailer-thumbnail-1080p.png"));
            write(title(logo, false), stills.resolve("00.png"));
            for (int i = 0; i < SHOTS.length; i++) {
                var shot = ImageIO.read(dest.resolve("screenshots").resolve(SHOTS[i] + ".png").toFile());
                write(slide(COPY[i], shot), stills.resolve(String.format("%02d.png", i + 1)));
            }
            write(title(logo, true), stills.resolve("08.png"));
        } finally {
            if (window != null) SwingUtilities.invokeAndWait(window::dispose);
        }
        System.exit(0);
    }

    private static void openApp() throws Exception {
        Class.forName("com.fennarith.desktop.MainKt").getMethod("main").invoke(null);
        for (int i = 0; i < 80 && window == null; i++) {
            Thread.sleep(200);
            SwingUtilities.invokeAndWait(() -> {
                for (Frame f : Frame.getFrames()) {
                    if (f instanceof JFrame j && j.isVisible() && j.getTitle().startsWith("Fennarith Algebra")) {
                        window = j;
                        break;
                    }
                }
            });
        }
        if (window == null) throw new IllegalStateException("Fennarith did not open.");
        SwingUtilities.invokeAndWait(() -> {
            window.setSize(1920, 1080);
            tabs = find(window.getContentPane(), JTabbedPane.class);
            if (tabs == null) throw new IllegalStateException("Could not find the app navigation.");
        });
    }

    private static void captureApp() throws Exception {
        openApp();
        String[] tabNames = {"Solve", "Graphing", "Calculator", "Math Tutor", "College Math", "Tools", "Formulas"};
        for (int i = 0; i < tabNames.length; i++) {
            final int index = i;
            SwingUtilities.invokeAndWait(() -> prepare(tabNames[index]));
            Thread.sleep(1300);
            SwingUtilities.invokeAndWait(() -> {
                try {
                    window.validate();
                    var panel = window.getContentPane();
                    // Lay out the actual Swing UI at the Store capture dimensions.
                    panel.setSize(1920, 1080);
                    layout(panel);
                    BufferedImage image = new BufferedImage(1920, 1080, BufferedImage.TYPE_INT_RGB);
                    Graphics2D g = graphics(image);
                    panel.printAll(g);
                    g.dispose();
                    write(image, dest.resolve("screenshots").resolve(SHOTS[index] + ".png"));
                } catch (Exception e) { throw new RuntimeException(e); }
            });
        }
    }

    private static BufferedImage captureKeyboard() throws Exception {
        SwingUtilities.invokeAndWait(() -> prepare("Solve"));
        Thread.sleep(1300);
        SwingUtilities.invokeAndWait(() -> {
            if (!click(tabs.getSelectedComponent(), "Pop Out Math Keyboard ⧉")) {
                throw new IllegalStateException("Solve's pop-out keyboard button was not found.");
            }
        });
        Thread.sleep(650);
        var shot = new BufferedImage(1920, 1080, BufferedImage.TYPE_INT_RGB);
        SwingUtilities.invokeAndWait(() -> {
            JDialog keyboard = null;
            for (Window candidate : window.getOwnedWindows()) {
                if (candidate instanceof JDialog dialog && dialog.isVisible() &&
                        dialog.getTitle().equals("Fennarith Math Keyboard")) {
                    keyboard = dialog;
                    break;
                }
            }
            if (keyboard == null) throw new IllegalStateException("The real floating keyboard did not open.");
            var background = window.getContentPane();
            background.setSize(1920, 1080);
            layout(background);
            Graphics2D g = graphics(shot);
            background.printAll(g);

            // Render the actual owned dialog over its owner at a position that leaves the solution legible.
            var keys = keyboard.getContentPane();
            keys.setSize(1240, 600);
            layout(keys);
            int x = 630, y = 407, title = 38;
            g.setColor(new Color(13, 21, 22, 45));
            g.fillRoundRect(x - 12, y - 8, 1264, 660, 18, 18);
            g.setColor(new Color(28, 50, 53));
            g.fillRoundRect(x - 1, y - 1, 1242, 641, 14, 14);
            g.setColor(WHITE);
            g.setFont(new Font("Segoe UI", Font.PLAIN, 17));
            g.drawString(keyboard.getTitle(), x + 16, y + 25);
            g.translate(x, y + title);
            keys.printAll(g);
            g.dispose();
            keyboard.dispose();
        });
        return shot;
    }

    private static void prepare(String tab) {
        for (int i = 0; i < tabs.getTabCount(); i++) {
            if (tabs.getTitleAt(i).equals(tab)) tabs.setSelectedIndex(i);
        }
        Component page = tabs.getSelectedComponent();
        if (tab.equals("Solve")) {
            JTextArea editor = find(page, JTextArea.class);
            if (editor != null) editor.setText("3x^2 - 17x + 10 = 0");
            click(page, "Solve", "Calculate");
        } else if (tab.equals("Graphing")) {
            JTextArea editor = find(page, JTextArea.class);
            if (editor != null) editor.setText("sin(x); cos(x); sin(2x)/2");
            click(page, "Plot", "Graph");
        } else if (tab.equals("College Math")) {
            click(page, "Show solution", "Calculate", "Solve");
        } else if (tab.equals("Math Tutor")) {
            click(page, "Solve", "Calculate", "Show steps");
        }
    }

    private static boolean click(Component c, String... labels) {
        if (c instanceof AbstractButton b && b.isShowing() && b.isEnabled()) {
            for (String label : labels) if (label.equalsIgnoreCase(b.getText())) {
                b.doClick(0);
                return true;
            }
        }
        if (c instanceof Container container) {
            for (Component child : container.getComponents()) if (click(child, labels)) return true;
        }
        return false;
    }

    private static <T extends Component> T find(Component c, Class<T> type) {
        if (type.isInstance(c)) return type.cast(c);
        if (c instanceof Container container) for (Component child : container.getComponents()) {
            T result = find(child, type);
            if (result != null) return result;
        }
        return null;
    }

    private static void layout(Container c) {
        c.doLayout();
        for (Component child : c.getComponents()) if (child instanceof Container sub) layout(sub);
    }

    private static Graphics2D graphics(BufferedImage image) {
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        return g;
    }

    private static BufferedImage artwork() {
        var image = new BufferedImage(3840, 2160, BufferedImage.TYPE_INT_RGB);
        var g = graphics(image);
        g.setPaint(new LinearGradientPaint(0, 2160, 3840, 0,
            new float[]{0, .52f, 1}, new Color[]{new Color(4, 19, 25), new Color(9, 45, 47), new Color(14, 73, 61)}));
        g.fillRect(0, 0, 3840, 2160);
        g.setPaint(new RadialGradientPaint(1910, 880, 1740,
            new float[]{0, .55f, 1}, new Color[]{new Color(25, 148, 111, 140), new Color(12, 101, 82, 55), new Color(5, 39, 40, 0)}));
        g.fillRect(0, 0, 3840, 2160);
        g.setColor(new Color(129, 232, 194, 19));
        g.setStroke(new BasicStroke(2));
        for (int x = 0; x <= 3840; x += 120) g.drawLine(x, 0, x, 2160);
        for (int y = 40; y <= 2160; y += 120) g.drawLine(0, y, 3840, y);
        // Parameterized harmonic curves in the app's green palette.
        for (int k = 0; k < 43; k++) {
            var curve = new Path2D.Double();
            double offset = (k - 21) / 21.0;
            for (int step = 0; step <= 600; step++) {
                double t = step * Math.PI * 2 / 600;
                double x = 1920 + (1300 + 156 * offset) * Math.cos(t) + 165 * Math.cos(2*t + offset);
                double y = 966 + (620 + 159 * offset) * Math.sin(2*t + offset*.38) * (.83 + .17 * Math.cos(t))
                    - 190 * Math.cos(t) + 58 * Math.sin(3*t);
                if (step == 0) curve.moveTo(x, y); else curve.lineTo(x, y);
            }
            int a = k % 7 == 0 ? 195 : 57 + (k % 4) * 18;
            g.setStroke(new BasicStroke(k % 7 == 0 ? 5f : 2.7f));
            g.setColor(new Color(87 + k*3, 231 + k/3, 151 + k*2, a));
            g.draw(curve);
        }
        g.dispose();
        return image;
    }

    private static BufferedImage title(BufferedImage logo, boolean end) {
        var img = artwork();
        var g = graphics(img);
        g.setColor(new Color(4, 26, 29, 223));
        g.fillRoundRect(550, 468, 2740, 1190, 96, 96);
        g.drawImage(logo, 1760, 560, 320, 320, null);
        center(g, "Fennarith", 1080, 188, WHITE);
        center(g, "Algebra Solver Pro for Windows", 1228, 86, MINT);
        center(g, end ? "30-day free trial • Purchase required after trial" :
            "Solve, graph and practice college math", 1440, 62, SUB);
        g.dispose();
        return img;
    }

    private static BufferedImage slide(String[] copy, BufferedImage shot) {
        var img = new BufferedImage(3840, 2160, BufferedImage.TYPE_INT_RGB);
        var g = graphics(img);
        g.setPaint(new GradientPaint(0, 0, INK, 3840, 2160, new Color(18, 77, 63)));
        g.fillRect(0, 0, 3840, 2160);
        g.setColor(MINT);
        g.fillRoundRect(148, 318, 120, 14, 12, 12);
        g.setFont(new Font("Segoe UI", Font.BOLD, 102));
        textBlock(g, copy[0], 146, 585, 910, WHITE, 122);
        g.setFont(new Font("Segoe UI", Font.PLAIN, 56));
        textBlock(g, copy[1], 152, 1190, 875, SUB, 74);
        g.setFont(new Font("Segoe UI", Font.BOLD, 44));
        g.setColor(MINT);
        g.drawString("FENNARITH FOR WINDOWS", 152, 1880);
        // Use a 16:9 crop-free screen panel with one pixel of UI for each output pixel at 1080p or better.
        int x = 1132, y = 350, width = 2480, height = 1395;
        g.setColor(new Color(2, 16, 20, 170));
        g.fillRoundRect(x-30, y-11, width+60, height+72, 62, 62);
        g.setColor(new Color(91, 161, 145));
        g.fillRoundRect(x-12, y-12, width+24, height+24, 30, 30);
        g.drawImage(shot, x, y, width, height, null);
        g.dispose();
        return img;
    }

    private static void textBlock(Graphics2D g, String text, int x, int y, int width, Color color, int step) {
        g.setColor(color);
        String line = "";
        for (String word : text.split(" ")) {
            String next = line.isEmpty() ? word : line + " " + word;
            if (!line.isEmpty() && g.getFontMetrics().stringWidth(next) > width) {
                g.drawString(line, x, y);
                y += step;
                line = word;
            } else line = next;
        }
        g.drawString(line, x, y);
    }

    private static void center(Graphics2D g, String text, int y, int size, Color color) {
        g.setFont(new Font("Segoe UI", Font.BOLD, size));
        g.setColor(color);
        g.drawString(text, (3840 - g.getFontMetrics().stringWidth(text)) / 2, y);
    }

    private static BufferedImage scaled(BufferedImage source, int width, int height) {
        var result = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        var g = graphics(result);
        g.drawImage(source, 0, 0, width, height, null);
        g.dispose();
        return result;
    }

    private static void write(BufferedImage image, Path path) throws Exception {
        if (!ImageIO.write(image, "png", path.toFile())) throw new IllegalStateException("No PNG encoder");
    }
}
