package app;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.net.URL;

/**
 * CompanyBannerApp — демо-приложение с анимацией логотипа:
 * - загружает logo.png из classpath (/app/logo.png),
 * - двигает логотип и отскакивает от краёв,
 * - показывает фон и поясняющие подписи,
 * - пробел — пауза/продолжение.
 */
public class CompanyBannerApp {

    public static void main(String[] args) {
        // Гладкое отображение на HiDPI и шрифт рендерим аккуратно
        System.setProperty("sun.java2d.uiScale", "1.0");

        SwingUtilities.invokeLater(CompanyBannerApp::createAndShow);
    }

    private static void createAndShow() {
        JFrame frame = new JFrame("Рекламный баннер компании — демо");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        AnimationPanel panel = new AnimationPanel();
        frame.setContentPane(panel);

        frame.setSize(900, 600);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);

        panel.start();
    }

    static class AnimationPanel extends JPanel {
        private BufferedImage logo;
        private double x, y;
        private double vx = 220; // пикселей/сек по X
        private double vy = 160; // пикселей/сек по Y
        private long lastNanos;
        private Timer timer;
        private double scale = 0.5; // масштаб лого

        AnimationPanel() {
            setBackground(new Color(20, 24, 35));
            loadLogo();

            x = 50;
            y = 50;

            int delayMs = 16; // ~60 FPS
            timer = new Timer(delayMs, e -> onTick(delayMs / 1000.0));

            addComponentListener(new ComponentAdapter() {
                @Override
                public void componentResized(ComponentEvent e) {
                    keepInside();
                }
            });

            setFocusable(true);
            addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent e) {
                    if (e.getKeyCode() == KeyEvent.VK_SPACE) {
                        if (timer.isRunning()) timer.stop(); else timer.start();
                    }
                }
            });
        }

        void start() {
            lastNanos = System.nanoTime();
            timer.start();
            // Перевести фокус на панель, чтобы работала клавиша пробела
            SwingUtilities.invokeLater(this::requestFocusInWindow);
        }

        private void loadLogo() {
            try {
                // Положите logo.png в src/app/ (в один пакет с этим классом)
                URL url = getClass().getResource("/app/logo.png");
                if (url != null) {
                    logo = ImageIO.read(url);
                } else {
                    // Если логотип не нашли — создаём заглушку, чтобы демо запустилось
                    logo = new BufferedImage(360, 140, BufferedImage.TYPE_INT_ARGB);
                    Graphics2D g2 = logo.createGraphics();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new Color(0x2D9CDB));
                    g2.fillRoundRect(0, 0, logo.getWidth(), logo.getHeight(), 30, 30);
                    g2.setColor(Color.WHITE);
                    g2.setFont(new Font("SansSerif", Font.BOLD, 28));
                    g2.drawString("Ваш Логотип", 80, 80);
                    g2.dispose();
                }
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }

        private void onTick(double dtApprox) {
            long now = System.nanoTime();
            double dt = (now - lastNanos) / 1_000_000_000.0;
            if (dt <= 0 || dt > 0.1) dt = dtApprox; // защитный кламп
            lastNanos = now;

            x += vx * dt;
            y += vy * dt;

            int w = getWidth();
            int h = getHeight();

            int imgW = (int) (logo.getWidth() * scale);
            int imgH = (int) (logo.getHeight() * scale);

            // Отскок от границ
            if (x <= 0) { x = 0; vx = Math.abs(vx); }
            if (y <= 0) { y = 0; vy = Math.abs(vy); }
            if (x + imgW >= w) { x = w - imgW; vx = -Math.abs(vx); }
            if (y + imgH >= h) { y = h - imgH; vy = -Math.abs(vy); }

            repaint();
        }

        private void keepInside() {
            int w = getWidth(), h = getHeight();
            int imgW = (int) (logo.getWidth() * scale);
            int imgH = (int) (logo.getHeight() * scale);
            x = Math.max(0, Math.min(x, w - imgW));
            y = Math.max(0, Math.min(y, h - imgH));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Фон — вертикальный градиент
            Paint saved = g2.getPaint();
            g2.setPaint(new GradientPaint(0, 0, new Color(35, 40, 70), 0, getHeight(), new Color(10, 12, 25)));
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setPaint(saved);

            // Заголовок/подписи под тематику
            g2.setColor(Color.WHITE);
            g2.setFont(getFont().deriveFont(Font.BOLD, 22f));
            g2.drawString("Выбранная предметная область: Рекламный баннер компании", 20, 35);
            g2.setFont(getFont().deriveFont(Font.PLAIN, 14f));
            g2.drawString("Логотип двигается и отскакивает от границ окна. Нажмите ПРОБЕЛ для паузы.", 20, 58);

            // Рисуем логотип
            int imgW = (int) (logo.getWidth() * scale);
            int imgH = (int) (logo.getHeight() * scale);
            g2.drawImage(logo, (int) x, (int) y, imgW, imgH, null);

            // Немного визуальных хвостов для эффекта движения
//            g2.setColor(new Color(255, 255, 255, 40));
//            for (int i = 1; i <= 6; i++) {
//                int dx = (int) (x - i * 12 * Math.signum(vx));
//                int dy = (int) (y - i * 12 * Math.signum(vy));
//                g2.fillOval(dx + imgW / 2 - 6, dy + imgH / 2 - 6, 12, 12);
//            }
//
//            g2.dispose();
        }
    }
}
