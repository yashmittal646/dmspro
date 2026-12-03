import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;

/** TaskWeave – Smart Task Dependency Manager (Swing GUI). */
public class TaskWeave extends JFrame {
    private final TaskGraph graph = new TaskGraph();
    private final JTextField nameField = new JTextField(16);
    private final JComboBox<String> taskBox = new JComboBox<>(), prereqBox = new JComboBox<>();
    private final JTextArea output = new JTextArea();
    private final GraphPanel graphPanel = new GraphPanel();

    public TaskWeave() {
        super("TaskWeave – Smart Task Dependency Manager");
        JButton addTask = new JButton("Add Task"), removeTask = new JButton("Remove Task"),
                addDep = new JButton("Add Dependency"), removeDep = new JButton("Remove Dependency"),
                order = new JButton("Generate Execution Order"), prereqs = new JButton("Show Prerequisites");

        nameField.addActionListener(e -> addTask());
        addTask.addActionListener(e -> addTask());
        removeTask.addActionListener(e -> removeTask());
        addDep.addActionListener(e -> changeDependency(true));
        removeDep.addActionListener(e -> changeDependency(false));
        order.addActionListener(e -> showOrder());
        prereqs.addActionListener(e -> showPrerequisites());

        JPanel controls = new JPanel(new GridLayout(0, 1, 0, 2));
        controls.add(row(new JLabel("New task:"), nameField, addTask));
        controls.add(row(new JLabel("Task"), taskBox, new JLabel("depends on"), prereqBox, addDep, removeDep));
        controls.add(row(order, prereqs, removeTask, new JLabel("  (Remove / Show act on the left \"Task\" box)")));

        output.setEditable(false);
        output.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        JScrollPane outScroll = new JScrollPane(output);
        outScroll.setBorder(BorderFactory.createTitledBorder("Results"));
        graphPanel.setBorder(BorderFactory.createTitledBorder("Dependency Graph  (arrow A → B: A must be done before B)"));

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, graphPanel, outScroll);
        split.setResizeWeight(0.68);
        split.setDividerLocation(720);
        add(controls, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1100, 650);
        setLocationRelativeTo(null);
    }

    private static JPanel row(JComponent... cs) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT));
        for (JComponent c : cs) p.add(c);
        return p;
    }

    private String selected(JComboBox<String> box) { return (String) box.getSelectedItem(); }

    private void addTask() {
        String name = nameField.getText().trim();
        if (name.isEmpty()) return;
        if (!graph.addTask(name)) { warn("Task \"" + name + "\" already exists."); return; }
        nameField.setText("");
        refresh("Added task: " + name);
    }

    private void removeTask() {
        String t = selected(taskBox);
        if (t == null) return;
        graph.removeTask(t);
        refresh("Removed task: " + t);
    }

    private void changeDependency(boolean add) {
        String task = selected(taskBox), prereq = selected(prereqBox);
        if (task == null || prereq == null) { warn("Add at least one task first."); return; }
        if (add) {
            if (!graph.addDependency(task, prereq)) { warn("That dependency already exists."); return; }
            refresh("Added: \"" + task + "\" depends on \"" + prereq + "\"");
            if (graph.hasCycle()) alertCycle();
        } else {
            if (!graph.removeDependency(task, prereq)) { warn("That dependency does not exist."); return; }
            refresh("Removed: \"" + task + "\" depends on \"" + prereq + "\"");
        }
    }

    private void showOrder() {
        if (graph.tasks().isEmpty()) { warn("Add some tasks first."); return; }
        StringBuilder sb = new StringBuilder("In-degree (number of direct prerequisites):\n");
        graph.inDegree().forEach((t, d) -> sb.append(String.format("  %-20s %d%n", t, d)));
        List<String> order = graph.topologicalOrder();
        if (order.size() < graph.tasks().size()) {
            sb.append("\nNo valid order: the graph is not a DAG.\nTasks on a cycle: ")
              .append(String.join(", ", graph.cycleTasks()));
            output.setText(sb.toString());
            alertCycle();
            return;
        }
        sb.append("\nExecution order (Kahn's topological sort):\n");
        for (int i = 0; i < order.size(); i++) sb.append(String.format("  %2d. %s%n", i + 1, order.get(i)));
        output.setText(sb.toString());
    }

    private void showPrerequisites() {
        String t = selected(taskBox);
        if (t == null) { warn("Add some tasks first."); return; }
        List<String> direct = graph.prerequisitesOf(t);
        Set<String> all = graph.allPrerequisitesOf(t);
        all.remove(t); // a task on a cycle reaches itself; don't list it as its own prerequisite
        output.setText("Prerequisites of \"" + t + "\"\n\n"
                + "Direct (in-degree " + direct.size() + "):\n  " + (direct.isEmpty() ? "none" : String.join(", ", direct))
                + "\n\nAll tasks that must be completed first:\n  " + (all.isEmpty() ? "none – ready to start" : String.join(", ", all)));
    }

    private void alertCycle() {
        JOptionPane.showMessageDialog(this,
                "Circular dependency detected among: " + String.join(", ", graph.cycleTasks())
                        + "\nNo valid execution order exists until a dependency on this cycle is removed.",
                "Circular Dependency", JOptionPane.WARNING_MESSAGE);
    }

    private void warn(String msg) { JOptionPane.showMessageDialog(this, msg, "TaskWeave", JOptionPane.INFORMATION_MESSAGE); }

    private void refresh(String msg) {
        for (JComboBox<String> box : List.of(taskBox, prereqBox)) {
            Object sel = box.getSelectedItem();
            box.setModel(new DefaultComboBoxModel<>(graph.tasks().toArray(new String[0])));
            if (sel != null && graph.next.containsKey(sel)) box.setSelectedItem(sel);
        }
        output.setText(msg);
        graphPanel.repaint();
    }

    /** Draws tasks in topological layers (left to right), or on a circle when the graph has a cycle. */
    private class GraphPanel extends JPanel {
        GraphPanel() { setBackground(Color.WHITE); }

        @Override protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            List<String> tasks = graph.tasks();
            if (tasks.isEmpty()) { g.setColor(Color.GRAY); g.drawString("Add tasks to see the graph.", 30, 50); return; }

            FontMetrics fm = g.getFontMetrics();
            Map<String, Dimension> size = new HashMap<>();
            tasks.forEach(t -> size.put(t, new Dimension(Math.max(fm.stringWidth(t), fm.stringWidth("in-degree 00")) + 24, 2 * fm.getHeight() + 8)));
            int half = size.values().stream().mapToInt(d -> d.width).max().getAsInt() / 2 + 8; // keep widest node inside the panel

            Insets in = getInsets();
            int w = getWidth() - in.left - in.right, h = getHeight() - in.top - in.bottom;
            Map<String, Point> pos = new HashMap<>();
            List<String> order = graph.topologicalOrder();
            Set<String> cycle = order.size() < tasks.size() ? graph.cycleTasks() : Set.of();
            if (cycle.isEmpty()) {
                // level = length of longest prerequisite chain, so every arrow points right
                Map<String, Integer> level = new HashMap<>();
                for (String t : order) level.put(t, graph.prerequisitesOf(t).stream().mapToInt(p -> level.get(p) + 1).max().orElse(0));
                int cols = Collections.max(level.values()) + 1;
                Map<Integer, List<String>> byLevel = new TreeMap<>();
                order.forEach(t -> byLevel.computeIfAbsent(level.get(t), k -> new ArrayList<>()).add(t));
                byLevel.forEach((lv, col) -> {
                    for (int i = 0; i < col.size(); i++)
                        pos.put(col.get(i), new Point(in.left + half + (w - 2 * half) * lv / Math.max(cols - 1, 1), in.top + h * (2 * i + 1) / (2 * col.size())));
                });
            } else {
                int r = Math.min(w / 2 - half, h / 2 - 40);
                for (int i = 0; i < tasks.size(); i++) {
                    double a = 2 * Math.PI * i / tasks.size() - Math.PI / 2;
                    pos.put(tasks.get(i), new Point(in.left + w / 2 + (int) (r * Math.cos(a)), in.top + h / 2 + (int) (r * Math.sin(a))));
                }
            }

            g.setStroke(new BasicStroke(1.6f));
            graph.next.forEach((from, deps) -> deps.forEach(to -> {
                boolean onCycle = cycle.contains(from) && cycle.contains(to);
                g.setColor(onCycle ? new Color(200, 40, 40) : new Color(90, 90, 110));
                drawArrow(g, pos.get(from), size.get(from), pos.get(to), size.get(to));
            }));

            Map<String, Integer> inDeg = graph.inDegree();
            for (String t : tasks) {
                Point p = pos.get(t);
                Dimension d = size.get(t);
                RoundRectangle2D box = new RoundRectangle2D.Double(p.x - d.width / 2.0, p.y - d.height / 2.0, d.width, d.height, 14, 14);
                g.setColor(cycle.contains(t) ? new Color(255, 215, 215) : inDeg.get(t) == 0 ? new Color(210, 240, 215) : new Color(220, 230, 250));
                g.fill(box);
                g.setColor(cycle.contains(t) ? new Color(200, 40, 40) : new Color(60, 70, 100));
                g.draw(box);
                g.drawString(t, p.x - fm.stringWidth(t) / 2, p.y - 2);
                String sub = "in-degree " + inDeg.get(t);
                g.setColor(Color.GRAY);
                g.drawString(sub, p.x - fm.stringWidth(sub) / 2, p.y + fm.getHeight() - 2);
            }

            g.setColor(Color.DARK_GRAY);
            g.drawString(cycle.isEmpty() ? "DAG – green = ready to start (in-degree 0)" : "Cycle detected – red tasks form a circular dependency",
                    in.left + 8, getHeight() - in.bottom - 8);
        }

        private void drawArrow(Graphics2D g, Point a, Dimension sa, Point b, Dimension sb) {
            if (a.equals(b)) { // self-loop
                g.drawArc(a.x - 12, a.y - sa.height / 2 - 22, 24, 26, -30, 240);
                arrowHead(g, a.x + 10, a.y - sa.height / 2, Math.PI / 2);
                return;
            }
            double dx = b.x - a.x, dy = b.y - a.y;
            double ka = edgeScale(dx, dy, sa), kb = edgeScale(dx, dy, sb);
            double x1 = a.x + dx * ka, y1 = a.y + dy * ka, x2 = b.x - dx * kb, y2 = b.y - dy * kb;
            g.draw(new Line2D.Double(x1, y1, x2, y2));
            arrowHead(g, x2, y2, Math.atan2(dy, dx));
        }

        /** Fraction of the centre-to-centre vector that lies inside a box, so arrows stop at its border. */
        private double edgeScale(double dx, double dy, Dimension s) {
            return Math.min(dx == 0 ? 1 : s.width / 2.0 / Math.abs(dx), dy == 0 ? 1 : s.height / 2.0 / Math.abs(dy));
        }

        private void arrowHead(Graphics2D g, double x, double y, double angle) {
            Path2D head = new Path2D.Double();
            head.moveTo(x, y);
            head.lineTo(x - 11 * Math.cos(angle - 0.4), y - 11 * Math.sin(angle - 0.4));
            head.lineTo(x - 11 * Math.cos(angle + 0.4), y - 11 * Math.sin(angle + 0.4));
            head.closePath();
            g.fill(head);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new TaskWeave().setVisible(true));
    }
}
