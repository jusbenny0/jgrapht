import java.util.*;
import java.util.function.*;
import org.jgrapht.*;
import org.jgrapht.alg.util.Pair;
import org.jgrapht.graph.*;
import org.jgrapht.opt.graph.sparse.*;

public class Perf {
    static List<int[]> star(int n, boolean tri) { List<int[]> l = new ArrayList<>(); for (int i = 1; i < n; i++) l.add(new int[] { 0, i }); if (tri) l.add(new int[] { 1, 2 }); return l; }
    static List<int[]> complete(int n) { List<int[]> l = new ArrayList<>(); for (int i = 0; i < n; i++) for (int j = i + 1; j < n; j++) l.add(new int[] { i, j }); return l; }
    static List<int[]> bundle(int n, int k) { List<int[]> l = star(n, true); for (int i = 0; i < k; i++) l.add(new int[] { 0, n - 1 }); return l; }
    static List<int[]> cycle(int n) { List<int[]> l = new ArrayList<>(); for (int i = 0; i < n; i++) l.add(new int[] { i, (i + 1) % n }); return l; }

    static <E> void time(String name, Graph<Integer, E> g, int reps) {
        long best = Long.MAX_VALUE; int r = 0;
        for (int i = 0; i < reps; i++) { long s = System.nanoTime(); r = GraphMetrics.getGirth(g); best = Math.min(best, System.nanoTime() - s); }
        System.out.printf("%-34s girth=%-10d %10.1f ms%n", name, r, best / 1e6);
    }

    static void all(String name, int n, List<int[]> es, int reps) {
        Graph<Integer, DefaultEdge> fast = new Multigraph<>(DefaultEdge.class);
        Graph<Integer, DefaultEdge> leg = new AbstractBaseGraph<Integer, DefaultEdge>(null, () -> new DefaultEdge(), DefaultGraphType.multigraph(), new DefaultGraphSpecificsStrategy<>()) { };
        List<Pair<Integer, Integer>> sp = new ArrayList<>();
        for (int i = 0; i < n; i++) { fast.addVertex(i); leg.addVertex(i); }
        for (int[] e : es) { fast.addEdge(e[0], e[1]); leg.addEdge(e[0], e[1]); sp.add(Pair.of(e[0], e[1])); }
        time(name + " fast", fast, reps); time(name + " legacy", leg, reps); time(name + " sparse", new SparseIntUndirectedGraph(n, sp), reps);
    }

    public static void main(String[] a) {
        all("warmup", 300, complete(300), 5);
        System.out.println("---");
        for (int n : new int[] { 5000, 10000, 20000, 40000 }) all("star+triangle " + n, n, star(n, true), 3);
        for (int n : new int[] { 1000, 2000, 4000 }) all("star acyclic " + n, n, star(n, false), 2);
        for (int n : new int[] { 300, 600, 900 }) all("K_n " + n, n, complete(n), 3);
        all("star2000+100k parallel", 2000, bundle(2000, 100000), 3);
        all("cycle 2000", 2000, cycle(2000), 2);
    }
}
