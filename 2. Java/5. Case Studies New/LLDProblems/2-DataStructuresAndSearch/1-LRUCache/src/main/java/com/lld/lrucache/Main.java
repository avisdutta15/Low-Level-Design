package com.lld.lrucache;

// Launcher -- run individual version Main classes directly:
//   v1_basic_eviction   >  Basic Cache + Eviction (no TTL)
//   v2_ttl_lazy         >  + TTL with lazy eviction (dead weight problem)
//   v3_ttl_pq_purge     >  + PQ purge on put (dead weight fix, ghost entries)
//   v4_thread_safe      >  + ReentrantLock + background sweep
//   v5_generics         >  + Generics Cache<K, V>
public class Main {
    public static void main(String[] args) throws Exception {
        com.lld.lrucache.v1_basic_eviction.Main.main(args);
        com.lld.lrucache.v2_ttl_lazy.Main.main(args);
        com.lld.lrucache.v3_ttl_pq_purge.Main.main(args);
        com.lld.lrucache.v4_thread_safe.Main.main(args);
        com.lld.lrucache.v5_generics.Main.main(args);
    }
}
