import sys,re
p=sys.argv[1]; s=open(p).read()
a=s.index("            if (graph.getType().isAllowingMultipleEdges())\n                for (E e")
b=s.index("            // Array which keeps track of the search tree")
s=s[:a]+"            if (GraphTests.hasMultipleEdges(graph))\n                return 2;\n\n"+s[b:]
open(p,"w").write(s)
