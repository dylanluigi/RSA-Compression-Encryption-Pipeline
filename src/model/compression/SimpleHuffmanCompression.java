package model.compression;

import controller.EncryptionNotifier;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.*;

/**
 * Implementació de l'algoritme de compressió de Huffman.
 * Aquest algoritme utilitza codis de longitud variable per comprimir dades,
 * assignant codis més curts als símbols més freqüents.
 * 
 * @author Dylan Luigi Canning Garcia
 */
public class SimpleHuffmanCompression implements CompressionAlgorithm {
    
    /**
     * Obté el nom de l'algoritme de compressió.
     * 
     * @return El nom "Simple Huffman"
     */
    @Override
    public String getName() {
        return "Simple Huffman";
    }
    
    /**
     * Node de l'arbre de Huffman.
     * Representa un node que pot ser una fulla (símbol) o un node intern.
     */
    private static class HuffmanNode implements Comparable<HuffmanNode> {
        int frequency;
        int symbol; // -1 for internal nodes
        HuffmanNode left, right;
        
        /**
         * Constructor per a nodes fulla.
         * 
         * @param symbol El símbol representat
         * @param frequency La freqüència del símbol
         */
        HuffmanNode(int symbol, int frequency) {
            this.symbol = symbol;
            this.frequency = frequency;
        }
        
        /**
         * Constructor per a nodes interns.
         * 
         * @param left El node fill esquerre
         * @param right El node fill dret
         */
        HuffmanNode(HuffmanNode left, HuffmanNode right) {
            this.symbol = -1; // node intern
            this.frequency = left.frequency + right.frequency;
            this.left = left;
            this.right = right;
        }
        
        /**
         * Comprova si el node és una fulla.
         * 
         * @return true si és una fulla, false si és un node intern
         */
        boolean isLeaf() {
            return symbol != -1;
        }
        
        @Override
        public int compareTo(HuffmanNode other) {
            return Integer.compare(this.frequency, other.frequency);
        }
    }
    
    /**
     * Comprimeix les dades utilitzant l'algoritme de Huffman.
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
        
        // Count frequencies
        int[] frequencies = new int[256];
        for (byte b : data) {
            frequencies[b & 0xFF]++;
        }
        
        // Handle single symbol case
        int symbolCount = 0;
        int singleSymbol = -1;
        for (int i = 0; i < 256; i++) {
            if (frequencies[i] > 0) {
                symbolCount++;
                singleSymbol = i;
            }
        }
        
        if (symbolCount == 1) {
            // Single symbol - just store symbol and count
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            out.write((data.length >> 24) & 0xFF);
            out.write((data.length >> 16) & 0xFF);
            out.write((data.length >> 8) & 0xFF);
            out.write(data.length & 0xFF);
            out.write(1); // symbol count = 1
            out.write(singleSymbol); // the symbol
            return out.toByteArray();
        }
        
        // Build Huffman tree
        PriorityQueue<HuffmanNode> heap = new PriorityQueue<>();
        for (int i = 0; i < 256; i++) {
            if (frequencies[i] > 0) {
                heap.add(new HuffmanNode(i, frequencies[i]));
            }
        }
        
        while (heap.size() > 1) {
            HuffmanNode left = heap.poll();
            HuffmanNode right = heap.poll();
            heap.add(new HuffmanNode(left, right));
        }
        
        HuffmanNode root = heap.poll();
        
        // Generate codes
        Map<Integer, String> codes = new HashMap<>();
        generateCodes(root, "", codes);
        
        // Encode data
        StringBuilder encoded = new StringBuilder();
        for (byte b : data) {
            encoded.append(codes.get(b & 0xFF));
        }
        
        // Convert to bytes (pad to byte boundary)
        String bits = encoded.toString();
        int paddingBits = (8 - (bits.length() % 8)) % 8;
        for (int i = 0; i < paddingBits; i++) {
            bits += "0";
        }
        
        byte[] encodedBytes = new byte[bits.length() / 8];
        for (int i = 0; i < encodedBytes.length; i++) {
            String byteStr = bits.substring(i * 8, (i + 1) * 8);
            encodedBytes[i] = (byte) Integer.parseInt(byteStr, 2);
        }
        
        // Create output: [original_length(4)] [symbol_count(2)] [symbol:code pairs] [padding_bits(1)] [encoded_data]
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        
        // Original length
        out.write((data.length >> 24) & 0xFF);
        out.write((data.length >> 16) & 0xFF);
        out.write((data.length >> 8) & 0xFF);
        out.write(data.length & 0xFF);
        
        // Symbol count
        out.write((symbolCount >> 8) & 0xFF);
        out.write(symbolCount & 0xFF);
        
        // Store actual codes (symbol:code_length:code_bits)
        for (int i = 0; i < 256; i++) {
            if (frequencies[i] > 0) {
                String code = codes.get(i);
                out.write(i); // symbol
                out.write(code.length()); // code length
                
                // Write code bits (padded to byte boundary)
                int codeBytes = (code.length() + 7) / 8;
                String paddedCode = code;
                while (paddedCode.length() % 8 != 0) {
                    paddedCode += "0";
                }
                for (int j = 0; j < codeBytes; j++) {
                    String byteStr = paddedCode.substring(j * 8, Math.min((j + 1) * 8, paddedCode.length()));
                    while (byteStr.length() < 8) byteStr += "0";
                    out.write(Integer.parseInt(byteStr, 2));
                }
            }
        }
        
        // Padding bits
        out.write(paddingBits);
        
        // Encoded data
        out.write(encodedBytes);
        
        return out.toByteArray();
    }
    
    /**
     * Descomprimeix les dades utilitzant l'algoritme de Huffman.
     * 
     * @param compressedData Les dades comprimides
     * @param notifier El notificador per informar del progrés
     * @return Les dades descomprimides
     * @throws IOException Si es produeix un error durant la descompressió
     */
    @Override
    public byte[] decompress(byte[] compressedData, EncryptionNotifier notifier) throws IOException {
        if (compressedData == null || compressedData.length < 7) {
            return new byte[0];
        }
        
        int pos = 0;
        
        // Read original length
        int originalLength = ((compressedData[pos++] & 0xFF) << 24) |
                           ((compressedData[pos++] & 0xFF) << 16) |
                           ((compressedData[pos++] & 0xFF) << 8) |
                           (compressedData[pos++] & 0xFF);
        
        // Read symbol count
        int symbolCount = ((compressedData[pos++] & 0xFF) << 8) |
                         (compressedData[pos++] & 0xFF);
        
        // Handle single symbol case
        if (symbolCount == 1) {
            int symbol = compressedData[pos] & 0xFF;
            byte[] result = new byte[originalLength];
            Arrays.fill(result, (byte) symbol);
            return result;
        }
        
        // Read symbol codes and rebuild tree
        Map<String, Integer> codeToSymbol = new HashMap<>();
        for (int i = 0; i < symbolCount; i++) {
            int symbol = compressedData[pos++] & 0xFF;
            int codeLength = compressedData[pos++] & 0xFF;
            
            // Read code bits
            int codeBytes = (codeLength + 7) / 8;
            StringBuilder codeBuilder = new StringBuilder();
            for (int j = 0; j < codeBytes; j++) {
                String byteStr = String.format("%8s", Integer.toBinaryString(compressedData[pos++] & 0xFF)).replace(' ', '0');
                codeBuilder.append(byteStr);
            }
            String code = codeBuilder.toString().substring(0, codeLength);
            codeToSymbol.put(code, symbol);
        }
        
        // Build tree from codes  
        HuffmanNode root = buildTreeFromCodes(codeToSymbol);
        
        // Read padding bits
        int paddingBits = compressedData[pos++] & 0xFF;
        
        // Convert remaining bytes to bit string
        StringBuilder bits = new StringBuilder();
        for (int i = pos; i < compressedData.length; i++) {
            String byteStr = String.format("%8s", Integer.toBinaryString(compressedData[i] & 0xFF)).replace(' ', '0');
            bits.append(byteStr);
        }
        
        // Remove padding bits
        if (paddingBits > 0) {
            bits.setLength(bits.length() - paddingBits);
        }
        
        // Decode
        byte[] result = new byte[originalLength];
        int resultPos = 0;
        int bitPos = 0;
        
        while (resultPos < originalLength && bitPos < bits.length()) {
            HuffmanNode current = root;
            while (!current.isLeaf() && bitPos < bits.length()) {
                if (bits.charAt(bitPos++) == '0') {
                    current = current.left;
                } else {
                    current = current.right;
                }
            }
            if (current.isLeaf()) {
                result[resultPos++] = (byte) current.symbol;
            }
        }
        
        return result;
    }
    
    /**
     * Genera els codis de Huffman recorrent l'arbre.
     * 
     * @param node El node actual
     * @param code El codi acumulat fins ara
     * @param codes El mapa on s'emmagatzemen els codis
     */
    private void generateCodes(HuffmanNode node, String code, Map<Integer, String> codes) {
        if (node.isLeaf()) {
            codes.put(node.symbol, code.isEmpty() ? "0" : code);
        } else {
            generateCodes(node.left, code + "0", codes);
            generateCodes(node.right, code + "1", codes);
        }
    }
    
    /**
     * Construeix l'arbre de Huffman a partir dels codis.
     * 
     * @param codeToSymbol Mapa de codis a símbols
     * @return L'arrel de l'arbre construït
     */
    private HuffmanNode buildTreeFromCodes(Map<String, Integer> codeToSymbol) {
        HuffmanNode root = new HuffmanNode(-1, 0);
        
        for (Map.Entry<String, Integer> entry : codeToSymbol.entrySet()) {
            String code = entry.getKey();
            int symbol = entry.getValue();
            
            HuffmanNode current = root;
            for (int i = 0; i < code.length(); i++) {
                if (code.charAt(i) == '0') {
                    if (current.left == null) {
                        current.left = new HuffmanNode(-1, 0);
                    }
                    current = current.left;
                } else {
                    if (current.right == null) {
                        current.right = new HuffmanNode(-1, 0);
                    }
                    current = current.right;
                }
            }
            current.symbol = symbol;
        }
        
        return root;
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
        
        int[] frequencies = new int[256];
        for (byte b : data) {
            frequencies[b & 0xFF]++;
        }
        
        int symbolCount = 0;
        for (int freq : frequencies) {
            if (freq > 0) symbolCount++;
        }
        
        if (symbolCount == 1) return 0.1; // Single symbol compresses very well
        
        // Estimate based on entropy
        double entropy = 0.0;
        for (int freq : frequencies) {
            if (freq > 0) {
                double p = (double) freq / data.length;
                entropy -= p * (Math.log(p) / Math.log(2));
            }
        }
        
        return Math.max(0.1, entropy / 8.0);
    }
}