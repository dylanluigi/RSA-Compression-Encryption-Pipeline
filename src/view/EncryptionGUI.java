package view;

import controller.EncryptionController;
import model.data.EncryptedData;
import model.data.FileData;
import model.persistence.KeyManager;
import model.rsa.RSAKeyPair;
import model.utils.Base64Utils;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;

/**
 * Interfície d'usuari principal per al sistema de xifrat RSA.
 * Proporciona una interfície gràfica completa amb pestanyes per:
 * - Gestió de claus RSA (generació, càrrega, desament)
 * - Xifrat de fitxers amb compressió opcional
 * - Desxifrat de fitxers xifrats
 * - Visualització de resultats i mètriques
 * - Monitorització del sistema en temps real
 * 
 * @author Dylan Luigi Canning Garcia
 */
public class EncryptionGUI extends JFrame {
    private final EncryptionController controller;
    
    private JTabbedPane tabbedPane;
    
    private JTextField filePathField;
    private JButton browseButton;
    private JComboBox<String> compressionComboBox;
    private JCheckBox parallelCheckBox;
    private JSlider keySizeSlider;
    private JLabel keySizeLabel;
    
    private JButton generateKeysButton;
    private JButton encryptButton;
    private JButton decryptButton;
    private JButton stopButton;
    
    private JProgressBar progressBar;
    private JLabel statusLabel;
    
    private JTextArea keyInfoArea;
    private JTextArea resultsArea;
    private JTextArea metricsArea;
    
    private ProcessVisualizationPanel visualizationPanel;
    private StatusMonitorPanel statusMonitorPanel;
    
    private JTextField loadFilePathField;
    private JButton browseEncryptedButton;
    private JButton loadEncryptedButton;
    
    private JTextField saveKeyAliasField;
    private JPasswordField saveKeyPasswordField;
    private JButton saveKeyButton;
    
    private JTextField loadKeyAliasField;
    private JPasswordField loadKeyPasswordField;
    private JButton loadKeyButton;
    

    private JComboBox<String> encryptKeySelector;
    private JComboBox<String> decryptKeySelector;
    private JButton refreshKeysButton;
    private JTable savedKeysTable;
    private JButton deleteKeyButton;
    
    private EncryptedData currentEncryptedData;
    
    /**
     * Constructor que inicialitza la interfície gràfica.
     * 
     * @param controller El controlador de xifrat associat
     */
    public EncryptionGUI(EncryptionController controller) {
        this.controller = controller;
        initializeGUI();
    }
    
    /**
     * Inicialitza tots els components de la interfície gràfica.
     * Configura la finestra principal, crea les pestanyes i estableix
     * l'estat inicial dels components.
     */
    private void initializeGUI() {
        setTitle("Sistema de Xifratge i Compressió de Fitxers RSA");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        
        createTabbedPane();
        createStatusBar();
        
        add(tabbedPane, BorderLayout.CENTER);
        add(createStatusBar(), BorderLayout.SOUTH);
        
        setSize(800, 700);
        setLocationRelativeTo(null);
        

        refreshKeySelectors();
        updateUIState();
        refreshSavedKeysTable();
    }
    
    /**
     * Crea el panell de pestanyes principal amb totes les funcionalitats.
     * Inclou pestanyes per gestió de claus, xifrat, desxifrat, resultats,
     * visualització i monitorització del sistema.
     */
    private void createTabbedPane() {
        tabbedPane = new JTabbedPane();
        

        tabbedPane.addTab("Gestió de Claus", createKeyManagementPanel());
        tabbedPane.addTab("Xifrar", createEncryptionPanel());
        tabbedPane.addTab("Desxifrar", createDecryptionPanel());
        tabbedPane.addTab("Resultats", createResultsPanel());
        tabbedPane.addTab("Visualització", createVisualizationPanel());
        tabbedPane.addTab("Monitor", createMonitorPanel());
    }
    
    /**
     * Crea el panell per al xifrat de fitxers.
     * Inclou controls per seleccionar claus, fitxers d'entrada,
     * algoritmes de compressió i opcions de processament paral·lel.
     * 
     * @return El panell de xifrat configurat
     */
    private JPanel createEncryptionPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        
        JPanel topPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.anchor = GridBagConstraints.WEST;
        

        gbc.gridx = 0; gbc.gridy = 0;
        topPanel.add(new JLabel("Seleccionar Clau:"), gbc);
        
        gbc.gridx = 1; gbc.gridy = 0; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 1.0;
        encryptKeySelector = new JComboBox<>();
        encryptKeySelector.setPrototypeDisplayValue("nom-clau-exemple (2048 bits)");
        topPanel.add(encryptKeySelector, gbc);
        
        gbc.gridx = 2; gbc.gridy = 0; gbc.fill = GridBagConstraints.NONE; gbc.weightx = 0;
        refreshKeysButton = new JButton("Actualitzar");
        refreshKeysButton.addActionListener(e -> refreshKeySelectors());
        topPanel.add(refreshKeysButton, gbc);
        

        gbc.gridx = 0; gbc.gridy = 1;
        topPanel.add(new JLabel("Fitxer d'Entrada:"), gbc);
        
        gbc.gridx = 1; gbc.gridy = 1; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 1.0;
        filePathField = new JTextField();
        topPanel.add(filePathField, gbc);
        
        gbc.gridx = 2; gbc.gridy = 1; gbc.fill = GridBagConstraints.NONE; gbc.weightx = 0;
        browseButton = new JButton("Explorar");
        browseButton.addActionListener(this::browseForFile);
        topPanel.add(browseButton, gbc);
        

        gbc.gridx = 0; gbc.gridy = 2;
        topPanel.add(new JLabel("Compressió:"), gbc);
        
        gbc.gridx = 1; gbc.gridy = 2;
        compressionComboBox = new JComboBox<>(new String[]{"Cap", "Huffman", "LZW"});
        compressionComboBox.setSelectedItem("Huffman");
        topPanel.add(compressionComboBox, gbc);
        
        gbc.gridx = 2; gbc.gridy = 2;
        parallelCheckBox = new JCheckBox("Utilitzar Processament Paral·lel");
        parallelCheckBox.setSelected(true);
        topPanel.add(parallelCheckBox, gbc);
        

        gbc.gridx = 0; gbc.gridy = 3; gbc.gridwidth = 3;
        JPanel buttonPanel = new JPanel(new FlowLayout());
        encryptButton = new JButton("Xifrar Fitxer");
        encryptButton.addActionListener(this::encryptFile);
        stopButton = new JButton("Aturar");
        stopButton.addActionListener(e -> controller.stopCurrentOperation());
        stopButton.setEnabled(false);
        
        buttonPanel.add(encryptButton);
        buttonPanel.add(stopButton);
        topPanel.add(buttonPanel, gbc);
        
        panel.add(topPanel, BorderLayout.NORTH);
        
        keyInfoArea = new JTextArea(8, 50);
        keyInfoArea.setEditable(false);
        keyInfoArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane keyScrollPane = new JScrollPane(keyInfoArea);
        keyScrollPane.setBorder(new TitledBorder("Informació de la Clau"));
        panel.add(keyScrollPane, BorderLayout.CENTER);
        
        return panel;
    }
    
    /**
     * Crea el panell per al desxifrat de fitxers.
     * Inclou controls per seleccionar claus i fitxers xifrats,
     * així com la informació dels fitxers carregats.
     * 
     * @return El panell de desxifrat configurat
     */
    private JPanel createDecryptionPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        
        JPanel topPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.anchor = GridBagConstraints.WEST;
        

        gbc.gridx = 0; gbc.gridy = 0;
        topPanel.add(new JLabel("Seleccionar Clau:"), gbc);
        
        gbc.gridx = 1; gbc.gridy = 0; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 1.0;
        decryptKeySelector = new JComboBox<>();
        decryptKeySelector.setPrototypeDisplayValue("nom-clau-exemple (2048 bits)");
        topPanel.add(decryptKeySelector, gbc);
        
        gbc.gridx = 2; gbc.gridy = 0; gbc.fill = GridBagConstraints.NONE; gbc.weightx = 0;
        JButton refreshDecryptKeysButton = new JButton("Actualitzar");
        refreshDecryptKeysButton.addActionListener(e -> refreshKeySelectors());
        topPanel.add(refreshDecryptKeysButton, gbc);
        

        gbc.gridx = 0; gbc.gridy = 1;
        topPanel.add(new JLabel("Fitxer Xifrat:"), gbc);
        
        gbc.gridx = 1; gbc.gridy = 1; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 1.0;
        loadFilePathField = new JTextField();
        topPanel.add(loadFilePathField, gbc);
        
        gbc.gridx = 2; gbc.gridy = 1; gbc.fill = GridBagConstraints.NONE; gbc.weightx = 0;
        browseEncryptedButton = new JButton("Explorar");
        browseEncryptedButton.addActionListener(this::browseForEncryptedFile);
        topPanel.add(browseEncryptedButton, gbc);
        
        gbc.gridx = 3; gbc.gridy = 1;
        loadEncryptedButton = new JButton("Carregar");
        loadEncryptedButton.addActionListener(this::loadEncryptedFile);
        topPanel.add(loadEncryptedButton, gbc);
        

        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 4;
        JPanel decryptButtonPanel = new JPanel(new FlowLayout());
        decryptButton = new JButton("Desxifrar Fitxer");
        decryptButton.addActionListener(this::decryptFile);
        decryptButton.setEnabled(false);
        
        decryptButtonPanel.add(decryptButton);
        topPanel.add(decryptButtonPanel, gbc);
        
        panel.add(topPanel, BorderLayout.NORTH);
        
        JTextArea encryptedFileInfoArea = new JTextArea(15, 50);
        encryptedFileInfoArea.setEditable(false);
        encryptedFileInfoArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane encryptedScrollPane = new JScrollPane(encryptedFileInfoArea);
        encryptedScrollPane.setBorder(new TitledBorder("Encrypted File Information"));
        panel.add(encryptedScrollPane, BorderLayout.CENTER);
        
        return panel;
    }
    
    /**
     * Crea el panell de gestió de claus RSA.
     * Inclou controls per generar noves claus, desar-les i carregar-les,
     * així com una taula amb totes les claus desades disponibles.
     * 
     * @return El panell de gestió de claus configurat
     */
    private JPanel createKeyManagementPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        

        JPanel generatePanel = new JPanel(new GridBagLayout());
        generatePanel.setBorder(new TitledBorder("Generar Noves Claus"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.anchor = GridBagConstraints.WEST;
        
        gbc.gridx = 0; gbc.gridy = 0;
        generatePanel.add(new JLabel("Mida de la Clau:"), gbc);
        
        gbc.gridx = 1; gbc.gridy = 0;
        keySizeSlider = new JSlider(1024, 4096, 2048);
        keySizeSlider.setMajorTickSpacing(1024);
        keySizeSlider.setPaintTicks(true);
        keySizeSlider.setPaintLabels(true);
        keySizeSlider.addChangeListener(e -> {
            int keySize = keySizeSlider.getValue();
            keySizeLabel.setText(keySize + " bits");
        });
        generatePanel.add(keySizeSlider, gbc);
        
        gbc.gridx = 2; gbc.gridy = 0;
        keySizeLabel = new JLabel("2048 bits");
        generatePanel.add(keySizeLabel, gbc);
        
        gbc.gridx = 3; gbc.gridy = 0;
        generateKeysButton = new JButton("Generar Claus");
        generateKeysButton.addActionListener(e -> controller.generateKeys(keySizeSlider.getValue()));
        generatePanel.add(generateKeysButton, gbc);
        

        gbc.gridx = 0; gbc.gridy = 1;
        generatePanel.add(new JLabel("Desar Com:"), gbc);
        
        gbc.gridx = 1; gbc.gridy = 1;
        saveKeyAliasField = new JTextField(20);
        saveKeyAliasField.setToolTipText("Introduïu un nom per aquest parell de claus");
        generatePanel.add(saveKeyAliasField, gbc);
        
        gbc.gridx = 2; gbc.gridy = 1;
        saveKeyPasswordField = new JPasswordField(20);
        saveKeyPasswordField.setToolTipText("Introduïu una contrasenya per protegir aquest parell de claus");
        generatePanel.add(saveKeyPasswordField, gbc);
        
        gbc.gridx = 3; gbc.gridy = 1;
        saveKeyButton = new JButton("Desar Claus");
        saveKeyButton.addActionListener(this::saveKeyPair);
        saveKeyButton.setEnabled(false);
        generatePanel.add(saveKeyButton, gbc);
        

        JPanel keysPanel = new JPanel(new BorderLayout());
        keysPanel.setBorder(new TitledBorder("Parells de Claus Desades"));
        

        String[] columnNames = {"Àlies", "Mida de Clau", "Data de Creació", "Format"};
        Object[][] data = {};
        savedKeysTable = new JTable(data, columnNames);
        savedKeysTable.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        
        JScrollPane tableScrollPane = new JScrollPane(savedKeysTable);
        tableScrollPane.setPreferredSize(new Dimension(600, 200));
        
        JPanel tableButtonPanel = new JPanel(new FlowLayout());
        JButton loadSelectedKeyButton = new JButton("Carregar Seleccionada");
        loadSelectedKeyButton.addActionListener(this::loadSelectedKey);
        deleteKeyButton = new JButton("Eliminar Seleccionada");
        deleteKeyButton.addActionListener(this::deleteSelectedKey);
        JButton refreshTableButton = new JButton("Actualitzar");
        refreshTableButton.addActionListener(e -> refreshSavedKeysTable());
        
        tableButtonPanel.add(loadSelectedKeyButton);
        tableButtonPanel.add(deleteKeyButton);
        tableButtonPanel.add(refreshTableButton);
        
        keysPanel.add(tableScrollPane, BorderLayout.CENTER);
        keysPanel.add(tableButtonPanel, BorderLayout.SOUTH);
        

        JPanel loadPanel = new JPanel(new GridBagLayout());
        loadPanel.setBorder(new TitledBorder("Càrrega Manual de Claus"));
        gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        
        gbc.gridx = 0; gbc.gridy = 0;
        loadPanel.add(new JLabel("Àlies:"), gbc);
        gbc.gridx = 1; gbc.gridy = 0;
        loadKeyAliasField = new JTextField(20);
        loadPanel.add(loadKeyAliasField, gbc);
        
        gbc.gridx = 2; gbc.gridy = 0;
        loadPanel.add(new JLabel("Contrasenya:"), gbc);
        gbc.gridx = 3; gbc.gridy = 0;
        loadKeyPasswordField = new JPasswordField(20);
        loadPanel.add(loadKeyPasswordField, gbc);
        
        gbc.gridx = 4; gbc.gridy = 0;
        loadKeyButton = new JButton("Carregar");
        loadKeyButton.addActionListener(this::loadKeyPair);
        loadPanel.add(loadKeyButton, gbc);
        

        JPanel topSection = new JPanel(new BorderLayout());
        topSection.add(generatePanel, BorderLayout.NORTH);
        topSection.add(loadPanel, BorderLayout.SOUTH);
        
        panel.add(topSection, BorderLayout.NORTH);
        panel.add(keysPanel, BorderLayout.CENTER);
        
        return panel;
    }
    
    /**
     * Crea el panell per mostrar els resultats de les operacions.
     * Dividit en dues seccions: resultats de l'operació i mètriques de rendiment.
     * 
     * @return El panell de resultats configurat
     */
    private JPanel createResultsPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        
        resultsArea = new JTextArea();
        resultsArea.setEditable(false);
        resultsArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane resultsScrollPane = new JScrollPane(resultsArea);
        resultsScrollPane.setBorder(new TitledBorder("Resultats de l'Operació"));
        
        metricsArea = new JTextArea();
        metricsArea.setEditable(false);
        metricsArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane metricsScrollPane = new JScrollPane(metricsArea);
        metricsScrollPane.setBorder(new TitledBorder("Mètriques de Rendiment"));
        
        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, resultsScrollPane, metricsScrollPane);
        splitPane.setDividerLocation(300);
        
        panel.add(splitPane, BorderLayout.CENTER);
        
        return panel;
    }
    
    /**
     * Crea el panell de visualització del procés.
     * Inclou un component visual per mostrar el progrés dels passos
     * de xifrat i controls per reiniciar la visualització.
     * 
     * @return El panell de visualització configurat
     */
    private JPanel createVisualizationPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        
        visualizationPanel = new ProcessVisualizationPanel();
        panel.add(visualizationPanel, BorderLayout.CENTER);
        
        JPanel controlPanel = new JPanel(new FlowLayout());
        JButton resetButton = new JButton("Reset Visualization");
        resetButton.addActionListener(e -> visualizationPanel.resetVisualization());
        
        JButton gcButton = new JButton("Force GC");
        gcButton.addActionListener(e -> {
            if (statusMonitorPanel != null) {
                statusMonitorPanel.forceGarbageCollection();
            }
        });
        
        controlPanel.add(resetButton);
        controlPanel.add(gcButton);
        panel.add(controlPanel, BorderLayout.SOUTH);
        
        return panel;
    }
    
    /**
     * Crea el panell de monitorització del sistema.
     * Utilitza el component StatusMonitorPanel per mostrar
     * informació del sistema en temps real.
     * 
     * @return El panell de monitorització
     */
    private JPanel createMonitorPanel() {
        statusMonitorPanel = new StatusMonitorPanel();
        return statusMonitorPanel;
    }
    
    /**
     * Crea la barra d'estat inferior de la finestra.
     * Inclou una etiqueta d'estat i una barra de progrés.
     * 
     * @return El panell de la barra d'estat
     */
    private JPanel createStatusBar() {
        JPanel statusPanel = new JPanel(new BorderLayout());
        
        statusLabel = new JLabel("Llest");
        statusLabel.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        
        progressBar = new JProgressBar(0, 100);
        progressBar.setStringPainted(true);
        progressBar.setPreferredSize(new Dimension(200, 20));
        
        statusPanel.add(statusLabel, BorderLayout.CENTER);
        statusPanel.add(progressBar, BorderLayout.EAST);
        statusPanel.setBorder(BorderFactory.createLoweredBevelBorder());
        
        return statusPanel;
    }
    
    /**
     * Obre un diàleg per seleccionar un fitxer per xifrar.
     * 
     * @param e L'event d'acció del botó
     */
    private void browseForFile(ActionEvent e) {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
        
        if (fileChooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File selectedFile = fileChooser.getSelectedFile();
            filePathField.setText(selectedFile.getAbsolutePath());
        }
    }
    
    /**
     * Obre un diàleg per seleccionar un fitxer xifrat per desxifrar.
     * Filtra per fitxers amb extensió .enc.
     * 
     * @param e L'event d'acció del botó
     */
    private void browseForEncryptedFile(ActionEvent e) {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setFileFilter(new FileNameExtensionFilter("Fitxers Xifrats (*.enc)", "enc"));
        
        if (fileChooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File selectedFile = fileChooser.getSelectedFile();
            loadFilePathField.setText(selectedFile.getAbsolutePath());
        }
    }
    
    /**
     * Gestiona el procés de xifrat d'un fitxer.
     * Valida les entrades, carrega la clau seleccionada si cal,
     * i inicia el procés de xifrat amb els paràmetres especificats.
     * 
     * @param e L'event d'acció del botó de xifrat
     */
    private void encryptFile(ActionEvent e) {

        String selectedKey = (String) encryptKeySelector.getSelectedItem();
        if (selectedKey == null || selectedKey.startsWith("No s'han trobat claus") || selectedKey.startsWith("No s'ha seleccionat cap clau")) {
            showError("Si us plau, seleccioneu una clau per al xifratge. Aneu a Gestió de Claus per generar o carregar claus.");
            return;
        }
        

        if (selectedKey.equals("Clau Generada Actual (no desada)")) {

            if (controller.getCurrentKeyPair() == null) {
                showError("No hi ha cap clau generada actualment. Si us plau, genereu una clau primer.");
                return;
            }
        } else {

            String password = JOptionPane.showInputDialog(this, 
                "Contrasenya per a '" + selectedKey + "':", 
                "Contrasenya", 
                JOptionPane.QUESTION_MESSAGE);
            if (password == null || password.isEmpty()) {
                return;
            }
            controller.loadKeyPair(selectedKey, password);
            

            if (controller.getCurrentKeyPair() == null) {
                return;
            }
        }
        
        String filePath = filePathField.getText().trim();
        if (filePath.isEmpty()) {
            showError("Si us plau, seleccioneu un fitxer per xifrar");
            return;
        }
        
        File file = new File(filePath);
        if (!file.exists()) {
            showError("El fitxer seleccionat no existeix");
            return;
        }
        
        String compressionAlgorithm = (String) compressionComboBox.getSelectedItem();
        boolean useParallel = parallelCheckBox.isSelected();
        
        controller.encryptFile(file, compressionAlgorithm, useParallel);
    }
    
    /**
     * Carrega un fitxer xifrat per al desxifrat.
     * Valida el camí del fitxer i actualitza la interfície
     * amb la informació del fitxer carregat.
     * 
     * @param e L'event d'acció del botó de càrrega
     */
    private void loadEncryptedFile(ActionEvent e) {
        String filePath = loadFilePathField.getText().trim();
        if (filePath.isEmpty()) {
            showError("Si us plau, seleccioneu un fitxer xifrat per carregar");
            return;
        }
        
        currentEncryptedData = controller.loadEncryptedFile(filePath);
        if (currentEncryptedData != null) {
            displayEncryptedFileInfo(currentEncryptedData);
            decryptButton.setEnabled(true);
        }
    }
    
    /**
     * Gestiona el procés de desxifrat d'un fitxer.
     * Valida que hi hagi un fitxer carregat i una clau seleccionada,
     * carrega la clau si cal, i inicia el desxifrat.
     * 
     * @param e L'event d'acció del botó de desxifrat
     */
    private void decryptFile(ActionEvent e) {
        if (currentEncryptedData == null) {
            showError("No s'ha carregat cap fitxer xifrat");
            return;
        }
        
        // Check if a key is selected
        String selectedKey = (String) decryptKeySelector.getSelectedItem();
        if (selectedKey == null || selectedKey.startsWith("No s'han trobat claus") || selectedKey.startsWith("No s'ha seleccionat cap clau")) {
            showError("Si us plau, seleccioneu una clau per al desxifratge. Aneu a Gestió de Claus per carregar la clau correcta.");
            return;
        }
        

        if (selectedKey.equals("Clau Generada Actual (no desada)")) {

            if (controller.getCurrentKeyPair() == null) {
                showError("No hi ha cap clau generada actualment. Si us plau, genereu una clau primer.");
                return;
            }
        } else {

            String password = JOptionPane.showInputDialog(this, 
                "Contrasenya per a '" + selectedKey + "':", 
                "Contrasenya", 
                JOptionPane.QUESTION_MESSAGE);
            if (password == null || password.isEmpty()) {
                return;
            }
            controller.loadKeyPair(selectedKey, password);
            

            if (controller.getCurrentKeyPair() == null) {
                return;
            }
        }
        
        boolean useParallel = parallelCheckBox.isSelected();
        controller.decryptData(currentEncryptedData, controller.getCurrentKeyPair().getPrivateKey(), useParallel);
    }
    
    /**
     * Desa el parell de claus actual amb l'àlies i contrasenya especificats.
     * Valida les entrades i actualitza els selectors de claus després del desament.
     * 
     * @param e L'event d'acció del botó de desament
     */
    private void saveKeyPair(ActionEvent e) {
        String alias = saveKeyAliasField.getText().trim();
        String password = new String(saveKeyPasswordField.getPassword());
        
        if (alias.isEmpty() || password.isEmpty()) {
            showError("Si us plau, proporcioneu tant l'àlies com la contrasenya");
            return;
        }
        
        controller.saveKeyPair(alias, password);
        saveKeyAliasField.setText("");
        saveKeyPasswordField.setText("");
        

        SwingUtilities.invokeLater(() -> {
            try {
                Thread.sleep(100);
                refreshKeySelectors();
                refreshSavedKeysTable();
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
        });
    }
    
    /**
     * Carrega un parell de claus amb l'àlies i contrasenya especificats.
     * Valida les entrades i neteja els camps després de la càrrega.
     * 
     * @param e L'event d'acció del botó de càrrega
     */
    private void loadKeyPair(ActionEvent e) {
        String alias = loadKeyAliasField.getText().trim();
        String password = new String(loadKeyPasswordField.getPassword());
        
        if (alias.isEmpty() || password.isEmpty()) {
            showError("Si us plau, proporcioneu tant l'àlies com la contrasenya");
            return;
        }
        
        controller.loadKeyPair(alias, password);
        loadKeyAliasField.setText("");
        loadKeyPasswordField.setText("");
    }
    
    /**
     * Actualitza el text de la barra d'estat.
     * 
     * @param status El nou missatge d'estat
     */
    public void updateStatus(String status) {
        SwingUtilities.invokeLater(() -> statusLabel.setText(status));
    }
    
    /**
     * Actualitza la barra de progrés amb el valor especificat.
     * 
     * @param progress El progrés com a percentatge (0.0-100.0)
     */
    public void updateProgress(double progress) {
        SwingUtilities.invokeLater(() -> {
            progressBar.setValue((int) progress);
            progressBar.setString(String.format("%.1f%%", progress));
        });
    }
    
    /**
     * Mostra la informació d'un parell de claus generat.
     * Actualitza l'àrea d'informació de claus amb els detalls
     * del parell de claus i refresca els selectors.
     * 
     * @param keyPair El parell de claus a mostrar
     */
    public void displayKeyPair(RSAKeyPair keyPair) {
        SwingUtilities.invokeLater(() -> {
            keyInfoArea.setText(String.format(
                "Parell de Claus RSA Generat\n" +
                "===========================\n" +
                "Mida de la Clau: %d bits\n" +
                "Temps de Generació: %d ms\n\n" +
                "Clau Pública:\n" +
                "  e = %s\n" +
                "  n = %s\n\n" +
                "Clau Privada:\n" +
                "  d = %s\n" +
                "  n = %s\n",
                keyPair.getKeySize(),
                keyPair.getGenerationTime(),
                keyPair.getPublicKey()
                        .getE().toString(16),
                keyPair.getPublicKey().getN().toString(16),
                keyPair.getPrivateKey().getD().toString(16),
                keyPair.getPrivateKey().getN().toString(16)
            ));
            refreshKeySelectors();
            updateUIState();
        });
    }
    
    /**
     * Mostra els resultats d'una operació de xifrat completada.
     * Actualitza les àrees de resultats i mètriques, i ofereix
     * desar el fitxer xifrat.
     * 
     * @param encryptedData Les dades xifrades resultants
     */
    public void displayEncryptionResult(EncryptedData encryptedData) {
        SwingUtilities.invokeLater(() -> {
            resultsArea.setText(String.format(
                "Encryption Completed\n" +
                "===================\n" +
                "Original File: %s\n" +
                "Original Size: %d bytes\n" +
                "Compressed Size: %d bytes\n" +
                "Encrypted Size: %d bytes\n" +
                "Compression Algorithm: %s\n" +
                "Compression Ratio: %.2f%%\n" +
                "Total Expansion: %.2fx\n\n" +
                "Base64 Encoded (first 100 chars):\n%s...\n",
                encryptedData.getOriginalFileName(),
                encryptedData.getOriginalSize(),
                encryptedData.getCompressedSize(),
                encryptedData.getEncryptedSize(),
                encryptedData.getCompressionAlgorithm(),
                encryptedData.getCompressionRatio() * 100,
                encryptedData.getTotalExpansion(),
                encryptedData.toBase64().substring(0, Math.min(100, encryptedData.toBase64().length()))
            ));
            
            metricsArea.setText(String.format(
                "Performance Metrics\n" +
                "==================\n" +
                "%s\n" +
                "Throughput: %.2f MB/s\n",
                encryptedData.getMetrics().toString(),
                encryptedData.getMetrics().getThroughputMBps(encryptedData.getOriginalSize())
            ));
            
            currentEncryptedData = encryptedData;
            
            JOptionPane.showMessageDialog(this,
                "Encryption completed successfully!\nWould you like to save the encrypted file?",
                "Encryption Complete",
                JOptionPane.INFORMATION_MESSAGE);
                
            saveEncryptedFileDialog(encryptedData);
        });
    }
    
    /**
     * Mostra els resultats d'una operació de desxifrat completada.
     * Afegeix la informació del fitxer desxifrat als resultats
     * i ofereix desar el fitxer desxifrat.
     * 
     * @param fileData Les dades del fitxer desxifrat
     */
    public void displayDecryptionResult(FileData fileData) {
        SwingUtilities.invokeLater(() -> {
            resultsArea.append(String.format(
                "\nDecryption Completed\n" +
                "===================\n" +
                "Decrypted File: %s\n" +
                "Size: %d bytes\n" +
                "Checksum: %s\n" +
                "Integrity: %s\n",
                fileData.getFileName(),
                fileData.getFileSize(),
                fileData.getChecksum(),
                fileData.verifyIntegrity() ? "VERIFIED" : "FAILED"
            ));
            
            JOptionPane.showMessageDialog(this,
                "Decryption completed successfully!\nWould you like to save the decrypted file?",
                "Decryption Complete",
                JOptionPane.INFORMATION_MESSAGE);
                
            saveDecryptedFileDialog(fileData);
        });
    }
    
    /**
     * Mostra la informació d'un fitxer xifrat carregat.
     * Actualitza l'àrea d'informació del panell de desxifrat
     * amb els detalls del fitxer xifrat.
     * 
     * @param encryptedData Les dades del fitxer xifrat
     */
    private void displayEncryptedFileInfo(EncryptedData encryptedData) {
        JTextArea infoArea = (JTextArea) ((JScrollPane) ((JPanel) tabbedPane.getComponentAt(1)).getComponent(1)).getViewport().getView();
        infoArea.setText(String.format(
            "Encrypted File Information\n" +
            "=========================\n" +
            "Original File: %s\n" +
            "Original Size: %d bytes\n" +
            "Encrypted Size: %d bytes\n" +
            "Compression: %s\n" +
            "Encryption Date: %s\n" +
            "Key Size: %d bits\n",
            encryptedData.getOriginalFileName(),
            encryptedData.getOriginalSize(),
            encryptedData.getEncryptedSize(),
            encryptedData.getCompressionAlgorithm(),
            new java.util.Date(encryptedData.getEncryptionTimestamp()),
            encryptedData.getPublicKeyUsed().getN().bitLength()
        ));
    }
    
    /**
     * Obre un diàleg per desar un fitxer xifrat.
     * Proposa un nom de fitxer per defecte amb extensió .enc.
     * 
     * @param encryptedData Les dades xifrades a desar
     */
    private void saveEncryptedFileDialog(EncryptedData encryptedData) {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setSelectedFile(new File(encryptedData.getOriginalFileName() + ".enc"));
        
        if (fileChooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File outputFile = fileChooser.getSelectedFile();
            controller.saveEncryptedFile(encryptedData, outputFile.getAbsolutePath());
        }
    }
    
    /**
     * Obre un diàleg per desar un fitxer desxifrat.
     * Proposa un nom de fitxer per defecte amb prefix "decrypted_".
     * 
     * @param fileData Les dades del fitxer a desar
     */
    private void saveDecryptedFileDialog(FileData fileData) {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setSelectedFile(new File("decrypted_" + fileData.getFileName()));
        
        if (fileChooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File outputFile = fileChooser.getSelectedFile();
            try {
                fileData.saveToFile(outputFile);
                updateStatus("Decrypted file saved successfully");
            } catch (Exception ex) {
                showError("Failed to save decrypted file: " + ex.getMessage());
            }
        }
    }
    
    /**
     * Mostra un missatge d'error en un diàleg modal.
     * 
     * @param message El missatge d'error a mostrar
     */
    public void showError(String message) {
        SwingUtilities.invokeLater(() -> {
            JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
        });
    }
    
    /**
     * Estableix el pas actual en la visualització del procés.
     * 
     * @param step El número del pas actual (0-5)
     */
    public void setVisualizationStep(int step) {
        SwingUtilities.invokeLater(() -> {
            if (visualizationPanel != null) {
                visualizationPanel.setCurrentStep(step);
            }
        });
    }
    
    /**
     * Afegeix una entrada al registre de monitorització.
     * 
     * @param level El nivell del missatge (INFO, ERROR, etc.)
     * @param message El missatge a registrar
     */
    public void addMonitorLog(String level, String message) {
        SwingUtilities.invokeLater(() -> {
            if (statusMonitorPanel != null) {
                statusMonitorPanel.addLogEntry(level, message);
            }
        });
    }
    
    /**
     * Estableix les mètriques de processament per a la visualització.
     * 
     * @param metrics Les mètriques de rendiment a mostrar
     */
    public void setProcessingMetrics(model.data.ProcessingMetrics metrics) {
        SwingUtilities.invokeLater(() -> {
            if (visualizationPanel != null) {
                visualizationPanel.setProcessingMetrics(metrics);
            }
        });
    }
    
    /**
     * Mostra el diàleg per desar claus quan es genera un nou parell.
     * S'invoca automàticament després de generar claus per recordar
     * a l'usuari que les desi.
     */
    public void promptKeySaving() {
        SwingUtilities.invokeLater(() -> {
            KeyManagementDialog dialog = new KeyManagementDialog(this, controller);
            dialog.showDialog();
        });
    }
    

    /**
     * Actualitza els selectors de claus amb les claus disponibles.
     * Inclou la clau actual generada (si n'hi ha) i totes les claus desades.
     * S'executa després de generar, carregar o desar claus.
     */
    private void refreshKeySelectors() {
        encryptKeySelector.removeAllItems();
        decryptKeySelector.removeAllItems();
        

        if (controller.getCurrentKeyPair() != null) {
            encryptKeySelector.addItem("Clau Generada Actual (no desada)");
            decryptKeySelector.addItem("Clau Generada Actual (no desada)");
        }
        

        java.util.List<String> savedKeys = controller.getSavedKeys();
        

        for (String keyAlias : savedKeys) {
            encryptKeySelector.addItem(keyAlias);
            decryptKeySelector.addItem(keyAlias);
        }
        

        if (controller.getCurrentKeyPair() == null && savedKeys.isEmpty()) {
            encryptKeySelector.addItem("No s'han trobat claus - Genereu claus primer");
            decryptKeySelector.addItem("No s'han trobat claus - Genereu claus primer");
        }
        

        if (encryptKeySelector.getItemCount() > 0) {
            encryptKeySelector.setSelectedIndex(0);
            decryptKeySelector.setSelectedIndex(0);
        }
    }
    
    /**
     * Actualitza la taula de claus desades amb la informació actual.
     * Obté la llista de claus del controlador i mostra les seves
     * propietats (àlies, mida, data de creació, format).
     */
    private void refreshSavedKeysTable() {

        java.util.List<String> savedKeys = controller.getSavedKeys();
        

        Object[][] data = new Object[savedKeys.size()][4];
        for (int i = 0; i < savedKeys.size(); i++) {
            String alias = savedKeys.get(i);
            KeyManager.KeyInfo keyInfo = controller.getKeyInfo(alias);
            
            data[i][0] = alias;
            if (keyInfo != null) {
                data[i][1] = keyInfo.keySize > 0 ? keyInfo.keySize + " bits" : "Desconegut";
                data[i][2] = new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm").format(new java.util.Date(keyInfo.createdTime));
                data[i][3] = keyInfo.format;
            } else {
                data[i][1] = "Error";
                data[i][2] = "Error";
                data[i][3] = "Error";
            }
        }
        

        String[] columnNames = {"Àlies", "Mida de Clau", "Data de Creació", "Format"};
        savedKeysTable.setModel(new javax.swing.table.DefaultTableModel(data, columnNames) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        });
    }
    
    /**
     * Carrega la clau seleccionada a la taula de claus desades.
     * Sol·licita la contrasenya a l'usuari i carrega la clau
     * actualitzant els selectors després.
     * 
     * @param e L'event d'acció del botó
     */
    private void loadSelectedKey(ActionEvent e) {
        int selectedRow = savedKeysTable.getSelectedRow();
        if (selectedRow >= 0) {

            String alias = (String) savedKeysTable.getValueAt(selectedRow, 0);
            String password = JOptionPane.showInputDialog(this, 
                "Contrasenya per a la clau '" + alias + "':", 
                "Contrasenya", 
                JOptionPane.QUESTION_MESSAGE);
            if (password != null && !password.isEmpty()) {
                controller.loadKeyPair(alias, password);
                refreshKeySelectors();
            }
        } else {
            showError("Si us plau, seleccioneu primer una clau de la taula.");
        }
    }
    
    /**
     * Elimina la clau seleccionada a la taula després de confirmació.
     * Sol·licita confirmació de l'usuari abans d'eliminar
     * i actualitza la taula i selectors després.
     * 
     * @param e L'event d'acció del botó
     */
    private void deleteSelectedKey(ActionEvent e) {
        int selectedRow = savedKeysTable.getSelectedRow();
        if (selectedRow >= 0) {
            String alias = (String) savedKeysTable.getValueAt(selectedRow, 0);
            int confirm = JOptionPane.showConfirmDialog(this, 
                "Eliminar la clau '" + alias + "'?", 
                "Eliminar Clau", 
                JOptionPane.YES_NO_OPTION, 
                JOptionPane.QUESTION_MESSAGE);
            if (confirm == JOptionPane.YES_OPTION) {
                boolean deleted = controller.deleteKey(alias);
                if (deleted) {
                    refreshSavedKeysTable();
                    refreshKeySelectors();
                }
            }
        } else {
            showError("Si us plau, seleccioneu primer una clau de la taula.");
        }
    }
    
    /**
     * Actualitza l'estat dels components de la interfície.
     * Habilita o deshabilita botons segons la disponibilitat de claus,
     * l'estat de processament i les dades carregades.
     */
    private void updateUIState() {
        boolean hasKeyPair = controller.getCurrentKeyPair() != null;
        boolean isProcessing = controller.isProcessing();

        boolean hasValidKey = hasKeyPair || hasValidKeySelected();
        
        encryptButton.setEnabled(hasValidKey && !isProcessing);
        decryptButton.setEnabled(hasValidKey && currentEncryptedData != null && !isProcessing);
        stopButton.setEnabled(isProcessing);
        generateKeysButton.setEnabled(!isProcessing);
        saveKeyButton.setEnabled(hasKeyPair && !isProcessing);
        

    }
    
    /**
     * Comprova si hi ha una clau vàlida seleccionada als selectors.
     * 
     * @return true si hi ha una clau vàlida seleccionada
     */
    private boolean hasValidKeySelected() {
        String selectedKey = (String) encryptKeySelector.getSelectedItem();
        return selectedKey != null && 
               !selectedKey.startsWith("No s'han trobat claus") && 
               !selectedKey.startsWith("No s'ha seleccionat cap clau");
    }
}