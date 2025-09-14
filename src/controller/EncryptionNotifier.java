package controller;

import model.data.EncryptedData;
import model.data.FileData;
import model.rsa.RSAKeyPair;

/**
 * Interfície per a la notificació d'events durant el procés de xifrat.
 * Defineix els mètodes de callback per informar sobre el progrés i estat
 * de les operacions de generació de claus, compressió, xifrat i desxifrat.
 * 
 * @author Dylan Luigi Canning Garcia
 */
public interface EncryptionNotifier {
    /**
     * Notifica l'inici de la generació de claus.
     * 
     * @param keySize La mida de la clau en bits
     */
    void onKeyGenerationStarted(int keySize);
    /**
     * Notifica la finalització de la generació de claus.
     * 
     * @param keyPair El parell de claus generat
     */
    void onKeyGenerationCompleted(RSAKeyPair keyPair);
    /**
     * Notifica l'inici de la compressió.
     * 
     * @param fileName El nom del fitxer a comprimir
     * @param algorithm L'algoritme de compressió utilitzat
     */
    void onCompressionStarted(String fileName, String algorithm);
    /**
     * Notifica el progrés de la compressió.
     * 
     * @param progress El percentatge de progrés (0.0 - 1.0)
     */
    void onCompressionStep(double progress);
    /**
     * Notifica la finalització de la compressió.
     * 
     * @param originalSize La mida original en bytes
     * @param compressedSize La mida comprimida en bytes
     */
    void onCompressionCompleted(long originalSize, long compressedSize);
    /**
     * Notifica l'inici del xifrat.
     * 
     * @param fileName El nom del fitxer a xifrar
     */
    void onEncryptionStarted(String fileName);
    /**
     * Notifica el progrés del xifrat.
     * 
     * @param progress El percentatge de progrés (0.0 - 1.0)
     */
    void onEncryptionStep(double progress);
    /**
     * Notifica la finalització del xifrat.
     * 
     * @param result Les dades xifrades resultants
     */
    void onEncryptionCompleted(EncryptedData result);
    /**
     * Notifica l'inici del desxifrat.
     * 
     * @param fileName El nom del fitxer a desxifrar
     */
    void onDecryptionStarted(String fileName);
    /**
     * Notifica el progrés del desxifrat.
     * 
     * @param progress El percentatge de progrés (0.0 - 1.0)
     */
    void onDecryptionStep(double progress);
    /**
     * Notifica la finalització del desxifrat.
     * 
     * @param result Les dades desxifrades resultants
     */
    void onDecryptionCompleted(FileData result);
    /**
     * Notifica l'inici de la descompressió.
     * 
     * @param algorithm L'algoritme de descompressió utilitzat
     */
    void onDecompressionStarted(String algorithm);
    /**
     * Notifica el progrés de la descompressió.
     * 
     * @param progress El percentatge de progrés (0.0 - 1.0)
     */
    void onDecompressionStep(double progress);
    /**
     * Notifica la finalització de la descompressió.
     * 
     * @param result Les dades descomprimides resultants
     */
    void onDecompressionCompleted(FileData result);
    /**
     * Notifica un error durant qualsevol operació.
     * 
     * @param errorMessage El missatge d'error
     */
    void onOperationError(String errorMessage);
    /**
     * Notifica una actualització d'estat general.
     * 
     * @param status El missatge d'estat
     */
    void onStatusUpdate(String status);
}