// TaskWeave graph logic. A graph is {tasks: [name], edges: [[p, t]]}; edge p -> t means "p must be done before t".
const TW = (() => {
  const next = (g, t) => g.edges.filter(e => e[0] === t).map(e => e[1]);
  const prereqs = (g, t) => g.edges.filter(e => e[1] === t).map(e => e[0]);

  const inDegree = g => {
    const d = Object.fromEntries(g.tasks.map(t => [t, 0]));
    g.edges.forEach(e => d[e[1]]++);
    return d;
  };

  // Kahn's algorithm; also records every step so the page can replay it.
  const kahn = g => {
    const deg = inDegree(g), queue = g.tasks.filter(t => deg[t] === 0), order = [];
    const steps = [{ take: null, queue: [...queue], order: [], deg: { ...deg } }];
    while (queue.length) {
      const t = queue.shift();
      order.push(t);
      for (const d of next(g, t)) if (--deg[d] === 0) queue.push(d);
      steps.push({ take: t, queue: [...queue], order: [...order], deg: { ...deg } });
    }
    return { order, steps, acyclic: order.length === g.tasks.length };
  };

  const reach = (start, nbrs) => {
    const seen = new Set(), stack = [...nbrs(start)];
    while (stack.length) { const t = stack.pop(); if (!seen.has(t)) { seen.add(t); stack.push(...nbrs(t)); } }
    return seen;
  };

  const allPrereqs = (g, t) => { const s = reach(t, x => prereqs(g, x)); s.delete(t); return [...s]; };
  const cycleTasks = g => g.tasks.filter(t => reach(t, x => next(g, x)).has(t));

  // One concrete cycle, e.g. ["A", "B", "C", "A"], found by BFS from a task back to itself.
  const cyclePath = g => {
    const start = cycleTasks(g)[0];
    if (start === undefined) return [];
    const parent = new Map(), queue = [start];
    while (queue.length) {
      const t = queue.shift();
      for (const d of next(g, t)) {
        if (d === start) { const path = [start]; for (let x = t; x !== start; x = parent.get(x)) path.unshift(x); return [start, ...path]; }
        if (!parent.has(d)) { parent.set(d, t); queue.push(d); }
      }
    }
  };

  return { next, prereqs, inDegree, kahn, allPrereqs, cycleTasks, cyclePath };
})();
if (typeof module !== 'undefined') module.exports = TW;
