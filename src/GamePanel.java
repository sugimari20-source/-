import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;

public class GamePanel extends JPanel implements ActionListener, KeyListener {

    // ── Constants ──────────────────────────────────────────────────────────
    static final int WIDTH  = 800;
    static final int HEIGHT = 620;

    private static final int INVADER_COLS      = 11;
    private static final int INVADER_ROWS      = 5;
    private static final int INVADER_H_SPACING = 64;
    private static final int INVADER_V_SPACING = 52;
    private static final int INVADER_START_X   = 60;
    private static final int INVADER_START_Y   = 80;

    private static final int GROUND_Y = HEIGHT - 48;

    // ── Game state ─────────────────────────────────────────────────────────
    private enum State { TITLE, PLAYING, GAME_OVER, WIN }
    private State state = State.TITLE;

    private Player player;
    private List<Invader> invaders;
    private List<Bullet>  playerBullets;
    private List<Bullet>  invaderBullets;

    private int score;
    private int hiScore;
    private int lives;

    // Invader movement
    private int  invaderDir    = 1;   // 1 = right, -1 = left
    private int  moveTimer     = 0;
    private int  moveDelay     = 40;  // ticks between steps
    private boolean needDrop   = false;

    // Invader shooting
    private int  shootTimer    = 0;
    private int  shootInterval = 55;  // ticks between enemy shots

    // Stars background
    private int[][] stars;

    private final Random rng = new Random();
    private final Timer gameTimer;

    // Input flags
    private boolean keyLeft, keyRight, keySpace;

    // ── Constructor ────────────────────────────────────────────────────────
    public GamePanel() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(Color.BLACK);
        setFocusable(true);
        addKeyListener(this);

        generateStars();
        initGame();

        gameTimer = new Timer(16, this); // ~62 FPS
        gameTimer.start();
    }

    // ── Initialisation ─────────────────────────────────────────────────────
    private void generateStars() {
        stars = new int[80][3];
        for (int[] star : stars) {
            star[0] = rng.nextInt(WIDTH);
            star[1] = rng.nextInt(HEIGHT);
            star[2] = rng.nextInt(3) + 1; // brightness 1-3
        }
    }

    private void initGame() {
        player        = new Player(WIDTH / 2 - Player.WIDTH / 2, GROUND_Y - Player.HEIGHT - 4);
        invaders      = new ArrayList<>();
        playerBullets = new ArrayList<>();
        invaderBullets= new ArrayList<>();

        score         = 0;
        lives         = 3;
        invaderDir    = 1;
        moveTimer     = 0;
        moveDelay     = 40;
        needDrop      = false;
        shootTimer    = 0;

        // Build invader grid
        //   Row 0        → type 3 (top,  blue,  30 pts)
        //   Rows 1-2     → type 2 (mid,  green, 20 pts)
        //   Rows 3-4     → type 1 (bot,  red,   10 pts)
        for (int row = 0; row < INVADER_ROWS; row++) {
            int type = (row == 0) ? 3 : (row <= 2 ? 2 : 1);
            for (int col = 0; col < INVADER_COLS; col++) {
                int ix = INVADER_START_X + col * INVADER_H_SPACING;
                int iy = INVADER_START_Y + row * INVADER_V_SPACING;
                invaders.add(new Invader(ix, iy, type));
            }
        }
    }

    // ── Game loop ──────────────────────────────────────────────────────────
    @Override
    public void actionPerformed(ActionEvent e) {
        if (state == State.PLAYING) update();
        repaint();
    }

    private void update() {
        // Player
        player.update();
        if (keyLeft)  player.setMovingLeft(true);  else player.setMovingLeft(false);
        if (keyRight) player.setMovingRight(true); else player.setMovingRight(false);

        // Player bullets
        playerBullets.removeIf(b -> !b.isActive());
        for (Bullet b : playerBullets) b.update();

        // Invader bullets
        invaderBullets.removeIf(b -> !b.isActive());
        for (Bullet b : invaderBullets) b.update();

        // Invader animation
        for (Invader inv : invaders) inv.tickAnim();

        // Move invaders
        moveTimer++;
        if (moveTimer >= moveDelay) {
            moveTimer = 0;
            stepInvaders();
        }

        // Invader shooting
        shootTimer++;
        if (shootTimer >= shootInterval) {
            shootTimer = 0;
            invaderShoot();
        }

        // Collision detection
        checkCollisions();

        // Remove fully-exploded invaders
        invaders.removeIf(Invader::isExplodeDone);

        // Win check
        if (invaders.isEmpty()) {
            state = State.WIN;
            if (score > hiScore) hiScore = score;
            return;
        }

        // Invaders reached ground
        for (Invader inv : invaders) {
            if (!inv.isExploding() && inv.getY() + Invader.HEIGHT >= GROUND_Y) {
                state = State.GAME_OVER;
                if (score > hiScore) hiScore = score;
                return;
            }
        }
    }

    // ── Invader movement ───────────────────────────────────────────────────
    private void stepInvaders() {
        if (needDrop) {
            for (Invader inv : invaders) inv.moveDown(20);
            invaderDir = -invaderDir;
            needDrop = false;
            // Speed up: fewer invaders → faster moves
            int alive = (int) invaders.stream().filter(i -> !i.isExploding()).count();
            moveDelay = Math.max(4, 40 - (INVADER_COLS * INVADER_ROWS - alive));
        } else {
            int step = 8;
            boolean hitEdge = false;
            for (Invader inv : invaders) {
                if (inv.isExploding()) continue;
                if (invaderDir == 1  && inv.getX() + Invader.WIDTH  >= WIDTH - 16) { hitEdge = true; break; }
                if (invaderDir == -1 && inv.getX() <= 16)                           { hitEdge = true; break; }
            }
            if (hitEdge) {
                needDrop = true;
            } else {
                for (Invader inv : invaders) inv.moveX(invaderDir * step);
            }
        }
    }

    // ── Invader firing ─────────────────────────────────────────────────────
    private void invaderShoot() {
        // Find a random bottom-most invader in each column that can fire
        // (simplification: pick any alive invader)
        List<Invader> alive = new ArrayList<>();
        for (Invader inv : invaders) if (!inv.isExploding()) alive.add(inv);
        if (alive.isEmpty()) return;

        Invader shooter = alive.get(rng.nextInt(alive.size()));
        invaderBullets.add(new Bullet(
            shooter.getX() + Invader.WIDTH / 2,
            shooter.getY() + Invader.HEIGHT,
            6, false));
    }

    // ── Collision detection ────────────────────────────────────────────────
    private void checkCollisions() {
        // Player bullets vs invaders
        for (Bullet b : playerBullets) {
            if (!b.isActive()) continue;
            for (Invader inv : invaders) {
                if (!inv.isExploding() && b.getBounds().intersects(inv.getBounds())) {
                    b.setActive(false);
                    inv.startExplode();
                    score += inv.getType() * 10;
                    break;
                }
            }
        }

        // Invader bullets vs player
        if (!player.isInvincible()) {
            for (Bullet b : invaderBullets) {
                if (!b.isActive()) continue;
                if (b.getBounds().intersects(player.getBounds())) {
                    b.setActive(false);
                    lives--;
                    if (lives <= 0) {
                        state = State.GAME_OVER;
                        if (score > hiScore) hiScore = score;
                    } else {
                        player.makeInvincible(120); // 2 sec grace
                    }
                    break;
                }
            }
        }
    }

    // ── Rendering ──────────────────────────────────────────────────────────
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        drawStars(g2);

        switch (state) {
            case TITLE:    drawTitle(g2);   break;
            case PLAYING:  drawGame(g2);    break;
            case GAME_OVER:drawGameOver(g2);break;
            case WIN:      drawWin(g2);     break;
        }
    }

    private void drawStars(Graphics2D g) {
        for (int[] star : stars) {
            int bright = star[2] * 70;
            g.setColor(new Color(bright, bright, bright));
            g.fillRect(star[0], star[1], star[2] == 3 ? 2 : 1, star[2] == 3 ? 2 : 1);
        }
    }

    private void drawGame(Graphics2D g) {
        // Invaders
        for (Invader inv : invaders) inv.draw(g);

        // Bullets
        for (Bullet b : playerBullets)  b.draw(g);
        for (Bullet b : invaderBullets) b.draw(g);

        // Player
        player.draw(g);

        // Ground line
        g.setColor(new Color(0, 200, 0));
        g.setStroke(new BasicStroke(2));
        g.drawLine(0, GROUND_Y, WIDTH, GROUND_Y);
        g.setStroke(new BasicStroke(1));

        // HUD
        drawHUD(g);
    }

    private void drawHUD(Graphics2D g) {
        Font hudFont = new Font("Monospaced", Font.BOLD, 16);
        g.setFont(hudFont);

        // Score
        g.setColor(Color.WHITE);
        g.drawString("SCORE", 10, 20);
        g.setColor(new Color(0, 255, 200));
        g.drawString(String.format("%05d", score), 10, 38);

        // Hi-score
        g.setColor(Color.WHITE);
        FontMetrics fm = g.getFontMetrics();
        String hiLabel = "HI-SCORE";
        g.drawString(hiLabel, WIDTH / 2 - fm.stringWidth(hiLabel) / 2, 20);
        g.setColor(new Color(255, 220, 0));
        String hiStr = String.format("%05d", hiScore);
        g.drawString(hiStr, WIDTH / 2 - fm.stringWidth(hiStr) / 2, 38);

        // Lives
        g.setColor(Color.WHITE);
        g.drawString("LIVES", WIDTH - 90, 20);
        for (int i = 0; i < lives; i++) {
            drawMiniShip(g, WIDTH - 85 + i * 22, 28);
        }

        // Invader score guide (bottom-right)
        drawScoreGuide(g);
    }

    private void drawMiniShip(Graphics2D g, int sx, int sy) {
        g.setColor(new Color(50, 220, 50));
        g.fillRect(sx + 4, sy, 8, 10);
        g.fillRect(sx, sy + 6, 16, 6);
        g.fillRect(sx + 7, sy - 3, 3, 5);
    }

    private void drawScoreGuide(Graphics2D g) {
        Font small = new Font("Monospaced", Font.PLAIN, 11);
        g.setFont(small);
        int bx = WIDTH - 110, by = HEIGHT - 12;

        g.setColor(new Color(120, 120, 255));
        g.drawString("^ = 30 pts", bx, by - 24);
        g.setColor(new Color(80, 220, 80));
        g.drawString("^ = 20 pts", bx, by - 12);
        g.setColor(new Color(220, 80, 80));
        g.drawString("^ = 10 pts", bx, by);
    }

    // ── Screen overlays ────────────────────────────────────────────────────
    private void drawTitle(Graphics2D g) {
        // Title
        g.setFont(new Font("Monospaced", Font.BOLD, 52));
        FontMetrics fm = g.getFontMetrics();
        String title = "SPACE INVADERS";
        int tx = (WIDTH - fm.stringWidth(title)) / 2;

        // Shadow
        g.setColor(new Color(0, 100, 200, 120));
        g.drawString(title, tx + 3, 160 + 3);
        // Main
        g.setColor(new Color(0, 200, 255));
        g.drawString(title, tx, 160);

        // Demo invaders
        int[] types = {3, 2, 1};
        int[] pts   = {30, 20, 10};
        Color[] cols = {new Color(120, 120, 255), new Color(80, 220, 80), new Color(220, 80, 80)};
        for (int i = 0; i < 3; i++) {
            Invader demo = new Invader(WIDTH / 2 - 100, 210 + i * 56, types[i]);
            demo.draw(g);
            g.setFont(new Font("Monospaced", Font.BOLD, 16));
            g.setColor(cols[i]);
            g.drawString("= " + pts[i] + " POINTS", WIDTH / 2 - 50, 210 + i * 56 + 20);
        }

        // Blink "PRESS ENTER"
        long blink = System.currentTimeMillis() / 500;
        if (blink % 2 == 0) {
            g.setFont(new Font("Monospaced", Font.BOLD, 22));
            fm = g.getFontMetrics();
            String msg = "PRESS ENTER TO START";
            g.setColor(new Color(255, 255, 100));
            g.drawString(msg, (WIDTH - fm.stringWidth(msg)) / 2, 430);
        }

        // Controls
        g.setFont(new Font("Monospaced", Font.PLAIN, 14));
        g.setColor(new Color(150, 150, 150));
        String ctrl = "[ LEFT / RIGHT ] Move     [ SPACE ] Fire";
        fm = g.getFontMetrics();
        g.drawString(ctrl, (WIDTH - fm.stringWidth(ctrl)) / 2, 470);

        // Hi-score
        if (hiScore > 0) {
            g.setFont(new Font("Monospaced", Font.BOLD, 16));
            g.setColor(new Color(255, 220, 0));
            String hi = "HI-SCORE: " + String.format("%05d", hiScore);
            fm = g.getFontMetrics();
            g.drawString(hi, (WIDTH - fm.stringWidth(hi)) / 2, 510);
        }
    }

    private void drawGameOver(Graphics2D g) {
        // Semi-transparent overlay
        g.setColor(new Color(0, 0, 0, 160));
        g.fillRect(0, 0, WIDTH, HEIGHT);

        g.setFont(new Font("Monospaced", Font.BOLD, 56));
        FontMetrics fm = g.getFontMetrics();
        String title = "GAME OVER";
        int tx = (WIDTH - fm.stringWidth(title)) / 2;
        g.setColor(new Color(255, 60, 60, 80));
        g.drawString(title, tx + 3, HEIGHT / 2 - 50 + 3);
        g.setColor(new Color(255, 80, 80));
        g.drawString(title, tx, HEIGHT / 2 - 50);

        g.setFont(new Font("Monospaced", Font.BOLD, 24));
        fm = g.getFontMetrics();
        g.setColor(Color.WHITE);
        String sc = "SCORE: " + String.format("%05d", score);
        g.drawString(sc, (WIDTH - fm.stringWidth(sc)) / 2, HEIGHT / 2 + 10);

        if (score >= hiScore && score > 0) {
            g.setColor(new Color(255, 220, 0));
            String hi = "NEW HI-SCORE!";
            g.drawString(hi, (WIDTH - fm.stringWidth(hi)) / 2, HEIGHT / 2 + 44);
        }

        long blink = System.currentTimeMillis() / 500;
        if (blink % 2 == 0) {
            g.setFont(new Font("Monospaced", Font.PLAIN, 18));
            fm = g.getFontMetrics();
            g.setColor(new Color(200, 200, 200));
            String msg = "PRESS ENTER TO RETRY";
            g.drawString(msg, (WIDTH - fm.stringWidth(msg)) / 2, HEIGHT / 2 + 90);
        }
    }

    private void drawWin(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 160));
        g.fillRect(0, 0, WIDTH, HEIGHT);

        g.setFont(new Font("Monospaced", Font.BOLD, 56));
        FontMetrics fm = g.getFontMetrics();
        String title = "YOU WIN!";
        int tx = (WIDTH - fm.stringWidth(title)) / 2;
        g.setColor(new Color(0, 255, 100, 80));
        g.drawString(title, tx + 3, HEIGHT / 2 - 50 + 3);
        g.setColor(new Color(50, 255, 120));
        g.drawString(title, tx, HEIGHT / 2 - 50);

        g.setFont(new Font("Monospaced", Font.BOLD, 24));
        fm = g.getFontMetrics();
        g.setColor(Color.WHITE);
        String sc = "SCORE: " + String.format("%05d", score);
        g.drawString(sc, (WIDTH - fm.stringWidth(sc)) / 2, HEIGHT / 2 + 10);

        if (score >= hiScore && score > 0) {
            g.setColor(new Color(255, 220, 0));
            String hi = "NEW HI-SCORE!";
            g.drawString(hi, (WIDTH - fm.stringWidth(hi)) / 2, HEIGHT / 2 + 44);
        }

        long blink = System.currentTimeMillis() / 500;
        if (blink % 2 == 0) {
            g.setFont(new Font("Monospaced", Font.PLAIN, 18));
            fm = g.getFontMetrics();
            g.setColor(new Color(200, 200, 200));
            String msg = "PRESS ENTER TO PLAY AGAIN";
            g.drawString(msg, (WIDTH - fm.stringWidth(msg)) / 2, HEIGHT / 2 + 90);
        }
    }

    // ── Input ──────────────────────────────────────────────────────────────
    @Override
    public void keyPressed(KeyEvent e) {
        int key = e.getKeyCode();
        if (key == KeyEvent.VK_LEFT  || key == KeyEvent.VK_A) keyLeft  = true;
        if (key == KeyEvent.VK_RIGHT || key == KeyEvent.VK_D) keyRight = true;
        if (key == KeyEvent.VK_SPACE) {
            if (state == State.PLAYING) {
                player.shoot(playerBullets);
            }
        }
        if (key == KeyEvent.VK_ENTER) {
            if (state == State.TITLE || state == State.GAME_OVER || state == State.WIN) {
                initGame();
                state = State.PLAYING;
            }
        }
        if (key == KeyEvent.VK_ESCAPE) {
            if (state == State.PLAYING) {
                state = State.TITLE;
            }
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        int key = e.getKeyCode();
        if (key == KeyEvent.VK_LEFT  || key == KeyEvent.VK_A) keyLeft  = false;
        if (key == KeyEvent.VK_RIGHT || key == KeyEvent.VK_D) keyRight = false;
    }

    @Override
    public void keyTyped(KeyEvent e) {}
}
