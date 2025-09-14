package model.concurrency;

/**
 * Classe de configuració per al comportament adaptatiu de concurrència.
 * Gestiona la configuració òptima de paral·lelització basada en les
 * característiques del sistema i les dades.
 * 
 * @author Dylan Luigi Canning Garcia
 */
public class ConcurrencyConfig {
    private final int availableProcessors;
    private final long availableMemory;
    
    // Constants de configuració
    private static final int MIN_BLOCKS_FOR_PARALLEL = 4;
    private static final int MIN_DATA_SIZE_FOR_PARALLEL = 512; // bytes
    private static final int MAX_TASKS_PER_CORE = 3;
    private static final int LARGE_FILE_THRESHOLD = 10 * 1024 * 1024; // 10MB
    private static final int BATCH_SIZE_LARGE_FILES = 1000; // blocks per batch
    
    public ConcurrencyConfig() {
        this.availableProcessors = Runtime.getRuntime().availableProcessors();
        this.availableMemory = Runtime.getRuntime().maxMemory();
    }
    
    /**
     * Determina el nivell òptim de paral·lelisme per a operacions criptogràfiques.
     * 
     * @return El nombre òptim de fils per a operacions criptogràfiques
     */
    public int getOptimalParallelism() {
        // Per a treball criptogràfic intensiu de CPU, l'òptim sol ser nuclis + 1
        return Math.max(2, availableProcessors + 1);
    }
    
    /**
     * Decideix si s'ha d'utilitzar processament paral·lel basant-se en les característiques de les dades.
     * 
     * @param dataSize La mida de les dades en bytes
     * @param keySize La mida de la clau en bits
     * @return true si s'ha d'utilitzar processament paral·lel
     */
    public boolean shouldUseParallel(int dataSize, int keySize) {
        // No paral·lelitzar conjunts de dades molt petits
        if (dataSize < MIN_DATA_SIZE_FOR_PARALLEL) {
            return false;
        }
        
        // Calcular la mida del bloc i el nombre de blocs
        int blockSize = getMaxBlockSize(keySize);
        int totalBlocks = (dataSize + blockSize - 1) / blockSize;
        
        // Es necessiten blocs mínims per fer que la paral·lelització valgui la pena
        if (totalBlocks < MIN_BLOCKS_FOR_PARALLEL) {
            return false;
        }
        
        // Considerar la càrrega del sistema - si tenim molt pocs nuclis, ser més conservador
        if (availableProcessors <= 2 && dataSize < 4096) {
            return false;
        }
        
        return true;
    }
    
    /**
     * Calcula la granularitat òptima de les tasques per equilibrar la sobrecàrrega vs paral·lelisme.
     * 
     * @param totalBlocks El nombre total de blocs
     * @param blockSize La mida de cada bloc
     * @return La granularitat òptima de les tasques
     */
    public ConcurrencyManager.TaskGranularity calculateOptimalGranularity(int totalBlocks, int blockSize) {
        // Objectiu: crear 2-3 tasques per nucli disponible per a un bon equilibri de càrrega
        int targetTaskCount = availableProcessors * MAX_TASKS_PER_CORE;
        
        // Però no crear massa tasques petites
        int minBlocksPerTask = Math.max(1, MIN_BLOCKS_FOR_PARALLEL / 2);
        
        // Calcular blocs per tasca
        int blocksPerTask = Math.max(minBlocksPerTask, totalBlocks / targetTaskCount);
        
        // Recalcular el nombre real de tasques
        int actualTaskCount = (totalBlocks + blocksPerTask - 1) / blocksPerTask;
        
        // Determinar si s'ha d'utilitzar agrupació per a fitxers grans
        boolean useBatching = shouldUseBatching(totalBlocks, blockSize);
        
        return new ConcurrencyManager.TaskGranularity(blocksPerTask, actualTaskCount, useBatching);
    }
    
    /**
     * Determina si s'ha d'utilitzar agrupació per a la gestió de memòria.
     * 
     * @param totalBlocks El nombre total de blocs
     * @param blockSize La mida de cada bloc
     * @return true si s'ha d'utilitzar agrupació
     */
    private boolean shouldUseBatching(int totalBlocks, int blockSize) {
        // Utilitzar agrupació per a fitxers grans per gestionar l'ús de memòria
        long estimatedMemoryUsage = (long) totalBlocks * blockSize * 3; // estimació aproximada
        long totalDataSize = (long) totalBlocks * blockSize;
        
        return totalDataSize > LARGE_FILE_THRESHOLD || 
               estimatedMemoryUsage > (availableMemory / 4); // No utilitzar més del 25% de la memòria disponible
    }
    
    /**
     * Obté la mida d'agrupació per al processament de fitxers grans.
     * 
     * @param totalBlocks El nombre total de blocs
     * @return La mida d'agrupació òptima
     */
    public int getBatchSize(int totalBlocks) {
        if (totalBlocks <= BATCH_SIZE_LARGE_FILES) {
            return totalBlocks;
        }
        
        // Per a fitxers molt grans, processar en agrupacions més petites
        return Math.min(BATCH_SIZE_LARGE_FILES, Math.max(100, totalBlocks / 10));
    }
    
    /**
     * Calcula la mida màxima del bloc per a una mida de clau donada (mateixa lògica que RSAEngine).
     * 
     * @param keySize La mida de la clau en bits
     * @return La mida màxima del bloc en bytes
     */
    private int getMaxBlockSize(int keySize) {
        // Per a RSA, la mida màxima del bloc és (mida de clau en bits - 1) / 8
        return (keySize - 1) / 8;
    }
    
    /**
     * Obté la informació actual del sistema per al monitoratge.
     * 
     * @return La informació del sistema
     */
    public SystemInfo getSystemInfo() {
        return new SystemInfo(
            availableProcessors,
            availableMemory,
            Runtime.getRuntime().freeMemory(),
            getOptimalParallelism()
        );
    }
    
    /**
     * Contenidor d'informació del sistema.
     */
    public static class SystemInfo {
        public final int availableProcessors;
        public final long maxMemory;
        public final long freeMemory;
        public final int optimalParallelism;
        
        public SystemInfo(int availableProcessors, long maxMemory, long freeMemory, int optimalParallelism) {
            this.availableProcessors = availableProcessors;
            this.maxMemory = maxMemory;
            this.freeMemory = freeMemory;
            this.optimalParallelism = optimalParallelism;
        }
        
        @Override
        public String toString() {
            return String.format("SystemInfo{processors=%d, maxMemory=%dMB, freeMemory=%dMB, optimalParallelism=%d}",
                availableProcessors, maxMemory / (1024 * 1024), freeMemory / (1024 * 1024), optimalParallelism);
        }
    }
}