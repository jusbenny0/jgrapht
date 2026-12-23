import java.util.*;
import java.util.function.*;
import org.jgrapht.*;
import org.jgrapht.alg.util.Pair;
import org.jgrapht.graph.*;
import org.jgrapht.opt.graph.sparse.*;

public class Matrix {
    static final int INF = Integer.MAX_VALUE;

    // nezávislé: pro každou hranu nejkratší cesta zpět bez té hrany, jen ze seznamu hran
    static <V, E> int oracle(Graph<V, E> g, boolean directed) {
        List<Object[]> es = new ArrayList<>();
        for (E e : g.edgeSet()) es.add(new Object[] { g.getEdgeSource(e), g.getEdgeTarget(e) });
        int best = INF;
        for (int x = 0; x < es.size(); x++) {
            Object a = es.get(x)[0], b = es.get(x)[1];
            if (a.equals(b)) { best = Math.min(best, 1); continue; }
            Map<Object, Integer> d = new HashMap<>(); d.put(b, 0);
            for (boolean ch = true; ch;) {
                ch = false;
                for (int y = 0; y < es.size(); y++) {
                    if (y == x) continue;
                    Object s = es.get(y)[0], t = es.get(y)[1];
                    for (int r = 0; r < (directed ? 1 : 2); r++) {
                        if (d.containsKey(s) && d.get(s) + 1 < d.getOrDefault(t, INF)) { d.put(t, d.get(s) + 1); ch = true; }
                        Object z = s; s = t; t = z;
                    }
                }
            }
            if (d.containsKey(a)) best = Math.min(best, d.get(a) + 1);
        }
        return best;
    }

    static <V, E> void check(String name, boolean directed, IntFunction<Graph<V, E>> mk, int runs) {
        int bad = 0, err = 0, parallelBad = 0; long hash = 7; String ex = ""; Map<Integer, Integer> dist = new TreeMap<>();
        for (int t = 0; t < runs; t++) {
            Graph<V, E> g = mk.apply(t);
            int o = oracle(g, directed);
            dist.merge(o, 1, Integer::sum);
            int r;
            try { r = GraphMetrics.getGirth(g); } catch (Throwable th) { r = -9; err++; if (ex.isEmpty()) ex = th + " " + g; }
            hash = hash * 31 + r;
            if (r != o) { bad++; if (o == 2) parallelBad++; if (ex.isEmpty()) ex = "got " + r + " want " + o + " " + g; }
        }
        System.out.printf("%-34s runs=%d wrong=%d (want2=%d, thrown=%d) hash=%x dist=%s %s%n", name, runs, bad, parallelBad, err, hash, dist,
            ex.length() > 170 ? ex.substring(0, 170) : ex);
    }

    static <G extends Graph<Integer, DefaultEdge>> G fill(G g, int seed, boolean isolated) {
        Random r = new Random(seed * 7919L + 13);
        int n = seed % 50 == 0 ? 0 : 1 + r.nextInt(8);
        List<Integer> vs = new ArrayList<>(); for (int i = 0; i < n; i++) vs.add(i * 37 - 5);
        Collections.shuffle(vs, r);
        for (Integer v : vs) g.addVertex(v);
        if (n == 0) return g;
        int m = r.nextInt(isolated ? n : n + 5);
        for (int i = 0; i < m; i++) {
            Integer a = vs.get(r.nextInt(n)), b = vs.get(r.nextInt(n));
            if (a.equals(b) && (!g.getType().isAllowingSelfLoops() || r.nextInt(6) > 0)) continue;
            g.addEdge(a, b);
        }
        return g;
    }

    static Graph<Integer, DefaultEdge> legacy(GraphType t) {
        return new AbstractBaseGraph<Integer, DefaultEdge>(null, () -> new DefaultEdge(), t, new DefaultGraphSpecificsStrategy<>()) { };
    }

    public static void main(String[] a) {
        int N = 6000; Class<DefaultEdge> E = DefaultEdge.class;
        Matrix.<Integer, DefaultEdge>check("SimpleGraph", false, t -> fill(new SimpleGraph<>(E), t, false), N);
        Matrix.<Integer, DefaultEdge>check("Multigraph", false, t -> fill(new Multigraph<>(E), t, false), N);
        Matrix.<Integer, DefaultEdge>check("Multigraph sparse/disconnected", false, t -> fill(new Multigraph<>(E), t, true), N);
        Matrix.<Integer, DefaultEdge>check("Pseudograph", false, t -> fill(new Pseudograph<>(E), t, false), N);
        Matrix.<Integer, DefaultEdge>check("DefaultUndirectedGraph(loops)", false, t -> fill(new DefaultUndirectedGraph<>(E), t, false), N);
        Matrix.<Integer, DefaultWeightedEdge>check("WeightedMultigraph", false, t -> {
            Graph<Integer, DefaultEdge> s = fill(new Multigraph<>(E), t, false);
            Graph<Integer, DefaultWeightedEdge> w = new WeightedMultigraph<>(DefaultWeightedEdge.class);
            for (Integer v : s.vertexSet()) w.addVertex(v);
            int k = 0; for (DefaultEdge e : s.edgeSet()) w.setEdgeWeight(w.addEdge(s.getEdgeSource(e), s.getEdgeTarget(e)), (k++ % 3) - 1);
            return w; }, N);
        Matrix.<Integer, DefaultEdge>check("legacy multigraph", false, t -> fill(legacy(DefaultGraphType.multigraph()), t, false), N);
        Matrix.<Integer, DefaultEdge>check("legacy pseudograph", false, t -> fill(legacy(DefaultGraphType.pseudograph()), t, false), N);
        Matrix.<Integer, DefaultEdge>check("AsUnmodifiableGraph", false, t -> new AsUnmodifiableGraph<>(fill(new Multigraph<>(E), t, false)), N);
        Matrix.<Integer, DefaultEdge>check("AsSubgraph vertices", false, t -> {
            Graph<Integer, DefaultEdge> g = fill(new Multigraph<>(E), t, false); Set<Integer> s = new LinkedHashSet<>(); int i = 0;
            for (Integer v : g.vertexSet()) if (i++ % 4 != 1) s.add(v); return new AsSubgraph<>(g, s); }, N);
        Matrix.<Integer, DefaultEdge>check("AsSubgraph edges", false, t -> {
            Graph<Integer, DefaultEdge> g = fill(new Multigraph<>(E), t, false); Set<DefaultEdge> s = new LinkedHashSet<>(); int i = 0;
            for (DefaultEdge e : g.edgeSet()) if (i++ % 3 != 1) s.add(e); return new AsSubgraph<>(g, null, s); }, N);
        Matrix.<Integer, DefaultEdge>check("MaskSubgraph", false, t -> {
            Graph<Integer, DefaultEdge> g = fill(new Multigraph<>(E), t, false); return new MaskSubgraph<>(g, v -> v == 32, e -> e.hashCode() % 5 == 0); }, N);
        Matrix.<Integer, DefaultEdge>check("AsUndirected(DirectedMultigraph)", false, t -> new AsUndirectedGraph<>(fill(new DirectedMultigraph<>(E), t, false)), N);
        Matrix.<Integer, DefaultEdge>check("AsUndirected(DirectedPseudograph)", false, t -> new AsUndirectedGraph<>(fill(new DirectedPseudograph<>(E), t, false)), N);
        Matrix.<Integer, DefaultEdge>check("AsUndirected(SimpleDirected)", false, t -> new AsUndirectedGraph<>(fill(new SimpleDirectedGraph<>(E), t, false)), N);
        Matrix.<Integer, DefaultEdge>check("AsGraphUnion(Simple,Simple)", false, t -> {
            Graph<Integer, DefaultEdge> g = fill(new SimpleGraph<>(E), t, false), h = fill(new SimpleGraph<>(E), t + 1, false);
            return new AsGraphUnion<>(g, h); }, N);
        Matrix.<Integer, DefaultEdge>check("AsSynchronizedGraph", false, t -> new org.jgrapht.graph.concurrent.AsSynchronizedGraph<>(fill(new Multigraph<>(E), t, false)), N);
        Matrix.<Integer, Integer>check("SparseIntUndirectedGraph", false, t -> {
            Random r = new Random(t); int n = 1 + r.nextInt(8); List<Pair<Integer, Integer>> l = new ArrayList<>();
            for (int i = r.nextInt(n + 4); i > 0; i--) { int x = r.nextInt(n), y = r.nextInt(n); if (x != y) l.add(Pair.of(x, y)); }
            if (l.isEmpty()) { n = Math.max(n, 2); l.add(Pair.of(0, 1)); } return new SparseIntUndirectedGraph(n, l); }, N);
        Matrix.<Integer, DefaultEdge>check("DIR SimpleDirected", true, t -> fill(new SimpleDirectedGraph<>(E), t, false), N);
        Matrix.<Integer, DefaultEdge>check("DIR DirectedMultigraph", true, t -> fill(new DirectedMultigraph<>(E), t, false), N);
        Matrix.<Integer, DefaultEdge>check("DIR DirectedPseudograph", true, t -> fill(new DirectedPseudograph<>(E), t, false), N);
        Matrix.<Integer, DefaultEdge>check("MIXED type over directed", true, t -> {
            Graph<Integer, DefaultEdge> g = fill(new DirectedPseudograph<>(E), t, false);
            return new GraphDelegator<>(g) { public GraphType getType() { return DefaultGraphType.mixed(); } }; }, N);
    }
}
