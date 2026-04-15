import java.awt.*;
import java.util.List;

public class Player {
    private int x, y;
    static final int WIDTH = 44;
    static final int HEIGHT = 32;
    private static final int SPEED = 5;

    private boolean movingLeft;
    private boolean movingRight;
    private int shootCooldown = 0;

    // Respawn flash effect
    private int invincibleFrames = 0;
    private int flashTimer = 0;

    public Player(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public void update() {
        if (movingLeft && x > 0) x -= SPEED;
        if (movingRight && x + WIDTH < GamePanel.WIDTH) x += SPEED;
        if (shootCooldown > 0) shootCooldown--;
        if (invincibleFrames > 0) {
            invincibleFrames--;
            flashTimer++;
        }
    }

    public boolean shoot(List<Bullet> bullets) {
        if (shootCooldown <= 0) {
            bullets.add(new Bullet(x + WIDTH / 2, y, -9, true));
            shootCooldown = 18;
            return true;
        }
        return false;
    }

    public void draw(Graphics2D g) {
        // Flash when invincible
        if (invincibleFrames > 0 && (flashTimer / 4) % 2 == 0) return;

        Color bodyColor = new Color(50, 220, 50);
        Color cannonColor = new Color(80, 255, 80);
        Color wingColor = new Color(30, 180, 30);

        // Left wing
        int[] lx = {x, x + 14, x + 14};
        int[] ly = {y + HEIGHT, y + HEIGHT, y + HEIGHT - 10};
        g.setColor(wingColor);
        g.fillPolygon(lx, ly, 3);

        // Right wing
        int[] rx = {x + WIDTH, x + WIDTH - 14, x + WIDTH - 14};
        int[] ry = {y + HEIGHT, y + HEIGHT, y + HEIGHT - 10};
        g.fillPolygon(rx, ry, 3);

        // Main body
        g.setColor(bodyColor);
        g.fillRect(x + 10, y + 12, WIDTH - 20, HEIGHT - 12);

        // Cockpit dome
        g.fillOval(x + 15, y + 6, WIDTH - 30, 16);

        // Cannon
        g.setColor(cannonColor);
        g.fillRect(x + WIDTH / 2 - 3, y, 6, 16);

        // Engine glow
        g.setColor(new Color(255, 150, 0, 180));
        g.fillRect(x + 14, y + HEIGHT, 6, 4);
        g.fillRect(x + WIDTH - 20, y + HEIGHT, 6, 4);

        // Outline
        g.setColor(new Color(100, 255, 100, 120));
        g.drawRect(x + 10, y + 12, WIDTH - 20, HEIGHT - 12);
    }

    public void makeInvincible(int frames) {
        invincibleFrames = frames;
        flashTimer = 0;
    }

    public boolean isInvincible() { return invincibleFrames > 0; }

    public Rectangle getBounds() {
        return new Rectangle(x + 6, y + 8, WIDTH - 12, HEIGHT - 8);
    }

    public int getX() { return x; }
    public int getY() { return y; }
    public void setMovingLeft(boolean b) { movingLeft = b; }
    public void setMovingRight(boolean b) { movingRight = b; }
}
