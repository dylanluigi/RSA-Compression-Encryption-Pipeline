package controller;

import model.compression.CompressionAlgorithm;
import model.compression.SimpleHuffmanCompression;
import model.compression.LZWCompression;
import model.data.EncryptedData;
import model.data.FileData;
import model.data.ProcessingMetrics;
import model.rsa.RSAEngine;
import model.rsa.RSAKeyPair;
import model.rsa.RSAPublicKey;
import model.rsa.RSAPrivateKey;
import model.persistence.KeyManager;
import model.persistence.EncryptedFileManager;
import model.concurrency.ConcurrencyManager;
import view.EncryptionGUI;

import java.io.File;
import java.util.concurrent.CompletableFuture;

/**
 * Controlador principal per a les operacions de xifrat i desxifrat.
 * Coordina les operacions entre el model i la vista, gestionant
 * la generació de claus, xifrat, desxifrat i compressió de fitxers.
 * 
 * @author Dylan Luigi Canning Garcia
 */
public class EncryptionController implements EncryptionNotifier {
    private final EncryptionGUI gui;
    private final RSAEngine rsaEngine;
    private final KeyManager keyManager;
    private final EncryptedFileManager fileManager;
    private final ConcurrencyManager concurrencyManager;
    private volatile boolean isProcessing = false;
    
    private RSAKeyPair currentKeyPair;
    
    /**
     * Constructor que inicialitza el controlador i crea la interfície d'usuari.
     */
    public EncryptionController() {
        this.rsaEngine = new RSAEngine();
        this.keyManager = new KeyManager();
        this.fileManager = new EncryptedFileManager();
        this.concurrencyManager = ConcurrencyManager.getInstance();
        this.gui = new EncryptionGUI(this);
        
        gui.setVisible(true);
    }
    
    /**
     * Genera un nou parell de claus RSA de manera asíncrona.
     * 
     * @param keySize La mida de la clau en bits
     */
    public synchronized void generateKeys(int keySize) {
        if (isProcessing) return;
        
        isProcessing = true;
        concurrencyManager.submitOperation(() -> {
            try {
                onKeyGenerationStarted(keySize);
                
                RSAKeyPair keyPair = rsaEngine.generateKeyPair(keySize);
                
                this.currentKeyPair = keyPair;
                
                // Registrar detalls de la generació de claus amb informació del sistema
                gui.addMonitorLog("SUCCESS", "Nou parell de claus RSA generat");
                gui.addMonitorLog("DETAIL", "Mida de clau: " + keyPair.getKeySize() + " bits");
                gui.addMonitorLog("DETAIL", "Temps de generació: " + keyPair.getGenerationTime() + " ms");
                gui.addMonitorLog("DETAIL", "Clau pública (e): " + keyPair.getPublicKey().getE().toString(16));
                gui.addMonitorLog("DETAIL", "Clau privada generada amb èxit (d calculat)");
                gui.addMonitorLog("INFO", "Sistema: " + concurrencyManager.getConfig().getSystemInfo().toString());
                
                onKeyGenerationCompleted(keyPair);
                
            } catch (Exception e) {
                onOperationError("Error en la generació de claus: " + e.getMessage());
            } finally {
                isProcessing = false;
            }
        });
    }
    
    /**
     * Xifra un fitxer utilitzant el parell de claus actual.
     * 
     * @param inputFile El fitxer a xifrar
     * @param compressionAlgorithm L'algoritme de compressió a utilitzar
     * @param useParallel Si s'ha d'utilitzar processament paral·lel
     */
    public synchronized void encryptFile(File inputFile, String compressionAlgorithm, boolean useParallel) {
        encryptFile(inputFile, compressionAlgorithm, useParallel, currentKeyPair);
    }
    
    /**
     * Xifra un fitxer utilitzant un parell de claus específic.
     * 
     * @param inputFile El fitxer a xifrar
     * @param compressionAlgorithm L'algoritme de compressió a utilitzar
     * @param useParallel Si s'ha d'utilitzar processament paral·lel
     * @param keyPair El parell de claus a utilitzar
     */
    public synchronized void encryptFile(File inputFile, String compressionAlgorithm, boolean useParallel, RSAKeyPair keyPair) {
        if (isProcessing) return;
        if (keyPair == null) {
            onOperationError("No hi ha parell de claus disponible. Si us plau, seleccioneu i carregueu una clau primer.");
            return;
        }
        
        isProcessing = true;
        concurrencyManager.submitOperation(() -> {
            try {
                long totalStartTime = System.currentTimeMillis();
                ProcessingMetrics.Builder metricsBuilder = new ProcessingMetrics.Builder()
                    .parallelProcessing(useParallel)
                    .processingMode(useParallel ? "Parallel" : "Sequential")
                    .threadsUsed(useParallel ? Runtime.getRuntime().availableProcessors() : 1);
                
                FileData fileData = new FileData(inputFile);
                byte[] originalData = fileData.getData();
                byte[] dataToEncrypt = originalData;
                
                if (!"Cap".equals(compressionAlgorithm)) {
                    onCompressionStarted(fileData.getFileName(), compressionAlgorithm);
                    long compressionStart = System.currentTimeMillis();
                    
                    CompressionAlgorithm compressor = getCompressionAlgorithm(compressionAlgorithm);
                    dataToEncrypt = compressor.compress(originalData, this);
                    
                    long compressionTime = System.currentTimeMillis() - compressionStart;
                    metricsBuilder.compressionTime(compressionTime);
                    
                    onCompressionCompleted(originalData.length, dataToEncrypt.length);
                }
                
                onEncryptionStarted(fileData.getFileName());
                long encryptionStart = System.currentTimeMillis();
                
                // CORRECTE: Xifrar amb clau PÚBLICA
                String publicKeyHex = keyPair.getPublicKey().getE().toString(16);
                onStatusUpdate("Utilitzant clau PÚBLICA per al xifratge (e=" + publicKeyHex.substring(0, Math.min(8, publicKeyHex.length())) + "...)");
                gui.addMonitorLog("INFO", "Iniciant xifratge amb clau pública");
                gui.addMonitorLog("DETAIL", "Exponent públic (e): " + keyPair.getPublicKey().getE().toString(16));
                gui.addMonitorLog("DETAIL", "Mòdul (n): " + keyPair.getPublicKey().getN().bitLength() + " bits");
                
                // Registrar detalls d'optimització de concurrència
                boolean willUseParallel = concurrencyManager.shouldUseParallel(dataToEncrypt.length, keyPair.getPublicKey().getN().bitLength());
                if (useParallel && willUseParallel) {
                    gui.addMonitorLog("INFO", "Utilitzant processament paral·lel optimitzat");
                    gui.addMonitorLog("DETAIL", "Mida de dades: " + dataToEncrypt.length + " bytes");
                } else if (useParallel && !willUseParallel) {
                    gui.addMonitorLog("INFO", "Processament seqüencial seleccionat automàticament (dades petites)");
                } else {
                    gui.addMonitorLog("INFO", "Processament seqüencial");
                }
                
                byte[] encryptedData = rsaEngine.encrypt(dataToEncrypt, keyPair.getPublicKey(), useParallel);
                
                gui.addMonitorLog("SUCCESS", "Xifratge amb clau pública completat");
                
                long encryptionTime = System.currentTimeMillis() - encryptionStart;
                metricsBuilder.encryptionTime(encryptionTime);
                
                long totalTime = System.currentTimeMillis() - totalStartTime;
                metricsBuilder.totalProcessingTime(totalTime);
                
                ProcessingMetrics metrics = metricsBuilder.build();
                
                EncryptedData result = new EncryptedData(
                    fileData.getFileName(),
                    originalData,
                    !"Cap".equals(compressionAlgorithm) ? dataToEncrypt : null,
                    encryptedData,
                    compressionAlgorithm,
                    keyPair.getPublicKey(),
                    metrics
                );
                
                onEncryptionCompleted(result);
                
            } catch (Exception e) {
                onOperationError("Error en el xifrat: " + e.getMessage());
            } finally {
                isProcessing = false;
            }
        });
    }
    
    /**
     * Desxifra dades xifrades utilitzant una clau privada.
     * 
     * @param encryptedData Les dades xifrades
     * @param privateKey La clau privada per al desxifrat
     * @param useParallel Si s'ha d'utilitzar processament paral·lel
     */
    public synchronized void decryptData(EncryptedData encryptedData, RSAPrivateKey privateKey, boolean useParallel) {
        if (isProcessing) return;
        
        isProcessing = true;
        concurrencyManager.submitOperation(() -> {
            try {
                long totalStartTime = System.currentTimeMillis();
                ProcessingMetrics.Builder metricsBuilder = new ProcessingMetrics.Builder()
                    .parallelProcessing(useParallel)
                    .processingMode(useParallel ? "Parallel" : "Sequential")
                    .threadsUsed(useParallel ? Runtime.getRuntime().availableProcessors() : 1);
                
                onDecryptionStarted(encryptedData.getOriginalFileName());
                long decryptionStart = System.currentTimeMillis();
                
                // CORRECTE: Desxifrar amb clau PRIVADA
                String privateKeyHex = privateKey.getD().toString(16);
                onStatusUpdate("Utilitzant clau PRIVADA per al desxifratge (d=" + privateKeyHex.substring(0, Math.min(8, privateKeyHex.length())) + "...)");
                gui.addMonitorLog("INFO", "Iniciant desxifratge amb clau privada");
                String privateKeyDetailHex = privateKey.getD().toString(16);
                gui.addMonitorLog("DETAIL", "Exponent privat (d): " + privateKeyDetailHex.substring(0, Math.min(16, privateKeyDetailHex.length())) + "...");
                gui.addMonitorLog("DETAIL", "Mòdul (n): " + privateKey.getN().bitLength() + " bits");
                
                // Registrar detalls d'optimització de concurrència per al desxifrat
                boolean willUseParallel = concurrencyManager.shouldUseParallel(encryptedData.getEncryptedContent().length, privateKey.getN().bitLength());
                if (useParallel && willUseParallel) {
                    gui.addMonitorLog("INFO", "Utilitzant processament paral·lel optimitzat per desxifratge");
                    gui.addMonitorLog("DETAIL", "Mida de dades xifrades: " + encryptedData.getEncryptedContent().length + " bytes");
                } else if (useParallel && !willUseParallel) {
                    gui.addMonitorLog("INFO", "Processament seqüencial seleccionat automàticament per desxifratge");
                } else {
                    gui.addMonitorLog("INFO", "Processament seqüencial per desxifratge");
                }
                
                byte[] decryptedData = rsaEngine.decrypt(encryptedData.getEncryptedContent(), privateKey, useParallel);
                
                gui.addMonitorLog("SUCCESS", "Desxifratge amb clau privada completat");
                
                long decryptionTime = System.currentTimeMillis() - decryptionStart;
                metricsBuilder.decryptionTime(decryptionTime);
                
                
                byte[] finalData = decryptedData;
                
                if (encryptedData.wasCompressed() && !"Cap".equals(encryptedData.getCompressionAlgorithm())) {
                    onDecompressionStarted(encryptedData.getCompressionAlgorithm());
                    long decompressionStart = System.currentTimeMillis();
                    
                    CompressionAlgorithm compressor = getCompressionAlgorithm(encryptedData.getCompressionAlgorithm());
                    finalData = compressor.decompress(decryptedData, this);
                    
                    long decompressionTime = System.currentTimeMillis() - decompressionStart;
                    metricsBuilder.decompressionTime(decompressionTime);
                }
                
                long totalTime = System.currentTimeMillis() - totalStartTime;
                metricsBuilder.totalProcessingTime(totalTime);
                
                FileData result = new FileData(encryptedData.getOriginalFileName(), finalData);
                onDecryptionCompleted(result);
                
            } catch (Exception e) {
                onOperationError("Error en el desxifrat: " + e.getMessage());
            } finally {
                isProcessing = false;
            }
        });
    }
    
    /**
     * Guarda el parell de claus actual amb un alîas i contrasenya.
     * 
     * @param alias L'alîas per identificar el parell de claus
     * @param password La contrasenya per protegir les claus
     */
    public void saveKeyPair(String alias, String password) {
        if (currentKeyPair == null) {
            onOperationError("No hi ha parell de claus per guardar");
            return;
        }
        
        try {
            // Guardar en ambdos formats: combinat (.key) i separat (.pub/.priv)
            keyManager.saveKeyPair(alias, currentKeyPair, password);
            keyManager.saveKeyPairSeparately(alias, currentKeyPair, password);
            onStatusUpdate("Parell de claus guardat amb èxit (formats combinat i separat)");
        } catch (Exception e) {
            onOperationError("Error en guardar el parell de claus: " + e.getMessage());
        }
    }
    
    /**
     * Carrega un parell de claus amb l'alîas i contrasenya especificats.
     * 
     * @param alias L'alîas del parell de claus
     * @param password La contrasenya per desprotegir les claus
     */
    public void loadKeyPair(String alias, String password) {
        try {
            RSAKeyPair loadedKeyPair;
            
            // Depuració: Comprovar quins fitxers existeixen
            boolean separateFilesExist = keyManager.separateKeysExist(alias);
            boolean combinedFileExists = keyManager.keyExists(alias);
            
            onStatusUpdate("Carregant clau '" + alias + "' - fitxers separats: " + separateFilesExist + ", fitxer combinat: " + combinedFileExists);
            
            // Intentar carregar primer des de fitxers separats (.pub/.priv)
            if (separateFilesExist) {
                try {
                    loadedKeyPair = keyManager.loadKeyPairFromSeparateFiles(alias, password);
                    onStatusUpdate("Parell de claus '" + alias + "' carregat amb èxit (des de fitxers separats)");
                } catch (Exception e) {
                    onStatusUpdate("Error en carregar des de fitxers separats: " + e.getMessage());
                    // Si fallen els fitxers separats, provar el fitxer combinat
                    if (combinedFileExists) {
                        onStatusUpdate("Provant fitxer combinat com a alternativa...");
                        loadedKeyPair = keyManager.loadKeyPair(alias, password);
                        onStatusUpdate("Parell de claus '" + alias + "' carregat amb èxit (des de fitxer combinat)");
                    } else {
                        throw e; // Re-llançar si tampoc existeix fitxer combinat
                    }
                }
            } else if (combinedFileExists) {
                // Carregar des de fitxer combinat (.key)
                loadedKeyPair = keyManager.loadKeyPair(alias, password);
                onStatusUpdate("Parell de claus '" + alias + "' carregat amb èxit (des de fitxer combinat)");
            } else {
                throw new RuntimeException("No s'han trobat fitxers de clau per a l'alîas '" + alias + "'");
            }
            
            // Només establir currentKeyPair si la càrrega ha estat exitosa
            this.currentKeyPair = loadedKeyPair;
            
            // Registrar detalls de càrrega exitosa de claus
            gui.addMonitorLog("SUCCESS", "Claus carregades per a l'àlies: " + alias);
            String loadedPublicKeyHex = loadedKeyPair.getPublicKey().getE().toString(16);
            String loadedPrivateKeyHex = loadedKeyPair.getPrivateKey().getD().toString(16);
            gui.addMonitorLog("DETAIL", "Clau pública (e): " + loadedPublicKeyHex.substring(0, Math.min(16, loadedPublicKeyHex.length())) + "...");
            gui.addMonitorLog("DETAIL", "Clau privada (d): " + loadedPrivateKeyHex.substring(0, Math.min(16, loadedPrivateKeyHex.length())) + "...");
            gui.addMonitorLog("DETAIL", "Mida de clau: " + loadedKeyPair.getKeySize() + " bits");
            
        } catch (Exception e) {
            // Netejar currentKeyPair en cas d'error per evitar utilitzar clau incorrecta
            this.currentKeyPair = null;
            
            String errorMsg = e.getMessage();
            if (errorMsg.contains("Given final block not properly padded")) {
                onOperationError("Error en carregar clau '" + alias + "': Contrasenya incorrecta o fitxer de clau corrupte.");
            } else if (errorMsg.contains("Key file not found")) {
                onOperationError("Clau '" + alias + "' no trobada. Si us plau, comproveu el nom de la clau.");
            } else {
                onOperationError("Error en carregar clau '" + alias + "': " + errorMsg);
            }
        }
    }
    
    /**
     * Guarda dades xifrades en un fitxer.
     * 
     * @param encryptedData Les dades xifrades a guardar
     * @param filePath El camí del fitxer on guardar
     */
    public void saveEncryptedFile(EncryptedData encryptedData, String filePath) {
        try {
            fileManager.saveEncryptedFile(encryptedData, filePath);
            onStatusUpdate("Fitxer xifrat guardat amb èxit");
        } catch (Exception e) {
            onOperationError("Error en guardar el fitxer xifrat: " + e.getMessage());
        }
    }
    
    /**
     * Carrega dades xifrades des d'un fitxer.
     * 
     * @param filePath El camí del fitxer a carregar
     * @return Les dades xifrades carregades o null si hi ha error
     */
    public EncryptedData loadEncryptedFile(String filePath) {
        try {
            return fileManager.loadEncryptedFile(filePath);
        } catch (Exception e) {
            onOperationError("Error en carregar el fitxer xifrat: " + e.getMessage());
            return null;
        }
    }
    
    /**
     * Atura l'operació actual en curs.
     */
    public void stopCurrentOperation() {
        if (isProcessing) {
            isProcessing = false;
            // Amb ConcurrencyManager, no interrompem directament les operacions
            // ja que utilitza un pool compartit. La bandera isProcessing evitarà noves operacions.
            onStatusUpdate("Operació cancel·lada");
        }
    }
    
    /**
     * Comprova si s'està processant una operació.
     * 
     * @return true si s'està processant una operació
     */
    public boolean isProcessing() {
        return isProcessing;
    }
    
    /**
     * Obté el parell de claus actual.
     * 
     * @return El parell de claus actual o null si no n'hi ha cap
     */
    public RSAKeyPair getCurrentKeyPair() {
        return currentKeyPair;
    }
    
    /**
     * Obté la llista de claus guardades.
     * 
     * @return Una llista amb els alîas de les claus guardades
     */
    public java.util.List<String> getSavedKeys() {
        return keyManager.listSavedKeys();
    }
    
    /**
     * Obté informació detallada sobre una clau.
     * 
     * @param alias L'alîas de la clau
     * @return La informació de la clau
     */
    public KeyManager.KeyInfo getKeyInfo(String alias) {
        return keyManager.getKeyInfo(alias);
    }
    
    /**
     * Elimina una clau guardada.
     * 
     * @param alias L'alîas de la clau a eliminar
     * @return true si s'ha eliminat amb èxit
     */
    public boolean deleteKey(String alias) {
        try {
            boolean deleted = keyManager.deleteKey(alias);
            if (deleted) {
                onStatusUpdate("Clau '" + alias + "' eliminada amb èxit");
            } else {
                onOperationError("Clau '" + alias + "' no trobada");
            }
            return deleted;
        } catch (java.io.IOException e) {
            onOperationError("Error en eliminar la clau '" + alias + "': " + e.getMessage());
            return false;
        }
    }
    
    /**
     * Obté una instància de l'algoritme de compressió especificat.
     * 
     * @param algorithmName El nom de l'algoritme
     * @return La instància de l'algoritme
     * @throws IllegalArgumentException Si l'algoritme no és reconegut
     */
    private CompressionAlgorithm getCompressionAlgorithm(String algorithmName) {
        return switch (algorithmName) {
            case "Huffman" -> new SimpleHuffmanCompression();
            case "LZW" -> new LZWCompression();
            default -> throw new IllegalArgumentException("Algoritme de compressió desconegut: " + algorithmName);
        };
    }
    
    /**
     * Implementació del callback per a l'inici de la generació de claus.
     * 
     * @param keySize La mida de la clau en bits
     */
    @Override
    public void onKeyGenerationStarted(int keySize) {
        gui.updateStatus("Generating " + keySize + "-bit RSA key pair...");
        gui.updateProgress(0);
        gui.setVisualizationStep(2);
        gui.addMonitorLog("INFO", "Iniciant generació de claus (" + keySize + " bits)");
    }
    
    /**
     * Implementació del callback per a la finalització de la generació de claus.
     * 
     * @param keyPair El parell de claus generat
     */
    @Override
    public void onKeyGenerationCompleted(RSAKeyPair keyPair) {
        gui.updateStatus("Key pair generated successfully");
        gui.updateProgress(100);
        gui.displayKeyPair(keyPair);
        gui.addMonitorLog("INFO", "Parell de claus generat en " + keyPair.getGenerationTime() + " ms");
        
        // CRÍTIC: Demanar a l'usuari que guardi les claus immediatament
        gui.promptKeySaving();
    }
    
    /**
     * Implementació del callback per a l'inici de la compressió.
     * 
     * @param fileName El nom del fitxer a comprimir
     * @param algorithm L'algoritme de compressió
     */
    @Override
    public void onCompressionStarted(String fileName, String algorithm) {
        gui.updateStatus("Compressing " + fileName + " using " + algorithm + "...");
        gui.setVisualizationStep(1);
        gui.addMonitorLog("INFO", "Iniciant compressió amb " + algorithm);
    }
    
    /**
     * Implementació del callback per al progrés de la compressió.
     * 
     * @param progress El progrés (0.0 - 1.0)
     */
    @Override
    public void onCompressionStep(double progress) {
        gui.updateProgress(progress * 0.3);
    }
    
    /**
     * Implementació del callback per a la finalització de la compressió.
     * 
     * @param originalSize La mida original en bytes
     * @param compressedSize La mida comprimida en bytes
     */
    @Override
    public void onCompressionCompleted(long originalSize, long compressedSize) {
        double ratio = (double) compressedSize / originalSize;
        gui.updateStatus(String.format("Compression completed (%.2f%% of original size)", ratio * 100));
    }
    
    /**
     * Implementació del callback per a l'inici del xifrat.
     * 
     * @param fileName El nom del fitxer a xifrar
     */
    @Override
    public void onEncryptionStarted(String fileName) {
        gui.updateStatus("Encrypting " + fileName + "...");
        gui.setVisualizationStep(3);
        gui.addMonitorLog("INFO", "Iniciant xifrat RSA");
    }
    
    /**
     * Implementació del callback per al progrés del xifrat.
     * 
     * @param progress El progrés (0.0 - 1.0)
     */
    @Override
    public void onEncryptionStep(double progress) {
        gui.updateProgress(30 + progress * 0.7);
    }
    
    /**
     * Implementació del callback per a la finalització del xifrat.
     * 
     * @param result Les dades xifrades resultants
     */
    @Override
    public void onEncryptionCompleted(EncryptedData result) {
        gui.updateStatus("Encryption completed successfully");
        gui.updateProgress(100);
        gui.setVisualizationStep(5);
        gui.setProcessingMetrics(result.getMetrics());
        gui.addMonitorLog("INFO", "Xifrat completat - " + result);
        
        // Registrar informació detallada del xifrat per a depuració
        gui.addMonitorLog("DEBUG", String.format("Original: %d bytes, Comprimit: %d bytes, Xifrat: %d bytes", 
            result.getOriginalSize(), result.getCompressedSize(), result.getEncryptedSize()));
        gui.addMonitorLog("DEBUG", "Compressió: " + result.getCompressionAlgorithm());
        gui.addMonitorLog("DEBUG", "Mida de clau: " + result.getPublicKeyUsed().getN().bitLength() + " bits");
        
        gui.displayEncryptionResult(result);
    }
    
    /**
     * Implementació del callback per a l'inici del desxifrat.
     * 
     * @param fileName El nom del fitxer a desxifrar
     */
    @Override
    public void onDecryptionStarted(String fileName) {
        gui.updateStatus("Desxifrant " + fileName + "...");
    }
    
    /**
     * Implementació del callback per al progrés del desxifrat.
     * 
     * @param progress El progrés (0.0 - 1.0)
     */
    @Override
    public void onDecryptionStep(double progress) {
        gui.updateProgress(progress * 0.7);
    }
    
    /**
     * Implementació del callback per a la finalització del desxifrat.
     * 
     * @param result Les dades desxifrades resultants
     */
    @Override
    public void onDecryptionCompleted(FileData result) {
        gui.updateStatus("Desxifrat completat amb èxit");
        gui.updateProgress(100);
        gui.displayDecryptionResult(result);
    }
    
    /**
     * Implementació del callback per a l'inici de la descompressió.
     * 
     * @param algorithm L'algoritme de descompressió
     */
    @Override
    public void onDecompressionStarted(String algorithm) {
        gui.updateStatus("Descomprimint utilitzant " + algorithm + "...");
    }
    
    /**
     * Implementació del callback per al progrés de la descompressió.
     * 
     * @param progress El progrés (0.0 - 1.0)
     */
    @Override
    public void onDecompressionStep(double progress) {
        gui.updateProgress(70 + progress * 0.3);
    }
    
    /**
     * Implementació del callback per a la finalització de la descompressió.
     * 
     * @param result Les dades descomprimides resultants
     */
    @Override
    public void onDecompressionCompleted(FileData result) {
        gui.updateStatus("Descompressió completada");
    }
    
    /**
     * Implementació del callback per a errors d'operació.
     * 
     * @param errorMessage El missatge d'error
     */
    @Override
    public void onOperationError(String errorMessage) {
        gui.showError(errorMessage);
        gui.updateStatus("Error: " + errorMessage);
        gui.addMonitorLog("ERROR", errorMessage);
        isProcessing = false;
    }
    
    /**
     * Implementació del callback per a actualitzacions d'estat.
     * 
     * @param status El missatge d'estat
     */
    @Override
    public void onStatusUpdate(String status) {
        gui.updateStatus(status);
    }
    
    
    
    /**
     * Tanca el controlador i allibera els recursos.
     */
    public void shutdown() {
        rsaEngine.shutdown();
        // El tancament del ConcurrencyManager es gestiona globalment quan l'aplicació surt
    }
}