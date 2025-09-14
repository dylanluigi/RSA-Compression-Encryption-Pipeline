package view;

import model.data.ProcessingMetrics;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Panell de monitorització del sistema que mostra mètriques en temps real
 * i un registre d'operacions. Inclou informació d'ús de memòria, CPU,
 * temps actual, rendiment d'operacions i un registre detallat amb
 * codificació de colors per tipus de missatge.
 * 
 * @author Sistema de Xifrat
 */
public class StatusMonitorPanel extends JPanel {
    private JLabel memoryLabel;
    private JLabel cpuLabel;
    private JLabel timeLabel;
    private JLabel throughputLabel;
    private JProgressBar memoryBar;
    private JTextArea logArea;
    private Timer updateTimer;
    private SimpleDateFormat timeFormat;
    private long operationStartTime;
    private ProcessingMetrics currentMetrics;
    
    /**
     * Constructor que inicialitza el panell de monitorització.
     * Configura el layout, crea els components i inicia el monitoratge automàtic.
     */
    public StatusMonitorPanel() {
        setLayout(new BorderLayout());
        setBorder(new TitledBorder("System Status Monitor"));
        timeFormat = new SimpleDateFormat("HH:mm:ss");
        initializeComponents();
        startMonitoring();
    }
    
    /**
     * Inicialitza tots els components del panell.
     * Crea el panell de mètriques del sistema i el panell del registre,
     * organitzats en un JSplitPane.
     */
    private void initializeComponents() {
        JPanel metricsPanel = createMetricsPanel();
        JPanel logPanel = createLogPanel();
        
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, metricsPanel, logPanel);
        splitPane.setDividerLocation(300);
        splitPane.setResizeWeight(0.5);
        
        add(splitPane, BorderLayout.CENTER);
    }
    
    /**
     * Crea el panell de mètriques del sistema.
     * Inclou informació d'ús de memòria amb barra de progrés,
     * nombre de nuclis de CPU, temps actual i rendiment.
     * 
     * @return El panell de mètriques configurat
     */
    private JPanel createMetricsPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(new TitledBorder("System Metrics"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.anchor = GridBagConstraints.WEST;
        
        gbc.gridx = 0; gbc.gridy = 0;
        panel.add(new JLabel("Memory Usage:"), gbc);
        gbc.gridx = 1; gbc.gridy = 0; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 1.0;
        memoryBar = new JProgressBar(0, 100);
        memoryBar.setStringPainted(true);
        panel.add(memoryBar, gbc);
        
        gbc.gridx = 0; gbc.gridy = 1; gbc.fill = GridBagConstraints.NONE; gbc.weightx = 0;
        panel.add(new JLabel("Memory:"), gbc);
        gbc.gridx = 1; gbc.gridy = 1;
        memoryLabel = new JLabel("0 MB / 0 MB");
        panel.add(memoryLabel, gbc);
        
        gbc.gridx = 0; gbc.gridy = 2;
        panel.add(new JLabel("CPU Cores:"), gbc);
        gbc.gridx = 1; gbc.gridy = 2;
        cpuLabel = new JLabel(Runtime.getRuntime().availableProcessors() + " cores");
        panel.add(cpuLabel, gbc);
        
        gbc.gridx = 0; gbc.gridy = 3;
        panel.add(new JLabel("Current Time:"), gbc);
        gbc.gridx = 1; gbc.gridy = 3;
        timeLabel = new JLabel(timeFormat.format(new Date()));
        panel.add(timeLabel, gbc);
        
        gbc.gridx = 0; gbc.gridy = 4;
        panel.add(new JLabel("Throughput:"), gbc);
        gbc.gridx = 1; gbc.gridy = 4;
        throughputLabel = new JLabel("0.0 MB/s");
        panel.add(throughputLabel, gbc);
        
        return panel;
    }
    
    /**
     * Crea el panell del registre d'operacions.
     * Inclou una àrea de text amb codificació de colors per al registre
     * i un botó per netejar el contingut.
     * 
     * @return El panell del registre configurat
     */
    private JPanel createLogPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(new TitledBorder("Operation Log"));
        
        logArea = new JTextArea(10, 30);
        logArea.setEditable(false);
        logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        logArea.setBackground(Color.BLACK);
        logArea.setForeground(Color.GREEN);
        
        JScrollPane scrollPane = new JScrollPane(logArea);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        
        panel.add(scrollPane, BorderLayout.CENTER);
        
        JPanel buttonPanel = new JPanel(new FlowLayout());
        JButton clearButton = new JButton("Clear Log");
        clearButton.addActionListener(e -> clearLog());
        buttonPanel.add(clearButton);
        
        panel.add(buttonPanel, BorderLayout.SOUTH);
        
        return panel;
    }
    
    /**
     * Inicia el monitoratge automàtic del sistema.
     * Crea un Timer que actualitza les mètriques cada segon.
     */
    private void startMonitoring() {
        updateTimer = new Timer(1000, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                updateSystemMetrics();
            }
        });
        updateTimer.start();
    }
    
    /**
     * Actualitza les mètriques del sistema mostrades al panell.
     * Calcula l'ús de memòria, actualitza el temps actual
     * i calcula el rendiment si hi ha operacions en curs.
     */
    private void updateSystemMetrics() {
        Runtime runtime = Runtime.getRuntime();
        long totalMemory = runtime.totalMemory();
        long freeMemory = runtime.freeMemory();
        long usedMemory = totalMemory - freeMemory;
        long maxMemory = runtime.maxMemory();
        
        int memoryPercentage = (int) ((usedMemory * 100) / maxMemory);
        memoryBar.setValue(memoryPercentage);
        memoryBar.setString(memoryPercentage + "%");
        
        memoryLabel.setText(String.format("%.1f MB / %.1f MB", 
            usedMemory / 1024.0 / 1024.0, 
            maxMemory / 1024.0 / 1024.0));
        
        timeLabel.setText(timeFormat.format(new Date()));
        
        if (currentMetrics != null && operationStartTime > 0) {
            long currentTime = System.currentTimeMillis();
            long elapsedTime = currentTime - operationStartTime;
            if (elapsedTime > 0) {
                double throughput = currentMetrics.getThroughputMBps(1024 * 1024);
                throughputLabel.setText(String.format("%.2f MB/s", throughput));
            }
        }
    }
    
    /**
     * Marca l'inici d'una operació per al càlcul de mètriques.
     * 
     * @param operationName El nom de l'operació que s'inicia
     */
    public void startOperation(String operationName) {
        operationStartTime = System.currentTimeMillis();
        addLogEntry("INFO", "Started " + operationName);
    }
    
    /**
     * Marca la finalització d'una operació i registra les mètriques.
     * 
     * @param operationName El nom de l'operació que finalitza
     * @param metrics Les mètriques de processament de l'operació
     */
    public void endOperation(String operationName, ProcessingMetrics metrics) {
        this.currentMetrics = metrics;
        long duration = System.currentTimeMillis() - operationStartTime;
        addLogEntry("INFO", String.format("Completed %s in %d ms", operationName, duration));
        
        if (metrics != null) {
            addLogEntry("METRICS", String.format("Compression: %d ms, Encryption: %d ms, Total: %d ms", 
                metrics.getCompressionTime(), 
                metrics.getEncryptionTime(), 
                metrics.getTotalProcessingTime()));
            addLogEntry("METRICS", String.format("Mode: %s, Threads: %d", 
                metrics.getProcessingMode(), 
                metrics.getThreadsUsed()));
        }
    }
    
    /**
     * Afegeix una entrada al registre amb marca de temps.
     * 
     * @param level El nivell del missatge (INFO, ERROR, WARN, etc.)
     * @param message El contingut del missatge
     */
    public void addLogEntry(String level, String message) {
        SwingUtilities.invokeLater(() -> {
            String timestamp = timeFormat.format(new Date());
            String logEntry = String.format("[%s] %s: %s%n", timestamp, level, message);
            logArea.append(logEntry);
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }
    
    /**
     * Afegeix un missatge d'error al registre.
     * 
     * @param errorMessage El missatge d'error
     */
    public void addError(String errorMessage) {
        addLogEntry("ERROR", errorMessage);
    }
    
    /**
     * Afegeix un missatge d'avís al registre.
     * 
     * @param warningMessage El missatge d'avís
     */
    public void addWarning(String warningMessage) {
        addLogEntry("WARN", warningMessage);
    }
    
    /**
     * Neteja el contingut del registre.
     * Esborra tot el text i afegeix un missatge informatiu.
     */
    public void clearLog() {
        logArea.setText("");
        addLogEntry("INFO", "Log cleared");
    }
    
    /**
     * Atura el monitoratge automàtic del sistema.
     * Para el Timer que actualitza les mètriques.
     */
    public void stopMonitoring() {
        if (updateTimer != null) {
            updateTimer.stop();
        }
    }
    
    /**
     * Força la recollida d'escombraries del sistema.
     * Crida System.gc() i registra l'operació al registre.
     */
    public void forceGarbageCollection() {
        addLogEntry("INFO", "Forcing garbage collection...");
        System.gc();
        addLogEntry("INFO", "Garbage collection completed");
    }
}