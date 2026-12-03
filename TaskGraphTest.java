import java.util.*;

/** Self-check. Run: java -ea TaskGraphTest */
public class TaskGraphTest {
    public static void main(String[] args) {
        TaskGraph g = new TaskGraph();
        for (String t : List.of("Design", "Code", "Test", "Docs")) g.addTask(t);
        g.addDependency("Code", "Design");
        g.addDependency("Test", "Code");

        assert g.inDegree().equals(Map.of("Design", 0, "Code", 1, "Test", 1, "Docs", 0));
        assert g.topologicalOrder().equals(List.of("Design", "Docs", "Code", "Test")) : g.topologicalOrder();
        assert !g.hasCycle();
        assert g.allPrerequisitesOf("Test").equals(Set.of("Code", "Design"));
        assert !g.addDependency("Code", "Design") : "duplicate edge must be ignored";

        g.addDependency("Design", "Test"); // closes Design -> Code -> Test -> Design
        g.addDependency("Docs", "Test");   // blocked by the cycle but not on it
        assert g.hasCycle();
        assert g.topologicalOrder().isEmpty();
        assert g.cycleTasks().equals(Set.of("Design", "Code", "Test")) : g.cycleTasks();

        g.removeDependency("Design", "Test");
        assert !g.hasCycle();
        assert g.topologicalOrder().equals(List.of("Design", "Code", "Test", "Docs"));

        g.addDependency("Docs", "Docs"); // self-loop is a cycle
        assert g.cycleTasks().equals(Set.of("Docs"));

        g.removeTask("Code");
        assert g.prerequisitesOf("Test").isEmpty();
        System.out.println("All TaskGraph checks passed.");
    }
}
