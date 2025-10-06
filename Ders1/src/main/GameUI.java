package main;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.TitledBorder;
import javax.swing.table.*;
import javax.sound.sampled.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.util.*;
import javax.swing.Timer;
import java.util.function.Consumer;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;


class SoundPlayer {
    private Clip clip;
    private String resourcePath;

    public SoundPlayer(String soundName) {
        this.resourcePath = "sounds/" + soundName;
        loadSound();
    }

    private void loadSound() {
        try {
            InputStream audioSrc = getClass().getClassLoader().getResourceAsStream(resourcePath);

            if (audioSrc == null) {
                File file = new File("src/" + resourcePath);
                if (file.exists()) {
                    audioSrc = new FileInputStream(file);
                }
            }

            if (audioSrc == null) {
                 System.err.println("HATA: Ses kaynağı bulunamadı: " + resourcePath);
                 return;
            }

            InputStream bufferedIn = new BufferedInputStream(audioSrc);
            AudioInputStream audioStream = AudioSystem.getAudioInputStream(bufferedIn);
            clip = AudioSystem.getClip();
            clip.open(audioStream);

        } catch (UnsupportedAudioFileException | IOException | LineUnavailableException | NullPointerException e) {
            System.err.println("KRİTİK HATA: Ses yüklenemedi.");
            e.printStackTrace();
        }
    }

    public void play() {
        if (clip != null) {
            clip.stop();
            clip.setFramePosition(0);
            clip.start();
        }
    }

    public void close() {
        if (clip != null) {
            clip.close();
        }
    }
}


class ImageLoader {
    public static BufferedImage loadImage(String resourcePath) {
        try {
            InputStream is = ImageLoader.class.getClassLoader().getResourceAsStream(resourcePath);
            if (is != null) return ImageIO.read(is);
            File file = new File("src/" + resourcePath);
            if (file.exists()) return ImageIO.read(file);
        } catch (IOException e) {
            System.err.println("Resim yüklenemedi: " + resourcePath);
        }
        return null;
    }
}


public class GameUI extends JFrame {

    private CardLayout cardLayout;
    private JPanel mainPanel;
    private static Font emojiFont;

    public static void main(String[] args) {
        emojiFont = getEmojiFont("fonts/NotoColorEmoji.ttf");
        SwingUtilities.invokeLater(() -> {
            GameUI window = new GameUI();
            window.setVisible(true);
        });
    }

    public GameUI() {
        setTitle("Vurma Oyunu - Skor Kayıtlı");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setUndecorated(true);

        try {
            Toolkit toolkit = Toolkit.getDefaultToolkit();
            BufferedImage cursorImage = ImageLoader.loadImage("images/cros.png");
            if (cursorImage != null) {
                Cursor customCursor = toolkit.createCustomCursor(cursorImage, new Point(1,1), "Crosshair");
                setCursor(customCursor);
            }
        } catch (Exception e) {
            System.err.println("Cursor yüklenemedi: " + e.getMessage());
        }

        cardLayout = new CardLayout();
        mainPanel = new JPanel(cardLayout);

        StartPanel startPanel = new StartPanel((data) -> {
            ScoreManager sm = new ScoreManager(data.gameDuration);
            GamePanel gamePanel = new GamePanel(data.playerName, sm, this::showEndScreen, data.gameDuration, data.gunSoundPath);
            mainPanel.add(gamePanel, "game");
            cardLayout.show(mainPanel, "game");
        });

        mainPanel.add(startPanel, "start");
        add(mainPanel);
        cardLayout.show(mainPanel, "start");
    }

    private void showEndScreen(String playerName, int score, int previousBest, String grade, ScoreManager sm) {
        EndPanel endPanel = new EndPanel(playerName, score, previousBest, grade, sm, () -> System.exit(0));
        mainPanel.add(endPanel, "end");
        cardLayout.show(mainPanel, "end");
    }

    public static Font getEmojiFont(String resourcePath) {
        try {
            InputStream is = GameUI.class.getClassLoader().getResourceAsStream(resourcePath);
            if (is != null) return Font.createFont(Font.TRUETYPE_FONT, is);
            File file = new File("src/" + resourcePath);
            if (file.exists()) return Font.createFont(Font.TRUETYPE_FONT, file);
        } catch (FontFormatException | IOException e) {
            System.err.println("Emoji font yüklenirken hata: " + e.getMessage());
        }
        return new Font("Arial", Font.BOLD, 12);
    }

    public static Font getScaledEmojiFont(float size) {
        if (emojiFont != null) return emojiFont.deriveFont(Font.BOLD, size);
        return new Font("Arial", Font.BOLD, (int)size);
    }

    static class StartGameData {
        String playerName;
        String gunSoundPath;
        int gameDuration;
        public StartGameData(String playerName, String gunSoundPath, int gameDuration){
            this.playerName = playerName; this.gunSoundPath = gunSoundPath; this.gameDuration = gameDuration;
        }
    }
}


class StartPanel extends JPanel {
    private String selectedGunSound = "hit1.wav";
    private int selectedDuration = 30;

    public StartPanel(Consumer<GameUI.StartGameData> onStart) {
        setLayout(new GridBagLayout());
        BufferedImage bg = ImageLoader.loadImage("images/arka.jpg");

        JPanel bgPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (bg != null) g.drawImage(bg, 0,0,getWidth(),getHeight(),this);
            }
        };
        bgPanel.setLayout(new GridBagLayout());
        add(bgPanel, new GridBagConstraints(0,0,1,1,1,1,GridBagConstraints.CENTER,GridBagConstraints.BOTH,new Insets(0,0,0,0),0,0));

        JLabel title = new JLabel("🎯 Vurma Oyunu 🎯");
        title.setFont(new Font("Arial", Font.BOLD,50)); title.setForeground(Color.WHITE);

        JTextField nameField = new JTextField(15); nameField.setFont(new Font("Arial", Font.PLAIN,20));
        JButton startButton = new JButton("Başla"); startButton.setFont(new Font("Arial", Font.BOLD,24));
        startButton.setEnabled(false);

        nameField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e){ checkName(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e){ checkName(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e){ checkName(); }
            private void checkName(){ startButton.setEnabled(!nameField.getText().trim().isEmpty()); }
        });

        JPanel gunPanel = new JPanel(new FlowLayout(FlowLayout.CENTER,20,10)); gunPanel.setOpaque(false);

        BufferedImage gunImg1 = ImageLoader.loadImage("images/gun1.png");
        BufferedImage gunImg2 = ImageLoader.loadImage("images/gun2.png");
        BufferedImage gunImg3 = ImageLoader.loadImage("images/gun3.png");

        JLabel gun1 = new JLabel(); if (gunImg1 != null) gun1.setIcon(new ImageIcon(gunImg1.getScaledInstance(100,100,Image.SCALE_SMOOTH)));
        JLabel gun2 = new JLabel(); if (gunImg2 != null) gun2.setIcon(new ImageIcon(gunImg2.getScaledInstance(100,100,Image.SCALE_SMOOTH)));
        JLabel gun3 = new JLabel(); if (gunImg3 != null) gun3.setIcon(new ImageIcon(gunImg3.getScaledInstance(100,100,Image.SCALE_SMOOTH)));

        Border selectedBorder = BorderFactory.createLineBorder(Color.YELLOW,4);
        Border emptyBorder = BorderFactory.createEmptyBorder(4,4,4,4);
        gun1.setBorder(selectedBorder);

        MouseAdapter gunListener = new MouseAdapter(){
            public void mouseClicked(MouseEvent e){
                gun1.setBorder(emptyBorder); gun2.setBorder(emptyBorder); gun3.setBorder(emptyBorder);
                JLabel clicked = (JLabel)e.getSource(); clicked.setBorder(selectedBorder);
                if(clicked==gun1) selectedGunSound="hit1.wav";
                else if(clicked==gun2) selectedGunSound="hit2.wav";
                else if(clicked==gun3) selectedGunSound="hit3.wav";
            }
        };
        gun1.addMouseListener(gunListener); gun2.addMouseListener(gunListener); gun3.addMouseListener(gunListener);
        gunPanel.add(gun1); gunPanel.add(gun2); gunPanel.add(gun3);

        JPanel durationPanel = new JPanel(new FlowLayout(FlowLayout.CENTER,20,10)); durationPanel.setOpaque(false);
        ButtonGroup durationGroup = new ButtonGroup();
        JRadioButton r1 = new JRadioButton("30 saniye",true);
        JRadioButton r2 = new JRadioButton("1 dakika");
        JRadioButton r3 = new JRadioButton("2 dakika");

        r1.setFont(new Font("Arial", Font.BOLD,22)); r1.setForeground(Color.CYAN); r1.setOpaque(false);
        r2.setFont(new Font("Arial", Font.BOLD,22)); r2.setForeground(Color.WHITE); r2.setOpaque(false);
        r3.setFont(new Font("Arial", Font.BOLD,22)); r3.setForeground(Color.WHITE); r3.setOpaque(false);

        Border radioBorder = BorderFactory.createLineBorder(Color.CYAN,3);
        r1.setBorder(radioBorder);
        r2.setBorder(BorderFactory.createEmptyBorder(3,3,3,3));
        r3.setBorder(BorderFactory.createEmptyBorder(3,3,3,3));

        r1.addActionListener(e -> { selectedDuration=30; r1.setBorder(radioBorder); r2.setBorder(BorderFactory.createEmptyBorder(3,3,3,3)); r3.setBorder(BorderFactory.createEmptyBorder(3,3,3,3)); r1.setForeground(Color.CYAN); r2.setForeground(Color.WHITE); r3.setForeground(Color.WHITE); });
        r2.addActionListener(e -> { selectedDuration=60; r2.setBorder(radioBorder); r1.setBorder(BorderFactory.createEmptyBorder(3,3,3,3)); r3.setBorder(BorderFactory.createEmptyBorder(3,3,3,3)); r2.setForeground(Color.CYAN); r1.setForeground(Color.WHITE); r3.setForeground(Color.WHITE); });
        r3.addActionListener(e -> { selectedDuration=120; r3.setBorder(radioBorder); r1.setBorder(BorderFactory.createEmptyBorder(3,3,3,3)); r2.setBorder(BorderFactory.createEmptyBorder(3,3,3,3)); r3.setForeground(Color.CYAN); r1.setForeground(Color.WHITE); r2.setForeground(Color.WHITE); });

        durationGroup.add(r1); durationGroup.add(r2); durationGroup.add(r3);
        durationPanel.add(r1); durationPanel.add(r2); durationPanel.add(r3);

        startButton.addActionListener(e -> {
            String name = nameField.getText().trim();
            if(!name.isEmpty()) onStart.accept(new GameUI.StartGameData(name, selectedGunSound, selectedDuration));
        });

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(20,20,20,20); gbc.gridx=0; gbc.gridy=0; bgPanel.add(title,gbc);
        gbc.gridy=1; bgPanel.add(nameField,gbc);
        gbc.gridy=2; bgPanel.add(gunPanel,gbc);
        gbc.gridy=3; bgPanel.add(durationPanel,gbc);
        gbc.gridy=4; gbc.insets = new Insets(40,20,20,20); bgPanel.add(startButton,gbc);
    }
}


class GamePanel extends JPanel {
    private int targetX, targetY, targetSize = 80;
    private final int MIN_SIZE = 20;
    private int score = 0;
    private int timeLeft;
    private final int targetTimeout = 1000;
    private Random random = new Random();
    private Timer gameTimer, targetTimer;
    private String playerName;
    private ScoreManager scoreManager;
    private RunnableWithDetails onEndDetails;
    private SoundPlayer hitSoundPlayer;
    private boolean hitEffect = false;
    private int effectX, effectY, effectFrame = 0;
    private final int MAX_EFFECT_FRAMES = 5;
    private BufferedImage targetImage, trophyImage, bgImage;

    public GamePanel(String playerName, ScoreManager scoreManager, RunnableWithDetails onEndDetails, int gameDuration, String gunSoundPath){
        this.playerName=playerName; this.scoreManager=scoreManager; this.onEndDetails=onEndDetails; this.timeLeft=gameDuration;
        this.targetImage = ImageLoader.loadImage("images/tr.png");
        this.trophyImage = ImageLoader.loadImage("images/kupa.png");
        this.bgImage = ImageLoader.loadImage("images/arka.jpg");
        this.hitSoundPlayer = new SoundPlayer(gunSoundPath);
        setOpaque(false);

        addMouseListener(new MouseAdapter(){
            public void mouseClicked(MouseEvent e){
                if(clickedOnTarget(e.getX(), e.getY())){
                    score++; increaseDifficulty(); moveTarget(); restartTargetTimer();
                    triggerHitEffect(e.getX(), e.getY()); hitSoundPlayer.play(); repaint();
                }
            }
        });

        gameTimer = new Timer(1000, e->{ timeLeft--; if(timeLeft<=0){ gameTimer.stop(); targetTimer.stop(); endGame(); } repaint(); });
        targetTimer = new Timer(targetTimeout, e->{ moveTarget(); repaint(); });

        addComponentListener(new ComponentAdapter(){
            public void componentShown(ComponentEvent e){ startGame(); }
            public void componentResized(ComponentEvent e){ if(targetX==0 && targetY==0) moveTarget(); }
        });
    }

    private void startGame(){ moveTarget(); gameTimer.start(); targetTimer.start(); }
    private void restartTargetTimer(){ targetTimer.restart(); }

    private boolean clickedOnTarget(int mouseX, int mouseY){
        if(targetImage==null) return false;
        double scaleX = (double)targetSize/targetImage.getWidth();
        double scaleY = (double)targetSize/targetImage.getHeight();
        double targetLeft = targetX;
        double targetTop = targetY;
        double targetRight = targetX + targetImage.getWidth()*scaleX;
        double targetBottom = targetY + targetImage.getHeight()*scaleY;
        return mouseX>=targetLeft && mouseX<=targetRight && mouseY>=targetTop && mouseY<=targetBottom;
    }

    private void moveTarget(){ int w=getWidth(), h=getHeight(); if(w<=targetSize||h<=targetSize) return; targetX=random.nextInt(w-targetSize); targetY=random.nextInt(h-targetSize); }
    private void increaseDifficulty(){ if(score%3==0 && targetSize>MIN_SIZE) targetSize-=5; }

    private void endGame(){
        int previousBest = scoreManager.getPlayerBest(playerName);
        scoreManager.updateScore(playerName, score);
        scoreManager.saveScores();
        String grade = getGrade(score);
        hitSoundPlayer.close();
        onEndDetails.run(playerName, score, previousBest, grade, scoreManager);
    }

    private String getGrade(int score){
        if(score>=40) return "Efsane 🔥";
        else if(score>=30) return "Usta 🧠";
        else if(score>=20) return "Oyuncu 🕹️";
        else if(score>=10) return "Acemi 🎯";
        else return "Çaylak 🐣";
    }

    private void triggerHitEffect(int x,int y){
        hitEffect=true; effectX=x; effectY=y; effectFrame=0;
        Timer effectTimer = new Timer(50,null);
        effectTimer.addActionListener(e->{ effectFrame++; if(effectFrame>MAX_EFFECT_FRAMES){ hitEffect=false; effectTimer.stop(); } repaint(); });
        effectTimer.start();
    }

    @Override
    protected void paintComponent(Graphics g){
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D)g;
        if(bgImage!=null) g2d.drawImage(bgImage,0,0,getWidth(),getHeight(),this);
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setColor(Color.WHITE);
        g2d.setFont(new Font("Arial",Font.BOLD,24));
        g2d.drawString("Oyuncu: "+playerName+" | Skor: "+score,20,30);
        g2d.drawString("Süre: "+timeLeft+" sn",getWidth()-200,30);
        if(targetImage!=null) g2d.drawImage(targetImage,targetX,targetY,targetSize,targetSize,this);
        if(hitEffect && trophyImage!=null){ int size=30+effectFrame*10; g2d.drawImage(trophyImage,effectX-size/2,effectY-size/2,size,size,this); }
    }

    interface RunnableWithDetails{ void run(String playerName,int score,int previousBest,String grade, ScoreManager sm);}
}


class EndPanel extends JPanel {
    private JLabel makeLabel(String text){ JLabel label = new JLabel(text,SwingConstants.CENTER); label.setFont(GameUI.getScaledEmojiFont(30)); label.setForeground(Color.YELLOW); return label; }

    public EndPanel(String playerName,int score,int previousBest,String grade,ScoreManager scoreManager,Runnable onExit){
        setLayout(new BorderLayout());
        BufferedImage bg = ImageLoader.loadImage("images/arka.jpg");
        JPanel bgPanel = new JPanel(){ protected void paintComponent(Graphics g){ super.paintComponent(g); if(bg!=null) g.drawImage(bg,0,0,getWidth(),getHeight(),this); } };
        bgPanel.setLayout(new BorderLayout(50,50)); add(bgPanel);

        JLabel title = new JLabel("🏆 Oyun Bitti 🏆",SwingConstants.CENTER);
        title.setFont(GameUI.getScaledEmojiFont(70)); title.setForeground(new Color(255,215,0)); title.setBorder(BorderFactory.createEmptyBorder(20,0,20,0));
        bgPanel.add(title,BorderLayout.NORTH);

        JPanel center = new JPanel(new GridLayout(4,1,0,15)); center.setOpaque(false);
        center.add(makeLabel("Oyuncu: "+playerName));
        center.add(makeLabel("Skor: "+score));
        center.add(makeLabel("Önceki en iyi: "+previousBest));
        center.add(makeLabel("Derece: "+grade));
        bgPanel.add(center,BorderLayout.CENTER);

        JButton exitButton = new JButton("Çıkış"); exitButton.setFont(new Font("Arial",Font.BOLD,30));
        exitButton.addActionListener(e->onExit.run());
        JPanel bottom = new JPanel(); bottom.setOpaque(false); bottom.add(exitButton);
        bgPanel.add(bottom,BorderLayout.SOUTH);
    }
}


class ScoreManager {
    private Map<String,Integer> scores = new HashMap<>();
    private int gameDuration;
    private final String SCORE_FILE = "scores.txt";

    public ScoreManager(int gameDuration){ this.gameDuration=gameDuration; loadScores(); }
    public int getPlayerBest(String player){ return scores.getOrDefault(player,0); }
    public void updateScore(String player,int score){ scores.put(player, Math.max(score,getPlayerBest(player))); }
    public void saveScores(){
        try(PrintWriter pw = new PrintWriter(new FileWriter(SCORE_FILE))){
            for(Map.Entry<String,Integer> e: scores.entrySet()) pw.println(e.getKey()+":"+e.getValue());
        }catch(IOException e){ System.err.println("Skor kaydedilemedi."); }
    }
    private void loadScores(){
        File f = new File(SCORE_FILE);
        if(!f.exists()) return;
        try(BufferedReader br = new BufferedReader(new FileReader(f))){
            String line; while((line=br.readLine())!=null){ String[] parts=line.split(":"); if(parts.length==2) scores.put(parts[0],Integer.parseInt(parts[1])); }
        }catch(IOException e){ System.err.println("Skor yüklenemedi."); }
    }
}
