const assert = require('node:assert/strict');
const fs = require('node:fs');
const { test } = require('node:test');
const ts = require('typescript');
const { BehaviorSubject, Subject } = require('rxjs');
const { TestScheduler } = require('rxjs/testing');

// Load the same pure TypeScript used by Angular without adding a test framework.
require.extensions['.ts'] = (module, filename) => {
  const source = fs.readFileSync(filename, 'utf8');
  module._compile(ts.transpileModule(source, {
    compilerOptions: { target: ts.ScriptTarget.ES2022, module: ts.ModuleKind.CommonJS }
  }).outputText, filename);
};

const { filterEvents } = require('../src/app/models/inventory-stream.model.ts');
const { inventoryPermissions } = require('../src/app/services/inventory-permissions.ts');
const { refreshInventory, streamingError } = require('../src/app/services/inventory-refresh.ts');

test('filters movement pages by product, SKU, type and inclusive local dates', () => {
  const rows = [
    { eventId: 'a', productoId: 12, nombre: 'Café', sku: 'PRO-12', tipo: 'SALIDA', fecha: '2026-01-15T23:59:59' },
    { eventId: 'b', productoId: 12, nombre: 'Café', sku: 'PRO-12', tipo: 'ENTRADA', fecha: '2026-01-15T12:00:00' },
    { eventId: 'c', productoId: 12, nombre: 'Café', sku: null, tipo: 'SALIDA', fecha: '2026-01-16T00:00:00' }
  ];
  const filters = { search: ' pro-12 ', kind: 'SALIDA', from: '2026-01-15', until: '2026-01-15' };
  assert.deepEqual(filterEvents(rows, filters).map(row => row.eventId), ['a']);
  assert.equal(rows.length, 3);
});

test('filters historical alerts independently of the product current stock', () => {
  const alert = { eventId: 'a', productoId: 44, nombre: 'Soporte', sku: null,
    fecha: '2026-01-15T12:00:00', stockActual: 2, umbral: 4 };
  assert.deepEqual(filterEvents([alert], { search: '44', kind: '', from: '', until: '' }), [alert]);
  assert.deepEqual(filterEvents([alert], { search: 'otro', kind: '', from: '', until: '' }), []);
});

test('matches Spring write permissions for readers, delegated scopes and admins', () => {
  assert.deepEqual(inventoryPermissions(null), { create: false, update: false, delete: false });
  assert.deepEqual(inventoryPermissions({ isAdmin: false, scopes: ['OT.Admin'] }),
    { create: false, update: false, delete: false });
  assert.deepEqual(inventoryPermissions({ isAdmin: false, scopes: ['OT.Create'] }),
    { create: true, update: true, delete: false });
  assert.deepEqual(inventoryPermissions({ isAdmin: false, scopes: ['OT.Update', 'OT.Delete'] }),
    { create: false, update: true, delete: true });
  assert.deepEqual(inventoryPermissions({ isAdmin: true, scopes: [] }),
    { create: true, update: true, delete: true });
});

test('polling ignores overlapping triggers and preserves empty or filled results after transient failure', () => {
  const scheduler = new TestScheduler(assert.deepEqual);
  const session = new BehaviorSubject('reader');
  const manual = new Subject();
  let requests = 0;
  const states = [];
  scheduler.run(({ cold }) => {
    const subscription = refreshInventory(session, manual, () => {
      requests++;
      if (requests === 2) return cold('--#', {}, { status: 503 });
      return cold('---a|', { a: requests === 1 ? [] : ['recovered'] });
    }, 5).subscribe(state => states.push(state));
    scheduler.schedule(() => manual.next(), 2);
    scheduler.schedule(() => session.next(false), 16);
    scheduler.schedule(() => subscription.unsubscribe(), 25);
  });
  assert.equal(requests, 4);
  assert.ok(states.some(state => state.loading && state.data === null));
  const first = states.find(state => Array.isArray(state.data));
  const failed = states.find(state => state.error === 503);
  assert.deepEqual(failed.data, []);
  assert.equal(failed.updatedAt, first.updatedAt);
  assert.ok(states.some(state => state.data?.includes('recovered')));
  assert.equal(states.at(-1).data, null);
  assert.equal(states.at(-1).error, 401);
});

test('401 and 403 stop automatic requests until explicit retry', () => {
  for (const status of [401, 403]) {
    const scheduler = new TestScheduler(assert.deepEqual);
    const session = new BehaviorSubject('reader');
    const manual = new Subject();
    const requests = [];
    const states = [];
    scheduler.run(({ cold }) => {
      const subscription = refreshInventory(session, manual, () => {
        requests.push(scheduler.frame);
        return requests.length === 1 ? cold('-#', {}, { status }) : cold('-a|', { a: ['ok'] });
      }, 5).subscribe(state => states.push(state));
      scheduler.schedule(() => manual.next(), 12);
      scheduler.schedule(() => subscription.unsubscribe(), 19);
    });
    assert.deepEqual(requests, [0, 12, 15]);
    assert.ok(states.some(state => state.error === status && state.data === null));
    assert.notEqual(streamingError(401), streamingError(403));
  }
});

test('changing accounts cancels the old response while refreshing the same profile is inert', () => {
  const scheduler = new TestScheduler(assert.deepEqual);
  const session = new BehaviorSubject('first');
  const manual = new Subject();
  const requests = [];
  const results = [];
  scheduler.run(({ cold }) => {
    const subscription = refreshInventory(session, manual, () => {
      requests.push(session.value);
      return cold('---a|', { a: session.value });
    }, 20).subscribe(state => { if (state.data) results.push(state.data); });
    scheduler.schedule(() => session.next('first'), 1);
    scheduler.schedule(() => session.next('second'), 2);
    scheduler.schedule(() => subscription.unsubscribe(), 8);
  });
  assert.deepEqual(requests, ['first', 'second']);
  assert.deepEqual(results, ['second']);
});
