# RSA Compression–Encryption Pipeline (Java + Swing, MVC + Adaptive Concurrency)

A compact, teaching-oriented Java desktop app that **compresses and encrypts files** in a single pipeline: **Huffman** or **LZW** compression → **RSA public-key** block encryption → optional **Base64** packaging. It’s built with a clean **Model–View–Controller** architecture, a robust **key store**, and an adaptive **ConcurrencyManager** that parallelizes RSA over multi-core systems without blowing up memory.&#x20;

> The project report (Catalan) details the crypto, compression, MVC design, and the adaptive parallelization strategy.&#x20;

---

## Features

* **End-to-end pipeline**

  * Pick **Huffman** or **LZW**; compress first, then encrypt block-by-block with RSA; optionally export **Base64** for text-safe transport.&#x20;
* **From-scratch RSA engine**

  * Keygen (secure primes, `e = 65537`), block encryption/decryption with **BigInteger.modPow**, metadata per block to reconstruct originals.&#x20;
* **Adaptive parallel RSA**

  * `ConcurrencyManager` decides **if/when** to parallelize, sizes tasks, and **batches** huge files to cap memory use; dedicated **ForkJoinPool** keeps the UI smooth.&#x20;
* **Reliable persistence & integrity**

  * Private keys protected with **AES-256**, **SHA-256** checksums across data flows, and support for **combined** (`.key`) or **split** (`.pub`/`.priv`) key formats.&#x20;
* **Swing GUI (MVC)**

  * Real-time progress, performance metrics, event log, and centralized key management; decoupled with an **Observer**-style notifier.&#x20;

---


## Architecture (MVC + events)

```
View (Swing)
  └─ Panels for pipeline control, key mgmt, metrics, logs
        ↑ async updates via EncryptionNotifier (Observer)
Controller
  └─ Orchestrates compress → encrypt → encode; handles errors
        ↓ dispatches background jobs to crypto pool
Model
  ├─ RSAEngine / RSAKeyPair / PrimeGenerator
  ├─ SimpleHuffmanCompression / LZWCompression
  ├─ Base64Utils
  ├─ ConcurrencyManager (ForkJoin + batching + thresholds)
  └─ Key storage (AES-256 protected, SHA-256 integrity)
```

The **Observer** notifier streams progress/errors without coupling the View to crypto/compression internals; concurrency lives in a dedicated pool so the EDT stays responsive.&#x20;

---

## Algorithms & complexity 

* **Huffman**: count→heap→tree→codes; **O(n)** time overall, **O(n)** space for output + constant-bounded side structures.&#x20;
* **LZW**: dictionary-based, hash-map lookups; typically **O(n)** time; dictionary capped (\~65,536 entries). (Current output uses fixed 32-bit codes for simplicity.)&#x20;
* **RSA (per block)**: modular exponentiation with `modPow`; overall ≈ **O(B · k³)** bit-ops with classic multiplication, where **B** blocks ≈ `ceil(Nbytes / (k/8 − 1))`. Public-key encrypt (small `e`) is faster than private-key decrypt (large `d`).&#x20;

---

## Adaptive parallelism

* **Should we parallelize?** `ConcurrencyManager.shouldUseParallel(size, key)` avoids threads for tiny files/low B to prevent overhead regressions.&#x20;
* **Right task size.** It computes **blocksPerTask** and **task count** (≈ 2–3 tasks/core) to minimize scheduling and maximize CPU use.&#x20;
* **Batch the monsters.** For huge B, it runs **in waves** (e.g., 1,000 blocks at a time) to cap memory and GC pressure.&#x20;
* **Low contention.** Tasks touch **disjoint block ranges**; only final concatenation is serialized and negligible vs. `modPow`. Near-linear scaling on multi-core in large files.&#x20;

---

## Security notes

* Keys: generated with **secure primes**, stored encrypted (**AES-256**), integrity by **SHA-256**.&#x20;
* Block format: educational **fixed-block** scheme with lengths and metadata to reassemble streams. For production, prefer standardized padding/encoding (**PKCS#1 OAEP**) and established container formats; these are listed as future improvements in the report.&#x20;

---

## Key classes (what they do)

| Class / File                                | Role                                                                                 |
| ------------------------------------------- | ------------------------------------------------------------------------------------ |
| `RSAEngine`, `RSAKeyPair`, `PrimeGenerator` | Keygen, block RSA encrypt/decrypt, secure prime generation.                          |
| `SimpleHuffmanCompression`                  | Frequency table → Huffman tree → prefix codes; header + bitstream.                   |
| `LZWCompression`                            | Streaming LZW with capped dictionary; fixed 32-bit codes output.                     |
| `Base64Utils`                               | Optional Base64 wrap/unwrap of ciphertext.                                           |
| `ConcurrencyManager`                        | Decides parallelization, sizes tasks, handles batching on a dedicated ForkJoinPool.  |
| `EncryptionNotifier` (Observer)             | Pub/sub progress, errors, completion to keep the UI decoupled.                       |

---

## Further reading

* Project report: **“Pipeline de compressió–encriptació d’arxius amb clau pública RSA”** — theory, algorithms, MVC, concurrency, and metrics.&#x20;

---


## Credits

**Dylan Canning Garcia** — design & implementation; coursework project, UIB.&#x20;

---

### Citation

> Canning Garcia, D. *RSA Compression–Encryption Pipeline (Java, MVC + Adaptive Concurrency).* Code and report, 2025.&#x20;
