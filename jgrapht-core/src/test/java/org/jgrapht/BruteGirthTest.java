package org.jgrapht;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

import org.jgrapht.graph.*;
import org.junit.jupiter.api.Test;

public class BruteGirthTest
{
    // shortest cycle by exhaustive search over edge-distinct simple cycles
    static int walk(int[][] m, int start, int cur, int len, boolean[] seen, int prev)
    {
        int best = Integer.MAX_VALUE;
        for (int w = 0; w < m.length; w++) {
            if (m[cur][w] == 0)
                continue;
            if (w == start && len >= 1) {
                if (w == prev ? m[cur][w] > 1 : true)
                    best = Math.min(best, len + 1);
            }
            if (!seen[w]) {
                seen[w] = true;
                best = Math.min(best, walk(m, start, w, len + 1, seen, cur));
                seen[w] = false;
            }
        }
        return best;
    }

    @Test
    public void testRandom()
    {
        Random r = new Random(17);
        int wrong = 0;
        for (int t = 0; t < 20000; t++) {
            int n = 2 + r.nextInt(5);
            int[][] m = new int[n][n];
            boolean multi = r.nextInt(3) > 0;
            Graph<Integer, DefaultEdge> g =
                multi ? new Multigraph<>(DefaultEdge.class) : new SimpleGraph<>(DefaultEdge.class);
            for (int i = 0; i < n; i++)
                g.addVertex(i);
            int edges = r.nextInt(n + 2);
            for (int i = 0; i < edges; i++) {
                int a = r.nextInt(n), b = r.nextInt(n);
                if (a == b || (!multi && m[a][b] > 0))
                    continue;
                g.addEdge(a, b);
                m[a][b]++;
                m[b][a]++;
            }
            int best = Integer.MAX_VALUE;
            for (int s = 0; s < n; s++) {
                boolean[] seen = new boolean[n];
                seen[s] = true;
                best = Math.min(best, walk(m, s, s, 0, seen, -1));
            }
            if (best != GraphMetrics.getGirth(g))
                wrong++;
        }
        System.out.println("BRUTE wrong=" + wrong + " of 20000");
        assertEquals(0, wrong);
    }
}
