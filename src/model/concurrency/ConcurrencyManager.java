package model.concurrency;

import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.ForkJoinTask;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.List;
import java.util.ArrayList;
import java.util.function.Supplier;

/**
 * Gestor unificat de concurrència per al sistema de xifrat RSA.
 * Elimina la competència de recursos i proporciona paral·lelització adaptativa.
 * 
 * @author Dylan Luigi Canning Garcia
 */
public class ConcurrencyManager {
    private static volatile ConcurrencyManager instance;
    private final ForkJoinPool cryptoPool;
    private final ConcurrencyConfig config;
    
    private ConcurrencyManager() {
        this.config = new ConcurrencyConfig();
        this.cryptoPool = createOptimalCryptoPool();
    }
    
    public static ConcurrencyManager getInstance() {
        if (instance == null) {
            synchronized (ConcurrencyManager.class) {
                if (instance == null) {
                    instance = new ConcurrencyManager();
                }
            }
        }
        return instance;
    }
    
    /**
     * Crea un ForkJoinPool configurat de manera òptima per a operacions criptogràfiques.
     * 
     * @return El pool de fils configurat
     */
    private ForkJoinPool createOptimalCryptoPool() {
        int parallelism = config.getOptimalParallelism();
        
        return new ForkJoinPool(
            parallelism,
            ForkJoinPool.defaultForkJoinWorkerThreadFactory,
            (thread, exception) -> {
                System.err.println("Uncaught exception in crypto thread: " + exception.getMessage());
                exception.printStackTrace();
            },
            true // async mode for better throughput
        );
    }
    
    /**
     * Envia una operació d'alt nivell (com el xifrat de fitxers) de manera asíncrona.
     * 
     * @param operation L'operació a executar
     * @return Un CompletableFuture que representa l'operació
     */
    public CompletableFuture<Void> submitOperation(Runnable operation) {
        return CompletableFuture.runAsync(operation, cryptoPool);
    }
    
    /**
     * Envia una operació d'alt nivell amb resultat.
     * 
     * @param operation L'operació a executar que retorna un resultat
     * @return Un CompletableFuture amb el resultat de l'operació
     */
    public <T> CompletableFuture<T> submitOperation(Supplier<T> operation) {
        return CompletableFuture.supplyAsync(operation, cryptoPool);
    }
    
    /**
     * Envia tasques paral·leles i recull els resultats de manera eficient.
     * 
     * @param tasks La llista de tasques a executar
     * @return Una llista amb els resultats de les tasques
     */
    public <T> List<T> submitParallelTasks(List<ForkJoinTask<T>> tasks) {
        // Enviar totes les tasques primer per a paral·lelisme real
        List<ForkJoinTask<T>> submittedTasks = new ArrayList<>(tasks.size());
        for (ForkJoinTask<T> task : tasks) {
            submittedTasks.add(cryptoPool.submit(task));
        }
        
        // Recollir resultats
        List<T> results = new ArrayList<>(tasks.size());
        for (ForkJoinTask<T> task : submittedTasks) {
            try {
                results.add(task.join());
            } catch (Exception e) {
                throw new RuntimeException("Tasca paral·lela fallida", e);
            }
        }
        
        return results;
    }
    
    /**
     * Determina si s'ha d'utilitzar paral·lelització basant-se en la mida de les dades i l'estat del sistema.
     * 
     * @param dataSize La mida de les dades
     * @param keySize La mida de la clau
     * @return true si s'ha d'utilitzar paral·lelització
     */
    public boolean shouldUseParallel(int dataSize, int keySize) {
        return config.shouldUseParallel(dataSize, keySize);
    }
    
    /**
     * Calcula la granularitat òptima de les tasques per a una mida de dades donada.
     * 
     * @param totalBlocks El nombre total de blocs
     * @param blockSize La mida del bloc
     * @return La granularitat òptima de les tasques
     */
    public TaskGranularity calculateOptimalGranularity(int totalBlocks, int blockSize) {
        return config.calculateOptimalGranularity(totalBlocks, blockSize);
    }
    
    /**
     * Processa conjunts de dades grans en agrupacions per gestionar l'ús de memòria.
     * 
     * @param data Les dades a processar
     * @param batchSize La mida de l'agrupació
     * @param processor La funció processadora
     * @return Els resultats processats
     */
    public <T, R> List<R> processInBatches(List<T> data, int batchSize, 
                                          java.util.function.Function<List<T>, List<R>> processor) {
        List<R> results = new ArrayList<>();
        
        for (int i = 0; i < data.size(); i += batchSize) {
            int endIndex = Math.min(i + batchSize, data.size());
            List<T> batch = data.subList(i, endIndex);
            
            List<R> batchResults = processor.apply(batch);
            results.addAll(batchResults);
        }
        
        return results;
    }
    
    /**
     * Obté el pool de fils criptogràfics compartit per a l'enviament directe de tasques.
     * 
     * @return El pool de fils criptogràfics
     */
    public ForkJoinPool getCryptoPool() {
        return cryptoPool;
    }
    
    /**
     * Obté la configuració de concurrència.
     * 
     * @return La configuració de concurrència
     */
    public ConcurrencyConfig getConfig() {
        return config;
    }
    
    /**
     * Tancament ordenat amb neteja adequada dels recursos.
     */
    public void shutdown() {
        try {
            cryptoPool.shutdown();
            if (!cryptoPool.awaitTermination(30, TimeUnit.SECONDS)) {
                System.err.println("Crypto pool did not terminate gracefully, forcing shutdown");
                cryptoPool.shutdownNow();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            cryptoPool.shutdownNow();
        }
    }
    
    /**
     * Classe interna per mantenir la configuració de granularitat de les tasques.
     */
    public static class TaskGranularity {
        public final int blocksPerTask;
        public final int optimalTaskCount;
        public final boolean useBatching;
        
        public TaskGranularity(int blocksPerTask, int optimalTaskCount, boolean useBatching) {
            this.blocksPerTask = blocksPerTask;
            this.optimalTaskCount = optimalTaskCount;
            this.useBatching = useBatching;
        }
    }
}