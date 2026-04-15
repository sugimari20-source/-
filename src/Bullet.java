import java.awt.*;

public class Bullet {
    private int x, y;
    private static final int WIDTH = 4;
    private static final int HEIGHT = 14;
    private final int speed;
    private boolean active;
    private final boolean isPlayer;

    public Bullet(int centerX, int startY, int speed, boolean isPlayer) {
        this.x = centerX - WIDTH / 2;
        this.y = startY;
        this.speed = speed;
        this.active = true;
        this.isPlayer = isPlayer;
    }

    public void update() {
        y += speed;
        if (y < -HEIGHT || y > GamePanel.HEIGHT) {
            active = false;
        }
    }

    public void draw(Graphics2D g) {
        if (!active) return;
        if (isPlayer) {
            g.setColor(new Color(0, 255, 255));
            g.fillRect(x, y, WIDTH, HEIGHT);
            // Glow effect
            g.setColor(new Color(0, 255, 255, 80));
            g.fillRect(x - 2, y - 2, WIDTH + 4, HEIGHT + 4);
        } else {
            g.setColor(new Color(255, 80, 80));
            // Zigzag style for enemy bullets
            g.fillRect(x, y, WIDTH, HEIGHT);
            g.setColor(new Color(255, 200, 0));
            g.fillRect(x + 1, y + HEIGHT / 3, WIDTH - 2, HEIGHT / 3);
        }
    }

    public Rectangle getBounds() {
        return new Rectangle(x, y, WIDTH, HEIGHT);
    }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
