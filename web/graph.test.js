// Self-check. Run: node graph.test.js
const assert = require('assert/strict');
const TW = require('./graph.js');

const g = { tasks: ['Design', 'Code', 'Test', 'Docs'], edges: [['Design', 'Code'], ['Code', 'Test']] };
assert.deepEqual(TW.inDegree(g), { Design: 0, Code: 1, Test: 1, Docs: 0 });
assert.deepEqual(TW.kahn(g).order, ['Design', 'Docs', 'Code', 'Test']);
assert.equal(TW.kahn(g).steps.length, 5);
assert.deepEqual(TW.allPrereqs(g, 'Test').sort(), ['Code', 'Design']);
assert.deepEqual(TW.cyclePath(g), []);

g.edges.push(['Test', 'Design'], ['Test', 'Docs']); // cycle, plus Docs blocked by it
const k = TW.kahn(g);
assert.equal(k.acyclic, false);
assert.deepEqual(k.order, []);
assert.deepEqual(TW.cycleTasks(g), ['Design', 'Code', 'Test']);
assert.deepEqual(TW.cyclePath(g), ['Design', 'Code', 'Test', 'Design']);
assert.deepEqual(TW.allPrereqs(g, 'Code').sort(), ['Design', 'Test']); // a task on a cycle is not its own prerequisite

const self = { tasks: ['A'], edges: [['A', 'A']] };
assert.deepEqual(TW.cyclePath(self), ['A', 'A']);
console.log('All TaskWeave graph checks passed.');
