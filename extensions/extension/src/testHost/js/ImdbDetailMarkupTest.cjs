const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const test = require('node:test');
const vm = require('node:vm');

const java = fs.readFileSync(path.resolve(__dirname,
    '../../main/java/app/template/extension/trivia/ImdbDetailMarkup.java'), 'utf8');
const parents = java.match(/String PARENTS = """([\s\S]*?)""";/)[1];
const technical = java.match(/String TECHNICAL = """([\s\S]*?)""";/)[1];

test('keeps technical values and their qualifiers separate', () => {
    const value = (text, note) => ({
        textContent: text + note,
        querySelector: selector => selector.endsWith('--subText')
            ? {textContent: note}
            : {textContent: text},
    });
    const field = {
        querySelector: () => ({textContent: 'Aspect ratio'}),
        querySelectorAll: () => [value('2.20 : 1', '(70 mm prints)'), value('2.39 : 1', '')],
    };
    const document = {querySelector: () => ({children: [field]})};
    const result = JSON.parse(vm.runInNewContext(technical, {document}));
    assert.deepEqual(result.sections, [{
        key: 'Aspect ratio',
        texts: [{text: '2.20 : 1', note: '(70 mm prints)'}, {text: '2.39 : 1', note: ''}],
    }]);
});

function guide() {
    const window = { __morpheParentsMayClick: true };
    let now = 1000;
    let clicks = 0;
    let spoilersLoaded = false;
    const text = textContent => ({ textContent });
    const section = {
        querySelector: selector => ({
            h2: text('Violence & Gore'),
            '[data-testid="severity_component"]': { firstElementChild: text('Moderate') },
            '[data-testid="severity-summary"]': text('12 of 18 found this moderate'),
        })[selector],
    };
    const group = (id, description) => ({
        dataset: { testid: id },
        querySelectorAll: () => [text(description)],
    });
    const scenes = [group('sub-section-violence', 'A fight')];
    const spoiler = {
        get textContent() { return clicks ? '' : 'Spoilers'; },
        closest: () => scenes[0],
        click: () => clicks++,
    };
    const area = {
        id: 'violence-submissions',
        closest: () => section,
        querySelectorAll: selector => selector.startsWith('button')
            ? spoilersLoaded ? [] : [spoiler]
            : scenes,
    };
    const document = {
        querySelector: () => ({ querySelector: () => null, querySelectorAll: () => [area] }),
    };
    return {
        read: () => JSON.parse(vm.runInNewContext(parents, { window, document, Date: { now: () => now } })),
        advance: milliseconds => { now += milliseconds; },
        showSpoilers() {
            spoilersLoaded = true;
            scenes.push(group('sub-section-spoiler-violence', 'A scene with a spoiler'));
        },
        get clicks() { return clicks; },
    };
}

test('waits for spoiler rows even after the button changes to a spinner', () => {
    const page = guide();
    assert.equal(page.read().done, false);
    page.advance(1200);
    assert.equal(page.read().done, false);
    assert.equal(page.clicks, 1);
    page.showSpoilers();
    const guideResult = page.read();
    assert.equal(guideResult.done, true);
    assert.equal(guideResult.partial, false);
    assert.deepEqual(guideResult.sections, [
        { key: 'Violence & Gore', summary: true, texts: [{ text: 'Moderate', note: '12 of 18 found this moderate' }] },
        { key: 'Violence & Gore', texts: ['A fight'] },
        { key: 'Violence & Gore--spoilers', texts: ['A scene with a spoiler'] },
    ]);
});

test('reports partial results when expansion never adds the requested scenes', () => {
    const page = guide();
    page.read();
    page.advance(8001);
    const guideResult = page.read();
    assert.equal(guideResult.done, true);
    assert.equal(guideResult.partial, true);
    assert.equal(page.clicks, 1);
});
