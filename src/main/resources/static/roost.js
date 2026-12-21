/* Roost demo page. Plain JavaScript; every calculation happens in the Java API. */
'use strict';

const $ = (id) => document.getElementById(id);

/** Builds an element. Text is always set as text, never parsed as HTML. */
function h(tag, attributes, ...children)
{
    const element = document.createElement(tag);
    Object.entries(attributes || {}).forEach(([name, value]) => {
        if (name.startsWith('on')) {
            element.addEventListener(name.slice(2), value);
        } else if (value !== false && value !== null && value !== undefined) {
            element.setAttribute(name, value === true ? '' : value);
        }
    });
    element.append(...children.flat().filter((child) => child !== null && child !== undefined));
    return element;
}

const wholeDollars = new Intl.NumberFormat('en-AU', { style: 'currency', currency: 'AUD', currencyDisplay: 'narrowSymbol', maximumFractionDigits: 0 });
const exactDollars = new Intl.NumberFormat('en-AU', { style: 'currency', currency: 'AUD', currencyDisplay: 'narrowSymbol' });
const money = (value) => wholeDollars.format(value);
const cents = (value) => exactDollars.format(value);
const monthYear = (iso) => new Date(iso + 'T00:00:00').toLocaleDateString('en-AU', { month: 'short', year: 'numeric' });

/** 27 months reads as "2 years 3 months". */
function duration(months)
{
    const years = Math.floor(months / 12);
    const rest = months % 12;
    const parts = [];
    if (years) { parts.push(years + (years === 1 ? ' year' : ' years')); }
    if (rest) { parts.push(rest + (rest === 1 ? ' month' : ' months')); }
    return parts.join(' ') || 'no time';
}

async function post(path, body)
{
    let response;
    try {
        response = await fetch(path, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) });
    } catch (error) {
        return { ok: false, message: 'Cannot reach the server. Please try again in a moment.' };
    }
    const data = await response.json().catch(() => null);
    if (response.ok) {
        return { ok: true, data: data };
    }
    const fields = data && data.errors ? Object.entries(data.errors).map(([field, text]) => field + ' ' + text).join(', ') : '';
    return { ok: false, message: fields || (data && data.detail) || 'Something went wrong (' + response.status + ').' };
}

function showError(id, message)
{
    $(id).hidden = !message;
    $(id).textContent = message || '';
}

function debounce(fn, wait)
{
    let timer;
    return () => {
        clearTimeout(timer);
        timer = setTimeout(fn, wait);
    };
}

/* ---------- A small line chart, drawn as SVG ---------- */

const SVG = 'http://www.w3.org/2000/svg';

function svg(tag, attributes)
{
    const element = document.createElementNS(SVG, tag);
    Object.entries(attributes).forEach(([name, value]) => element.setAttribute(name, value));
    return element;
}

/** Draws balances by year. series: [{ name, colour, points: [amount at year 0, 1, 2...] }] */
function lineChart(host, legend, series)
{
    const width = Math.max(280, host.clientWidth);
    const height = 250;
    const pad = { left: 56, right: 12, top: 12, bottom: 26 };
    const years = Math.max(...series.map((s) => s.points.length - 1), 1);
    const top = Math.max(...series.flatMap((s) => s.points), 1);
    const x = (year) => pad.left + (year / years) * (width - pad.left - pad.right);
    const y = (value) => height - pad.bottom - (value / top) * (height - pad.top - pad.bottom);

    const root = svg('svg', { viewBox: '0 0 ' + width + ' ' + height, role: 'img', 'aria-label': 'Amount owing over time' });

    for (let i = 0; i <= 4; i += 1) {
        const value = (top / 4) * i;
        root.append(svg('line', { x1: pad.left, x2: width - pad.right, y1: y(value), y2: y(value), stroke: '#F4E6DA' }));
        const label = svg('text', { x: pad.left - 8, y: y(value) + 4, 'text-anchor': 'end', class: 'axis' });
        label.textContent = value >= 1000000 ? '$' + (value / 1000000).toFixed(1) + 'm' : '$' + Math.round(value / 1000) + 'k';
        root.append(label);
    }
    for (let year = 0; year <= years; year += years > 20 ? 5 : years > 8 ? 2 : 1) {
        const label = svg('text', { x: x(year), y: height - 8, 'text-anchor': 'middle', class: 'axis' });
        label.textContent = year === 0 ? 'Now' : year + 'y';
        root.append(label);
    }

    series.forEach((line) => {
        const path = line.points.map((value, year) => (year ? 'L' : 'M') + x(year) + ' ' + y(value)).join(' ');
        if (series.length === 1) {
            const area = path + 'L' + x(line.points.length - 1) + ' ' + y(0) + 'L' + x(0) + ' ' + y(0) + 'Z';
            root.append(svg('path', { d: area, fill: line.colour, 'fill-opacity': 0.12 }));
        }
        root.append(svg('path', { d: path, fill: 'none', stroke: line.colour, 'stroke-width': 3.5, 'stroke-linecap': 'round', 'stroke-linejoin': 'round' }));
    });

    // Hovering (or touching) shows every line's balance for that year
    const marker = svg('line', { y1: pad.top, y2: height - pad.bottom, stroke: '#231A2E', 'stroke-dasharray': '3 3', visibility: 'hidden' });
    root.append(marker);
    const tip = h('div', { class: 'tip', hidden: true });

    root.addEventListener('pointermove', (event) => {
        const box = root.getBoundingClientRect();
        const position = ((event.clientX - box.left) / box.width) * width;
        const year = Math.max(0, Math.min(years, Math.round(((position - pad.left) / (width - pad.left - pad.right)) * years)));
        marker.setAttribute('x1', x(year));
        marker.setAttribute('x2', x(year));
        marker.setAttribute('visibility', 'visible');
        tip.replaceChildren(h('b', null, year === 0 ? 'Today' : 'After ' + year + (year === 1 ? ' year' : ' years')),
            ...series.map((s) => h('div', null, s.name + ': ' + money(s.points[Math.min(year, s.points.length - 1)]))));
        tip.hidden = false;
        tip.style.left = x(year) / width > 0.5 ? '12%' : '58%';
    });
    root.addEventListener('pointerleave', () => {
        marker.setAttribute('visibility', 'hidden');
        tip.hidden = true;
    });

    host.replaceChildren(root, tip);
    legend.replaceChildren(...series.map((s) => h('span', null, h('i', { style: 'background:' + s.colour }), s.name)));
}

/** Tells the CSS how much of each slider's track to colour in. */
function paintSliders()
{
    document.querySelectorAll('input[type="range"]').forEach((slider) => {
        const span = slider.max - slider.min;
        const fill = span > 0 ? ((slider.value - slider.min) / span) * 100 : 0;
        slider.style.setProperty('--fill', fill + '%');
    });
}

// Repaint after any slider moves, once the other handlers have adjusted their limits
document.addEventListener('input', () => requestAnimationFrame(paintSliders));

/* ---------- Your loan ---------- */

const PERIODS = { WEEKLY: 52, FORTNIGHTLY: 26, MONTHLY: 12 };
const EVERY = { WEEKLY: 'a week', FORTNIGHTLY: 'a fortnight', MONTHLY: 'a month' };

// Other sections register here to be told when the loan changes
const loanListeners = [];
const current = { request: null, result: null };

function frequency()
{
    return document.querySelector('#frequency [aria-pressed="true"]').dataset.value;
}

/** Reads the sliders into the shape the API expects. */
function loanRequest()
{
    const rate = Number($('rate').value);
    const change = Number($('change').value);
    return {
        amount: Number($('amount').value),
        annualRate: rate,
        termYears: Number($('years').value),
        frequency: frequency(),
        interestOnlyYears: Math.min(Number($('interestOnly').value), Number($('years').value) - 1),
        offsetBalance: Number($('offset').value),
        extraRepayment: Number($('extra').value),
        rateChanges: change === 0 ? [] : [{ afterMonths: Number($('after').value), annualRate: Math.max(0, rate + change) }]
    };
}

function showSliderValues()
{
    // Interest-only has to be shorter than the whole loan, so the slider's limit follows the term
    $('interestOnly').max = Math.min(10, Number($('years').value) - 1);
    const change = Number($('change').value);
    $('amountOut').textContent = money($('amount').value);
    $('rateOut').textContent = Number($('rate').value).toFixed(2) + '%';
    $('yearsOut').textContent = $('years').value + ' years';
    $('extraOut').textContent = money($('extra').value);
    $('offsetOut').textContent = money($('offset').value);
    $('interestOnlyOut').textContent = Number($('interestOnly').value) ? $('interestOnly').value + ' years' : 'not at all';
    $('changeOut').textContent = change === 0 ? 'none' : (change > 0 ? '+' : '') + change.toFixed(2) + '%';
    $('afterOut').textContent = duration(Number($('after').value));
}

/** Amount owing at the start and after each year, taken from the full schedule. */
function balanceByYear(schedule, perYear)
{
    const points = [schedule[0].openingBalance];
    for (let i = perYear - 1; i < schedule.length; i += perYear) {
        points.push(schedule[i].closingBalance);
    }
    if (schedule.length % perYear !== 0) {
        points.push(schedule[schedule.length - 1].closingBalance);
    }
    return points;
}

const stat = (label, value, saving) => h('div', { class: saving ? 'stat saving' : 'stat' }, h('span', null, label), h('b', null, value));

function drawLoan()
{
    const { request, result, baseline } = current;
    const summary = result.summary;
    const perYear = PERIODS[request.frequency];

    $('repaymentLabel').textContent = 'You pay ' + EVERY[request.frequency];
    $('repayment').textContent = cents(summary.firstRepayment);
    const notes = [];
    if (summary.repaymentAfterInterestOnly !== null) {
        notes.push('then ' + cents(summary.repaymentAfterInterestOnly) + ' once interest-only ends');
    } else if (summary.highestRepayment > summary.firstRepayment) {
        notes.push('rising to ' + cents(summary.highestRepayment) + ' after the rate change');
    }
    $('repaymentNote').textContent = notes.join(', ');

    const saving = summary.interestSaved > 0;
    $('loanStats').replaceChildren(...[
        stat('Total interest', money(summary.totalInterest)),
        stat('Total repaid', money(summary.totalRepaid)),
        stat('Paid off', monthYear(summary.payoffDate)),
        saving ? stat('Interest you save', money(summary.interestSaved), true) : null,
        saving && summary.monthsSaved > 0 ? stat('Finished sooner by', duration(summary.monthsSaved), true) : null
    ].filter(Boolean));

    const series = [{ name: 'Your loan', colour: '#FF7A1A', points: balanceByYear(result.schedule, perYear) }];
    if (baseline) {
        series.unshift({ name: 'Without extra or offset', colour: '#FFC7A3', points: balanceByYear(baseline.schedule, perYear) });
        series[1].colour = '#00B3AD';
    }
    lineChart($('loanChart'), $('loanLegend'), series);
    requestAnimationFrame(paintSliders);
}

let loanSequence = 0;

async function updateLoan()
{
    const request = loanRequest();
    const sequence = ++loanSequence;
    const hasSavings = request.extraRepayment > 0 || request.offsetBalance > 0;

    const [result, baseline] = await Promise.all([
        post('/api/loans/calculate', request),
        hasSavings ? post('/api/loans/calculate', { ...request, extraRepayment: 0, offsetBalance: 0 }) : null
    ]);
    // A newer slider movement has already asked again, so this answer is out of date
    if (sequence !== loanSequence) {
        return;
    }
    showError('loanError', result.ok ? '' : result.message);
    if (!result.ok) {
        return;
    }
    current.request = request;
    current.result = result.data;
    current.baseline = baseline && baseline.ok ? baseline.data : null;
    drawLoan();
    loanListeners.forEach((listener) => listener());
}

const loanChanged = debounce(updateLoan, 120);

$('loanForm').addEventListener('input', () => {
    showSliderValues();
    loanChanged();
});
$('loanForm').addEventListener('submit', (event) => event.preventDefault());
document.querySelectorAll('#frequency button').forEach((button) => button.addEventListener('click', () => {
    document.querySelectorAll('#frequency button').forEach((other) => other.setAttribute('aria-pressed', String(other === button)));
    updateLoan();
}));
window.addEventListener('resize', debounce(() => current.result && drawLoan(), 200));

/* ---------- What if? ---------- */

/** The extra needed so that each fortnightly payment is exactly half of today's monthly one. */
function topUpToHalf(loan)
{
    const rate = loan.annualRate / 100 / 26;
    const payments = loan.termYears * 26;
    const level = rate === 0 ? loan.amount / payments : (loan.amount * rate) / (1 - Math.pow(1 + rate, -payments));
    const half = current.result.summary.firstRepayment / 2;
    return Math.max(0, Math.round((half - Math.round(level * 100) / 100) * 100) / 100);
}

// Each scenario is one change to the loan set above
const SCENARIOS = [
    { id: 'up1', name: 'Rates rise 1%', change: (loan) => ({ annualRate: loan.annualRate + 1, rateChanges: loan.rateChanges.map((c) => ({ ...c, annualRate: c.annualRate + 1 })) }) },
    { id: 'down', name: 'Rates fall 0.5%', change: (loan) => ({ annualRate: Math.max(0, loan.annualRate - 0.5), rateChanges: loan.rateChanges.map((c) => ({ ...c, annualRate: Math.max(0, c.annualRate - 0.5) })) }) },
    { id: 'extra', name: '$200 more each repayment', change: (loan) => ({ extraRepayment: loan.extraRepayment + 200 }) },
    { id: 'offset', name: '$30k more in offset', change: (loan) => ({ offsetBalance: loan.offsetBalance + 30000 }) },
    { id: 'short', name: '5 years shorter', change: (loan) => ({ termYears: Math.max(1, loan.termYears - 5), interestOnlyYears: Math.min(loan.interestOnlyYears, Math.max(0, loan.termYears - 6)) }) },
    { id: 'fortnight', name: 'Pay half each fortnight', change: (loan) => ({ frequency: 'FORTNIGHTLY', extraRepayment: topUpToHalf(loan) }) }
];
const chosen = new Set(['up1', 'extra']);
const LINE_COLOURS = ['#FF7A1A', '#FF4D7D', '#00B3AD', '#6B4EE6'];
let compareSequence = 0;
let lastComparison = null;

function halfPaymentsApply()
{
    return frequency() === 'MONTHLY' && Number($('interestOnly').value) === 0;
}

function drawChips()
{
    $('scenarioChips').replaceChildren(...SCENARIOS
        // "Half each fortnight" only means something when repaying monthly
        .filter((s) => s.id !== 'fortnight' || halfPaymentsApply())
        .map((s) => h('button', {
            type: 'button', class: 'chip', 'aria-pressed': String(chosen.has(s.id)),
            disabled: !chosen.has(s.id) && chosen.size >= 3,
            onclick: () => {
                chosen.has(s.id) ? chosen.delete(s.id) : chosen.add(s.id);
                drawChips();
                updateComparison();
            }
        }, s.name)));
}

/** A difference shown as words, coloured by whether it is good news. */
function difference(value, format, lessWord, moreWord)
{
    if (value === 0) {
        return h('span', { class: 'note' }, 'same');
    }
    return h('span', { class: value < 0 ? 'good' : 'costly' }, format(Math.abs(value)) + ' ' + (value < 0 ? lessWord : moreWord));
}

function drawComparison()
{
    const outcomes = lastComparison;
    $('compareTable').replaceChildren(h('table', null,
        h('thead', null, h('tr', null, h('th', null, ''), outcomes.map((o) => h('th', null, o.name)))),
        h('tbody', null,
            h('tr', null, h('td', null, 'First repayment'), outcomes.map((o) => h('td', null, cents(o.summary.firstRepayment)))),
            h('tr', null, h('td', null, 'Total interest'), outcomes.map((o) => h('td', null, money(o.summary.totalInterest)))),
            h('tr', null, h('td', null, 'Interest difference'), outcomes.map((o, i) => h('td', null, i ? difference(o.interestDifference, money, 'less', 'more') : ''))),
            h('tr', null, h('td', null, 'Paid off'), outcomes.map((o) => h('td', null, monthYear(o.summary.payoffDate)))),
            h('tr', null, h('td', null, 'Time difference'), outcomes.map((o, i) => h('td', null, i ? difference(o.monthsDifference, duration, 'sooner', 'later') : '')))
        )
    ));
    lineChart($('compareChart'), $('compareLegend'),
        outcomes.map((o, i) => ({ name: o.name, colour: LINE_COLOURS[i], points: o.balanceByYear })));
}

async function updateComparison()
{
    if (!current.request) {
        return;
    }
    const picked = SCENARIOS.filter((s) => chosen.has(s.id) && (s.id !== 'fortnight' || halfPaymentsApply()));
    const sequence = ++compareSequence;

    if (picked.length === 0) {
        $('compareTable').replaceChildren(h('p', { class: 'note' }, 'Pick a change above to compare it with your loan.'));
        $('compareChart').replaceChildren();
        $('compareLegend').replaceChildren();
        lastComparison = null;
        return;
    }
    const scenarios = [{ name: 'Your loan', loan: current.request }]
        .concat(picked.map((s) => ({ name: s.name, loan: { ...current.request, ...s.change(current.request) } })));
    const result = await post('/api/loans/compare', { scenarios: scenarios });
    if (sequence !== compareSequence) {
        return;
    }
    showError('compareError', result.ok ? '' : result.message);
    if (result.ok) {
        lastComparison = result.data.scenarios;
        drawComparison();
    }
}

loanListeners.push(() => { drawChips(); updateComparison(); });
window.addEventListener('resize', debounce(() => lastComparison && drawComparison(), 200));

/* ---------- Can I afford it? ---------- */

const VERDICTS = { APPROVED: 'Looks affordable', NEEDS_REVIEW: 'Needs a closer look', DECLINED: 'Declined' };
let affordChecked = false;
let affordSequence = 0;

function affordRequest()
{
    const number = (id) => Math.max(0, Number($(id).value) || 0);
    const incomes = [number('income1'), number('income2')].filter((value, index) => index === 0 || value > 0);
    return {
        annualIncomes: incomes,
        monthlyExpenses: number('expenses'),
        monthlyDebtRepayments: number('debts'),
        creditCardLimits: number('cards'),
        dependants: Math.round(number('dependants')),
        loanAmount: current.request.amount,
        annualRate: current.request.annualRate,
        termYears: current.request.termYears,
        propertyValue: number('property') || null
    };
}

function ruleCard(rule)
{
    const format = { PERCENT: (v) => v + '%', TIMES: (v) => v + 'x', DOLLARS: (v) => money(v) }[rule.unit];
    // For "money left over" more is better, so the bar fills as the surplus grows
    const share = rule.unit === 'DOLLARS' ? rule.actual / Math.max(2000, rule.actual) : rule.actual / rule.limit;
    return h('div', { class: 'rule ' + rule.status },
        h('header', null, h('span', null, rule.title), h('span', null, format(rule.actual))),
        h('div', { class: 'meter' }, h('span', { style: 'width:' + Math.max(0, Math.min(100, share * 100)) + '%' })),
        h('div', { class: 'note' }, rule.explanation));
}

async function checkAffordability()
{
    if (!current.request) {
        return;
    }
    const sequence = ++affordSequence;
    const result = await post('/api/affordability', affordRequest());
    if (sequence !== affordSequence) {
        return;
    }
    showError('affordError', result.ok ? '' : result.message);
    if (!result.ok) {
        return;
    }
    affordChecked = true;
    const data = result.data;
    const useMaximum = data.maximumLoan >= 50000 && data.maximumLoan < current.request.amount
        ? h('button', {
            type: 'button', class: 'chip', onclick: () => {
                // The slider moves in $10,000 steps, so round down to stay within the limit
                $('amount').value = Math.floor(data.maximumLoan / 10000) * 10000;
                showSliderValues();
                updateLoan();
            }
        }, 'Try that amount')
        : null;

    $('affordResult').replaceChildren(...[
        h('div', { class: 'verdict ' + data.decision }, h('b', null, VERDICTS[data.decision]), h('span', null, data.headline)),
        h('div', { class: 'stats' },
            stat('Most you could borrow', money(data.maximumLoan), true),
            stat('Repayment a month', cents(data.actualRepayment)),
            stat('Tested at ' + data.assessmentRate.toFixed(2) + '%', cents(data.assessedRepayment)),
            stat('Take-home pay a month', money(data.netIncome))),
        useMaximum,
        ...data.rules.map(ruleCard)
    ].filter(Boolean));
}

$('affordForm').addEventListener('submit', (event) => {
    event.preventDefault();
    checkAffordability();
});
// Once a decision is showing, keep it in step with the loan sliders
loanListeners.push(() => affordChecked && checkAffordability());

/* ---------- Show the working ---------- */

let showWholeSchedule = false;

function drawFormula()
{
    const rows = current.result.schedule;
    const row = rows[Number($('pick').value) - 1];
    $('pickOut').textContent = row.number + ' of ' + rows.length + ', due ' + new Date(row.date + 'T00:00:00').toLocaleDateString('en-AU');

    const offset = row.openingBalance - row.interestBearingBalance;
    const lines = [
        'Owed at the start                 ' + cents(row.openingBalance),
        'Less offset money                 ' + cents(offset),
        'Interest is charged on            ' + cents(row.interestBearingBalance),
        '',
        'Interest = ' + cents(row.interestBearingBalance) + ' x ' + row.annualRate + '% x ' + row.days + ' days / 365',
        '         = ' + cents(row.interest) + '   (rounded to the cent, half up)',
        '',
        'You pay                           ' + cents(row.repayment),
        '  of which interest               ' + cents(row.interest),
        '  of which comes off the loan     ' + cents(row.principal),
        '',
        'Owed afterwards                   ' + cents(row.closingBalance)
    ];
    $('formula').textContent = lines.join('\n');
}

function drawSchedule()
{
    const rows = current.result.schedule;
    const shown = showWholeSchedule ? rows : rows.slice(0, 12);
    $('scheduleTable').replaceChildren(h('table', null,
        h('thead', null, h('tr', null, ['No.', 'Date', 'Rate', 'Interest', 'Repayment', 'Off the loan', 'Still owing'].map((title) => h('th', null, title)))),
        h('tbody', null, shown.map((row) => h('tr', null,
            h('td', null, String(row.number)),
            h('td', null, new Date(row.date + 'T00:00:00').toLocaleDateString('en-AU')),
            h('td', null, row.annualRate + '%'),
            h('td', null, cents(row.interest)),
            h('td', null, cents(row.repayment)),
            h('td', null, cents(row.principal)),
            h('td', null, cents(row.closingBalance)))))
    ));
    $('showAll').textContent = showWholeSchedule ? 'Show the first 12 only' : 'Show the whole schedule (' + rows.length + ' repayments)';
}

$('pick').addEventListener('input', drawFormula);
$('showAll').addEventListener('click', () => {
    showWholeSchedule = !showWholeSchedule;
    drawSchedule();
});
loanListeners.push(() => {
    $('pick').max = current.result.schedule.length;
    drawFormula();
    drawSchedule();
});

/* ---------- Start ---------- */

showSliderValues();
updateLoan();
