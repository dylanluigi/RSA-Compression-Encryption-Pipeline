package view;

import controller.EncryptionController;
import model.rsa.RSAKeyPair;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;

/**
 * Diàleg per a la gestió i desament de parells de claus RSA.
 * Proporciona una interfície per visualitzar la informació del parell
 * de claus actual i desar-lo amb un àlies i contrasenya per a ús futur.
 * 
 * @author Dylan Luigi Canning Garcia
 */
public class KeyManagementDialog extends JDialog {
    private final EncryptionController controller;
    private JTextField aliasField;
    private JPasswordField passwordField;
    private JTextArea keyInfoArea;
    
    /**
     * Constructor que crea el diàleg de gestió de claus.
     * 
     * @param parent La finestra pare
     * @param controller El controlador de xifrat per accedir a les claus
     */
    public KeyManagementDialog(JFrame parent, EncryptionController controller) {
        super(parent, "Desar Claus", true);
        this.controller = controller;
        initializeDialog();
    }
    
    /**
     * Inicialitza tots els components del diàleg.
     * Crea el panell d'informació, l'àrea de visualització de claus
     * i el formulari per desar el parell de claus.
     */
    private void initializeDialog() {
        setLayout(new BorderLayout());
        setSize(600, 400);
        setLocationRelativeTo(getParent());
        
        // Info panel
        JPanel infoPanel = new JPanel(new BorderLayout());
        infoPanel.setBackground(new Color(240, 248, 255)); // Light blue background
        JLabel infoLabel = new JLabel(
            "<html><center>Deseu el vostre parell de claus per poder utilitzar-lo més endavant</center></html>"
        );
        infoLabel.setFont(infoLabel.getFont().deriveFont(12f));
        infoLabel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        infoPanel.add(infoLabel, BorderLayout.CENTER);
        
        // Current key info
        keyInfoArea = new JTextArea(8, 50);
        keyInfoArea.setEditable(false);
        keyInfoArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 10));
        updateKeyInfo();
        
        JScrollPane keyScrollPane = new JScrollPane(keyInfoArea);
        keyScrollPane.setBorder(BorderFactory.createTitledBorder("Parell de Claus Actual"));
        
        // Save form
        JPanel savePanel = new JPanel(new GridBagLayout());
        savePanel.setBorder(BorderFactory.createTitledBorder("Desar Parell de Claus"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        
        gbc.gridx = 0; gbc.gridy = 0;
        savePanel.add(new JLabel("Àlies:"), gbc);
        gbc.gridx = 1; gbc.gridy = 0; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 1.0;
        aliasField = new JTextField("claus_" + System.currentTimeMillis());
        savePanel.add(aliasField, gbc);
        
        gbc.gridx = 0; gbc.gridy = 1; gbc.fill = GridBagConstraints.NONE; gbc.weightx = 0;
        savePanel.add(new JLabel("Contrasenya:"), gbc);
        gbc.gridx = 1; gbc.gridy = 1; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 1.0;
        passwordField = new JPasswordField();
        savePanel.add(passwordField, gbc);
        
        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 2;
        JButton saveButton = new JButton("Desar Claus");
        saveButton.addActionListener(this::saveKeys);
        savePanel.add(saveButton, gbc);
        
        // Button panel
        JPanel buttonPanel = new JPanel(new FlowLayout());
        JButton closeButton = new JButton("Tancar");
        closeButton.addActionListener(e -> setVisible(false));
        buttonPanel.add(closeButton);
        
        add(infoPanel, BorderLayout.NORTH);
        add(keyScrollPane, BorderLayout.CENTER);
        add(savePanel, BorderLayout.SOUTH);
    }
    
    /**
     * Actualitza l'àrea d'informació amb els detalls del parell de claus actual.
     * Mostra la mida de la clau, temps de generació i fragments
     * de les claus pública i privada per verificació.
     */
    private void updateKeyInfo() {
        RSAKeyPair keyPair = controller.getCurrentKeyPair();
        if (keyPair == null) {
            keyInfoArea.setText("No hi ha cap parell de claus generat.\n\nGenereu claus primer abans de xifrar fitxers.");
        } else {
            keyInfoArea.setText(String.format(
                "Parell de Claus Disponible\n" +
                "===========================\n" +
                "Mida de la Clau: %d bits\n" +
                "Temps de Generació: %d ms\n\n" +
                "Clau Pública (primers 50 caràcters):\n%s...\n\n" +
                "Clau Privada (primers 50 caràcters):\n%s...",
                keyPair.getKeySize(),
                keyPair.getGenerationTime(),
                keyPair.getPublicKey().getE().toString(16).substring(0, Math.min(50, keyPair.getPublicKey().getE().toString(16).length())),
                keyPair.getPrivateKey().getD().toString(16).substring(0, Math.min(50, keyPair.getPrivateKey().getD().toString(16).length()))
            ));
        }
    }
    
    /**
     * Gestiona el procés de desament de claus.
     * Valida l'àlies i la contrasenya, crida al controlador per desar
     * les claus i mostra confirmació a l'usuari.
     * 
     * @param e L'event d'acció del botó de desament
     */
    private void saveKeys(ActionEvent e) {
        String alias = aliasField.getText().trim();
        String password = new String(passwordField.getPassword());
        
        if (alias.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Si us plau, introduïu un àlies per la clau.", "Àlies requerit", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        
        if (password.length() < 6) {
            JOptionPane.showMessageDialog(this, "La contrasenya ha de tenir almenys 6 caràcters.", "Contrasenya massa curta", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        
        controller.saveKeyPair(alias, password);
        
        JOptionPane.showMessageDialog(this,
            String.format("Claus desades correctament.\n\n" +
                         "Àlies: %s\n" +
                         "Ubicació: keys/%s.key",
                         alias, alias),
            "Claus Desades",
            JOptionPane.INFORMATION_MESSAGE);
        
        updateKeyInfo();
    }
    
    /**
     * Mostra el diàleg actualitzant primer la informació de claus.
     * Actualitza la informació del parell de claus actual abans
     * de fer visible el diàleg.
     */
    public void showDialog() {
        updateKeyInfo();
        setVisible(true);
    }
}