import java.util.*;
import java.util.function.Function;

/** Directed graph of tasks. Edge prereq -> task means "prereq must be done before task". */
public class TaskGraph {
    final Map<String, Set<String>> next = new LinkedHashMap<>(); // adjacency list: prereq -> dependents

    public boolean addTask(String t) { return next.putIfAbsent(t, new LinkedHashSet<>()) == null; }

    public boolean addDependency(String task, String prereq) { return next.get(prereq).add(task); }

    public boolean removeDependency(String task, String prereq) { return next.get(prereq).remove(task); }

    public void removeTask(String t) {
        next.remove(t);
        next.values().forEach(s -> s.remove(t));
    }

    public List<String> tasks() { return new ArrayList<>(next.keySet()); }

    /** Direct prerequisites of a task (the relation R where (p, t) in R). */
    public List<String> prerequisitesOf(String t) {
        List<String> r = new ArrayList<>();
        next.forEach((p, deps) -> { if (deps.contains(t)) r.add(p); });
        return r;
    }

    /** In-degree = number of direct prerequisites. */
    public Map<String, Integer> inDegree() {
        Map<String, Integer> in = new LinkedHashMap<>();
        next.keySet().forEach(t -> in.put(t, 0));
        next.values().forEach(deps -> deps.forEach(d -> in.merge(d, 1, Integer::sum)));
        return in;
    }

    /** Kahn's algorithm. Returns fewer tasks than exist when there is a cycle. */
    public List<String> topologicalOrder() {
        Map<String, Integer> in = inDegree();
        Queue<String> queue = new ArrayDeque<>();
        in.forEach((t, d) -> { if (d == 0) queue.add(t); });
        List<String> order = new ArrayList<>();
        while (!queue.isEmpty()) {
            String t = queue.poll();
            order.add(t);
            for (String d : next.get(t)) if (in.merge(d, -1, Integer::sum) == 0) queue.add(d);
        }
        return order;
    }

    public boolean hasCycle() { return topologicalOrder().size() < next.size(); }

    /** Every task that must be completed before t (transitive prerequisites). */
    public Set<String> allPrerequisitesOf(String t) { return reach(t, this::prerequisitesOf); }

    /** Tasks that lie on a cycle, i.e. can reach themselves. */
    public Set<String> cycleTasks() {
        Set<String> r = new LinkedHashSet<>();
        for (String t : next.keySet()) if (reach(t, next::get).contains(t)) r.add(t);
        return r;
    }

    private static Set<String> reach(String start, Function<String, Collection<String>> neighbours) {
        Set<String> seen = new LinkedHashSet<>();
        Deque<String> stack = new ArrayDeque<>(neighbours.apply(start));
        while (!stack.isEmpty()) {
            String t = stack.pop();
            if (seen.add(t)) stack.addAll(neighbours.apply(t));
        }
        return seen;
    }
}
