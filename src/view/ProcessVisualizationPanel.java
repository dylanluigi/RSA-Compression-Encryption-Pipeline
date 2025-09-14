package view;

import model.data.ProcessingMetrics;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Panell de visualització que mostra el progrés dels passos de processament.
 * Proporciona una representació visual dels diferents passos del procés
 * de xifrat: càrrega de fitxer, compressió, generació de claus, xifrat,
 * codificació Base64 i desament del fitxer.
 * 
 * @author Dylan Luigi Canning Garcia
 */
public class ProcessVisualizationPanel extends JPanel {
    private List<ProcessStep> steps;
    private int currentStep;
    private ProcessingMetrics metrics;
    
    /**
     * Constructor que inicialitza el panell de visualització.
     * Configura la mida, la vora i inicialitza els passos del procés.
     */
    public ProcessVisualizationPanel() {
        this.steps = new ArrayList<>();
        this.currentStep = -1;
        setPreferredSize(new Dimension(600, 200));
        setBorder(new TitledBorder("Process Visualization"));
        initializeSteps();
    }
    
    /**
     * Inicialitza la llista de passos del procés amb les seves
     * descripcions i colors associats.
     */
    private void initializeSteps() {
        steps.add(new ProcessStep("File Loading", "Loading input file", Color.BLUE));
        steps.add(new ProcessStep("Compression", "Compressing data", Color.GREEN));
        steps.add(new ProcessStep("Key Generation", "Generating RSA keys", Color.ORANGE));
        steps.add(new ProcessStep("Encryption", "Encrypting data", Color.RED));
        steps.add(new ProcessStep("Encoding", "Base64 encoding", Color.MAGENTA));
        steps.add(new ProcessStep("Saving", "Saving encrypted file", Color.CYAN));
    }
    
    /**
     * Estableix les mètriques de processament per mostrar.
     * Actualitza la visualització amb la informació de rendiment.
     * 
     * @param metrics Les mètriques de processament a mostrar
     */
    public void setProcessingMetrics(ProcessingMetrics metrics) {
        this.metrics = metrics;
        repaint();
    }
    
    /**
     * Estableix el pas actual del procés i actualitza la visualització.
     * 
     * @param step El número del pas actual (0-5)
     */
    public void setCurrentStep(int step) {
        this.currentStep = step;
        repaint();
    }
    
    /**
     * Reinicia la visualització a l'estat inicial.
     * Neteja el pas actual i les mètriques, i repinta el component.
     */
    public void resetVisualization() {
        this.currentStep = -1;
        this.metrics = null;
        repaint();
    }
    
    /**
     * Pinta el component amb els passos del procés i les mètriques.
     * 
     * @param g El context gràfic per pintar
     */
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g.create();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        
        drawProcessSteps(g2d);
        if (metrics != null) {
            drawMetrics(g2d);
        }
        
        g2d.dispose();
    }
    
    /**
     * Dibuixa els passos del procés amb els seus estats visuals.
     * Cada pas es mostra com un rectangle amb color segons el seu estat:
     * - Verd fosc: pas completat
     * - Groc: pas actual
     * - Gris clar: pas pendent
     * 
     * @param g2d El context gràfic 2D
     */
    private void drawProcessSteps(Graphics2D g2d) {
        int stepWidth = 80;
        int stepHeight = 30;
        int stepSpacing = 20;
        int startX = 50;
        int startY = 50;
        
        for (int i = 0; i < steps.size(); i++) {
            ProcessStep step = steps.get(i);
            int x = startX + i * (stepWidth + stepSpacing);
            
            Color stepColor = step.color;
            if (i < currentStep) {
                stepColor = Color.GREEN.darker();
            } else if (i == currentStep) {
                stepColor = Color.YELLOW;
            } else {
                stepColor = Color.LIGHT_GRAY;
            }
            
            g2d.setColor(stepColor);
            g2d.fillRoundRect(x, startY, stepWidth, stepHeight, 10, 10);
            
            g2d.setColor(Color.BLACK);
            g2d.drawRoundRect(x, startY, stepWidth, stepHeight, 10, 10);
            
            FontMetrics fm = g2d.getFontMetrics();
            Rectangle2D bounds = fm.getStringBounds(step.name, g2d);
            int textX = x + (stepWidth - (int) bounds.getWidth()) / 2;
            int textY = startY + (stepHeight + fm.getAscent()) / 2;
            
            g2d.drawString(step.name, textX, textY);
            
            if (i < steps.size() - 1) {
                int arrowStartX = x + stepWidth;
                int arrowEndX = startX + (i + 1) * (stepWidth + stepSpacing);
                int arrowY = startY + stepHeight / 2;
                
                g2d.setColor(Color.DARK_GRAY);
                g2d.drawLine(arrowStartX, arrowY, arrowEndX, arrowY);
                
                int[] xPoints = {arrowEndX - 5, arrowEndX, arrowEndX - 5};
                int[] yPoints = {arrowY - 3, arrowY, arrowY + 3};
                g2d.fillPolygon(xPoints, yPoints, 3);
            }
            
            if (i <= currentStep) {
                FontMetrics smallFm = g2d.getFontMetrics(g2d.getFont().deriveFont(10f));
                g2d.setFont(g2d.getFont().deriveFont(10f));
                g2d.setColor(Color.DARK_GRAY);
                String description = step.description;
                Rectangle2D descBounds = smallFm.getStringBounds(description, g2d);
                int descX = x + (stepWidth - (int) descBounds.getWidth()) / 2;
                int descY = startY + stepHeight + 15;
                g2d.drawString(description, descX, descY);
                g2d.setFont(g2d.getFont().deriveFont(12f));
            }
        }
    }
    
    /**
     * Dibuixa les mètriques de rendiment sota els passos del procés.
     * Mostra temps de compressió, xifrat, temps total, fils utilitzats
     * i mode de processament.
     * 
     * @param g2d El context gràfic 2D
     */
    private void drawMetrics(Graphics2D g2d) {
        int metricsY = 120;
        g2d.setColor(Color.BLACK);
        g2d.setFont(g2d.getFont().deriveFont(Font.BOLD, 12f));
        
        String metricsTitle = "Performance Metrics:";
        g2d.drawString(metricsTitle, 50, metricsY);
        
        g2d.setFont(g2d.getFont().deriveFont(Font.PLAIN, 11f));
        int lineHeight = 15;
        int currentY = metricsY + 20;
        
        String[] metricLines = {
            String.format("Compression Time: %d ms", metrics.getCompressionTime()),
            String.format("Encryption Time: %d ms", metrics.getEncryptionTime()),
            String.format("Total Time: %d ms", metrics.getTotalProcessingTime()),
            String.format("Threads Used: %d", metrics.getThreadsUsed()),
            String.format("Processing Mode: %s", metrics.getProcessingMode())
        };
        
        for (String line : metricLines) {
            g2d.drawString(line, 70, currentY);
            currentY += lineHeight;
        }
    }
    
    /**
     * Classe interna que representa un pas del procés.
     * Conté el nom, descripció i color associat a cada pas.
     */
    private static class ProcessStep {
        final String name;
        final String description;
        final Color color;
        
        /**
         * Constructor per crear un pas del procés.
         * 
         * @param name El nom del pas
         * @param description La descripció del pas
         * @param color El color associat al pas
         */
        ProcessStep(String name, String description, Color color) {
            this.name = name;
            this.description = description;
            this.color = color;
        }
    }
}