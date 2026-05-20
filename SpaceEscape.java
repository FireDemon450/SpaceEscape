import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Random; 

public class SpaceEscape extends JPanel implements ActionListener {

    enum State { PLAYING, BOSS }
    State state = State.PLAYING;

    final int WIDTH = 900, HEIGHT = 550;
    final int FPS = 60;

    final int VEL = 15;
    final int SHIP_VEL = 12;

    final int SHIP_W = 90, SHIP_H = 75;
    final int METEOR_W = 200, METEOR_H = 50;
    final int ALIEN_W = 40, ALIEN_H = 70;

    final int L2_METEOR_W = 80, L2_METEOR_H = 70;
    final int L2_ALIEN_W   = 100,  L2_ALIEN_H   = 90;

    final int L3_METEOR_W = 160, L3_METEOR_H = 90;
    final int L3_ALIEN_W   = 80,  L3_ALIEN_H   = 100;

    Timer timer;
    Random rand = new Random();

    Rectangle ship;
    ArrayList<Rectangle> obstacles = new ArrayList<>();
    ArrayList<Rectangle> bullets = new ArrayList<>();

    Rectangle boss;
    int bossHealth = 100;

    int score = 0;
    int level = 1;
    int lives = 3;
    int frames = 0;

    boolean up=false, down=false;

    boolean invincible=false;
    long invStart=0;

    Image shipImg, bgImg, meteorImg, alienImg;
    Image lvl2A, lvl2B, lvl3A, lvl3B;
    Image lifeImg, bossImg;

    ArrayList<BossBullet> bossBullets = new ArrayList<>();
    int bossDir = 1;
    int bossSpeed = 2; 
    int bossShootCooldown = 0;
    final int BOSS_SHOOT_INTERVAL = 20; 
    final double BOSS_BULLET_SPEED = 6.0;

    public SpaceEscape() {

        JFrame frame = new JFrame("Space Escape");
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.add(this);
        this.setFocusable(true);
        frame.pack();
        frame.setResizable(false);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);

        SwingUtilities.invokeLater(() -> {
            this.requestFocusInWindow();
            if (!this.isFocusOwner()) this.requestFocus();
        });

        setupKeys();

        // LOAD IMAGES - use each image at the size we want for that level
        shipImg   = toBufferedImage(safeLoad("Assets/spaceship_red.png"), SHIP_W, SHIP_H);
        bgImg     = toBufferedImage(safeLoad("Assets/Space2.png"), WIDTH, HEIGHT);

        meteorImg = toBufferedImage(safeLoad("Assets/Meteor.png"), METEOR_W, METEOR_H);
        alienImg  = toBufferedImage(safeLoad("Assets/Alien.png"), ALIEN_W, ALIEN_H);

        lvl2A = toBufferedImage(safeLoad("Assets/level2A.png"), L2_METEOR_W, L2_METEOR_H);
        lvl2B = toBufferedImage(safeLoad("Assets/level2B.png"), L2_ALIEN_W, L2_ALIEN_H);

        lvl3A = toBufferedImage(safeLoad("Assets/level3A.png"), L3_METEOR_W, L3_METEOR_H);
        lvl3B = toBufferedImage(safeLoad("Assets/level3B.png"), L3_ALIEN_W, L3_ALIEN_H);

        lifeImg = toBufferedImage(safeLoad("Assets/life.png"),30,30);
        bossImg = toBufferedImage(safeLoad("Assets/boss.png"),200,200);

        shipImg = rotate(shipImg, 270);

        ship = new Rectangle(20, 250, SHIP_W, SHIP_H);

        timer = new Timer(1000 / FPS, this);
        timer.start();
    }

    void setupKeys() {
        InputMap im = getInputMap(WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = getActionMap();

        im.put(KeyStroke.getKeyStroke("pressed UP"), "upP");
        im.put(KeyStroke.getKeyStroke("released UP"), "upR");
        im.put(KeyStroke.getKeyStroke("pressed DOWN"), "downP");
        im.put(KeyStroke.getKeyStroke("released DOWN"), "downR");
        im.put(KeyStroke.getKeyStroke("SPACE"), "shoot");
        im.put(KeyStroke.getKeyStroke("pressed Q"), "quit");

        am.put("upP", new AbstractAction(){public void actionPerformed(ActionEvent e){up=true;}});
        am.put("upR", new AbstractAction(){public void actionPerformed(ActionEvent e){up=false;}});
        am.put("downP", new AbstractAction(){public void actionPerformed(ActionEvent e){down=true;}});
        am.put("downR", new AbstractAction(){public void actionPerformed(ActionEvent e){down=false;}});
        am.put("shoot", new AbstractAction(){
            public void actionPerformed(ActionEvent e){
                if(state==State.BOSS)
                    bullets.add(new Rectangle(ship.x+80, ship.y+30, 10,5));
            }
        });
        am.put("quit", new AbstractAction(){ public void actionPerformed(ActionEvent e){ System.exit(0); }});
    }

    Image rotate(Image img,double a){
        int w = img.getWidth(null);
        int h = img.getHeight(null);
        if (w <= 0 || h <= 0) return img;
        BufferedImage b=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=b.createGraphics();
        g.rotate(Math.toRadians(a),w/2.0,h/2.0);
        g.drawImage(img,0,0,null);
        g.dispose();
        return b;
    }

    Image safeLoad(String path){
        java.net.URL url = getClass().getResource("/" + path);
        Image img = null;
        if(url != null){
            img = new ImageIcon(url).getImage();
        } else {
            java.io.File f = new java.io.File(path);
            if (f.exists()) {
                img = new ImageIcon(path).getImage();
            } else {
                System.err.println("Missing asset: " + path + " (using placeholder).");
                BufferedImage placeholder = new BufferedImage(100, 50, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g2 = placeholder.createGraphics();
                g2.setColor(Color.MAGENTA);
                g2.fillRect(0, 0, 100, 50);
                g2.setColor(Color.BLACK);
                g2.drawString("NO " + new java.io.File(path).getName(), 5, 25);
                g2.dispose();
                img = placeholder;
            }
        }
        return img;
    }

    Image toBufferedImage(Image img, int w, int h){
        BufferedImage b = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = b.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(img, 0, 0, w, h, null);
        g.dispose();
        return b;
    }

    Rectangle newObstacle(){
        int lane = rand.nextInt(5);
        int y = lane * 100 + 50;
        boolean spawnMeteor = (lane % 2 == 0);

        if (level == 1) {
            if (spawnMeteor) return new Rectangle(800, y, METEOR_W, METEOR_H);
            return new Rectangle(870, y, ALIEN_W, ALIEN_H);
        } else if (level == 2) {
            if (spawnMeteor) return new Rectangle(800, y, L2_METEOR_W, L2_METEOR_H);
            return new Rectangle(870, y, L2_ALIEN_W, L2_ALIEN_H);
        } else {
            if (spawnMeteor) return new Rectangle(800, y, L3_METEOR_W, L3_METEOR_H);
            return new Rectangle(870, y, L3_ALIEN_W, L3_ALIEN_H);
        }
    }

    static class BossBullet {
        double x, y, vx, vy;
        public final int w = 12, h = 8;
        BossBullet(double x, double y, double vx, double vy){
            this.x = x; this.y = y; this.vx = vx; this.vy = vy;
        }
        Rectangle rect(){ return new Rectangle((int)x, (int)y, w, h); }
    }

    public void actionPerformed(ActionEvent e){

        if(score>=60 && state!=State.BOSS){
            state=State.BOSS;
            boss=new Rectangle(650,150,200,200);
            obstacles.clear();
            bossBullets.clear();
            bossHealth = 100; 
            bossDir = 1;
            bossShootCooldown = 0;
        }

        if(score>=40) level=3;
        else if(score>=20) level=2;

        frames++;
        if(state==State.PLAYING && frames>30){
            obstacles.add(newObstacle());
            frames=0;
        }

        if(up && ship.y>10) ship.y-=SHIP_VEL;
        if(down && ship.y<450) ship.y+=SHIP_VEL;

        if(invincible && System.currentTimeMillis()-invStart>1000)
            invincible=false;

        Rectangle hit=new Rectangle(ship.x+10,ship.y+10,ship.width-20,ship.height-20);

        for(int i=0;i<obstacles.size();i++){
            Rectangle o=obstacles.get(i);
            if(!invincible && hit.intersects(o)){
                lives--;
                obstacles.remove(i);
                invincible=true;
                invStart=System.currentTimeMillis();
                break;
            }
        }

        for(int i=0;i<obstacles.size();i++){
            Rectangle o=obstacles.get(i);
            o.x-=VEL;
            if(o.x<-300){ 
                score++;
                obstacles.remove(i);
                i--;
            }
        }

        if(state==State.BOSS){
            if (boss != null) {
                boss.y += bossDir * bossSpeed;
                if (boss.y <= 10) bossDir = 1;
                if (boss.y >= HEIGHT - boss.height - 10) bossDir = -1;
            }

            bossShootCooldown++;
            if (bossShootCooldown >= BOSS_SHOOT_INTERVAL && boss != null) {
                bossShootCooldown = 0;
                double bx = boss.x;
                double by = boss.y + boss.height / 2.0;
                double sx = ship.x + ship.width / 2.0;
                double sy = ship.y + ship.height / 2.0;
                double dx = sx - bx;
                double dy = sy - by;
                double len = Math.sqrt(dx*dx + dy*dy);
                if (len == 0) len = 1;
                double vx = (dx / len) * BOSS_BULLET_SPEED;
                double vy = (dy / len) * BOSS_BULLET_SPEED;
                bossBullets.add(new BossBullet(bx - 10, by - 4, vx, vy));
            }

            for(int i=0;i<bullets.size();i++){
                Rectangle b=bullets.get(i);
                b.x+=20;
                if(b.intersects(boss)){
                    bossHealth-=5;
                    bullets.remove(i);
                    i--;
                }
            }

            for(int i = bossBullets.size()-1; i >= 0; i--){
                BossBullet bb = bossBullets.get(i);
                bb.x += bb.vx;
                bb.y += bb.vy;
                Rectangle br = bb.rect();
                if (!invincible && br.intersects(hit)){
                    lives--;
                    invincible = true;
                    invStart = System.currentTimeMillis();
                    bossBullets.remove(i);
                    continue;
                }
                if (bb.x < -50 || bb.x > WIDTH + 50 || bb.y < -50 || bb.y > HEIGHT + 50){
                    bossBullets.remove(i);
                }
            }

            if(bossHealth<=0){
                JOptionPane.showMessageDialog(this,"YOU WIN!");
                System.exit(0);
            }
        }

        if(lives<=0){
            JOptionPane.showMessageDialog(this,"Game Over\nScore:"+score);
            System.exit(0);
        }

        repaint();
    }

    private Image imageForObstacle(Rectangle o){
        int w = o.width;
        int h = o.height;
        if (w == METEOR_W && h == METEOR_H) return meteorImg;
        if (w == ALIEN_W  && h == ALIEN_H)  return alienImg;

        if (w == L2_METEOR_W && h == L2_METEOR_H) return lvl2A;
        if (w == L2_ALIEN_W  && h == L2_ALIEN_H)  return lvl2B;

        if (w == L3_METEOR_W && h == L3_METEOR_H) return lvl3A;
        if (w == L3_ALIEN_W  && h == L3_ALIEN_H)  return lvl3B;

        return meteorImg != null ? meteorImg : alienImg;
    }

    protected void paintComponent(Graphics g){
        super.paintComponent(g);

        if (bgImg != null) g.drawImage(bgImg,0,0,null);

        boolean draw=!invincible || (System.currentTimeMillis()/100)%2==0;
        if(draw && shipImg != null) g.drawImage(shipImg,ship.x,ship.y,null);

        for(Rectangle o:obstacles){
            Image img = imageForObstacle(o);
            if (img != null) {
                g.drawImage(img, o.x, o.y, o.width, o.height, null);
            }
        }

        if(state==State.BOSS && bossImg != null){
            g.drawImage(bossImg,boss.x,boss.y,null);
            g.setColor(Color.RED);
            g.fillRect(600,50,Math.max(0,bossHealth*2),20);
        }

        g.setColor(Color.GREEN);
        for (BossBullet bb : bossBullets){
            g.fillRect((int)bb.x, (int)bb.y, bb.w, bb.h);
        }

        g.setColor(Color.RED);
        for(Rectangle b:bullets)
            g.fillRect(b.x,b.y,b.width,b.height);

        g.setColor(Color.WHITE);
        g.drawString("Score: "+score,10,20);

        for(int i=0;i<lives;i++)
            if (lifeImg != null) g.drawImage(lifeImg,WIDTH-(i+1)*40,10,null);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            String[] instructions = {
                "Created by Eric Hernandez",
                "Press ENTER (or OK) to skip the instructions.",
                "Use UP and DOWN arrow keys to move the spaceship.",
                "You die if you collide with enemies.",
                "Try to get a high score.",
                "Press Q to quit at any time."
            };
            StringBuilder sb = new StringBuilder();
            for (String s : instructions) sb.append(s).append("\n");
            JOptionPane.showMessageDialog(null, sb.toString(), "Instructions", JOptionPane.PLAIN_MESSAGE);
            new SpaceEscape();
        });
    }
}
