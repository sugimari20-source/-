import java.awt.*;

public class Invader {
    private int x, y;
    static final int WIDTH = 38;
    static final int HEIGHT = 28;

    // type: 1=bottom rows (red), 2=middle rows (green), 3=top row (blue/special)
    private final int type;
    private int animFrame = 0;
    private int animTimer = 0;

    // Explosion effect
    private boolean exploding = false;
    private int explodeTimer = 0;
    private static final int EXPLODE_DURATION = 12;

    public Invader(int x, int y, int type) {
        this.x = x;
        this.y = y;
        this.type = type;
    }

    public void moveX(int dx) { x += dx; }
    public void moveDown(int dy) { y += dy; }

    public void tickAnim() {
        animTimer++;
        if (animTimer >= 20) {
            animTimer = 0;
            animFrame = 1 - animFrame; // toggle 0/1
        }
        if (exploding) explodeTimer++;
    }

    public boolean isExplodeDone() {
        return exploding && explodeTimer >= EXPLODE_DURATION;
    }

    public void startExplode() {
        exploding = true;
        explodeTimer = 0;
    }

    public boolean isExploding() { return exploding; }

    public void draw(Graphics2D g) {
        if (exploding) {
            drawExplosion(g);
            return;
        }

        Color primary, dark, eye;
        switch (type) {
            case 3:
                primary = new Color(120, 120, 255);
                dark    = new Color(60, 60, 180);
                eye     = new Color(200, 200, 255);
                break;
            case 2:
                primary = new Color(80, 220, 80);
                dark    = new Color(40, 140, 40);
                eye     = new Color(200, 255, 200);
                break;
            default:
                primary = new Color(220, 80, 80);
                dark    = new Color(140, 40, 40);
                eye     = new Color(255, 200, 200);
        }

        if (animFrame == 0) {
            drawFrame0(g, primary, dark, eye);
        } else {
            drawFrame1(g, primary, dark, eye);
        }
    }

    /** Animation frame 0 — legs pointing down */
    private void drawFrame0(Graphics2D g, Color primary, Color dark, Color eye) {
        // Body
        g.setColor(primary);
        g.fillRect(x + 8, y + 8, WIDTH - 16, HEIGHT - 12);

        // Head
        g.fillRect(x + 10, y + 2, WIDTH - 20, 8);

        // Antennae
        g.setColor(dark);
        g.fillRect(x + 8,  y,     4, 6);
        g.fillRect(x + WIDTH - 12, y, 4, 6);

        // Claws (frame 0: pointing out)
        g.setColor(primary);
        g.fillRect(x,          y + HEIGHT - 10, 8, 10);
        g.fillRect(x + WIDTH - 8, y + HEIGHT - 10, 8, 10);

        // Eyes
        g.setColor(eye);
        g.fillOval(x + 11, y + 10, 6, 5);
        g.fillOval(x + WIDTH - 17, y + 10, 6, 5);
        g.setColor(Color.BLACK);
        g.fillOval(x + 13, y + 11, 3, 3);
        g.fillOval(x + WIDTH - 15, y + 11, 3, 3);

        // Belly detail
        g.setColor(dark);
        g.fillRect(x + 12, y + 17, 4, 4);
        g.fillRect(x + WIDTH - 16, y + 17, 4, 4);
    }

    /** Animation frame 1 — legs raised */
    private void drawFrame1(Graphics2D g, Color primary, Color dark, Color eye) {
        // Body
        g.setColor(primary);
        g.fillRect(x + 8, y + 8, WIDTH - 16, HEIGHT - 12);

        // Head
        g.fillRect(x + 10, y + 2, WIDTH - 20, 8);

        // Antennae (angled)
        g.setColor(dark);
        g.fillRect(x + 6,  y + 2, 4, 5);
        g.fillRect(x + WIDTH - 10, y + 2, 4, 5);

        // Claws (frame 1: raised inward)
        g.setColor(primary);
        g.fillRect(x + 4,          y + HEIGHT - 14, 8, 10);
        g.fillRect(x + WIDTH - 12, y + HEIGHT - 14, 8, 10);

        // Eyes
        g.setColor(eye);
        g.fillOval(x + 11, y + 10, 6, 5);
        g.fillOval(x + WIDTH - 17, y + 10, 6, 5);
        g.setColor(Color.BLACK);
        g.fillOval(x + 13, y + 11, 3, 3);
        g.fillOval(x + WIDTH - 15, y + 11, 3, 3);

        // Belly detail
        g.setColor(dark);
        g.fillRect(x + 12, y + 17, 4, 4);
        g.fillRect(x + WIDTH - 16, y + 17, 4, 4);
    }

    private void drawExplosion(Graphics2D g) {
        float ratio = (float) explodeTimer / EXPLODE_DURATION;
        int alpha = (int) (255 * (1 - ratio));
        int expand = (int) (20 * ratio);

        g.setColor(new Color(255, 200, 0, alpha));
        g.fillOval(x - expand / 2, y - expand / 2, WIDTH + expand, HEIGHT + expand);

        g.setColor(new Color(255, 80, 0, alpha / 2));
        int e2 = expand * 2;
        g.fillOval(x - e2 / 2, y - e2 / 2, WIDTH + e2, HEIGHT + e2);
    }

    public Rectangle getBounds() {
        return new Rectangle(x + 4, y + 2, WIDTH - 8, HEIGHT - 4);
    }

    public int getX()      { return x; }
    public int getY()      { return y; }
    public int getType()   { return type; }
}
