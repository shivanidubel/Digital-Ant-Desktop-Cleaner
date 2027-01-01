import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Image;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

public class DigitalAnts extends JPanel {
    private static final int WIDTH = 1000, HEIGHT = 600;
    private static final int ANT_SIZE = 160;
    private static final int FILE_IMAGE_SIZE = 100;
    private static final int FILE_GAP = 60;
    private static final int ANT_SPEED = 3;

    private List<FileDisplay> fileDisplays = new ArrayList<>();
    private Ant ant;
    private String message = "Scanning for empty files and folders...";
    private Image antImage, fileImage, folderImage;
    private Timer timer;
    private JProgressBar progressBar;
    private int totalFiles, deletedFiles = 0;
    private JButton cancelButton;

    public DigitalAnts() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createLineBorder(Color.BLUE, 5));

        progressBar = new JProgressBar();
        progressBar.setStringPainted(true);

        cancelButton = new JButton("Cancel");
        cancelButton.setFocusable(false);
        cancelButton.addActionListener(e -> {
            timer.stop();
            JOptionPane.showMessageDialog(this, "Cleanup cancelled.", "Cancelled", JOptionPane.WARNING_MESSAGE);
            System.exit(0);
        });

        JPanel progressPanel = new JPanel(new BorderLayout(10, 10));
        progressPanel.setBorder(BorderFactory.createEmptyBorder(0, 10, 20, 10));
        progressPanel.add(progressBar, BorderLayout.CENTER);
        progressPanel.add(cancelButton, BorderLayout.EAST);

        add(progressPanel, BorderLayout.SOUTH);

        loadImages();
        scanForEmptyFilesAndFolders();
        ant = new Ant();

        timer = new Timer(50, e -> {
            moveAnt();
            checkCollisions();
            repaint();
        });
        timer.start();
    }

    private void loadImages() {
        try {
            antImage = ImageIO.read(new File("ant.png"));
            fileImage = ImageIO.read(new File("file.png"));
            folderImage = ImageIO.read(new File("folder.png"));
        } catch (IOException e) {
            System.err.println("Error loading images: " + e.getMessage());
        }
    }

    private void scanForEmptyFilesAndFolders() {
        File root = new File("C:\\Users\\victus\\Desktop");
        int[] x = {100};
        int y = HEIGHT / 2 - FILE_IMAGE_SIZE / 2;
        scanRecursively(root, x, y);

        totalFiles = fileDisplays.size();
        progressBar.setMaximum(totalFiles);
        progressBar.setValue(0);
        message = totalFiles == 0 ? "No empty files or folders found!" : "Ant is cleaning files and folders...";
    }

    private void scanRecursively(File dir, int[] x, int y) {
        if (!dir.exists()) return;

        File[] contents = dir.listFiles();
        if (contents == null) return;

        for (File file : contents) {
            if (file.isFile() && file.length() == 0) {
                fileDisplays.add(new FileDisplay(file, x[0], y));
                x[0] += FILE_IMAGE_SIZE + FILE_GAP;
            } else if (file.isDirectory()) {
                scanRecursively(file, x, y);
                String[] inner = file.list();
                if (inner == null || inner.length == 0) {
                    fileDisplays.add(new FileDisplay(file, x[0], y));
                    x[0] += FILE_IMAGE_SIZE + FILE_GAP;
                }
            }
        }
    }

    private void moveAnt() {
        ant.move();
    }

    private void checkCollisions() {
        Iterator<FileDisplay> iterator = fileDisplays.iterator();
        while (iterator.hasNext()) {
            FileDisplay fileDisplay = iterator.next();
            if (ant.touches(fileDisplay)) {
                fileDisplay.deleteFileOrFolder();
                iterator.remove();
                deletedFiles++;
                progressBar.setValue(deletedFiles);
                message = "Processing...";
                break;
            }
        }

        if (fileDisplays.isEmpty()) {
            message = "No empty files or folders left!";
            timer.stop();
            SwingUtilities.invokeLater(() -> {
                JOptionPane.showMessageDialog(this, "Cleanup complete!", "Success", JOptionPane.INFORMATION_MESSAGE);
                System.exit(0);
            });
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        for (FileDisplay fileDisplay : fileDisplays) {
            fileDisplay.paint(g, this, fileImage, folderImage);
        }

        if (antImage != null) {
            g.drawImage(antImage, ant.x, ant.y, ANT_SIZE, ANT_SIZE, this);
        }

        g.setColor(Color.RED);
        g.setFont(new Font("Arial", Font.BOLD, 20));
        g.drawString(message, 250, 50);
    }

    private static class FileDisplay {
        private File file;
        private int x, y;

        public FileDisplay(File file, int x, int y) {
            this.file = file;
            this.x = x;
            this.y = y;
        }

        public int getX() { return x; }
        public int getY() { return y; }
        public String getFileName() { return file.getName(); }

        public void deleteFileOrFolder() {
            if (file.exists()) {
                if (file.isDirectory()) {
                    if (file.delete()) {
                        System.out.println("Deleted empty folder: " + file.getName());
                    }
                } else {
                    if (file.delete()) {
                        System.out.println("Deleted empty file: " + file.getName());
                    }
                }
            }
        }

        public void paint(Graphics g, JPanel panel, Image fileImg, Image folderImg) {
            Image img = file.isDirectory() ? folderImg : fileImg;
            g.drawImage(img, x, y, FILE_IMAGE_SIZE, FILE_IMAGE_SIZE, panel);
            g.setColor(Color.BLUE);
            g.setFont(new Font("Arial", Font.BOLD, 14));
            g.drawString(getFileName(), x, y + FILE_IMAGE_SIZE + 15);
        }
    }

    private static class Ant {
        int x = 10, y = HEIGHT / 2 - ANT_SIZE / 2;
        int speed = ANT_SPEED;

        void move() {
            if (x < WIDTH - ANT_SIZE) {
                x += speed;
            } else {
                x = 10;
            }
        }

        boolean touches(FileDisplay file) {
            return Math.abs(x - file.getX()) < FILE_IMAGE_SIZE && Math.abs(y - file.getY()) < FILE_IMAGE_SIZE;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Digital Ants: Cleaning Empty Files & Folders");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.add(new DigitalAnts());
            frame.pack();
            frame.setResizable(false);
            frame.getRootPane().setBorder(BorderFactory.createLineBorder(Color.BLUE, 5));
            frame.setVisible(true);
        });
    }
}