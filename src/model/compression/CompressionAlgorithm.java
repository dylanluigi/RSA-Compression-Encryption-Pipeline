package model.compression;

import model.data.EncryptedData;
import model.data.FileData;
import controller.EncryptionNotifier;

import java.io.IOException;

/**
 * Interfície per als algoritmes de compressió.
 * Defineix els mètodes necessaris per comprimir i descomprimir dades.
 * 
 * @author Dylan Luigi Canning Garcia
 */
public interface CompressionAlgorithm {
    
    /**
     * Comprimeix les dades proporcionades.
     * 
     * @param data Les dades a comprimir
     * @param notifier El notificador per informar del progrés
     * @return Les dades comprimides
     * @throws IOException Si es produeix un error durant la compressió
     */
    byte[] compress(byte[] data, EncryptionNotifier notifier) throws IOException;
    
    /**
     * Descomprimeix les dades comprimides.
     * 
     * @param compressedData Les dades comprimides
     * @param notifier El notificador per informar del progrés
     * @return Les dades descomprimides
     * @throws IOException Si es produeix un error durant la descompressió
     */
    byte[] decompress(byte[] compressedData, EncryptionNotifier notifier) throws IOException;
    
    /**
     * Obté el nom de l'algoritme de compressió.
     * 
     * @return El nom de l'algoritme
     */
    String getName();
    
    /**
     * Estima la ràtio de compressió per a les dades donades.
     * 
     * @param data Les dades per analitzar
     * @return La ràtio de compressió estimada (0.0 - 1.0)
     */
    double estimateCompressionRatio(byte[] data);
}