package model.rsa;

import model.concurrency.ConcurrencyManager;
import java.math.BigInteger;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.ForkJoinTask;
import java.util.concurrent.RecursiveTask;
import java.util.List;
import java.util.ArrayList;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;

/**
 * Motor de xifrat RSA amb suport per a processament paral·lel.
 * Implementa l'algoritme RSA amb optimitzacions per a grans volúmens de dades
 * utilitzant paral·lelització adaptativa i gestió de memòria.
 * 
 * @author Dylan Luigi Canning Garcia
 */
public class RSAEngine {
    private final PrimeGenerator primeGenerator;
    private final ConcurrencyManager concurrencyManager;
    
    /**
     * Constructor que inicialitza el motor RSA amb gestió de concurrència.
     */
    public RSAEngine() {
        this.primeGenerator = new PrimeGenerator();
        this.concurrencyManager = ConcurrencyManager.getInstance();
    }
    
    /**
     * Genera un parell de claus RSA amb la mida especificada.
     * 
     * @param keySize La mida de la clau en bits
     * @return Un nou parell de claus RSA
     */
    public RSAKeyPair generateKeyPair(int keySize) {
        int primeBitLength = keySize / 2;
        
        BigInteger[] primes = primeGenerator.generatePrimePair(primeBitLength);
        BigInteger p = primes[0];
        BigInteger q = primes[1];
        BigInteger phi = p.subtract(BigInteger.ONE).multiply(q.subtract(BigInteger.ONE));
        BigInteger e = primeGenerator.generateCoPrime(phi);
        
        return new RSAKeyPair(p, q, e);
    }
    
    /**
     * Xifra dades utilitzant una clau pública RSA (mode seqüencial).
     * 
     * @param data Les dades a xifrar
     * @param publicKey La clau pública per al xifrat
     * @return Les dades xifrades
     */
    public byte[] encrypt(byte[] data, RSAPublicKey publicKey) {
        return encrypt(data, publicKey, false);
    }
    
    /**
     * Xifra dades utilitzant una clau pública RSA amb opció de paral·lelització.
     * 
     * @param data Les dades a xifrar
     * @param publicKey La clau pública per al xifrat
     * @param useParallel Si s'ha d'intentar utilitzar processament paral·lel
     * @return Les dades xifrades
     */
    public byte[] encrypt(byte[] data, RSAPublicKey publicKey, boolean useParallel) {
        // Utilitzar presa de decisions intel·ligent per a la paral·lelització
        boolean shouldParallelize = useParallel && 
            concurrencyManager.shouldUseParallel(data.length, publicKey.getN().bitLength());
            
        if (shouldParallelize) {
            return encryptParallel(data, publicKey);
        } else {
            return encryptSequential(data, publicKey);
        }
    }
    
    /**
     * Desxifra dades utilitzant una clau privada RSA (mode seqüencial).
     * 
     * @param encryptedData Les dades xifrades
     * @param privateKey La clau privada per al desxifrat
     * @return Les dades desxifrades
     */
    public byte[] decrypt(byte[] encryptedData, RSAPrivateKey privateKey) {
        return decrypt(encryptedData, privateKey, false);
    }
    
    /**
     * Desxifra dades utilitzant una clau privada RSA amb opció de paral·lelització.
     * 
     * @param encryptedData Les dades xifrades
     * @param privateKey La clau privada per al desxifrat
     * @param useParallel Si s'ha d'intentar utilitzar processament paral·lel
     * @return Les dades desxifrades
     */
    public byte[] decrypt(byte[] encryptedData, RSAPrivateKey privateKey, boolean useParallel) {
        // Utilitzar presa de decisions intel·ligent per a la paral·lelització
        boolean shouldParallelize = useParallel && 
            concurrencyManager.shouldUseParallel(encryptedData.length, privateKey.getN().bitLength());
            
        if (shouldParallelize) {
            return decryptParallel(encryptedData, privateKey);
        } else {
            return decryptSequential(encryptedData, privateKey);
        }
    }
    
    /**
     * Xifra dades de manera seqüencial bloc per bloc.
     * 
     * @param data Les dades a xifrar
     * @param publicKey La clau pública
     * @return Les dades xifrades
     */
    private byte[] encryptSequential(byte[] data, RSAPublicKey publicKey) {
        List<EncryptedBlock> encryptedBlocks = new ArrayList<>();
        int blockSize = getMaxBlockSize(publicKey.getN());
        int modulusSize = getModulusSize(publicKey.getN());
        
        // Validar la mida mínima de la clau
        if (blockSize <= 0) {
            throw new IllegalArgumentException("Mida de clau massa petita per al xifrat");
        }
        
        for (int i = 0; i < data.length; i += blockSize) {
            int currentBlockSize = Math.min(blockSize, data.length - i);
            byte[] block = new byte[currentBlockSize];
            System.arraycopy(data, i, block, 0, currentBlockSize);
            
            BigInteger message = new BigInteger(1, block);
            BigInteger encrypted = message.modPow(publicKey.getE(), publicKey.getN());
            
            // Omplir fins a la mida fixe del mòdul
            byte[] encryptedBytes = padToModulusSize(encrypted, modulusSize);
            // CRÍTIC: Emmagatzemar la mida original del bloc per restaurar zeros inicials
            encryptedBlocks.add(new EncryptedBlock(encryptedBytes, currentBlockSize));
        }
        
        return combineBlocksWithSizes(encryptedBlocks);
    }
    
    /**
     * Xifra dades utilitzant processament paral·lel amb optimització adaptativa.
     * 
     * @param data Les dades a xifrar
     * @param publicKey La clau pública
     * @return Les dades xifrades
     */
    private byte[] encryptParallel(byte[] data, RSAPublicKey publicKey) {
        int blockSize = getMaxBlockSize(publicKey.getN());
        int modulusSize = getModulusSize(publicKey.getN());
        int totalBlocks = (data.length + blockSize - 1) / blockSize;
        
        // Calcular la granularitat òptima de les tasques
        ConcurrencyManager.TaskGranularity granularity = 
            concurrencyManager.calculateOptimalGranularity(totalBlocks, blockSize);
        
        if (granularity.useBatching) {
            return encryptWithBatching(data, publicKey, blockSize, modulusSize, granularity);
        } else {
            return encryptWithOptimalTasks(data, publicKey, blockSize, modulusSize, granularity);
        }
    }
    
    /**
     * Desxifra dades de manera seqüencial bloc per bloc.
     * 
     * @param encryptedData Les dades xifrades
     * @param privateKey La clau privada
     * @return Les dades desxifrades
     */
    private byte[] decryptSequential(byte[] encryptedData, RSAPrivateKey privateKey) {
        List<byte[]> decryptedBlocks = new ArrayList<>();
        
        // SOLUCIONAT: Analitzar capçaleres amb mides de bloc originals
        try (ByteArrayInputStream bais = new ByteArrayInputStream(encryptedData);
             DataInputStream dis = new DataInputStream(bais)) {
            
            int blockCount = 0;
            while (dis.available() > 0) {
                int encryptedBlockLength = dis.readInt();
                int originalBlockSize = dis.readInt(); // NOU: llegir mida original
                byte[] encryptedBlock = new byte[encryptedBlockLength];
                dis.readFully(encryptedBlock);
                
                BigInteger encrypted = new BigInteger(1, encryptedBlock);
                BigInteger decrypted = encrypted.modPow(privateKey.getD(), privateKey.getN());
                
                // CORRECCIÓ CRÍTICA: Restaurar mida original del bloc amb zeros inicials
                byte[] decryptedBytes = restoreBlockSize(decrypted, originalBlockSize);
                decryptedBlocks.add(decryptedBytes);
                blockCount++;
            }
            
        } catch (IOException e) {
            throw new RuntimeException("Error en desxifrar les dades", e);
        }
        
        // Combinar blocs SENSE afegir noves capçaleres de longitud
        return combineBlocksSimple(decryptedBlocks);
    }
    
    /**
     * Desxifra dades utilitzant processament paral·lel amb optimització adaptativa.
     * 
     * @param encryptedData Les dades xifrades
     * @param privateKey La clau privada
     * @return Les dades desxifrades
     */
    private byte[] decryptParallel(byte[] encryptedData, RSAPrivateKey privateKey) {
        // Analitzar tots els blocs xifrats primer
        List<EncryptedBlockInfo> blockInfos = parseEncryptedBlocks(encryptedData);
        
        // Calcular la granularitat òptima de les tasques
        ConcurrencyManager.TaskGranularity granularity = 
            concurrencyManager.calculateOptimalGranularity(blockInfos.size(), 0);
        
        if (granularity.useBatching) {
            return decryptWithBatching(blockInfos, privateKey, granularity);
        } else {
            return decryptWithOptimalTasks(blockInfos, privateKey, granularity);
        }
    }
    
    /**
     * Xifrat optimitzat amb agrupació intel·ligent de tasques.
     * 
     * @param data Les dades a xifrar
     * @param publicKey La clau pública
     * @param blockSize La mida del bloc
     * @param modulusSize La mida del mòdul
     * @param granularity La granularitat de les tasques
     * @return Les dades xifrades
     */
    private byte[] encryptWithOptimalTasks(byte[] data, RSAPublicKey publicKey, 
                                          int blockSize, int modulusSize, 
                                          ConcurrencyManager.TaskGranularity granularity) {
        List<ForkJoinTask<List<EncryptedBlock>>> tasks = new ArrayList<>();
        
        // Crear tasques que processen múltiples blocs cadascuna
        for (int i = 0; i < data.length; i += blockSize * granularity.blocksPerTask) {
            int endPos = Math.min(i + blockSize * granularity.blocksPerTask, data.length);
            byte[] taskData = new byte[endPos - i];
            System.arraycopy(data, i, taskData, 0, taskData.length);
            
            tasks.add(new BatchedEncryptTask(taskData, publicKey, modulusSize, blockSize));
        }
        
        // Enviar i recollir resultats utilitzant ConcurrencyManager
        List<List<EncryptedBlock>> batchResults = concurrencyManager.submitParallelTasks(tasks);
        
        // Aplanar resultats
        List<EncryptedBlock> allResults = new ArrayList<>();
        for (List<EncryptedBlock> batch : batchResults) {
            allResults.addAll(batch);
        }
        
        return combineBlocksWithSizes(allResults);
    }
    
    /**
     * Xifrat eficient en memòria per a fitxers grans utilitzant agrupacions de flux.
     * 
     * @param data Les dades a xifrar
     * @param publicKey La clau pública
     * @param blockSize La mida del bloc
     * @param modulusSize La mida del mòdul
     * @param granularity La granularitat de les tasques
     * @return Les dades xifrades
     */
    private byte[] encryptWithBatching(byte[] data, RSAPublicKey publicKey, 
                                      int blockSize, int modulusSize, 
                                      ConcurrencyManager.TaskGranularity granularity) {
        int totalBlocks = (data.length + blockSize - 1) / blockSize;
        int batchSize = concurrencyManager.getConfig().getBatchSize(totalBlocks);
        
        List<EncryptedBlock> allResults = new ArrayList<>();
        
        // Processar en agrupacions per gestionar la memòria
        for (int batchStart = 0; batchStart < totalBlocks; batchStart += batchSize) {
            int batchEnd = Math.min(batchStart + batchSize, totalBlocks);
            int dataStart = batchStart * blockSize;
            int dataEnd = Math.min(batchEnd * blockSize, data.length);
            
            byte[] batchData = new byte[dataEnd - dataStart];
            System.arraycopy(data, dataStart, batchData, 0, batchData.length);
            
            // Processar aquesta agrupació amb paral·lelització òptima
            List<EncryptedBlock> batchResults = encryptBatch(batchData, publicKey, blockSize, modulusSize, granularity);
            allResults.addAll(batchResults);
        }
        
        return combineBlocksWithSizes(allResults);
    }
    
    /**
     * Xifra una sola agrupació de dades amb granularitat òptima de tasques.
     * 
     * @param batchData Les dades de l'agrupació
     * @param publicKey La clau pública
     * @param blockSize La mida del bloc
     * @param modulusSize La mida del mòdul
     * @param granularity La granularitat de les tasques
     * @return Els blocs xifrats
     */
    private List<EncryptedBlock> encryptBatch(byte[] batchData, RSAPublicKey publicKey, 
                                             int blockSize, int modulusSize, 
                                             ConcurrencyManager.TaskGranularity granularity) {
        List<ForkJoinTask<List<EncryptedBlock>>> tasks = new ArrayList<>();
        
        for (int i = 0; i < batchData.length; i += blockSize * granularity.blocksPerTask) {
            int endPos = Math.min(i + blockSize * granularity.blocksPerTask, batchData.length);
            byte[] taskData = new byte[endPos - i];
            System.arraycopy(batchData, i, taskData, 0, taskData.length);
            
            tasks.add(new BatchedEncryptTask(taskData, publicKey, modulusSize, blockSize));
        }
        
        List<List<EncryptedBlock>> batchResults = concurrencyManager.submitParallelTasks(tasks);
        
        List<EncryptedBlock> results = new ArrayList<>();
        for (List<EncryptedBlock> batch : batchResults) {
            results.addAll(batch);
        }
        
        return results;
    }
    
    /**
     * Desxifrat optimitzat amb agrupació intel·ligent de tasques.
     * 
     * @param blockInfos La informació dels blocs xifrats
     * @param privateKey La clau privada
     * @param granularity La granularitat de les tasques
     * @return Les dades desxifrades
     */
    private byte[] decryptWithOptimalTasks(List<EncryptedBlockInfo> blockInfos, 
                                          RSAPrivateKey privateKey,
                                          ConcurrencyManager.TaskGranularity granularity) {
        List<ForkJoinTask<List<byte[]>>> tasks = new ArrayList<>();
        
        // Crear tasques que processen múltiples blocs cadascuna
        for (int i = 0; i < blockInfos.size(); i += granularity.blocksPerTask) {
            int endIndex = Math.min(i + granularity.blocksPerTask, blockInfos.size());
            List<EncryptedBlockInfo> taskBlocks = blockInfos.subList(i, endIndex);
            
            tasks.add(new BatchedDecryptTask(taskBlocks, privateKey));
        }
        
        // Enviar i recollir resultats utilitzant ConcurrencyManager
        List<List<byte[]>> batchResults = concurrencyManager.submitParallelTasks(tasks);
        
        // Aplanar resultats
        List<byte[]> allResults = new ArrayList<>();
        for (List<byte[]> batch : batchResults) {
            allResults.addAll(batch);
        }
        
        return combineBlocksSimple(allResults);
    }
    
    /**
     * Desxifrat eficient en memòria per a fitxers grans.
     * 
     * @param blockInfos La informació dels blocs xifrats
     * @param privateKey La clau privada
     * @param granularity La granularitat de les tasques
     * @return Les dades desxifrades
     */
    private byte[] decryptWithBatching(List<EncryptedBlockInfo> blockInfos, 
                                      RSAPrivateKey privateKey,
                                      ConcurrencyManager.TaskGranularity granularity) {
        int batchSize = concurrencyManager.getConfig().getBatchSize(blockInfos.size());
        List<byte[]> allResults = new ArrayList<>();
        
        // Processar en agrupacions per gestionar la memòria
        for (int batchStart = 0; batchStart < blockInfos.size(); batchStart += batchSize) {
            int batchEnd = Math.min(batchStart + batchSize, blockInfos.size());
            List<EncryptedBlockInfo> batchBlocks = blockInfos.subList(batchStart, batchEnd);
            
            List<byte[]> batchResults = decryptBatch(batchBlocks, privateKey, granularity);
            allResults.addAll(batchResults);
        }
        
        return combineBlocksSimple(allResults);
    }
    
    /**
     * Decrypts a single batch of blocks with optimal task granularity
     */
    private List<byte[]> decryptBatch(List<EncryptedBlockInfo> batchBlocks, 
                                     RSAPrivateKey privateKey,
                                     ConcurrencyManager.TaskGranularity granularity) {
        List<ForkJoinTask<List<byte[]>>> tasks = new ArrayList<>();
        
        for (int i = 0; i < batchBlocks.size(); i += granularity.blocksPerTask) {
            int endIndex = Math.min(i + granularity.blocksPerTask, batchBlocks.size());
            List<EncryptedBlockInfo> taskBlocks = batchBlocks.subList(i, endIndex);
            
            tasks.add(new BatchedDecryptTask(taskBlocks, privateKey));
        }
        
        List<List<byte[]>> batchResults = concurrencyManager.submitParallelTasks(tasks);
        
        List<byte[]> results = new ArrayList<>();
        for (List<byte[]> batch : batchResults) {
            results.addAll(batch);
        }
        
        return results;
    }
    
    /**
     * Analitza les dades xifrades en estructures d'informació de blocs.
     * 
     * @param encryptedData Les dades xifrades a analitzar
     * @return Una llista amb la informació dels blocs
     */
    private List<EncryptedBlockInfo> parseEncryptedBlocks(byte[] encryptedData) {
        List<EncryptedBlockInfo> blockInfos = new ArrayList<>();
        
        try (ByteArrayInputStream bais = new ByteArrayInputStream(encryptedData);
             DataInputStream dis = new DataInputStream(bais)) {
            
            while (dis.available() > 0) {
                int encryptedBlockLength = dis.readInt();
                int originalBlockSize = dis.readInt();
                byte[] encryptedBlock = new byte[encryptedBlockLength];
                dis.readFully(encryptedBlock);
                
                blockInfos.add(new EncryptedBlockInfo(encryptedBlock, originalBlockSize));
            }
        } catch (IOException e) {
            throw new RuntimeException("Error en analitzar les dades xifrades", e);
        }
        
        return blockInfos;
    }
    
    /**
     * Calcula la mida màxima del bloc per al xifrat RSA.
     * 
     * @param n El mòdul RSA
     * @return La mida màxima del bloc en bytes
     */
    private int getMaxBlockSize(BigInteger n) {
        return (n.bitLength() - 1) / 8;
    }
    
    /**
     * Calcula la mida del bloc xifrat.
     * 
     * @param n El mòdul RSA
     * @return La mida del bloc xifrat en bytes
     */
    private int getEncryptedBlockSize(BigInteger n) {
        return (n.bitLength() + 7) / 8;
    }
    
    /**
     * Calcula la mida del mòdul en bytes.
     * 
     * @param n El mòdul RSA
     * @return La mida del mòdul en bytes
     */
    private int getModulusSize(BigInteger n) {
        return (n.bitLength() + 7) / 8;
    }
    
    private byte[] padToModulusSize(BigInteger value, int modulusSize) {
        byte[] bytes = value.toByteArray();
        
        // If already correct size, return as-is
        if (bytes.length == modulusSize) {
            return bytes;
        }
        
        // If too long (sign bit), remove leading zero
        if (bytes.length == modulusSize + 1 && bytes[0] == 0) {
            byte[] result = new byte[modulusSize];
            System.arraycopy(bytes, 1, result, 0, modulusSize);
            return result;
        }
        
        // If too short, pad with leading zeros
        if (bytes.length < modulusSize) {
            byte[] result = new byte[modulusSize];
            System.arraycopy(bytes, 0, result, modulusSize - bytes.length, bytes.length);
            return result;
        }
        
        throw new IllegalArgumentException("Encrypted value exceeds modulus size");
    }
    
    private byte[] combineBlocks(List<byte[]> blocks) {
        int totalLength = blocks.stream().mapToInt(block -> block.length).sum() + blocks.size() * 4;
        byte[] result = new byte[totalLength];
        int offset = 0;
        
        for (byte[] block : blocks) {
            System.arraycopy(intToBytes(block.length), 0, result, offset, 4);
            offset += 4;
            System.arraycopy(block, 0, result, offset, block.length);
            offset += block.length;
        }
        
        return result;
    }
    
    private byte[] combineBlocksSimple(List<byte[]> blocks) {
        int totalLength = blocks.stream().mapToInt(block -> block.length).sum();
        byte[] result = new byte[totalLength];
        int offset = 0;
        
        for (byte[] block : blocks) {
            System.arraycopy(block, 0, result, offset, block.length);
            offset += block.length;
        }
        
        return result;
    }
    
    private byte[] intToBytes(int value) {
        return new byte[] {
            (byte) (value >>> 24),
            (byte) (value >>> 16),
            (byte) (value >>> 8),
            (byte) value
        };
    }
    
    private byte[] restoreBlockSize(BigInteger decrypted, int originalSize) {
        byte[] bytes = decrypted.toByteArray();
        
        // If already correct size, return as-is
        if (bytes.length == originalSize) {
            return bytes;
        }
        
        // If too long (sign bit), remove leading zero
        if (bytes.length == originalSize + 1 && bytes[0] == 0) {
            byte[] result = new byte[originalSize];
            System.arraycopy(bytes, 1, result, 0, originalSize);
            return result;
        }
        
        // If too short (leading zeros stripped), pad with zeros
        if (bytes.length < originalSize) {
            byte[] result = new byte[originalSize];
            System.arraycopy(bytes, 0, result, originalSize - bytes.length, bytes.length);
            return result;
        }
        
        // If significantly larger, truncate (shouldn't happen in normal operation)
        byte[] result = new byte[originalSize];
        System.arraycopy(bytes, bytes.length - originalSize, result, 0, originalSize);
        return result;
    }
    
    private byte[] combineBlocksWithSizes(List<EncryptedBlock> blocks) {
        int totalLength = blocks.stream().mapToInt(block -> block.encryptedData.length + 8).sum(); // 8 = 4+4 bytes headers
        byte[] result = new byte[totalLength];
        int offset = 0;
        
        for (EncryptedBlock block : blocks) {
            // Write encrypted block length
            System.arraycopy(intToBytes(block.encryptedData.length), 0, result, offset, 4);
            offset += 4;
            // Write original block size
            System.arraycopy(intToBytes(block.originalSize), 0, result, offset, 4);
            offset += 4;
            // Write encrypted data
            System.arraycopy(block.encryptedData, 0, result, offset, block.encryptedData.length);
            offset += block.encryptedData.length;
        }
        
        return result;
    }
    
    public void shutdown() {
        // ConcurrencyManager handles shutdown globally
        // Individual RSAEngine instances don't need to shutdown shared resources
    }
    
    /**
     * Classe auxiliar per emmagatzemar un bloc amb la seva mida original.
     */
    private static class EncryptedBlock {
        final byte[] encryptedData;
        final int originalSize;
        
        EncryptedBlock(byte[] encryptedData, int originalSize) {
            this.encryptedData = encryptedData;
            this.originalSize = originalSize;
        }
    }
    
    /**
     * Informació sobre un bloc xifrat.
     */
    private static class EncryptedBlockInfo {
        final byte[] encryptedData;
        final int originalSize;
        
        EncryptedBlockInfo(byte[] encryptedData, int originalSize) {
            this.encryptedData = encryptedData;
            this.originalSize = originalSize;
        }
    }
    
    /**
     * Tasca de xifrat en agrupacions que processa múltiples blocs.
     */
    private static class BatchedEncryptTask extends RecursiveTask<List<EncryptedBlock>> {
        private final byte[] data;
        private final RSAPublicKey publicKey;
        private final int modulusSize;
        private final int blockSize;
        
        public BatchedEncryptTask(byte[] data, RSAPublicKey publicKey, int modulusSize, int blockSize) {
            this.data = data;
            this.publicKey = publicKey;
            this.modulusSize = modulusSize;
            this.blockSize = blockSize;
        }
        
        @Override
        protected List<EncryptedBlock> compute() {
            List<EncryptedBlock> results = new ArrayList<>();
            
            for (int i = 0; i < data.length; i += blockSize) {
                int currentBlockSize = Math.min(blockSize, data.length - i);
                byte[] block = new byte[currentBlockSize];
                System.arraycopy(data, i, block, 0, currentBlockSize);
                
                BigInteger message = new BigInteger(1, block);
                BigInteger encrypted = message.modPow(publicKey.getE(), publicKey.getN());
                
                byte[] encryptedBytes = padToModulusSize(encrypted, modulusSize);
                results.add(new EncryptedBlock(encryptedBytes, currentBlockSize));
            }
            
            return results;
        }
        
        private byte[] padToModulusSize(BigInteger value, int modulusSize) {
            byte[] bytes = value.toByteArray();
            
            if (bytes.length == modulusSize) {
                return bytes;
            }
            
            if (bytes.length == modulusSize + 1 && bytes[0] == 0) {
                byte[] result = new byte[modulusSize];
                System.arraycopy(bytes, 1, result, 0, modulusSize);
                return result;
            }
            
            if (bytes.length < modulusSize) {
                byte[] result = new byte[modulusSize];
                System.arraycopy(bytes, 0, result, modulusSize - bytes.length, bytes.length);
                return result;
            }
            
            throw new IllegalArgumentException("Encrypted value exceeds modulus size");
        }
    }
    
    /**
     * Tasca de desxifrat en agrupacions que processa múltiples blocs.
     */
    private static class BatchedDecryptTask extends RecursiveTask<List<byte[]>> {
        private final List<EncryptedBlockInfo> blockInfos;
        private final RSAPrivateKey privateKey;
        
        public BatchedDecryptTask(List<EncryptedBlockInfo> blockInfos, RSAPrivateKey privateKey) {
            this.blockInfos = blockInfos;
            this.privateKey = privateKey;
        }
        
        @Override
        protected List<byte[]> compute() {
            List<byte[]> results = new ArrayList<>();
            
            for (EncryptedBlockInfo blockInfo : blockInfos) {
                BigInteger encrypted = new BigInteger(1, blockInfo.encryptedData);
                BigInteger decrypted = encrypted.modPow(privateKey.getD(), privateKey.getN());
                
                byte[] decryptedBytes = restoreBlockSize(decrypted, blockInfo.originalSize);
                results.add(decryptedBytes);
            }
            
            return results;
        }
        
        private byte[] restoreBlockSize(BigInteger decrypted, int originalSize) {
            byte[] bytes = decrypted.toByteArray();
            
            if (bytes.length == originalSize) {
                return bytes;
            }
            
            if (bytes.length == originalSize + 1 && bytes[0] == 0) {
                byte[] result = new byte[originalSize];
                System.arraycopy(bytes, 1, result, 0, originalSize);
                return result;
            }
            
            if (bytes.length < originalSize) {
                byte[] result = new byte[originalSize];
                System.arraycopy(bytes, 0, result, originalSize - bytes.length, bytes.length);
                return result;
            }
            
            byte[] result = new byte[originalSize];
            System.arraycopy(bytes, bytes.length - originalSize, result, 0, originalSize);
            return result;
        }
    }
}