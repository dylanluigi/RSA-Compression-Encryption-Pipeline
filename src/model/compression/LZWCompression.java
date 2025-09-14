package model.compression;

import controller.EncryptionNotifier;

import java.io.IOException;
import java.util.*;

/**
 * Implementació de l'algoritme de compressió LZW (Lempel-Ziv-Welch).
 * Aquest algoritme utilitza un diccionari per substituir seqüències repetides
 * de bytes per codis més curts.
 * 
 * @author Dylan Luigi Canning Garcia
 */
public class LZWCompression implements CompressionAlgorithm {
    
    /**
     * Comprimeix les dades utilitzant l'algoritme LZW.
     * 
     * @param data Les dades a comprimir
     * @param notifier El notificador per informar del progrés
     * @return Les dades comprimides
     * @throws IOException Si es produeix un error durant la compressió
     */
    @Override
    public byte[] compress(byte[] data, EncryptionNotifier notifier) throws IOException {
        if (data == null || data.length == 0) {
            return new byte[0];
        }
        
        Map<String, Integer> dictionary = new HashMap<>();
        for (int i = 0; i < 256; i++) {
            dictionary.put(String.valueOf((char) i), i);
        }
        
        List<Integer> compressed = new ArrayList<>();
        String current = "";
        int dictSize = 256;
        
        for (byte b : data) {
            String next = current + (char) (b & 0xFF);
            
            if (dictionary.containsKey(next)) {
                current = next;
            } else {
                compressed.add(dictionary.get(current));
                
                if (dictSize < 65536) {
                    dictionary.put(next, dictSize++);
                }
                current = String.valueOf((char) (b & 0xFF));
            }
        }
        
        if (!current.isEmpty()) {
            compressed.add(dictionary.get(current));
        }
        
        byte[] result = new byte[compressed.size() * 4];
        for (int i = 0; i < compressed.size(); i++) {
            int value = compressed.get(i);
            result[i * 4] = (byte) (value >>> 24);
            result[i * 4 + 1] = (byte) (value >>> 16);
            result[i * 4 + 2] = (byte) (value >>> 8);
            result[i * 4 + 3] = (byte) value;
        }
        
        return result;
    }
    
    /**
     * Descomprimeix les dades utilitzant l'algoritme LZW.
     * 
     * @param compressedData Les dades comprimides
     * @param notifier El notificador per informar del progrés
     * @return Les dades descomprimides
     * @throws IOException Si es produeix un error durant la descompressió
     */
    @Override
    public byte[] decompress(byte[] compressedData, EncryptionNotifier notifier) throws IOException {
        if (compressedData == null || compressedData.length == 0) {
            return new byte[0];
        }
        
        if (compressedData.length % 4 != 0) {
            throw new IOException("Invalid compressed data length");
        }
        
        List<Integer> compressed = new ArrayList<>();
        for (int i = 0; i < compressedData.length; i += 4) {
            int value = ((compressedData[i] & 0xFF) << 24) |
                       ((compressedData[i + 1] & 0xFF) << 16) |
                       ((compressedData[i + 2] & 0xFF) << 8) |
                       (compressedData[i + 3] & 0xFF);
            compressed.add(value);
        }
        
        Map<Integer, String> dictionary = new HashMap<>();
        for (int i = 0; i < 256; i++) {
            dictionary.put(i, String.valueOf((char) i));
        }
        
        StringBuilder result = new StringBuilder();
        int dictSize = 256;
        String previous = dictionary.get(compressed.get(0));
        result.append(previous);
        
        for (int i = 1; i < compressed.size(); i++) {
            int code = compressed.get(i);
            String entry;
            
            if (dictionary.containsKey(code)) {
                entry = dictionary.get(code);
            } else if (code == dictSize) {
                entry = previous + previous.charAt(0);
            } else {
                throw new IOException("Invalid compressed data");
            }
            
            result.append(entry);
            
            if (dictSize < 65536) {
                dictionary.put(dictSize++, previous + entry.charAt(0));
            }
            
            previous = entry;
        }
        
        byte[] resultBytes = new byte[result.length()];
        for (int i = 0; i < result.length(); i++) {
            resultBytes[i] = (byte) result.charAt(i);
        }
        
        return resultBytes;
    }
    
    /**
     * Obté el nom de l'algoritme de compressió.
     * 
     * @return El nom "LZW"
     */
    @Override
    public String getName() {
        return "LZW";
    }
    
    /**
     * Estima la ràtio de compressió basada en l'entropia de les dades.
     * 
     * @param data Les dades per analitzar
     * @return La ràtio de compressió estimada
     */
    @Override
    public double estimateCompressionRatio(byte[] data) {
        if (data == null || data.length == 0) return 1.0;
        
        Set<Byte> uniqueBytes = new HashSet<>();
        for (byte b : data) {
            uniqueBytes.add(b);
        }
        
        double entropy = Math.log(uniqueBytes.size()) / Math.log(2);
        return Math.max(0.1, entropy / 8.0);
    }
}