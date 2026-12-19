import { dialSvg, flourishSvg, greeting, ordinal, QUOTES, quoteFor, shortDate, toneColors } from '../src/widgets/design';

describe('widget design helpers', () => {
  it('greets by time of day', () => {
    expect(greeting(new Date(2026, 11, 19, 3))).toEqual(['Good', 'Night']);
    expect(greeting(new Date(2026, 11, 19, 9))).toEqual(['Good', 'Morning']);
    expect(greeting(new Date(2026, 11, 19, 15))).toEqual(['Good', 'Afternoon']);
    expect(greeting(new Date(2026, 11, 19, 19))).toEqual(['Good', 'Evening']);
    expect(greeting(new Date(2026, 11, 19, 23))).toEqual(['Good', 'Night']);
  });

  it('formats ordinals and short dates', () => {
    expect([1, 2, 3, 4, 11, 12, 13, 21, 22, 23].map(ordinal)).toEqual(
      ['1st', '2nd', '3rd', '4th', '11th', '12th', '13th', '21st', '22nd', '23rd'],
    );
    expect(shortDate(new Date(2026, 11, 19))).toBe('SAT · 19 DEC');
  });

  it('rotates quotes daily and always returns one', () => {
    const a = quoteFor(new Date(2026, 0, 1));
    const b = quoteFor(new Date(2026, 0, 2));
    expect(QUOTES).toContain(a);
    expect(a).not.toBe(b);
  });

  it('builds valid-looking SVG with the tone colours', () => {
    const c = toneColors('cream');
    const dial = dialSvg(new Date(2026, 11, 19, 18), c.fg, c.accent);
    expect(dial.startsWith('<svg')).toBe(true);
    expect((dial.match(/<circle/g) ?? []).length).toBe(26); // ring + 24 dots + hub
    expect(dial).toContain('A '); // progress arc
    expect(dialSvg(new Date(2026, 11, 19, 0, 0), c.fg, c.accent)).not.toContain(' A ');
    expect(flourishSvg('#000')).toContain('stroke="#000"');
  });
});
