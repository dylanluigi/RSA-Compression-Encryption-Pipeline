package model.data;

import java.io.Serializable;

/**
 * Classe que emmagatzema mètriques de rendiment per a operacions de processament.
 * Inclou temps de compressió, xifrat, desxifrat i informació sobre paral·lelització.
 * 
 * @author Dylan Luigi Canning Garcia
 */
public class ProcessingMetrics implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private final long compressionTime;
    private final long encryptionTime;
    private final long decompressionTime;
    private final long decryptionTime;
    private final long keyGenerationTime;
    private final long totalProcessingTime;
    private final int threadsUsed;
    private final boolean parallelProcessing;
    private final String processingMode;
    
    /**
     * Constructor privat que utilitza el patró Builder.
     * 
     * @param builder El builder amb les mètriques configurades
     */
    private ProcessingMetrics(Builder builder) {
        this.compressionTime = builder.compressionTime;
        this.encryptionTime = builder.encryptionTime;
        this.decompressionTime = builder.decompressionTime;
        this.decryptionTime = builder.decryptionTime;
        this.keyGenerationTime = builder.keyGenerationTime;
        this.totalProcessingTime = builder.totalProcessingTime;
        this.threadsUsed = builder.threadsUsed;
        this.parallelProcessing = builder.parallelProcessing;
        this.processingMode = builder.processingMode;
    }
    
    /**
     * Obté el temps de compressió.
     * 
     * @return El temps de compressió en mil·lisegons
     */
    public long getCompressionTime() {
        return compressionTime;
    }
    
    /**
     * Obté el temps de xifrat.
     * 
     * @return El temps de xifrat en mil·lisegons
     */
    public long getEncryptionTime() {
        return encryptionTime;
    }
    
    /**
     * Obté el temps de descompressió.
     * 
     * @return El temps de descompressió en mil·lisegons
     */
    public long getDecompressionTime() {
        return decompressionTime;
    }
    
    /**
     * Obté el temps de desxifrat.
     * 
     * @return El temps de desxifrat en mil·lisegons
     */
    public long getDecryptionTime() {
        return decryptionTime;
    }
    
    /**
     * Obté el temps de generació de claus.
     * 
     * @return El temps de generació de claus en mil·lisegons
     */
    public long getKeyGenerationTime() {
        return keyGenerationTime;
    }
    
    /**
     * Obté el temps total de processament.
     * 
     * @return El temps total de processament en mil·lisegons
     */
    public long getTotalProcessingTime() {
        return totalProcessingTime;
    }
    
    /**
     * Obté el nombre de fils utilitzats.
     * 
     * @return El nombre de fils utilitzats
     */
    public int getThreadsUsed() {
        return threadsUsed;
    }
    
    /**
     * Indica si s'ha utilitzat processament paral·lel.
     * 
     * @return true si s'ha utilitzat processament paral·lel
     */
    public boolean isParallelProcessing() {
        return parallelProcessing;
    }
    
    /**
     * Obté el mode de processament utilitzat.
     * 
     * @return El mode de processament
     */
    public String getProcessingMode() {
        return processingMode;
    }
    
    /**
     * Calcula el rendiment en MB/s basant-se en la mida de les dades i el temps total.
     * 
     * @param dataSize La mida de les dades en bytes
     * @return El rendiment en MB/s
     */
    public double getThroughputMBps(long dataSize) {
        if (totalProcessingTime == 0) return 0;
        return (dataSize / 1024.0 / 1024.0) / (totalProcessingTime / 1000.0);
    }
    
    @Override
    public String toString() {
        return String.format("ProcessingMetrics{" +
                           "compression=%dms, " +
                           "encryption=%dms, " +
                           "total=%dms, " +
                           "threads=%d, " +
                           "parallel=%s, " +
                           "mode='%s'}", 
                           compressionTime, encryptionTime, totalProcessingTime,
                           threadsUsed, parallelProcessing, processingMode);
    }
    
    /**
     * Classe Builder per construir instàncies de ProcessingMetrics.
     */
    public static class Builder {
        private long compressionTime = 0;
        private long encryptionTime = 0;
        private long decompressionTime = 0;
        private long decryptionTime = 0;
        private long keyGenerationTime = 0;
        private long totalProcessingTime = 0;
        private int threadsUsed = 1;
        private boolean parallelProcessing = false;
        private String processingMode = "Sequential";
        
        public Builder compressionTime(long time) {
            this.compressionTime = time;
            return this;
        }
        
        public Builder encryptionTime(long time) {
            this.encryptionTime = time;
            return this;
        }
        
        public Builder decompressionTime(long time) {
            this.decompressionTime = time;
            return this;
        }
        
        public Builder decryptionTime(long time) {
            this.decryptionTime = time;
            return this;
        }
        
        public Builder keyGenerationTime(long time) {
            this.keyGenerationTime = time;
            return this;
        }
        
        public Builder totalProcessingTime(long time) {
            this.totalProcessingTime = time;
            return this;
        }
        
        public Builder threadsUsed(int threads) {
            this.threadsUsed = threads;
            return this;
        }
        
        public Builder parallelProcessing(boolean parallel) {
            this.parallelProcessing = parallel;
            return this;
        }
        
        public Builder processingMode(String mode) {
            this.processingMode = mode;
            return this;
        }
        
        public ProcessingMetrics build() {
            return new ProcessingMetrics(this);
        }
    }
}