# TaskWeave – Smart Task Dependency Manager

TaskWeave is a task management application that uses graph theory to organize task dependencies, detect circular dependencies, and generate a valid task execution order. It comes in two versions: a website and a Java Swing desktop app.

## Run it

**Website** (`web/`): open `web/index.html` in a browser. No build or server needed.
Logic self-check: `node web/graph.test.js`

**Java app** (root folder, Java 11+):

```
javac -d out *.java
java -cp out TaskWeave
```

Logic self-check: `java -ea -cp out TaskGraphTest`

## Problem statement

Managing multiple tasks with dependencies can become confusing, especially when certain tasks must be completed before others. Traditional task managers mainly focus on task lists and deadlines but may not effectively handle complex task dependencies. TaskWeave addresses this using graph-based techniques to organize and schedule tasks.

## Features

- **Add tasks:** create and manage individual tasks.
- **Set dependencies:** define relationships between tasks.
- **Dependency visualization:** tasks and their dependencies drawn as a directed graph.
- **Task scheduling:** generate a valid task execution order.
- **Cycle detection:** identify circular dependencies that make scheduling impossible.
- **Prerequisite tracking:** identify the tasks that must be completed first.
- **Step-through mode** (website): watch Kahn's algorithm run on your own graph.

## DMS concepts used

1. **Directed graphs:** tasks are vertices, dependencies are directed edges.
2. **Directed acyclic graph (DAG):** valid task dependencies contain no cycles.
3. **Topological sorting:** a valid order in which tasks can be completed.
4. **In-degree:** the number of prerequisites of each task.
5. **Cycle detection:** finding circular dependencies in the task graph.
6. **Relations:** dependency relationships between tasks as ordered pairs.

## Kahn's algorithm

1. Calculate the in-degree of every task.
2. Add tasks with zero in-degree to a queue.
3. Remove a task from the queue and add it to the execution order.
4. Reduce the in-degree of its dependent tasks.
5. Add newly available tasks to the queue.
6. Repeat until all tasks are processed.

If not all tasks can be processed, a circular dependency exists.

## Project structure

| Path | What it is |
| --- | --- |
| `web/index.html` | Website: planner, graph, step-through, concepts |
| `web/graph.js` | Graph logic for the website (Kahn's algorithm, cycles, prerequisites) |
| `web/graph.test.js` | Self-check for `graph.js` |
| `TaskWeave.java` | Java Swing GUI |
| `TaskGraph.java` | Graph logic for the Java app (ArrayList, Queue, HashMap) |
| `TaskGraphTest.java` | Self-check for `TaskGraph.java` |

## Applications

Project management, academic assignment planning, software development workflows, event planning, team task coordination.

## Future enhancements

- Task deadlines and priority management
- Mark tasks as completed
- Progress tracking
- Save and load task schedules as files

## Team

Developed as a team project for the Discrete Mathematical Structures (DMS) course.

---

TaskWeave – Organize Dependencies. Simplify Planning.
